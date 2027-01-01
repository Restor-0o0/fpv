package org.restor.droneage.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;

/**
 * Finds the muzzle point of a mounted weapon in the same local frame the rover renderer uses
 * for its gun pose (before the 0.42 gun scale). The server turns this local point into a world
 * spawn position so bullets leave the visible barrel instead of a guessed offset.
 */
public final class WeaponMuzzleProbe {
    private static final Logger LOG = LoggerFactory.getLogger("droneage-weapons");
    private static final boolean DEBUG = Boolean.getBoolean("droneage.debug.muzzle");
    private static String lastLogged;

    private WeaponMuzzleProbe() {}

    /** Returns the gun-local muzzle point, or null when the mod does not expose one. */
    public static Vec3 probe(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        String cls = stack.getItem().getClass().getName();
        Vec3 result = null;
        try {
            if (cls.startsWith("com.tacz.guns.")) {
                result = probeTacz(stack);
            } else if (isSuperb(stack)) {
                result = probeSuperb(stack);
            }
        } catch (Throwable t) {
            if (DEBUG) LOG.warn("[FPV-MUZZLE] probe error for {}: {}", stack.getItem(), t.toString());
        }
        if (DEBUG && result != null) {
            String key = stack.getItem() + ":" + result;
            if (!key.equals(lastLogged)) {
                lastLogged = key;
                LOG.info("[FPV-MUZZLE] local={} item={}", result, stack.getItem());
            }
        }
        return result;
    }

    private static boolean isSuperb(ItemStack stack) {
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    private static Vec3 probeTacz(ItemStack stack) throws Exception {
        Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
        Object displayOpt = api.getMethod("getGunDisplay", ItemStack.class).invoke(null, stack);
        if (!(displayOpt instanceof java.util.Optional<?> o) || o.isEmpty()) return null;
        Object display = o.get();
        Object model = display.getClass().getMethod("getGunModel").invoke(display);
        if (model == null) return null;
        Object transform = display.getClass().getMethod("getTransform").invoke(display);
        Object scale = transform == null ? null : transform.getClass().getMethod("getScale").invoke(transform);
        Object pathObj = model.getClass().getMethod("getMuzzleFlashPosPath").invoke(model);
        if (!(pathObj instanceof java.util.List<?> path) || path.isEmpty()) return null;

        PoseStack ps = new PoseStack();
        // Vanilla ItemRenderer translates the item model by -0.5 blocks before calling the
        // custom renderer; TaCZ's GunItemTransforms.apply then applies its own transform.
        ps.translate(-0.5f, -0.5f, -0.5f);
        Class<?> ctxClass = ItemDisplayContext.class;
        Class<?> scaleClass = Class.forName("com.tacz.guns.client.resource.pojo.TransformScale");
        Class<?> modelClass = Class.forName("com.tacz.guns.client.model.BedrockGunModel");
        Class.forName("com.tacz.guns.client.renderer.item.GunItemTransforms")
            .getMethod("apply", ctxClass, scaleClass, modelClass, PoseStack.class)
            .invoke(null, ItemDisplayContext.NONE, scale, model, ps);
        Method translatePart = null;
        for (Object part : path) {
            if (translatePart == null) {
                translatePart = part.getClass().getMethod("translateAndRotateAndScale", PoseStack.class);
            }
            translatePart.invoke(part, ps);
        }
        Vector3f t = ps.last().pose().getTranslation(new Vector3f());
        return new Vec3(t.x, t.y, t.z);
    }

    private static Vec3 probeSuperb(ItemStack stack) throws Exception {
        Class<?> resClass = Class.forName("com.atsuishio.superbwarfare.resource.gun.GunResource");
        Object res = null;
        try {
            Object holder = resClass.getMethod("from", ItemStack.class).invoke(null, stack);
            if (holder != null) res = holder.getClass().getMethod("compute").invoke(holder);
        } catch (Throwable t) {
            LOG.warn("[FPV-MUZZLE] superb from/compute error for {}: {}", stack.getItem(), t.toString());
        }
        if (res == null) {
            try { res = resClass.getMethod("getDefault", ItemStack.class).invoke(null, stack); }
            catch (Throwable t) { LOG.warn("[FPV-MUZZLE] superb getDefault error for {}: {}", stack.getItem(), t.toString()); }
        }
        if (res == null) {
            try { res = resClass.getMethod("compute", ItemStack.class).invoke(null, stack); }
            catch (Throwable t) { LOG.warn("[FPV-MUZZLE] superb compute error for {}: {}", stack.getItem(), t.toString()); }
        }
        if (res == null) {
            LOG.warn("[FPV-MUZZLE] superb resource null for {}", stack.getItem());
            return null;
        }
        Object fp = res.getClass().getField("flarePosition").get(res);
        if (!(fp instanceof Vec3 v)) {
            LOG.warn("[FPV-MUZZLE] superb flarePosition missing for {}", stack.getItem());
            return null;
        }
        // Superb defines the flare with +Z forward; the item model rendered in our gun pose
        // faces -Z, so mirror Z. GeckoLib's GeoItemRenderer cancels vanilla's -0.5 item
        // centring with its own +0.5/+0.51/+0.5 shift and adds +0.01 on Y. The flare point
        // itself is already at the barrel tip (M2HB: z=2.95 vs geometry tip z=2.90).
        // The flare sits at the very top of the muzzle brake; drop it just a hair toward the bore
        // and push forward along the barrel so the tracer starts flush with the muzzle edge.
        Vec3 result = new Vec3(v.x, v.y, -v.z - 0.25);
        String key = stack.getItem() + ":" + result;
        if (!key.equals(lastLogged)) {
            lastLogged = key;
            LOG.info("[FPV-MUZZLE] superb local={} item={}", result, stack.getItem());
        }
        return result;
    }
}
