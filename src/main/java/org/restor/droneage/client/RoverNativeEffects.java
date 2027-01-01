package org.restor.droneage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.network.RoverShotEffectPacket;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/** Triggers installed weapon mods' own firing effects for a rover-mounted weapon on the client. */
public final class RoverNativeEffects {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-effects");
    private RoverNativeEffects() {}

    private static boolean guardsRegistered;

    /** Cancels TaCZ's client GunFireEvent for local shots while driving, so held guns do not emit effects. */
    public static void registerClientGuards() {
        if (guardsRegistered) return;
        guardsRegistered = true;
        try {
            Class<?> eventClass = Class.forName("com.tacz.guns.api.event.common.GunFireEvent");
            java.util.function.Consumer<Object> consumer = RoverNativeEffects::cancelTaczClientShot;
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.bus.api.EventPriority.HIGHEST, false,
                (Class) eventClass, (java.util.function.Consumer) consumer);
            LOG.info("[FPV-FX] tacz client gun event guard installed");
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] tacz client guard error: {} cause={}", t, t.getCause());
        }
    }

    private static void cancelTaczClientShot(Object event) {
        try {
            Object side = event.getClass().getMethod("getLogicalSide").invoke(event);
            if (side == null || !"CLIENT".equals(side.toString())) return;
            Minecraft mc = Minecraft.getInstance();
            Object shooter = event.getClass().getMethod("getShooter").invoke(event);
            if (shooter != mc.player) return;
            if (mc.player != null && mc.player.getVehicle() instanceof org.restor.droneage.entity.RoverEntity) {
                event.getClass().getMethod("setCanceled", boolean.class).invoke(event, true);
            }
        } catch (Throwable ignored) {}
    }

    public static void play(RoverShotEffectPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        ItemStack stack = pkt.weapon();
        if (stack == null || stack.isEmpty()) return;
        try {
            if (isPointBlank(stack)) {
                LOG.info("[FPV-FX] pointblank item={}", stack.getItem());
                playPointBlank(mc, pkt, stack);
            } else if (isTaCz(stack)) {
                LOG.info("[FPV-FX] tacz item={} muzzle=({},{},{}) dir=({},{},{}) target=({},{},{}) hit={}",
                    stack.getItem(), f(pkt.mx()), f(pkt.my()), f(pkt.mz()),
                    f(pkt.dx()), f(pkt.dy()), f(pkt.dz()), f(pkt.tx()), f(pkt.ty()), f(pkt.tz()), pkt.hitBlock());
                StringBuilder bullets = new StringBuilder();
                for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
                    if (!e.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")) continue;
                    String own = (e instanceof net.minecraft.world.entity.projectile.Projectile pr && pr.getOwner() != null)
                        ? pr.getOwner().getType().toString() : "null";
                    bullets.append(" [id=").append(e.getId()).append(" owner=").append(own)
                        .append(" tick=").append(e.tickCount)
                        .append(" pos=").append(f(e.getX())).append(',').append(f(e.getY())).append(',').append(f(e.getZ()))
                        .append(" delta=").append(f(e.getDeltaMovement().x())).append(',').append(f(e.getDeltaMovement().y())).append(',').append(f(e.getDeltaMovement().z()))
                        .append("]");
                }
                LOG.info("[FPV-FX] tacz bullets in level: {}", bullets.length() == 0 ? "none" : bullets.toString());
                playTaCz(mc, pkt, stack);
            } else if (isSuperb(stack)) {
                LOG.info("[FPV-FX] superb item={}", stack.getItem());
                playSuperb(mc, pkt, stack);
            } else {
                LOG.info("[FPV-FX] unknown item={}", stack.getItem());
            }
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] play error: {} cause={}", t, t.getCause());
        }
    }


    private static String f(double v) { return String.format(java.util.Locale.ROOT, "%.2f", v); }

    private static boolean isTaCz(ItemStack stack) {
        return stack.getItem().getClass().getName().startsWith("com.tacz.guns.");
    }

    private static boolean isSuperb(ItemStack stack) {
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    private static void playTaCz(Minecraft mc, RoverShotEffectPacket pkt, ItemStack stack) throws Exception {
        try {
            Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
            Object gunId = igun.getMethod("getGunId", ItemStack.class).invoke(stack.getItem(), stack);
            Object displayId = igun.getMethod("getGunDisplayId", ItemStack.class).invoke(stack.getItem(), stack);
            LOG.info("[FPV-FX] tacz gunId={} displayId={}", gunId, displayId);
        } catch (Throwable ignored) {}
        // The server spawn packet for a TaCZ bullet is written before the shot position is
        // aligned to the muzzle; snap any fresh local bullet onto the packet muzzle.
        try {
            net.minecraft.world.phys.Vec3 mz = new net.minecraft.world.phys.Vec3(pkt.mx(), pkt.my(), pkt.mz());
            for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
                if (!e.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")) continue;
                if (e.tickCount != 0) continue;
                if (e instanceof net.minecraft.world.entity.projectile.Projectile pr && pr.getOwner() != mc.player) continue;
                e.setPos(mz.x, mz.y, mz.z);
                e.setOldPosAndRot();
            }
        } catch (Throwable ignored) {}
        // First-person fire sound for the local shooter (TaCZ's server 3p sound skips the shooter).
        try {
            Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
            Object displayOpt = api.getMethod("getGunDisplay", ItemStack.class).invoke(null, stack);
            if (displayOpt instanceof java.util.Optional<?> o && o.isPresent()) {
                Object display = o.get();
                Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
                Object id = igun.getMethod("getGunId", ItemStack.class).invoke(stack.getItem(), stack);
                if (id != null) {
                    Object indexOpt = api.getMethod("getClientGunIndex", id.getClass()).invoke(null, id);
                    if (indexOpt instanceof java.util.Optional<?> io && io.isPresent()) {
                        Object gunData = io.get().getClass().getMethod("getGunData").invoke(io.get());
                        Class<?> sound = Class.forName("com.tacz.guns.client.sound.SoundPlayManager");
                        atMuzzle(mc, pkt, () ->
                            sound.getMethod("playShootSound", net.minecraft.world.entity.LivingEntity.class,
                                Class.forName("com.tacz.guns.client.resource.GunDisplayInstance"), gunData.getClass())
                                .invoke(null, mc.player, display, gunData));
                        LOG.info("[FPV-FX] tacz sound played at muzzle");
                    }
                }
            }
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] tacz sound error: {} cause={}", t, t.getCause());
        }
    }

    private static boolean taczFallbackPending;
    private static ItemStack taczFallbackStack = ItemStack.EMPTY;
    private static Vec3 taczFallbackMuzzle = Vec3.ZERO;
    private static Vec3 taczFallbackDir = new Vec3(0, 0, 1);

    /** Called by the renderer after TaCZ's native muzzle capture; falls back to the packet muzzle if it failed. */
    public static void taCzCaptureResult(boolean ok, Throwable error) {
        if (ok) {
            boolean emitterPresent = true;
            try {
                Class<?> tp = Class.forName("com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager");
                java.lang.reflect.Field fe = tp.getDeclaredField("FLASH_EMITTERS");
                fe.setAccessible(true);
                Object map = fe.get(null);
                if (map instanceof java.util.Map<?, ?> m) {
                    emitterPresent = m.get(Minecraft.getInstance().player) != null;
                }
            } catch (Throwable ignored) {}
            if (emitterPresent) {
                taczFallbackPending = false;
                return;
            }
        }
        if (!taczFallbackPending) return;
        taczFallbackPending = false;
        if (error != null) LOG.warn("[FPV-FX] tacz muzzle capture error: {} cause={}", error, error.getCause());
        try {
            Minecraft mc = Minecraft.getInstance();
            ItemStack stack = taczFallbackStack;
            Vec3 pos = taczFallbackMuzzle;
            Vec3 dir = taczFallbackDir;
            if (mc.player == null || mc.level == null || stack.isEmpty()) return;
            Class<?> mpm = Class.forName("com.tacz.guns.client.particle.MuzzleParticleManager");
            Object shot = mpm.getMethod("resolveShot", ItemStack.class).invoke(null, stack);
            if (shot == null) return;
            Class<?> tp = Class.forName("com.tacz.guns.client.particle.ThirdPersonMuzzleParticleManager");
            long now = (long) Class.forName("com.tacz.guns.util.time.GunTime")
                .getMethod("nowMillis").invoke(null);
            for (String fieldName : new String[]{"PENDING", "FLASH_PARAMS"}) {
                java.lang.reflect.Field f = tp.getDeclaredField(fieldName);
                f.setAccessible(true);
                ((java.util.Map<Object, Object>) f.get(null)).put(mc.player, shot);
            }
            java.lang.reflect.Field startField = tp.getDeclaredField("FLASH_START");
            startField.setAccessible(true);
            ((java.util.Map<Object, Object>) startField.get(null)).put(mc.player, now);
            double len = dir.length();
            if (len > 1.0e-6) dir = dir.scale(1.0 / len);
            float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
            float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
            com.mojang.blaze3d.vertex.PoseStack ps = new com.mojang.blaze3d.vertex.PoseStack();
            ps.translate(pos.x, pos.y, pos.z);
            ps.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
            ps.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
            tp.getMethod("onMuzzleRendered", net.minecraft.world.entity.LivingEntity.class, org.joml.Matrix4f.class)
                .invoke(null, mc.player, new org.joml.Matrix4f(ps.last().pose()));
            LOG.info("[FPV-FX] tacz fallback muzzle rendered");
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] tacz fallback error: {} cause={}", t, t.getCause());
        }
    }

    private static void playSuperb(Minecraft mc, RoverShotEffectPacket pkt, ItemStack stack) throws Exception {
        // Native muzzle light cone at the rover muzzle.
        try {
            Class<?> helper = Class.forName("com.atsuishio.superbwarfare.client.lighting.MuzzleFlashHelper");
            Object params = helper.getMethod("calculateFromStack", ItemStack.class).invoke(null, stack);
            if (params != null) {
                helper.getMethod("spawnFlashCone", Vec3.class, Vec3.class, params.getClass()).invoke(null,
                    new Vec3(pkt.mx(), pkt.my(), pkt.mz()), new Vec3(pkt.dx(), pkt.dy(), pkt.dz()), params);
            }
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] superb flash error: {} cause={}", t, t.getCause());
        }
        // Native first-person shot / shell sounds use the client player's main hand.
        ItemStack prev = mc.player.getMainHandItem();
        try {
            mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack.copy());
            Class<?> ceh = Class.forName("com.atsuishio.superbwarfare.event.ClientEventHandler");
            Object instance = ceh.getField("INSTANCE").get(null);
            atMuzzle(mc, pkt, () ->
                ceh.getMethod("playGunClientSounds", net.minecraft.world.entity.player.Player.class)
                    .invoke(instance, mc.player));
            LOG.info("[FPV-FX] superb client sounds played at muzzle");
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] superb sound error: {} cause={}", t, t.getCause());
        } finally {
            mc.player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, prev);
        }
    }

    private interface ThrowingAction { void run() throws Exception; }

    /** Park the local player at the shot muzzle for the duration of a mod's client sound call so
     *  any player-position/entity-bound sound it spawns is emitted where the craft's weapon is. */
    /** Temporarily moves the local player to an arbitrary world point for a mod's effect call. */
    private static void atWorldPoint(Minecraft mc, Vec3 pos, Vec3 dir, ThrowingAction action) throws Exception {
        if (mc.player == null) { action.run(); return; }
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
        Vec3 nd = dir.lengthSqr() > 1.0e-9 ? dir.normalize() : new Vec3(0, 0, 1);
        float ay = (float) Math.toDegrees(Math.atan2(-nd.x, nd.z));
        float ap = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, nd.y))));
        try {
            mc.player.setPos(pos.x, pos.y, pos.z);
            mc.player.setYRot(ay);
            mc.player.setXRot(ap);
            action.run();
        } finally {
            mc.player.setPos(px, py, pz);
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        }
    }

    private static void atMuzzle(Minecraft mc, RoverShotEffectPacket pkt, ThrowingAction action) throws Exception {
        if (mc.player == null) { action.run(); return; }
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
        Vec3 dir = new Vec3(pkt.dx(), pkt.dy(), pkt.dz());
        double len = dir.length();
        if (len > 1.0e-6) dir = dir.scale(1.0 / len);
        float ay = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float ap = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
        try {
            mc.player.setPos(pkt.mx(), pkt.my(), pkt.mz());
            mc.player.setYRot(ay);
            mc.player.setXRot(ap);
            action.run();
        } finally {
            mc.player.setPos(px, py, pz);
            mc.player.setYRot(yaw);
            mc.player.setXRot(pitch);
        }
    }

    private static boolean isPointBlank(ItemStack stack) {
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.vicmatskiv.pointblank.item.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    private static void playPointBlank(Minecraft mc, RoverShotEffectPacket pkt, ItemStack stack) throws Exception {
        Class<?> gunClass = Class.forName("com.vicmatskiv.pointblank.item.GunItem");
        Class<?> stateClass = Class.forName("com.vicmatskiv.pointblank.client.GunClientState");
        Class<?> poseProviderClass = Class.forName("com.vicmatskiv.pointblank.client.GunStatePoseProvider");
        Class<?> poseCtxClass = Class.forName("com.vicmatskiv.pointblank.client.GunStatePoseProvider$PoseContext");
        Class<?> hitClass = Class.forName("com.vicmatskiv.pointblank.util.SimpleHitResult");

        // Play Point Blank's fire sound at the craft's muzzle in world space (positional),
        // not at the local player's body, so the shot is heard where the weapon is.
        try {
            net.minecraft.sounds.SoundEvent event = null;
            float volume = 0f;
            try {
                Class<?> sf = Class.forName("com.vicmatskiv.pointblank.feature.SoundFeature");
                Object desc = sf.getMethod("getFireSoundAndVolume", ItemStack.class).invoke(null, stack);
                if (desc != null) {
                    Object sup = desc.getClass().getMethod("soundSupplier").invoke(desc);
                    if (sup instanceof java.util.function.Supplier<?> s) {
                        Object ev = s.get();
                        if (ev instanceof net.minecraft.sounds.SoundEvent se) event = se;
                    }
                    volume = (float) desc.getClass().getMethod("volume").invoke(desc);
                }
            } catch (Throwable ignored) {}
            if (event == null) {
                if (gunClass.isInstance(stack.getItem())) {
                    Object ev = gunClass.getMethod("getFireSound").invoke(stack.getItem());
                    if (ev instanceof net.minecraft.sounds.SoundEvent se) event = se;
                    volume = (float) gunClass.getMethod("getFireSoundVolume").invoke(stack.getItem());
                }
            }
            if (event != null && volume > 0f) {
                Vec3 mz = new Vec3(pkt.mx(), pkt.my(), pkt.mz());
                mc.level.playLocalSound(mz.x, mz.y, mz.z, event,
                    net.minecraft.sounds.SoundSource.PLAYERS, volume, 1.0f, false);
                LOG.info("[FPV-FX] pointblank sound played at muzzle ({},{},{})", f(mz.x), f(mz.y), f(mz.z));
            }
        } catch (Throwable t) {
            LOG.warn("[FPV-FX] pointblank sound error: {} cause={}", t, t.getCause());
        }
        Object state = stateClass.getMethod("getState", net.minecraft.world.entity.player.Player.class,
            ItemStack.class, int.class, boolean.class).invoke(null, mc.player, stack, -1, false);
        if (state == null) return;

        // Drop expired muzzle flashes (the rover gun's canonical state is not ticked by PointBlank).
        try {
            Field mf = stateClass.getDeclaredField("muzzleFlashEffects");
            mf.setAccessible(true);
            Object listObj = mf.get(state);
            if (listObj instanceof List<?> list) {
                list.removeIf(e -> {
                    try { return (boolean) e.getClass().getMethod("isExpired").invoke(e); }
                    catch (Throwable t) { return false; }
                });
            }
        } catch (Throwable ignored) {}

        Vec3 muzzle = new Vec3(pkt.mx(), pkt.my(), pkt.mz());
        Vec3 dir = new Vec3(pkt.dx(), pkt.dy(), pkt.dz());
        Object provider = poseProviderClass.getMethod("getInstance").invoke(null);
        Method setPos = poseProviderClass.getMethod("setPositionAndDirection", stateClass, poseCtxClass, Vec3.class, Vec3.class);
        Method setPose = poseProviderClass.getMethod("setPose", stateClass, poseCtxClass,
            com.mojang.blaze3d.vertex.PoseStack.Pose.class);
        com.mojang.blaze3d.vertex.PoseStack poseStack = new com.mojang.blaze3d.vertex.PoseStack();
        poseStack.translate(muzzle.x, muzzle.y, muzzle.z);
        float yaw = (float) Math.toDegrees(Math.atan2(-dir.x, dir.z));
        float pitch = (float) Math.toDegrees(-Math.asin(Math.max(-1.0, Math.min(1.0, dir.y))));
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(yaw));
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(pitch));
        com.mojang.blaze3d.vertex.PoseStack.Pose pose = poseStack.last().copy();
        for (String name : new String[]{"FIRST_PERSON_MUZZLE", "FIRST_PERSON_MUZZLE_FLASH",
                "THIRD_PERSON_MUZZLE", "THIRD_PERSON_MUZZLE_FLASH"}) {
            Object ctx = Enum.valueOf((Class<? extends Enum>) poseCtxClass.asSubclass(Enum.class), name);
            setPos.invoke(provider, state, ctx, muzzle, dir);
            setPose.invoke(provider, state, ctx, pose);
        }

        Direction face = Direction.values()[Math.floorMod(pkt.hitDir(), Direction.values().length)];
        HitResult.Type type = pkt.hitBlock() ? HitResult.Type.BLOCK : HitResult.Type.MISS;
        Vec3 target = new Vec3(pkt.tx(), pkt.ty(), pkt.tz());
        Object hit = hitClass.getConstructor(Vec3.class, HitResult.Type.class, Direction.class, int.class)
            .newInstance(target, type, face, -1);
        // Tracer launch uses HIT_SCAN_ACQUIRED with an ordinary HitResult (not SimpleHitResult):
        // EffectBuilder only overrides startPosition to the impact point for SimpleHitResult.
        Object acquireHit = new net.minecraft.world.phys.BlockHitResult(target, face,
            net.minecraft.core.BlockPos.containing(target), !pkt.hitBlock());

        Field launcherField = gunClass.getDeclaredField("effectLauncher");
        launcherField.setAccessible(true);
        Object launcher = launcherField.get(stack.getItem());
        if (launcher == null) return;
        Class<?> launcherClass = launcher.getClass();
        Class<?> livingClass = net.minecraft.world.entity.LivingEntity.class;
        Class<?> hitResultClass = net.minecraft.world.phys.HitResult.class;

        // PointBlank effect builders can spawn at the shooter entity's position. Park the local
        // player at the craft muzzle/target for these calls so effects do not appear behind the
        // FPV camera.
        atWorldPoint(mc, muzzle, dir, () -> launcherClass
            .getMethod("onStartFiring", livingClass, stateClass, ItemStack.class)
            .invoke(launcher, mc.player, state, stack));
        Vec3 targetEye = target.subtract(0.0, mc.player == null ? 0.0 : mc.player.getEyeHeight(), 0.0);
        try {
            atWorldPoint(mc, targetEye, dir, () -> launcherClass
                .getMethod("onHitScanTargetAcquired", livingClass, stateClass, ItemStack.class, hitResultClass)
                .invoke(launcher, mc.player, state, stack, acquireHit));
        } catch (Throwable ignored) {}
        if (pkt.hitBlock()) {
            try {
                atWorldPoint(mc, targetEye, dir, () -> launcherClass
                    .getMethod("onHitScanTargetConfirmed", livingClass, stateClass, ItemStack.class,
                        hitResultClass, float.class)
                    .invoke(launcher, mc.player, state, stack, hit, Math.max(1.0f, pkt.damage())));
            } catch (Throwable ignored) {}
        }
    }
}
