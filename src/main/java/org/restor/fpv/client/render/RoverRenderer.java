package org.restor.fpv.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.RoverUnit;
import org.restor.fpv.item.ModItems;

public class RoverRenderer<T extends net.minecraft.world.entity.Entity & RoverUnit> extends EntityRenderer<T> {
    private static final float SCALE = 1.65f;
    private static final float[][] WHEELS = {
        { -6.2f, -3.0f, -4.0f, 1f },
        {  6.2f, -3.0f, -4.0f, 1f },
        { -6.2f, -3.0f,  4.0f, 0f },
        {  6.2f, -3.0f,  4.0f, 0f },
    };

    private final ItemStack chassisStack;
    private final ItemStack trackedHullStack;
    private final ItemStack boatHullStack;
    private final ItemStack wheelStack;
    private final ItemStack cameraStack;
    private final ItemStack mastStack;
    private final ItemStack basketStack;
    private final ItemStack mountStack;
    private final ItemStack rocketMountStack;
    private final ItemStack rocketPod4Stack;
    private final ItemStack rocketRamStack;
    private final ItemStack mineRackStack;
    private final ItemStack mineAtStack;
    private final ItemStack mineApStack;

    public RoverRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.chassisStack = new ItemStack(ModItems.ROVER_CHASSIS.get());
        this.trackedHullStack = new ItemStack(ModItems.ROVER_TRACKED.get());
        this.boatHullStack = new ItemStack(ModItems.DRONE_BOAT.get());
        this.wheelStack = new ItemStack(ModItems.ROVER_WHEEL.get());
        this.cameraStack = new ItemStack(ModItems.ROVER_CAMERA.get());
        this.mastStack = new ItemStack(ModItems.ROVER_MAST.get());
        this.basketStack = new ItemStack(ModItems.ROVER_CARGO_BASKET.get());
        this.mountStack = new ItemStack(ModItems.ROVER_WEAPON_MOUNT.get());
        this.rocketMountStack = new ItemStack(ModItems.ROVER_ROCKET_MOUNT.get());
        this.rocketPod4Stack = new ItemStack(ModItems.ROVER_ROCKET_POD_4.get());
        this.rocketRamStack = new ItemStack(ModItems.ROVER_ROCKET_RAM.get());
        this.mineRackStack = new ItemStack(ModItems.ROVER_MINE_LAYER_RACK.get());
        this.mineAtStack = new ItemStack(ModItems.MINE_AT.get());
        this.mineApStack = new ItemStack(ModItems.MINE_AP.get());
    }

    @Override
    public net.minecraft.resources.ResourceLocation getTextureLocation(T entity) {
        return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
            org.restor.fpv.Fpv.MODID, "textures/entity/drone.png");
    }


    private void renderCargoItem(ItemStack stack, PoseStack poseStack, MultiBufferSource buffer,
                                 int packedLight, float cx, float baseY, float cz) {
        if (stack.isEmpty() || !org.restor.fpv.entity.RoverEntity.isOpenable(stack)) return;
        boolean block = stack.getItem() instanceof net.minecraft.world.item.BlockItem;
        float sx = block ? 0.38f : 0.30f;
        float sy = block ? 0.25f : 0.30f;
        float sz = block ? 0.225f : 0.30f;
        float cy = baseY + 8f * sy;
        poseStack.pushPose();
        poseStack.translate((cx - 8f) / 16f, (cy - 8f) / 16f, (cz - 8f) / 16f);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f));
        poseStack.scale(sx, sy, sz);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE,
            packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        poseStack.popPose();
    }

    private static final java.util.Map<Integer, net.minecraft.world.phys.Vec3> MUZZLE_WORLD =
        new java.util.concurrent.ConcurrentHashMap<>();

    /** Client-computed world-space muzzle point (from the rendered gun pose) for the given rover id. */
    public static net.minecraft.world.phys.Vec3 muzzleWorld(int entityId) {
        return MUZZLE_WORLD.get(entityId);
    }
    private static String lastMuzzleLog;

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        boolean localRider = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.fpv.client.FpvCameraAnchor.isViewing(entity));
        boolean showMastAssembly = !localRider || org.restor.fpv.assembly.CameraViewState.isExternal();
                boolean playerAim = mc.player != null && (mc.player.getVehicle() == entity
            || org.restor.fpv.client.LineOfSightSession.rover() == entity
            || org.restor.fpv.client.LineOfSightSession.boat() == entity);
        float y = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        // Camera-relative position the dispatcher placed the entity at (before our model transforms).
        org.joml.Vector4f entryBase = new org.joml.Vector4f(0.0f, 0.0f, 0.0f, 1.0f);
        poseStack.last().pose().transform(entryBase);
        poseStack.pushPose();
        poseStack.translate(0, entity.getBbHeight() / 2.0 + (entity.isBoat() ? 0.25 : 0.0), 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(180f - y));
        float scale = entity.modelScale();
        poseStack.scale(scale, scale, scale);

        poseStack.pushPose();
        float pitch = entity.getBodyPitch();
        float roll = entity.getBodyRoll();
        if (Math.abs(pitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
        if (Math.abs(roll) > 0.01f) poseStack.mulPose(Axis.ZP.rotationDegrees(roll));
        Minecraft.getInstance().getItemRenderer().renderStatic(
            entity.isBoat() ? boatHullStack : entity.isTracked() ? trackedHullStack : chassisStack,
            ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        boolean hasModule = entity.hasCargoModule();
        if (hasModule) {
            Minecraft.getInstance().getItemRenderer().renderStatic(basketStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            renderCargoItem(entity.getSlotItem(RoverUnit.SLOT_CARGO_0), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.58f, 8.25f);
            renderCargoItem(entity.getSlotItem(RoverUnit.SLOT_CARGO_1), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.58f, 11.65f);
        } else {
            renderCargoItem(entity.getSlotItem(0), poseStack, buffer, packedLight, 8f, entity.isBoat() ? 6.0f : 7.62f, 9.8f);
        }
        // Extra equipment modules: the mine ramp lies along the hull centreline pitched 15 degrees
        // nose-up, the long MLRS pack turns on its fixed deck stand, warheads keep their rack.
        // OBJ module vertices are centred on the model origin, while ItemRenderer shifts every
        // item by -0.5 block (block-model convention): add +0.5 in item space after scaling.
        {
            boolean boat = entity.isBoat();
            boolean tracked = entity.isTracked();
            float hullDeck = boat ? -0.08125f : tracked ? 0.034f : -0.02375f;
            float hullRear = boat ? 0.5625f : tracked ? 0.556f : 0.414f;
            float legacyDeckBase = ((boat ? 8.8f : tracked ? 8.9f : 7.8f) - 8f) / 16f;
            float aimYaw = entity.getCamYaw();
            float aimPitch = entity.getCamPitch();
            if (playerAim && mc.player != null) {
                aimYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw);
                aimPitch = Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot());
            }
            float podYaw = Mth.wrapDegrees(Math.round(Mth.wrapDegrees(aimYaw) / 5f) * 5f);
            float podElev = Math.round(Mth.clamp(-aimPitch, 0f, 45f) / 5f) * 5f;
            int mineCount = 0;
            int rocketCount = 0;
            for (int mi = 0; mi < 2; mi++) {
                ItemStack modStack = entity.getSlotItem(mi);
                if (modStack.isEmpty()) continue;
                if (modStack.is(ModItems.MODULE_MINE_LAYER.get())) mineCount++;
                else if (modStack.is(org.restor.fpv.component.ModComponents.MODULE_ROCKET_POD.get())) rocketCount++;
            }
            int mineRackIndex = 0, rocketIndex = 0, warheadIndex = 0;
            int mineLeftAt = entity.getMineAtAmmo();
            int mineLeftAp = entity.getMineApAmmo();
            int mineRackTotal = mineCount * (tracked ? 2 : 1);
            for (int mi = 0; mi < 2; mi++) {
                ItemStack modStack = entity.getSlotItem(mi);
                if (modStack.isEmpty()) continue;
                if (modStack.is(ModItems.MODULE_MINE_LAYER.get())) {
                    int racksPerModule = tracked ? 2 : 1;
                    for (int rack = 0; rack < racksPerModule; rack++) {
                        float ms;
                        float mx;
                        float mz;
                        if (tracked) {
                            if (mineRackTotal <= 2) {
                                ms = 0.60f;
                                mx = mineRackIndex == 0 ? -0.14f : 0.14f;
                                mz = 0.195f;
                            } else {
                                ms = 0.30f;
                                mx = (mineRackIndex & 1) == 0 ? -0.145f : 0.145f;
                                mz = mineRackIndex < 2 ? 0.08f : 0.33f;
                            }
                        } else {
                            if (mineRackTotal > 1) {
                                ms = boat ? 0.56f : 0.52f;
                                mx = mineRackIndex == 0 ? (boat ? -0.20f : -0.16f) : (boat ? 0.02f : 0.16f);
                            } else {
                                ms = boat ? 0.72f : 0.68f;
                                mx = boat ? -0.18f : 0.0f;
                            }
                            mz = hullRear - 0.552f * ms - 0.015f;
                        }
                        poseStack.pushPose();
                        poseStack.translate(mx, hullDeck + 0.2137f * ms - 0.006f, mz);
                        poseStack.mulPose(Axis.XP.rotationDegrees(15f));   // rear low, nose 15 degrees up
                        poseStack.scale(ms, ms, ms);
                        poseStack.translate(0.5f, 0.5f, 0.5f);   // cancel ItemRenderer's block-centre shift for OBJ
                        Minecraft.getInstance().getItemRenderer().renderStatic(mineRackStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                        int showAt = Math.min(mineLeftAt, 6);
                        int showAp = Math.min(mineLeftAp, (6 - showAt) * 4);
                        mineLeftAt -= showAt;
                        mineLeftAp -= showAp;
                        int apUsed = 0;
                        for (int row = 0; row < 6; row++) {
                            boolean lower = row < 3;
                            float deckRaw = lower ? 7.60f : 10.03f;
                            float zRaw = 3.0f + (row % 3) * 5.1f;
                            if (row < showAt) {
                                poseStack.pushPose();
                                poseStack.translate(0.0f, (deckRaw + 0.52f - 8.38f) / 16f, (zRaw - 8.15f) / 16f);
                                Minecraft.getInstance().getItemRenderer().renderStatic(mineAtStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                                poseStack.popPose();
                            } else {
                                int n = Math.min(4, showAp - apUsed);
                                for (int c = 0; c < n; c++) {
                                    float xRaw = 6.2f + c * 1.2f;
                                    poseStack.pushPose();
                                    poseStack.translate((xRaw - 8.0f) / 16f, (deckRaw + 0.13f - 8.38f) / 16f, (zRaw - 8.15f) / 16f);
                                    Minecraft.getInstance().getItemRenderer().renderStatic(mineApStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                                    poseStack.popPose();
                                }
                                apUsed += n;
                            }
                        }
                        poseStack.popPose();
                        mineRackIndex++;
                    }
                    continue;
                }
                if (modStack.is(org.restor.fpv.component.ModComponents.MODULE_ROCKET_POD.get())) {
                    float rs = rocketCount > 1 ? 0.68f : 0.80f;
                    float rx = rocketCount > 1 ? (rocketIndex == 0 ? -0.16f : 0.16f) : 0.0f;
                    float rz = tracked ? 0.29f : boat ? 0.03f : 0.20f;
                    float wf = tracked ? 1.0f : 0.64f;
                    float baseY = hullDeck - 0.005f;
                    if (entity.hasCargoModule()) {
                        if (boat) rz -= 0.16f;
                        else baseY += 0.22f;
                    }
                    ItemStack podStack = tracked ? modStack : rocketPod4Stack;
                    // fixed deck stand (skid + U cradle + trunnion pins)
                    poseStack.pushPose();
                    poseStack.translate(rx, baseY, rz);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-podYaw));
                    poseStack.scale(rs * wf, rs, rs);
                    poseStack.translate(0.5f, 0.5f, 0.5f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(rocketMountStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    // tilting tube pack, pivoting on the yoke trunnions
                    poseStack.pushPose();
                    poseStack.translate(rx, baseY + 0.275f * rs, rz);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-podYaw));
                    poseStack.mulPose(Axis.XP.rotationDegrees(podElev));
                    poseStack.scale(rs, rs, rs);
                    poseStack.translate(0.5f, 0.5f, 0.5f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(podStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    // twin hydraulic rams from the cradle base to the forward underside of the pack
                    for (int side = -1; side <= 1; side += 2) {
                        org.joml.Vector3f aoff = new org.joml.Vector3f(side * 0.15f * wf * rs, 0.06875f * rs, -0.1375f * rs)
                            .rotateY((float) Math.toRadians(-podYaw));
                        org.joml.Vector3f boff = new org.joml.Vector3f(side * 0.16f * wf * rs, -0.18875f * rs, -0.5344f * rs)
                            .rotateX((float) Math.toRadians(podElev))
                            .rotateY((float) Math.toRadians(-podYaw));
                        float ax = rx + aoff.x, ay = baseY + aoff.y, az = rz + aoff.z;
                        float bx = rx + boff.x, by = baseY + 0.275f * rs + boff.y, bz = rz + boff.z;
                        float vx = bx - ax, vy = by - ay, vz = bz - az;
                        float len = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
                        if (len < 0.001f) continue;
                        float ramYaw = (float) Math.toDegrees(Math.atan2(vx, vz));
                        float ramPitch = (float) -Math.toDegrees(Math.asin(Math.max(-1f, Math.min(1f, vy / len))));
                        poseStack.pushPose();
                        poseStack.translate(ax, ay, az);
                        poseStack.mulPose(Axis.YP.rotationDegrees(ramYaw));
                        poseStack.mulPose(Axis.XP.rotationDegrees(ramPitch));
                        poseStack.scale(0.50f, 0.50f, len);
                        poseStack.translate(0.5f, 0.5f, 0.5f);
                        Minecraft.getInstance().getItemRenderer().renderStatic(rocketRamStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                        poseStack.popPose();
                    }
                    rocketIndex++;
                    continue;
                }
                if (modStack.is(org.restor.fpv.component.ModComponents.MODULE_WARHEAD.get())) {
                    float px = warheadIndex == 0 ? 4.8f : 11.2f;
                    poseStack.pushPose();
                    poseStack.translate((px - 8f) / 16f, legacyDeckBase + 0.225f, (5.0f - 8f) / 16f + 0.03f);
                    poseStack.scale(0.62f, 0.62f, 0.62f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(modStack, ItemDisplayContext.NONE, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                    warheadIndex++;
                }
            }
        }
        if (showMastAssembly) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mastStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
        if (showMastAssembly) {
            float camYaw = entity.getCamYaw();
            float camPitch = entity.getCamPitch();
            if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                camYaw = 0f;
                camPitch = 0f;
            } else if (playerAim) {
                camYaw = Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - y);
                camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()), -85f, 60f);
            }
            poseStack.pushPose();
            poseStack.translate(4.3f / 16.0f, 9.15f / 16.0f, 5.3f / 16.0f);
            if (Math.abs(camYaw) > 0.01f) poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
            if (Math.abs(camPitch) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
            Minecraft.getInstance().getItemRenderer().renderStatic(cameraStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            poseStack.popPose();
        }
        if (entity.hasCombatModule()) {
            Minecraft.getInstance().getItemRenderer().renderStatic(mountStack, ItemDisplayContext.NONE,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
            ItemStack wp = entity.getSlotItem(RoverUnit.SLOT_WEAPON);
            if (!wp.isEmpty()) {
                float camYaw = entity.getCamYaw();
                float camPitch = entity.getCamPitch();
                if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                    camYaw = 0f; camPitch = 0f;
                } else if (playerAim) {
                    camYaw = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                        -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
                    camPitch = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                        -RoverUnit.MAX_AIM_UP, RoverUnit.MAX_AIM_DOWN);
                }
                // PointBlank layers (muzzle flash, attachments) only render in third-person item
                // contexts. Render its BEWLR as THIRD_PERSON_RIGHT_HAND while keeping the same
                // ground-model transform that seats the gun on the mount, and expose the local
                // player as PointBlank's current living entity for the renderer.
                boolean pointBlank = wp.getItem().getClass().getName().startsWith("com.vicmatskiv.pointblank.");
                poseStack.pushPose();
                poseStack.translate((5.4f - 8f) / 16f, (11.55f - 8f) / 16f, (10.15f - 8f) / 16f);
                poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw));
                poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch));
                poseStack.scale(0.42f, 0.42f, 0.42f);
                if (pointBlank) {
                    MUZZLE_WORLD.remove(entity.getId());
                    renderPointBlankWeapon(wp, poseStack, buffer, packedLight, mc);
                } else {
                    net.minecraft.world.phys.Vec3 probe = org.restor.fpv.client.WeaponMuzzleProbe.probe(wp);
                    if (probe != null) {
                    // Transform the gun-local muzzle point through the exact pose used to render the
                    // weapon (entity root, model scale, hull pitch/roll, aim and the 0.42 gun scale).
                    org.joml.Matrix4f m = poseStack.last().pose();
                    org.joml.Vector4f pt = new org.joml.Vector4f((float) probe.x, (float) probe.y, (float) probe.z, 1.0f);
                    m.transform(pt);
                    // Per-mod vertical calibration: TaCZ's imported model sits slightly lower than
                    // its probed muzzle point; Superb is already exact at 0.
                    double yBias = wp.getItem().getClass().getName().startsWith("com.tacz.guns.") ? 0.12 : 0.0;
                    net.minecraft.world.phys.Vec3 world = new net.minecraft.world.phys.Vec3(
                        entity.getX() + (pt.x - entryBase.x), entity.getY() + (pt.y - entryBase.y) + yBias,
                        entity.getZ() + (pt.z - entryBase.z));
                    MUZZLE_WORLD.put(entity.getId(), world);
                    String mk = wp.getItem() + ":" + String.format(java.util.Locale.ROOT, "%.2f,%.2f,%.2f", world.x, world.y, world.z);
                    if (!mk.equals(lastMuzzleLog)) {
                        lastMuzzleLog = mk;
                        org.slf4j.LoggerFactory.getLogger("fpv-weapons").info(
                            "[FPV-MUZZLE] world=({},{},{}) probe=({},{},{}) base=({},{},{}) yaw={} scale={}",
                            String.format(java.util.Locale.ROOT, "%.2f", world.x),
                            String.format(java.util.Locale.ROOT, "%.2f", world.y),
                            String.format(java.util.Locale.ROOT, "%.2f", world.z),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.x),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.y),
                            String.format(java.util.Locale.ROOT, "%.2f", probe.z),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getX()),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getY()),
                            String.format(java.util.Locale.ROOT, "%.2f", entity.getZ()),
                            entity.getYRot(), entity.modelScale());
                    }
                    } else {
                        MUZZLE_WORLD.remove(entity.getId());
                    }
                    boolean tacz = wp.getItem().getClass().getName().startsWith("com.tacz.guns.");
                    Object taczPrev = beginTaczThirdPerson(wp, mc);
                    Minecraft.getInstance().getItemRenderer().renderStatic(wp, ItemDisplayContext.NONE,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    if (tacz) {
                        boolean captured = false;
                        Throwable captureError = null;
                        try {
                            captured = captureTaczMuzzle(poseStack, wp);
                        } catch (Throwable t) {
                            captureError = t;
                        }
                        org.restor.fpv.client.RoverNativeEffects.taCzCaptureResult(captured, captureError);
                    }
                    endTaczThirdPerson(taczPrev);
                }
                poseStack.popPose();
            }
            if (entity.hasDualGunModule()) {
                ItemStack wp2 = entity.getSlotItem(RoverUnit.SLOT_WEAPON_2);
                if (!wp2.isEmpty()) {
                    float camYaw2 = entity.getCamYaw();
                    float camPitch2 = entity.getCamPitch();
                    if (org.restor.fpv.assembly.CameraViewState.isExternal()) {
                        camYaw2 = 0f; camPitch2 = 0f;
                    } else if (playerAim) {
                        camYaw2 = Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(partialTick, mc.player.yRotO, mc.player.getYRot()) - yaw),
                            -RoverUnit.MAX_AIM_YAW, RoverUnit.MAX_AIM_YAW);
                        camPitch2 = Mth.clamp(Mth.lerp(partialTick, mc.player.xRotO, mc.player.getXRot()),
                            -RoverUnit.MAX_AIM_UP, RoverUnit.MAX_AIM_DOWN);
                    }
                    poseStack.pushPose();
                    poseStack.translate((7.2f - 8f) / 16f, (11.55f - 8f) / 16f, (10.15f - 8f) / 16f);
                    poseStack.mulPose(Axis.YP.rotationDegrees(-camYaw2));
                    poseStack.mulPose(Axis.XP.rotationDegrees(-camPitch2));
                    poseStack.scale(0.42f, 0.42f, 0.42f);
                    Minecraft.getInstance().getItemRenderer().renderStatic(wp2, ItemDisplayContext.NONE,
                        packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                    poseStack.popPose();
                }
            }
        }
        poseStack.popPose();

        if (!entity.isTracked() && !entity.isBoat()) {
            for (float[] w : WHEELS) {
                float spin = w[0] < 0f ? entity.getLeftWheelSpinDegrees(partialTick)
                                       : entity.getRightWheelSpinDegrees(partialTick);
                poseStack.pushPose();
                poseStack.translate(w[0] / 16f, w[1] / 16f, w[2] / 16f);
                if (Math.abs(spin) > 0.01f) poseStack.mulPose(Axis.XP.rotationDegrees(-spin));
                Minecraft.getInstance().getItemRenderer().renderStatic(wheelStack, ItemDisplayContext.NONE,
                    packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
                poseStack.popPose();
            }
        }
        poseStack.popPose();
    }

    private static java.lang.reflect.Field taczCurrentEntityField;
    private static boolean taczFieldResolved;

    private static Object beginTaczThirdPerson(ItemStack stack, Minecraft mc) {
        if (stack.isEmpty() || !stack.getItem().getClass().getName().startsWith("com.tacz.guns.")) return null;
        try {
            if (!taczFieldResolved) {
                taczFieldResolved = true;
                taczCurrentEntityField = Class.forName("com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager")
                    .getField("currentEntity");
            }
            if (taczCurrentEntityField == null) return null;
            Object prev = taczCurrentEntityField.get(null);
            taczCurrentEntityField.set(null, mc.player);
            return prev;
        } catch (Throwable ignored) { return null; }
    }

    private static void endTaczThirdPerson(Object prev) {
        try { if (taczCurrentEntityField != null) taczCurrentEntityField.set(null, prev); } catch (Throwable ignored) {}
    }

    private static java.lang.reflect.Field pbCurrentEntityField;
    private static boolean pbFieldResolved;

    private static void renderPointBlankWeapon(ItemStack stack, PoseStack poseStack,
                                               net.minecraft.client.renderer.MultiBufferSource buffer,
                                               int packedLight, Minecraft mc) {
        Object prev = null;
        try {
            if (!pbFieldResolved) {
                pbFieldResolved = true;
                pbCurrentEntityField = Class.forName("com.vicmatskiv.pointblank.client.ClientEventHandler")
                    .getDeclaredField("currentEntityLiving");
                pbCurrentEntityField.setAccessible(true);
            }
            if (pbCurrentEntityField != null) prev = pbCurrentEntityField.get(null);
            if (pbCurrentEntityField != null) pbCurrentEntityField.set(null, mc.player);
        } catch (Throwable ignored) {}

        boolean rendered = false;
        poseStack.pushPose();
        try {
            var itemRenderer = Minecraft.getInstance().getItemRenderer();
            var model = itemRenderer.getModel(stack, null, null, 0);
            model.applyTransform(ItemDisplayContext.GROUND, poseStack, false);
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            net.neoforged.neoforge.client.extensions.common.IClientItemExtensions.of(stack)
                .getCustomRenderer().renderByItem(stack, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND,
                    poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
            rendered = true;
        } catch (Throwable ignored) {
            rendered = false;
        }
        poseStack.popPose();
        try { if (pbCurrentEntityField != null) pbCurrentEntityField.set(null, prev); } catch (Throwable ignored) {}
        if (!rendered) {
            Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND,
                packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, null, 0);
        }
    }

    /** Runs TaCZ's own third-person muzzle capture after the fallback model render. */
    private static boolean captureTaczMuzzle(PoseStack poseStack, ItemStack stack) throws Exception {
        Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
        Object displayOpt = api.getMethod("getGunDisplay", ItemStack.class).invoke(null, stack);
        if (!(displayOpt instanceof java.util.Optional<?> o) || o.isEmpty()) return false;
        Object display = o.get();
        Object model = display.getClass().getMethod("getGunModel").invoke(display);
        if (model == null) return false;
            Object transform = display.getClass().getMethod("getTransform").invoke(display);
            Object scale = transform == null ? null : transform.getClass().getMethod("getScale").invoke(transform);
            poseStack.pushPose();
            poseStack.translate(-0.5f, -0.5f, -0.5f);
            Class<?> ctxClass = Class.forName("net.minecraft.world.item.ItemDisplayContext");
            Object none = Enum.valueOf(ctxClass.asSubclass(Enum.class), "NONE");
            Class<?> scaleClass = Class.forName("com.tacz.guns.client.resource.pojo.TransformScale");
            Class<?> modelClass = Class.forName("com.tacz.guns.client.model.BedrockGunModel");
            Class.forName("com.tacz.guns.client.renderer.item.GunItemTransforms")
                .getMethod("apply", ctxClass, scaleClass, modelClass, PoseStack.class)
                .invoke(null, none, scale, model, poseStack);
            Class.forName("com.tacz.guns.client.renderer.item.GunItemRendererWrapper")
                .getMethod("captureThirdPersonMuzzle", PoseStack.class, modelClass)
                .invoke(null, poseStack, model);
            poseStack.popPose();
            return true;
    }
}
