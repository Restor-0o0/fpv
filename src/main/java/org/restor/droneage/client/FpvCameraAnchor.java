package org.restor.droneage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.CameraType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.restor.droneage.entity.RoverUnit;

/**
 * Client-side camera proxy for remote-controlled rovers/boats. The server still points our
 * camera at the craft entity, but vanilla skips rendering the entity the camera is attached
 * to in first person. Here the camera is moved onto an off-level Marker placed at the craft's
 * mast lens while the craft itself keeps rendering normally at its real world position.
 */
@EventBusSubscriber(modid = org.restor.droneage.DroneAge.MODID, value = Dist.CLIENT)
public final class FpvCameraAnchor {
    private static final float CAMERA_MODEL_X = 12.3f;
    private static final float CAMERA_MODEL_Y = 17.15f;
    private static final float CAMERA_MODEL_Z = 13.1f;

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-effects");
    private static Marker anchor;
    private static Entity target;

    private FpvCameraAnchor() {}

    /** Camera entity with our proxy resolved back to the craft it looks through. */
    public static Entity viewEntity(Minecraft mc) {
        Entity cam = mc.getCameraEntity();
        if (anchor != null && cam == anchor && target != null) return target;
        return cam;
    }

    /** True while the local camera is looking through the given craft. */
    public static boolean isViewing(Entity craft) {
        return anchor != null && target == craft && Minecraft.getInstance().getCameraEntity() == anchor;
    }

    private static final java.util.Map<Integer, double[]> BULLET_PREV = new java.util.HashMap<>();

    /** Entity-backed bullets snap 30 blocks per tick; restore sub-tick xOld interpolation so tracers sweep from the muzzle. */
    private static void smoothTaczBullets(Minecraft mc) {
        if (mc.level == null) { BULLET_PREV.clear(); return; }
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!e.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")) continue;
            int id = e.getId();
            seen.add(id);
            double[] prev = BULLET_PREV.get(id);
            if (prev != null) {
                e.xOld = prev[0]; e.yOld = prev[1]; e.zOld = prev[2];
                e.xo = prev[0]; e.yo = prev[1]; e.zo = prev[2];
                e.yRotO = (float) prev[3]; e.xRotO = (float) prev[4];
            }
            BULLET_PREV.put(id, new double[]{e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getXRot()});
        }
        if (!BULLET_PREV.isEmpty()) BULLET_PREV.keySet().removeIf(k -> !seen.contains(k));
    }

    public static void tick(Minecraft mc) {
        smoothTaczBullets(mc);
        if (mc.level == null || mc.player == null) {
            restoreCameraType();
            anchor = null;
            target = null;
            return;
        }
        Entity cam = mc.getCameraEntity();
        if (cam instanceof RoverUnit craft && cam != mc.player && mc.player.getVehicle() != cam) {
            Entity craftEntity = (Entity) craft;
            if (anchor == null || anchor.level() != mc.level) {
                anchor = new Marker(EntityType.MARKER, mc.level);
                target = null;
            }
            if (target != craftEntity) {
                anchor.setYRot(mc.player.getYRot());
                anchor.setXRot(mc.player.getXRot());
                Vec3 p = lensPosition(craftEntity, (RoverUnit) craft);
                anchor.setPos(p.x, p.y, p.z);
                anchor.setOldPosAndRot();
                target = craftEntity;
            }
            sendPilotRotation(mc);
            mc.setCameraEntity(anchor);
            rideClientPlayer(mc, craftEntity);
            return;
        }
        if (anchor != null && cam == anchor) {
            if (target == null || target.isRemoved() || target.level() != mc.level) {
                restoreCameraType();
                anchor = null;
                target = null;
                mc.setCameraEntity(mc.player);
                return;
            }
            sendPilotRotation(mc);
            rideClientPlayer(mc, target);
            if (mc.level.getGameTime() % 20 == 0) {
                net.minecraft.world.level.ChunkPos cp = target.chunkPosition();
                int loaded = 0;
                int loaded25 = 0;
                for (int dx = -12; dx <= 12; dx++) {
                    for (int dz = -12; dz <= 12; dz++) {
                        boolean ok = mc.level.getChunkSource().getChunk(cp.x + dx, cp.z + dz,
                            net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) != null;
                        if (ok) loaded25++;
                        if (ok && Math.abs(dx) <= 6 && Math.abs(dz) <= 6) loaded++;
                    }
                }
                LOG.info("[FPV-CHUNK] client center=({},{}) loaded13x13={} loaded25x25={} cam=({},{},{})",
                    cp.x, cp.z, loaded, loaded25,
                    String.format(java.util.Locale.ROOT, "%.1f", anchor.getX()),
                    String.format(java.util.Locale.ROOT, "%.1f", anchor.getY()),
                    String.format(java.util.Locale.ROOT, "%.1f", anchor.getZ()));
            }
            Vec3 p = lensPosition(target, (RoverUnit) target);
            anchor.setOldPosAndRot();
            anchor.setPos(p.x, p.y, p.z);
            anchor.setYRot(mc.player.getYRot());
            anchor.setXRot(mc.player.getXRot());
            return;
        }
        // Camera moved elsewhere (craft camera off, replay, respawn): drop the proxy.
        if (anchor != null) {
            restoreCameraType();
            anchor = null;
            target = null;
        }
    }


    /** True while the local camera looks through the craft proxy. */
    public static boolean isAnchorActive() {
        Minecraft mc = Minecraft.getInstance();
        return anchor != null && target != null && mc.getCameraEntity() == anchor;
    }

    /**
     * Vanilla LevelRenderer centers its chunk view grid on minecraft.player, and TaCZ tracers
     * measure from the owner eye: while the camera rides the craft the client body has to sit
     * on the craft too (the server already does this in ServerPlayer.tick).
     */
    private static void rideClientPlayer(Minecraft mc, Entity craft) {
        if (mc.player == null || craft == null) return;
        mc.player.setPos(craft.getX(), craft.getY(), craft.getZ());
        mc.player.setDeltaMovement(Vec3.ZERO);
        mc.player.resetFallDistance();
    }

    /** Craft currently driving the view: the anchor target, or an LOS-controlled rover/boat. */
    private static Entity activeCraft(Minecraft mc) {
        if (anchor != null && target != null && mc.getCameraEntity() == anchor) return target;
        Entity boat = LineOfSightSession.boat();
        if (boat != null) return boat;
        return LineOfSightSession.rover();
    }

    /** Point rover-fired TaCZ bullets at the craft so tracer rendering uses the craft, not the station body. */
    private static void adoptCraftBullets(Minecraft mc, Entity craft) {
        if (mc.level == null || mc.player == null || craft == null || craft.isRemoved()) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!e.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")) continue;
            if (e instanceof net.minecraft.world.entity.projectile.Projectile proj && proj.getOwner() == mc.player) {
                proj.setOwner(craft);
            }
        }
    }

    /** Vanilla stops sending player rotation packets while the camera is on another entity; the gun aim lives on the server. */
    private static void sendPilotRotation(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) return;
        mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot(
            mc.player.getYRot(), mc.player.getXRot(), mc.player.onGround()));
    }

    /** World-space position of the mast/front camera lens, matching RoverRenderer's model transform. */
    private static Vec3 lensPosition(Entity e, RoverUnit unit) {
        boolean courier = unit.isCourierBody();
        double scale = unit.modelScale() / 16.0;
        Vector3f v = courier
            ? new Vector3f(0.0f, 6.22f - 8.0f, 13.57f - 8.0f)
            : new Vector3f(CAMERA_MODEL_X - 8.0f, CAMERA_MODEL_Y - 8.0f, CAMERA_MODEL_Z - 8.0f);
        v.rotateZ((float) Math.toRadians(unit.getBodyRoll()));
        v.rotateX((float) Math.toRadians(unit.getBodyPitch()));
        v.rotateY((float) Math.toRadians(courier ? -e.getYRot() : 180.0f - e.getYRot()));
        double baseY = e.getY() + e.getBbHeight() * 0.5 + (unit.isBoat() ? 0.25 : 0.0);
        if (courier) baseY += unit.modelScale() * 0.13;
        return new Vec3(e.getX() + v.x * scale, baseY + v.y * scale, e.getZ() + v.z * scale);
    }

    private static CameraType savedCameraType;

    private static boolean isViewingActive() {
        Minecraft mc = Minecraft.getInstance();
        return anchor != null && target != null && mc.getCameraEntity() == anchor;
    }

    private static void beginThirdPersonEntityPass() {
        Minecraft mc = Minecraft.getInstance();
        if (savedCameraType != null || !isViewingActive() || !mc.options.getCameraType().isFirstPerson()) return;
        savedCameraType = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
    }

    private static void restoreCameraType() {
        if (savedCameraType == null) return;
        CameraType type = savedCameraType;
        savedCameraType = null;
        Minecraft.getInstance().options.setCameraType(type);
    }

    /** TaCZ draws bullet tracers from the local player's camera in first person; use world tracers for the craft camera. */
    @SubscribeEvent
    public static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            Minecraft mc = Minecraft.getInstance();
            Entity craft = activeCraft(mc);
            if (craft != null) adoptCraftBullets(mc, craft);
            SuperbTracerOffset.beforeEntities(mc);
            beginThirdPersonEntityPass();
        } else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES
            || event.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            SuperbTracerOffset.afterEntities(Minecraft.getInstance());
            restoreCameraType();
        }
    }
}
