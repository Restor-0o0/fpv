package org.restor.fpv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * Superb Warfare renders a bullet as a stretched cube centred on the projectile entity.
 * Its rear half therefore extends behind the spawn point (the craft muzzle). Shift the
 * client-side visual position forward by half the tracer length for the duration of the
 * entity render pass; the server position and hit detection stay untouched.
 */
public final class SuperbTracerOffset {
    private static final Map<Integer, double[]> SHIFTED = new HashMap<>();
    private static int LOGGED;
    private static final java.util.Set<Integer> LOGGED_IDS = new java.util.HashSet<>();

    private SuperbTracerOffset() {}

    public static void beforeEntities(Minecraft mc) {
        afterEntities(mc);
        if (mc.level == null || mc.player == null) return;
        boolean controlling = PilotView.currentRoverUnit() != null
            || LineOfSightSession.rover() != null || LineOfSightSession.boat() != null;
        if (!controlling) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!e.getClass().getName().equals("com.atsuishio.superbwarfare.entity.projectile.ProjectileEntity")) continue;
            if (!(e instanceof Projectile)) continue;
            // Projectile.getOwner() is server-only in vanilla (owner UUID is not synced), so
            // do not filter by owner here; only the controlling craft fires while in remote view.
            Vec3 dm = e.getDeltaMovement();
            double speed = dm.length();
            if (speed < 1.0e-3) continue;
            double half = 0.125 * 0.7 * speed;
            double ox = dm.x / speed * half, oy = dm.y / speed * half, oz = dm.z / speed * half;
            int id = e.getId();
            if (SHIFTED.containsKey(id)) continue;
            double[] orig = {e.getX(), e.getY(), e.getZ(), e.xo, e.yo, e.zo, e.xOld, e.yOld, e.zOld};
            SHIFTED.put(id, orig);
            e.setPos(orig[0] + ox, orig[1] + oy, orig[2] + oz);
            e.xo = orig[3] + ox; e.yo = orig[4] + oy; e.zo = orig[5] + oz;
            if (speed > 1.0 && LOGGED_IDS.add(id) && LOGGED < 8) {
                LOGGED++;
                String bro = "null";
                try {
                    Class<?> crh = Class.forName("com.atsuishio.superbwarfare.client.ClientRenderHandler");
                    Object off = crh.getMethod("getBulletRenderOffset").invoke(null);
                    bro = String.valueOf(off);
                } catch (Throwable ignored) {}
                org.slf4j.LoggerFactory.getLogger("fpv-fx").info(
                    "[FPV-FX] tracer id={} raw=({},{},{}) dm=({},{},{}) half={} bulletOffset={} tick={}",
                    id,
                    String.format(java.util.Locale.ROOT, "%.3f", orig[0]),
                    String.format(java.util.Locale.ROOT, "%.3f", orig[1]),
                    String.format(java.util.Locale.ROOT, "%.3f", orig[2]),
                    String.format(java.util.Locale.ROOT, "%.3f", dm.x),
                    String.format(java.util.Locale.ROOT, "%.3f", dm.y),
                    String.format(java.util.Locale.ROOT, "%.3f", dm.z),
                    String.format(java.util.Locale.ROOT, "%.2f", half),
                    bro, e.tickCount);
            }
            e.xOld = orig[6] + ox; e.yOld = orig[7] + oy; e.zOld = orig[8] + oz;
        }
    }

    public static void afterEntities(Minecraft mc) {
        if (SHIFTED.isEmpty()) return;
        if (mc.level != null) {
            for (Map.Entry<Integer, double[]> en : SHIFTED.entrySet()) {
                Entity e = mc.level.getEntity(en.getKey());
                if (e == null) continue;
                double[] o = en.getValue();
                e.setPos(o[0], o[1], o[2]);
                e.xo = o[3]; e.yo = o[4]; e.zo = o[5];
                e.xOld = o[6]; e.yOld = o[7]; e.zOld = o[8];
            }
        }
        SHIFTED.clear();
    }
}
