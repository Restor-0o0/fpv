package org.restor.fpv.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Small adapter registry for rover-mounted weapons.
 *
 * Vanilla bows/crossbows and generic right-click weapons work out of the box.
 * Weapon mods can ship their own adapter by implementing {@link WeaponAdapter}
 * and either registering it from their mod constructor through {@link #register}
 * or providing it through {@code META-INF/services/org.restor.fpv.combat.WeaponAdapter}.
 */
public final class WeaponSupport {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fpv-weapons");
    private WeaponSupport() {}

    private static String describe(Throwable t) {
        if (t == null) return "none";
        Throwable c = t.getCause();
        return c == null ? t.toString() : t + " cause=" + c;
    }

    public record FireResult(boolean fired, double cooldownTicks, boolean consumeAmmo,
                             ItemStack updatedWeapon) {
        public static FireResult no() { return new FireResult(false, 0.0, false, null); }
        public static FireResult fired(double cooldown, boolean consumeAmmo) {
            return new FireResult(true, cooldown, consumeAmmo, null);
        }
    }

    public record ReloadResult(boolean reloaded, int cooldownTicks, int ammoConsumed,
                               ItemStack updatedWeapon, ItemStack updatedAmmo) {
        public ReloadResult(boolean reloaded, int cooldownTicks, int ammoConsumed,
                            ItemStack updatedWeapon) {
            this(reloaded, cooldownTicks, ammoConsumed, updatedWeapon, null);
        }
        public static ReloadResult no() { return new ReloadResult(false, 0, 0, null, null); }
        public static ReloadResult reloaded(int cooldown, int ammoConsumed) {
            return new ReloadResult(true, cooldown, ammoConsumed, null, null);
        }
    }

    public interface WeaponAdapter {
        String id();
        boolean supports(ItemStack weapon, ItemStack ammo);
        FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon, ItemStack ammo,
                        Vec3 origin, Vec3 dir);
        default ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                    ItemStack ammo) {
            return ReloadResult.no();
        }
        /** When true, a failed call stops the adapter chain instead of falling back to generic handlers. */
        default boolean authoritative() { return false; }
    }

    private static final List<WeaponAdapter> ADAPTERS = new ArrayList<>();

    static {
        register(new AmmoFallbackAdapter());
        register(new GenericItemUseAdapter());
        register(new ReflectiveModAdapter("fpv:mrcrayfish_guns", new String[]{"mrcrayfish", "cgm"}, false,
            new String[]{"shoot", "fire", "fireWeapon", "tryShoot"}));
        register(new ReflectiveModAdapter("fpv:reflective_gun",
            new String[]{"gun", "firearm", "rifle", "pistol", "shotgun", "launcher"}, false,
            new String[]{"shoot", "fire", "fireWeapon", "tryShoot"}));
        register(new ReflectiveModAdapter("fpv:tacz", new String[]{"tacz", "modernkinetic"}, true,
            new String[]{"shoot", "fire", "fireWeapon", "tryShoot"}));
        register(new SuperbWarfareAdapter());
        register(new PointBlankAdapter());
        register(new VanillaProjectileAdapter());
        try {
            for (WeaponAdapter adapter : ServiceLoader.load(WeaponAdapter.class)) {
                register(adapter);
            }
        } catch (Throwable ignored) {
            // Optional third-party adapters must never prevent the built-ins from loading.
        }
        register(new ModernArsenalAdapter());
        register(new AVAAdapter());
        try { JsonAdapters.refresh(); } catch (Throwable ignored) {}
    }

    static void removeByPrefix(String prefix) {
        ADAPTERS.removeIf(a -> a.id().startsWith(prefix));
    }

    public static void register(WeaponAdapter adapter) {
        if (adapter == null || adapter.id() == null) return;
        ADAPTERS.removeIf(existing -> existing.id().equals(adapter.id()));
        // Custom adapters registered later take priority over the generic fallback ones.
        ADAPTERS.add(0, adapter);
    }

    public static ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                      ItemStack ammo) {
        if (weapon.isEmpty()) return ReloadResult.no();
        try { JsonAdapters.refresh(); } catch (Throwable ignored) {}
        for (WeaponAdapter adapter : java.util.List.copyOf(ADAPTERS)) {
            try {
                if (!adapter.supports(weapon, ammo)) continue;
                ReloadResult result = adapter.reload(level, player, weapon, ammo);
                if (result != null && result.reloaded()) return result;
                if (adapter.authoritative()) return result != null ? result : ReloadResult.no();
            } catch (Throwable ignored) {}
        }
        return ReloadResult.no();
    }


    /** True when the given reserve stack can feed this weapon (TaCZ / PointBlank / Superb / bow). */
    public static boolean isCompatibleAmmo(ItemStack weapon, ItemStack ammo) {
        if (weapon == null || weapon.isEmpty() || ammo == null || ammo.isEmpty()) return false;
        try {
            if (weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem) {
                return ammo.getItem() instanceof ArrowItem;
            }
            try {
                Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
                if (igun.isInstance(weapon.getItem())) {
                    Class<?> iammo = Class.forName("com.tacz.guns.api.item.IAmmo");
                    Object a = iammo.getMethod("getIAmmoOrNull", ItemStack.class).invoke(null, ammo);
                    return a != null && (boolean) iammo.getMethod("isAmmoOfGun", ItemStack.class, ItemStack.class)
                        .invoke(a, weapon, ammo);
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> gunClass = Class.forName("com.vicmatskiv.pointblank.item.GunItem");
                if (gunClass.isInstance(weapon.getItem())) {
                    Object list = gunClass.getMethod("getCompatibleAmmo").invoke(weapon.getItem());
                    if (list instanceof Iterable<?> it) {
                        for (Object entry : it) {
                            if (entry == ammo.getItem()) return true;
                        }
                    }
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> c = weapon.getItem().getClass();
                boolean superb = false;
                while (c != null) {
                    if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) { superb = true; break; }
                    c = c.getSuperclass();
                }
                if (superb) {
                    Class<?> gd = Class.forName("com.atsuishio.superbwarfare.data.gun.GunData");
                    Object comp = gd.getField("Companion").get(null);
                    Object data = comp.getClass().getMethod("from", ItemStack.class).invoke(comp, weapon);
                    Object consumer = data.getClass().getMethod("selectedAmmoConsumer").invoke(data);
                    if (SuperbWarfareAdapter.consumerAccepts(consumer, ammo)) return true;
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> maGun = ModernArsenalAdapter.gunClass(weapon);
                if (maGun != null) {
                    Object ammoItem = maGun.getField("ammoItem").get(weapon.getItem());
                    return ammo.getItem() == ammoItem;
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> avaGun = AVAAdapter.gunClass(weapon);
                if (avaGun != null) {
                    if (AVAAdapter.isAmmoKit(ammo)) return true;
                    Object ammoType = avaGun.getMethod("getAmmoType", ItemStack.class)
                        .invoke(weapon.getItem(), weapon);
                    return ammoType != null && ammo.getItem() == ammoType;
                }
            } catch (Throwable ignored) {}
            String cls = ammo.getItem().getClass().getName().toLowerCase(java.util.Locale.ROOT);
            String reg = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(ammo.getItem()).toString().toLowerCase(java.util.Locale.ROOT);
            for (String token : new String[]{"ammo", "bullet", "shell", "cartridge", "rocket", "grenade",
                "magazine", "missile", "dart", "charge"}) {
                if (cls.contains(token) || reg.contains(token)) return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    /** Number of rounds this reserve stack represents (Superb ammo boxes give several rounds per item). */
    public static int ammoRounds(ItemStack weapon, ItemStack ammo) {
        if (ammo == null || ammo.isEmpty()) return 0;
        try {
            Class<?> c = weapon == null ? null : weapon.getItem().getClass();
            boolean superb = false;
            while (c != null) {
                if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) { superb = true; break; }
                c = c.getSuperclass();
            }
            if (superb) {
                Class<?> gd = Class.forName("com.atsuishio.superbwarfare.data.gun.GunData");
                Object comp = gd.getField("Companion").get(null);
                Object data = comp.getClass().getMethod("from", ItemStack.class).invoke(comp, weapon);
                Object consumer = data.getClass().getMethod("selectedAmmoConsumer").invoke(data);
                return SuperbWarfareAdapter.ammoRounds(consumer, ammo);
            }
        } catch (Throwable ignored) {}
        return ammo.getCount();
    }

    /** Compact magazine readout for the HUD: "cur/max" for guns, null for bows/unknown. */
    public static String weaponAmmoText(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) return null;
        try {
            if (weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem) return null;
            try {
                Class<?> igun = Class.forName("com.tacz.guns.api.item.IGun");
                if (igun.isInstance(weapon.getItem())) {
                    int cur = (int) igun.getMethod("getCurrentAmmoCount", ItemStack.class)
                        .invoke(weapon.getItem(), weapon);
                    int max = ReflectiveModAdapter.taczMaxAmmo(weapon);
                    return cur + "/" + max;
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> gunClass = Class.forName("com.vicmatskiv.pointblank.item.GunItem");
                if (gunClass.isInstance(weapon.getItem())) {
                    Object fm = gunClass.getMethod("getFireModeInstance", ItemStack.class).invoke(null, weapon);
                    if (fm != null) {
                        int cur = (int) gunClass.getMethod("getAmmo", ItemStack.class, fm.getClass())
                            .invoke(null, weapon, fm);
                        int cap = (int) gunClass.getMethod("getMaxAmmoCapacity", ItemStack.class, fm.getClass())
                            .invoke(weapon.getItem(), weapon, fm);
                        if (cap == Integer.MAX_VALUE) return cur + "/INF";
                        return cur + "/" + cap;
                    }
                }
            } catch (Throwable ignored) {}
            try {
                if (ModernArsenalAdapter.gunClass(weapon) != null) {
                    int cur = ModernArsenalAdapter.ammo(weapon);
                    int cap = ModernArsenalAdapter.capacity(weapon.getItem());
                    return cur + "/" + cap;
                }
            } catch (Throwable ignored) {}
            try {
                if (AVAAdapter.gunClass(weapon) != null) {
                    return AVAAdapter.ammo(weapon) + "/" + AVAAdapter.capacity(weapon);
                }
            } catch (Throwable ignored) {}
            try {
                Class<?> c = weapon.getItem().getClass();
                boolean superb = false;
                while (c != null) {
                    if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) { superb = true; break; }
                    c = c.getSuperclass();
                }
                if (superb) {
                    Object data = SuperbWarfareAdapter.gunData(weapon);
                    int mag = SuperbWarfareAdapter.magazine(data);
                    if (mag > 0) {
                        int cur = SuperbWarfareAdapter.intOf(SuperbWarfareAdapter.value(data, "ammo"));
                        return cur + "/" + mag;
                    }
                }
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        return null;
    }

    /** Semi-auto, burst and bolt/pump actions need a fresh trigger press rather than held fire. */
    public static boolean requiresFreshClick(ItemStack weapon) {
        if (weapon == null || weapon.isEmpty()) return false;
        try {
            if (ModernArsenalAdapter.gunClass(weapon) != null) {
                return !ModernArsenalAdapter.automatic(weapon);
            }
        } catch (Throwable ignored) {}
        try {
            if (AVAAdapter.gunClass(weapon) != null) {
                return !AVAAdapter.isAuto(weapon);
            }
        } catch (Throwable ignored) {}
        try {
            Class<?> pbGun = PointBlankAdapter.gunClass(weapon);
            if (pbGun != null) {
                Object fm = PointBlankAdapter.fireMode(pbGun, weapon);
                if (fm != null) {
                    Object type = fm.getClass().getMethod("getType").invoke(fm);
                    return !"AUTOMATIC".equals(String.valueOf(type));
                }
            }
        } catch (Throwable ignored) {}
        try {
            if (SuperbWarfareAdapter.isSuperbGun(weapon)) {
                Object data = SuperbWarfareAdapter.gunData(weapon);
                int bolt = SuperbWarfareAdapter.propInt(data, "BOLT_ACTION_TIME");
                Object info = data.getClass().getMethod("selectedFireModeInfo").invoke(data);
                Object mode;
                try {
                    mode = info.getClass().getField("mode").get(info);
                } catch (Throwable ignored) {
                    mode = info.getClass().getMethod("getMode").invoke(info);
                }
                return bolt > 0 || !"AUTO".equalsIgnoreCase(String.valueOf(mode));
            }
        } catch (Throwable ignored) {}
        try {
            Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
            Object gun = weapon.getItem();
            if (igunClass.isInstance(gun)) {
                Object mode = igunClass.getMethod("getFireMode", ItemStack.class).invoke(gun, weapon);
                double bolt = 0.0;
                Object gunData = ReflectiveModAdapter.taczGunData(weapon);
                if (gunData != null) {
                    try {
                        Object b = gunData.getClass().getMethod("getBoltActionTime").invoke(gunData);
                        if (b instanceof Number n) bolt = n.doubleValue();
                    } catch (Throwable ignored) {}
                }
                return bolt > 0.0 || !"AUTO".equals(String.valueOf(mode));
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                  ItemStack ammo, Vec3 origin, Vec3 dir) {
        if (weapon.isEmpty()) return FireResult.no();
        try { JsonAdapters.refresh(); } catch (Throwable ignored) {}
        Vec3 oldPos = player.position();
        float oldYaw = player.getYRot(), oldPitch = player.getXRot();
        float oldYawO = player.yRotO, oldPitchO = player.xRotO;
        double oldXo = player.xo, oldYo = player.yo, oldZo = player.zo;
        double eyeOffset = player.getEyeY() - player.getY();
        try {
            double len = Math.sqrt(dir.x * dir.x + dir.y * dir.y + dir.z * dir.z);
            Vec3 nd = len > 1.0e-6 ? dir.scale(1.0 / len) : new Vec3(0, 0, 1);
            float yaw = (float) Math.toDegrees(Math.atan2(-nd.x, nd.z));
            float pitch = (float) Math.toDegrees(-Math.asin(net.minecraft.util.Mth.clamp(nd.y, -1.0, 1.0)));
            player.setYRot(yaw);
            player.setXRot(pitch);
            player.yRotO = yaw;
            player.xRotO = pitch;
            double nx = origin.x, ny = origin.y - eyeOffset, nz = origin.z;
            player.setPos(nx, ny, nz);
            player.xo = nx;
            player.yo = ny;
            player.zo = nz;
            LOG.info("[FPV-WEAPON] fire pos set origin=({},{},{}) player=({},{},{})",
                String.format(java.util.Locale.ROOT, "%.2f", origin.x), String.format(java.util.Locale.ROOT, "%.2f", origin.y), String.format(java.util.Locale.ROOT, "%.2f", origin.z),
                String.format(java.util.Locale.ROOT, "%.2f", player.getX()), String.format(java.util.Locale.ROOT, "%.2f", player.getY()), String.format(java.util.Locale.ROOT, "%.2f", player.getZ()));
            for (WeaponAdapter adapter : java.util.List.copyOf(ADAPTERS)) {
                try {
                    if (!adapter.supports(weapon, ammo)) continue;
                    FireResult result = adapter.fire(level, player, weapon, ammo, origin, dir);
                    if (result != null && result.fired()) return result;
                    if (adapter.authoritative()) return result != null ? result : FireResult.no();
                } catch (Throwable t) {
                    LOG.warn("[FPV-WEAPON] adapter {} fire error: {}", adapter.id(), describe(t));
                }
            }
            return FireResult.no();
        } finally {
            player.setYRot(oldYaw);
            player.setXRot(oldPitch);
            player.yRotO = oldYawO;
            player.xRotO = oldPitchO;
            player.setPos(oldPos.x, oldPos.y, oldPos.z);
            player.xo = oldXo;
            player.yo = oldYo;
            player.zo = oldZo;
        }
    }

    private static final class VanillaProjectileAdapter implements WeaponAdapter {
        @Override public String id() { return "fpv:vanilla_projectile"; }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return weapon.getItem() instanceof BowItem || weapon.getItem() instanceof CrossbowItem;
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            if (ammo.isEmpty() || !(ammo.getItem() instanceof ArrowItem)) return FireResult.no();
            float speed = weapon.getItem() instanceof CrossbowItem ? 3.15f : 3.0f;
            net.minecraft.world.entity.projectile.arrow.Arrow arrow =
                new net.minecraft.world.entity.projectile.arrow.Arrow(
                    level, origin.x, origin.y, origin.z, ammo.copy(), weapon.copy());
            arrow.setOwner(player);
            arrow.setBaseDamage(weapon.getItem() instanceof CrossbowItem ? 2.5 : 2.0);
            arrow.shoot(dir.x, dir.y, dir.z, speed, 0.35f);
            level.addFreshEntity(arrow);
            return FireResult.fired(7, true);
        }
    }


    /** Vic's Point Blank: its state machine runs on the client, so call the server-side fire/reload handlers directly. */
    private static final class PointBlankAdapter implements WeaponAdapter {
        private static final String GUN_CLASS = "com.vicmatskiv.pointblank.item.GunItem";

        private static Class<?> gunClass(ItemStack weapon) {
            if (weapon == null || weapon.isEmpty()) return null;
            Class<?> c = weapon.getItem().getClass();
            while (c != null) {
                if (c.getName().equals(GUN_CLASS)) return c;
                c = c.getSuperclass();
            }
            return null;
        }

        private static int selectedSlot(ServerPlayer player) {
            Object inv = player.getInventory();
            try {
                Object value = inv.getClass().getMethod("getSelectedSlot").invoke(inv);
                if (value instanceof Integer slot) return slot;
            } catch (Throwable ignored) {}
            try {
                return inv.getClass().getField("selected").getInt(inv);
            } catch (Throwable ignored) {}
            return 0;
        }

        private static void ensureStack(Class<?> gun, ItemStack stack, ServerLevel level, ServerPlayer player) throws Exception {
            try {
                java.lang.reflect.Method m = gun.getMethod("inventoryTick", ItemStack.class,
                    ServerLevel.class, net.minecraft.world.entity.Entity.class,
                    net.minecraft.world.entity.EquipmentSlot.class);
                m.invoke(stack.getItem(), stack, level, player,
                    net.minecraft.world.entity.EquipmentSlot.MAINHAND);
                return;
            } catch (NoSuchMethodException ignored) {
                // Older Point Blank builds used the slot-indexed tick signature.
            }
            int slot = selectedSlot(player);
            java.lang.reflect.Method m = gun.getMethod("inventoryTick", ItemStack.class,
                net.minecraft.world.level.Level.class, net.minecraft.world.entity.Entity.class, int.class, boolean.class);
            m.invoke(stack.getItem(), stack, level, player, slot, false);
        }

        /** Point Blank changed its fire-request handler signatures between 2.0 and 2.2 (extra
         *  alternate-muzzle flag and trailing shell ejection data), so fill arguments by type. */
        private static void invokeFireHandler(Class<?> gun, boolean projectile, ItemStack target,
                                              ServerPlayer player, Object fm, Object stackId, int slot,
                                              Vec3 origin, Vec3 nd, long seed) throws Exception {
            String name = projectile ? "handleClientProjectileFireRequest" : "handleClientHitScanFireRequest";
            java.lang.reflect.Method best = null;
            int preferred = projectile ? 15 : 9;
            for (java.lang.reflect.Method m : gun.getMethods()) {
                if (!m.getName().equals(name)) continue;
                if (best == null || Math.abs(m.getParameterCount() - preferred)
                        < Math.abs(best.getParameterCount() - preferred)) {
                    best = m;
                }
            }
            if (best == null) throw new NoSuchMethodException(name);
            Class<?>[] types = best.getParameterTypes();
            Object[] args = new Object[types.length];
            int ints = 0, bools = 0, doubles = 0;
            double[] dvals = {origin.x, origin.y, origin.z, nd.x, nd.y, nd.z};
            for (int i = 0; i < types.length; i++) {
                Class<?> t = types[i];
                if (t == ServerPlayer.class) args[i] = player;
                else if (t.isInstance(fm)) args[i] = fm;
                else if (t == java.util.UUID.class) args[i] = stackId;
                else if (t == int.class) {
                    int k = ints++;
                    args[i] = k == 0 ? slot : (k == 1 ? 0 : -1);
                } else if (t == boolean.class) {
                    args[i] = bools++ == 0;
                } else if (t == long.class) {
                    args[i] = seed;
                } else if (t == double.class) {
                    args[i] = doubles < dvals.length ? dvals[doubles] : 0.0;
                    doubles++;
                } else {
                    args[i] = null;
                }
            }
            best.invoke(target.getItem(), args);
        }

        private static boolean hasProjectile(Class<?> gun, ItemStack stack, Object fireMode) throws Exception {
            boolean defaultPool = (boolean) fireMode.getClass().getMethod("isUsingDefaultAmmoPool").invoke(fireMode);
            if (defaultPool) {
                Object list = gun.getMethod("getCompatibleAmmo").invoke(stack.getItem());
                if (list instanceof Iterable<?> it) {
                    for (Object ammoItem : it) {
                        if (ammoItem != null && (boolean) ammoItem.getClass().getMethod("isHasProjectile").invoke(ammoItem)) {
                            return true;
                        }
                    }
                }
                return false;
            }
            Object ammoItem = fireMode.getClass().getMethod("getAmmo").invoke(fireMode);
            return ammoItem != null && (boolean) ammoItem.getClass().getMethod("isHasProjectile").invoke(ammoItem);
        }

        private static Object fireMode(Class<?> gun, ItemStack stack) throws Exception {
            return gun.getMethod("getFireModeInstance", ItemStack.class).invoke(null, stack);
        }

        private static int ammo(Class<?> gun, ItemStack stack, Object fireMode) throws Exception {
            return (int) gun.getMethod("getAmmo", ItemStack.class, fireMode.getClass()).invoke(null, stack, fireMode);
        }

        private static int maxAmmo(Class<?> gun, ItemStack stack, Object fireMode) throws Exception {
            return (int) gun.getMethod("getMaxAmmoCapacity", ItemStack.class, fireMode.getClass())
                .invoke(stack.getItem(), stack, fireMode);
        }

        private static void reloadGun(Class<?> gun, ItemStack stack, ServerPlayer player, Object fireMode) throws Exception {
            java.lang.reflect.Method m = gun.getDeclaredMethod("reloadGun", ItemStack.class,
                net.minecraft.world.entity.player.Player.class, fireMode.getClass());
            m.setAccessible(true);
            m.invoke(stack.getItem(), stack, player, fireMode);
        }

        @Override public String id() { return "fpv:pointblank"; }

        @Override public boolean authoritative() { return true; }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return gunClass(weapon) != null;
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            Class<?> gun = gunClass(weapon);
            if (gun == null) return FireResult.no();
            ItemStack original = player.getMainHandItem().copy();
            ItemStack useStack = weapon.copy();
            int slot = selectedSlot(player);
            float oldYaw = player.getYRot();
            float oldPitch = player.getXRot();
            ItemStack after = ItemStack.EMPTY;
            double cooldown = 2.0;
            boolean fired = false;
            try {
                player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                ensureStack(gun, useStack, level, player);
                Object fm = fireMode(gun, useStack);
                if (fm == null) {
                    LOG.info("[FPV-WEAPON] pointblank fire: no fire mode gun={}", weapon.getItem());
                    return FireResult.no();
                }
                int beforeAmmo = ammo(gun, useStack, fm);
                if (beforeAmmo <= 0 && player.isCreative()) {
                    reloadGun(gun, useStack, player, fm);
                    beforeAmmo = ammo(gun, useStack, fm);
                }
                if (beforeAmmo <= 0) {
                    LOG.info("[FPV-WEAPON] pointblank fire: dry mag gun={} craftAmmo={}",
                        weapon.getItem(), ammo.isEmpty() ? "empty" : ammo.getItem() + " x" + ammo.getCount());
                    return FireResult.no();
                }
                Object stackId = gun.getMethod("getItemStackId", ItemStack.class).invoke(null, useStack);
                boolean projectile = hasProjectile(gun, useStack, fm);
                double len = Math.sqrt(dir.x * dir.x + dir.y * dir.y + dir.z * dir.z);
                Vec3 nd = len > 1.0e-6 ? dir.scale(1.0 / len) : new Vec3(0, 0, 1);
                float yaw = (float) Math.toDegrees(Math.atan2(-nd.x, nd.z));
                float pitch = (float) Math.toDegrees(-Math.asin(net.minecraft.util.Mth.clamp(nd.y, -1.0, 1.0)));
                player.setYRot(yaw);
                player.setXRot(pitch);
                long seed = new java.util.Random().nextLong();
                invokeFireHandler(gun, projectile, useStack, player, fm, stackId, slot, origin, nd, seed);
                after = player.getMainHandItem().copy();
                int afterAmmo = ammo(gun, after, fm);
                int cap = maxAmmo(gun, after, fm);
                fired = afterAmmo < beforeAmmo || (cap == Integer.MAX_VALUE && afterAmmo > 0);
                int rpm = (int) fm.getClass().getMethod("getRpm").invoke(fm);
                if (rpm > 0) cooldown = Math.max(1.0, 1200.0 / rpm);
                LOG.info("[FPV-WEAPON] pointblank fire gun={} ammo {}->{} fired={} cd={}",
                    weapon.getItem(), beforeAmmo, afterAmmo, fired, cooldown);
            } catch (Throwable t) {
                fired = false;
                LOG.warn("[FPV-WEAPON] pointblank fire error: {}", describe(t));
            } finally {
                player.setYRot(oldYaw);
                player.setXRot(oldPitch);
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
            }
            if (!fired) return FireResult.no();
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            return new FireResult(true, cooldown, false, updated);
        }

        @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                              ItemStack ammo) {
            Class<?> gun = gunClass(weapon);
            if (gun == null) return ReloadResult.no();
            ItemStack original = player.getMainHandItem().copy();
            ItemStack originalOff = player.getOffhandItem().copy();
            ItemStack useStack = weapon.copy();
            ItemStack after = ItemStack.EMPTY;
            int consumed = 0;
            boolean ok = false;
            int gunSlot = selectedSlot(player);
            int tempSlot = gunSlot == 0 ? 1 : 0;
            ItemStack savedTemp = player.getInventory().getItem(tempSlot).copy();
            try {
                player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                // Point Blank refuses to reload when the offhand is occupied.
                player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
                ensureStack(gun, useStack, level, player);
                Object fm = fireMode(gun, useStack);
                if (fm == null) {
                    LOG.info("[FPV-WEAPON] pointblank reload: no fire mode");
                    return ReloadResult.no();
                }
                int before = ammo(gun, useStack, fm);
                int cap = maxAmmo(gun, useStack, fm);
                if (cap == Integer.MAX_VALUE || before >= cap) {
                    LOG.info("[FPV-WEAPON] pointblank reload: full {}/{}", before, cap);
                    return ReloadResult.no();
                }
                int placed = 0;
                if (!ammo.isEmpty() && !player.isCreative()) {
                    // PointBlank scans main inventory slots (not the offhand) for compatible ammo.
                    // Put the craft's ammo slot stack into a temporary main slot and count what it uses.
                    ItemStack tmp = ammo.copy();
                    placed = tmp.getCount();
                    player.getInventory().setItem(tempSlot, tmp);
                }
                reloadGun(gun, useStack, player, fm);
                int afterAmmo = ammo(gun, useStack, fm);
                if (placed > 0) {
                    ItemStack left = player.getInventory().getItem(tempSlot);
                    int leftCount = left.isEmpty() ? 0 : left.getCount();
                    consumed = Math.max(0, placed - leftCount);
                }
                if (afterAmmo > before) {
                    ok = true;
                    after = player.getMainHandItem().copy();
                    LOG.info("[FPV-WEAPON] pointblank reload ok gun={} ammo {}->{}/{} consumed={}",
                        weapon.getItem(), before, afterAmmo, cap, consumed);
                } else {
                    LOG.info("[FPV-WEAPON] pointblank reload failed: ammo {}->{}/{} craftAmmo={}",
                        before, afterAmmo, cap, ammo.isEmpty() ? "empty" : ammo.getItem() + " x" + ammo.getCount());
                }
            } catch (Throwable t) {
                ok = false;
                LOG.warn("[FPV-WEAPON] pointblank reload error: {}", describe(t));
            } finally {
                player.getInventory().setItem(tempSlot, savedTemp);
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
                player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
            }
            if (!ok) return ReloadResult.no();
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            return new ReloadResult(true, 20, consumed, updated);
        }
    }

    /** Superb Warfare: GunItem.shoot(GunData, Entity, double, boolean, UUID). */
    /** Superb Warfare: GunItem.shoot(GunData, Entity, double, boolean, UUID). */
    private static final class SuperbWarfareAdapter implements WeaponAdapter {
        @Override public String id() { return "fpv:superbwarfare"; }

        static boolean isSuperbGun(ItemStack weapon) {
            if (weapon == null || weapon.isEmpty()) return false;
            Class<?> c = weapon.getItem().getClass();
            while (c != null) {
                if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) return true;
                c = c.getSuperclass();
            }
            return false;
        }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return isSuperbGun(weapon);
        }

        private static Class<?> gunDataClass() throws Exception {
            return Class.forName("com.atsuishio.superbwarfare.data.gun.GunData");
        }

        private static Object gunData(ItemStack stack) throws Exception {
            Class<?> c = gunDataClass();
            Object companion = c.getField("Companion").get(null);
            return companion.getClass().getMethod("from", ItemStack.class).invoke(companion, stack);
        }

        private static int magazine(Object data) {
            return propInt(data, "MAGAZINE");
        }

        static int propInt(Object data, String name) {
            try {
                Class<?> prop = Class.forName("com.atsuishio.superbwarfare.data.gun.GunProp");
                Object key = prop.getField(name).get(null);
                Object value = data.getClass().getMethod("get", prop).invoke(data, key);
                return value instanceof Number n ? n.intValue() : 0;
            } catch (Throwable ignored) {
                return 0;
            }
        }

        private static Object value(Object data, String field) throws Exception {
            return data.getClass().getField(field).get(data);
        }

        private static int intOf(Object holder) throws Exception {
            return (int) holder.getClass().getMethod("get").invoke(holder);
        }

        private static double doubleOf(Object holder) throws Exception {
            return (double) holder.getClass().getMethod("get").invoke(holder);
        }

        private static boolean boolOf(Object holder) throws Exception {
            return (boolean) holder.getClass().getMethod("get").invoke(holder);
        }

        private static void setInt(Object holder, int value) throws Exception {
            holder.getClass().getMethod("set", int.class).invoke(holder, value);
        }

        private static void setDouble(Object holder, double value) throws Exception {
            holder.getClass().getMethod("set", double.class).invoke(holder, value);
        }

        private static void setBool(Object holder, boolean value) throws Exception {
            holder.getClass().getMethod("set", boolean.class).invoke(holder, value);
        }

        /** Put the weapon into a ready-to-shoot state for the rover mount. */
        private static void prepare(ServerPlayer player, Object data) throws Exception {
            Object ammo = value(data, "ammo");
            int mag = magazine(data);
            if (player.isCreative() && mag > 0 && intOf(ammo) < mag) {
                setInt(ammo, mag);
            }
            Object overHeat = value(data, "overHeat");
            if (boolOf(overHeat)) setBool(overHeat, false);
            Object heat = value(data, "heat");
            if (doubleOf(heat) > 0.0) setDouble(heat, 0.0);
            Object bolt = value(data, "bolt");
            Object needed = bolt.getClass().getField("needed").get(bolt);
            if (boolOf(needed)) setBool(needed, false);
            Object reload = value(data, "reload");
            Object reloadState = reload.getClass().getMethod("state").invoke(reload);
            if (reloadState == null || !"NOT_RELOADING".equals(reloadState.toString())) {
                Class<?> rs = Class.forName("com.atsuishio.superbwarfare.data.gun.value.ReloadState");
                Object notReloading = Enum.valueOf(rs.asSubclass(Enum.class), "NOT_RELOADING");
                reload.getClass().getMethod("setState", rs).invoke(reload, notReloading);
            }
            Object charge = value(data, "charge");
            try {
                Object chargeTime = charge.getClass().getMethod("time").invoke(charge);
                if (chargeTime instanceof Integer i && i > 0) {
                    charge.getClass().getMethod("setTime", int.class).invoke(charge, 0);
                }
            } catch (Throwable ignored) {}
            Object shootTimer = value(data, "shootTimer");
            if (intOf(shootTimer) != 0) setInt(shootTimer, 0);
            data.getClass().getMethod("save").invoke(data);
        }

        /** Superb ammo compatibility for both loose cartridges and ammo boxes/containers. */
        static boolean consumerAccepts(Object consumer, ItemStack ammo) {
            if (consumer == null || ammo == null || ammo.isEmpty()) return false;
            try {
                Object st = consumer.getClass().getMethod("stack").invoke(consumer);
                if (st instanceof ItemStack s && !s.isEmpty() && ItemStack.isSameItemSameComponents(s, ammo)) {
                    return true;
                }
            } catch (Throwable ignored) {}
            try {
                Object item = ammo.getItem();
                Class<?> supplier = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
                Class<?> box = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoBoxItem");
                Object type = null;
                try { type = consumer.getClass().getMethod("getPlayerAmmoType").invoke(consumer); } catch (Throwable ignored) {}
                if (supplier.isInstance(item)) {
                    Object atype = supplier.getMethod("getType").invoke(item);
                    if (type != null && atype == type) return true;
                    Object st = consumer.getClass().getMethod("stack").invoke(consumer);
                    if (st instanceof ItemStack s && !s.isEmpty() && s.getItem() == item) return true;
                }
                if (box.isInstance(item)) {
                    if (type != null) {
                        Object v = type.getClass().getMethod("get", ItemStack.class).invoke(type, ammo);
                        return v instanceof Integer && (Integer) v > 0;
                    }
                    Class<?> ammoClass = Class.forName("com.atsuishio.superbwarfare.data.gun.Ammo");
                    for (Object c : ammoClass.getEnumConstants()) {
                        Object v = ammoClass.getMethod("get", ItemStack.class).invoke(c, ammo);
                        if (v instanceof Integer && (Integer) v > 0) return true;
                    }
                }
            } catch (Throwable ignored) {}
            return false;
        }

        /** Number of rounds represented by one reserve stack (item count or box/container contents). */
        static int ammoRounds(Object consumer, ItemStack ammo) {
            if (ammo == null || ammo.isEmpty()) return 0;
            try {
                Object item = ammo.getItem();
                Class<?> supplier = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
                if (supplier.isInstance(item)) {
                    int per = (int) supplier.getMethod("getAmmoToAdd").invoke(item);
                    return Math.max(0, per) * ammo.getCount();
                }
                Class<?> box = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoBoxItem");
                if (box.isInstance(item)) {
                    Object type = null;
                    try { type = consumer.getClass().getMethod("getPlayerAmmoType").invoke(consumer); } catch (Throwable ignored) {}
                    Class<?> ammoClass = Class.forName("com.atsuishio.superbwarfare.data.gun.Ammo");
                    if (type != null) {
                        Object v = ammoClass.getMethod("get", ItemStack.class).invoke(type, ammo);
                        if (v instanceof Integer) return Math.max(0, (Integer) v);
                    }
                    for (Object c : ammoClass.getEnumConstants()) {
                        Object v = ammoClass.getMethod("get", ItemStack.class).invoke(c, ammo);
                        if (v instanceof Integer && (Integer) v > 0) return (Integer) v;
                    }
                    return 0;
                }
            } catch (Throwable ignored) {}
            return ammo.getCount();
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            ItemStack original = player.getMainHandItem().copy();
            ItemStack originalOff = player.getOffhandItem().copy();
            ItemStack useStack = weapon.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
            int tempSlot = PointBlankAdapter.selectedSlot(player) == 0 ? 1 : 0;
            ItemStack savedTemp = player.getInventory().getItem(tempSlot).copy();
            int tempPlaced = 0;
            int consumedFromSlot = 0;
            boolean fired = false;
            double cooldown = 4.0;
            ItemStack after = ItemStack.EMPTY;
            try {
                Object data = gunData(useStack);
                int mag = magazine(data);
                int rpm = propInt(data, "RPM");
                if (rpm <= 0) rpm = 600;
                cooldown = 1200.0 / rpm;
                int bolt = propInt(data, "BOLT_ACTION_TIME");
                if (bolt > 0) cooldown = Math.max(cooldown, bolt + 5.0);
                boolean backpackFed = mag <= 0;
                if (backpackFed && !player.isCreative() && !ammo.isEmpty()) {
                    // Backpack-fed guns withdraw rounds from the shooter's inventory capability.
                    ItemStack tmp = ammo.copy();
                    tempPlaced = tmp.getCount();
                    player.getInventory().setItem(tempSlot, tmp);
                }
                prepare(player, data);
                boolean can = (boolean) data.getClass().getMethod("canShoot", net.minecraft.world.entity.Entity.class)
                    .invoke(data, player);
                if (can) {
                    Object ammoVal = value(data, "ammo");
                    Object heatVal = value(data, "heat");
                    Object timerVal = value(data, "shootTimer");
                    int ammoBefore = intOf(ammoVal);
                    double heatBefore = doubleOf(heatVal);
                    int timerBefore = intOf(timerVal);
                    int backupBefore = -1;
                    try {
                        data.getClass().getField("cachedBackupAmmo").setInt(data, -1);
                        backupBefore = (int) data.getClass().getMethod("countBackupAmmo",
                            net.minecraft.world.entity.Entity.class).invoke(data, player);
                    } catch (Throwable ignored) {}
                    Object item = useStack.getItem();
                    Vec3 nd = dir.normalize();
                    boolean invoked = false;
                    try {
                        Class<?> spClass = Class.forName("com.atsuishio.superbwarfare.data.gun.ShootParameters");
                        java.lang.reflect.Constructor<?> ctor = spClass.getConstructor(
                            net.minecraft.world.entity.Entity.class, net.minecraft.world.entity.Entity.class,
                            ServerLevel.class, Vec3.class, Vec3.class, gunDataClass(),
                            double.class, boolean.class, java.util.UUID.class, Vec3.class);
                        Object shootParams = ctor.newInstance(player, player, level, origin, nd, data,
                            0.0, false, new java.util.UUID(0L, 0L), null);
                        java.lang.reflect.Method shootWithPos = item.getClass().getMethod("shoot", spClass);
                        shootWithPos.invoke(item, shootParams);
                        invoked = true;
                    } catch (Throwable ignored) {
                        // Older Superb Warfare builds do not expose ShootParameters.
                    }
                    if (!invoked) {
                        java.lang.reflect.Method m = item.getClass().getMethod("shoot",
                            gunDataClass(), net.minecraft.world.entity.Entity.class,
                            double.class, boolean.class, java.util.UUID.class);
                        m.invoke(item, data, player, 0.0, false, new java.util.UUID(0L, 0L));
                    }
                    int ammoAfter = intOf(ammoVal);
                    double heatAfter = doubleOf(heatVal);
                    int timerAfter = intOf(timerVal);
                    int backupAfter = backupBefore;
                    try {
                        data.getClass().getField("cachedBackupAmmo").setInt(data, -1);
                        backupAfter = (int) data.getClass().getMethod("countBackupAmmo",
                            net.minecraft.world.entity.Entity.class).invoke(data, player);
                    } catch (Throwable ignored) {}
                    if (tempPlaced > 0) {
                        ItemStack left = player.getInventory().getItem(tempSlot);
                        consumedFromSlot = Math.max(0, tempPlaced - (left.isEmpty() ? 0 : left.getCount()));
                    }
                    fired = ammoAfter != ammoBefore || heatAfter != heatBefore || timerAfter != timerBefore
                        || consumedFromSlot > 0 || (backupBefore >= 0 && backupAfter < backupBefore);
                    LOG.info("[FPV-WEAPON] superb can=true fired={} ammo={}->{} heat={}->{} timer={}->{} backup={}->{} slotConsumed={}",
                        fired, ammoBefore, ammoAfter, heatBefore, heatAfter, timerBefore, timerAfter,
                        backupBefore, backupAfter, consumedFromSlot);
                } else {
                    LOG.info("[FPV-WEAPON] superb canShoot=false ammo={} mag={} heat={} reload={} boltNeeded={}",
                        intOf(value(data, "ammo")), mag, value(data, "heat"),
                        value(data, "reload").toString(), value(data, "bolt"));
                }
            } catch (Throwable t) {
                fired = false;
                LOG.warn("[FPV-WEAPON] superb fire error: {}", describe(t));
            } finally {
                if (tempPlaced > 0) player.getInventory().setItem(tempSlot, savedTemp);
                after = player.getMainHandItem().copy();
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
                player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
            }
            if (!fired) return FireResult.no();
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            return new FireResult(true, cooldown, consumedFromSlot > 0, updated);
        }

        @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                              ItemStack ammo) {
            ItemStack original = player.getMainHandItem().copy();
            ItemStack originalOff = player.getOffhandItem().copy();
            ItemStack useStack = weapon.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
            ItemStack after = ItemStack.EMPTY;
            ItemStack updatedAmmo = null;
            int consumed = 0;
            boolean ok = false;
            try {
                Object data = gunData(useStack);
                int mag = magazine(data);
                Object ammoVal = value(data, "ammo");
                int cur = intOf(ammoVal);
                if (mag <= 0) {
                    LOG.info("[FPV-WEAPON] superb reload: backpack-fed gun has no magazine (mag={})", mag);
                } else if (cur >= mag) {
                    LOG.info("[FPV-WEAPON] superb reload: full {}/{}", cur, mag);
                } else if (player.isCreative()) {
                    setInt(ammoVal, mag);
                    data.getClass().getMethod("save").invoke(data);
                    ok = true;
                } else {
                    Object consumer = data.getClass().getMethod("selectedAmmoConsumer").invoke(data);
                    if (consumer == null) {
                        LOG.info("[FPV-WEAPON] superb reload: no ammo consumer");
                    } else {
                        ItemStack stack = ammo.copy();
                        boolean accepts = !stack.isEmpty() && consumerAccepts(consumer, stack);
                        Object virtualObj = value(data, "virtualAmmo");
                        int virtual = 0;
                        try { virtual = intOf(virtualObj); } catch (Throwable ignored) {}
                        int fromStack = accepts ? ammoRounds(consumer, stack) : 0;
                        int need = mag - cur;
                        int toLoad = Math.min(need, Math.max(0, virtual) + fromStack);
                        if (toLoad > 0) {
                            int useVirtual = Math.min(toLoad, Math.max(0, virtual));
                            if (useVirtual > 0 && virtualObj != null) {
                                try {
                                    virtualObj.getClass().getMethod("set", int.class).invoke(virtualObj, virtual - useVirtual);
                                } catch (Throwable ignored) {}
                            }
                            int remaining = toLoad - useVirtual;
                            if (remaining > 0 && accepts) {
                                Class<?> boxClass = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoBoxItem");
                                if (boxClass.isInstance(stack.getItem())) {
                                    // Ammo container with per-stack rounds stored in an Ammo data component.
                                    Object type = null;
                                    try { type = consumer.getClass().getMethod("getPlayerAmmoType").invoke(consumer); } catch (Throwable ignored) {}
                                    Class<?> ammoClass = Class.forName("com.atsuishio.superbwarfare.data.gun.Ammo");
                                    if (type == null) {
                                        for (Object c : ammoClass.getEnumConstants()) {
                                            try {
                                                Object v = ammoClass.getMethod("get", ItemStack.class).invoke(c, stack);
                                                if (v instanceof Integer && (Integer) v > 0) { type = c; break; }
                                            } catch (Throwable ignored) {}
                                        }
                                    }
                                    int stored = 0;
                                    if (type != null) {
                                        Object v = ammoClass.getMethod("get", ItemStack.class).invoke(type, stack);
                                        if (v instanceof Integer) stored = Math.max(0, (Integer) v);
                                    }
                                    int take = Math.min(remaining, stored);
                                    if (take > 0 && type != null) {
                                        ammoClass.getMethod("set", ItemStack.class, int.class).invoke(type, stack, stored - take);
                                        updatedAmmo = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
                                        remaining -= take;
                                    }
                                } else {
                                    Class<?> supplier = Class.forName("com.atsuishio.superbwarfare.item.ammo.AmmoSupplierItem");
                                    if (supplier.isInstance(stack.getItem())) {
                                        int per = Math.max(1, (int) supplier.getMethod("getAmmoToAdd").invoke(stack.getItem()));
                                        int items = Math.min(stack.getCount(), (remaining + per - 1) / per);
                                        if (items > 0) {
                                            int rounds = items * per;
                                            int loaded = Math.min(remaining, rounds);
                                            int excess = rounds - loaded;
                                            if (excess > 0 && virtualObj != null) {
                                                try {
                                                    virtualObj.getClass().getMethod("add", int.class).invoke(virtualObj, excess);
                                                } catch (Throwable ignored) {}
                                            }
                                            consumed = items;
                                            stack.shrink(items);
                                            updatedAmmo = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
                                            remaining -= loaded;
                                        }
                                    }
                                }
                            }
                            int loadedRounds = toLoad - Math.max(0, remaining);
                            if (loadedRounds > 0) {
                                setInt(ammoVal, cur + loadedRounds);
                                data.getClass().getMethod("save").invoke(data);
                                ok = true;
                                LOG.info("[FPV-WEAPON] superb reload cur={}->{} mag={} consumed={} updatedAmmo={} virtual={} ok={}",
                                    cur, cur + loadedRounds, mag, consumed,
                                    updatedAmmo == null ? "null" : updatedAmmo.getCount(),
                                    virtualObj == null ? "?" : safeInt(virtualObj), ok);
                            }
                        }
                        if (!ok) {
                            int backup = 0;
                            try { backup = (int) data.getClass().getMethod("countBackupAmmo",
                                net.minecraft.world.entity.Entity.class).invoke(data, player); } catch (Throwable ignored) {}
                            LOG.info("[FPV-WEAPON] superb reload failed cur={} mag={} accepts={} stackRounds={} backup={}",
                                cur, mag, accepts, fromStack, backup);
                        }
                    }
                }
                after = player.getMainHandItem().copy();
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] superb reload error: {}", describe(t));
                ok = false;
            } finally {
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
                player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
            }
            if (!ok) return ReloadResult.no();
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            return new ReloadResult(true, 10, consumed, updated, updatedAmmo);
        }

        private static int safeInt(Object holder) {
            try { return (int) holder.getClass().getMethod("get").invoke(holder); }
            catch (Throwable ignored) { return 0; }
        }
    }

    private static final class AmmoFallbackAdapter implements WeaponAdapter {
        @Override public String id() { return "fpv:ammo_fallback"; }
        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return !weapon.isEmpty() && !ammo.isEmpty() && ammo.getItem() instanceof ArrowItem;
        }
        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            net.minecraft.world.entity.projectile.arrow.Arrow arrow = new net.minecraft.world.entity.projectile.arrow.Arrow(level, origin.x, origin.y, origin.z, ammo.copy(), weapon.copy());
            arrow.setOwner(player);
            arrow.setBaseDamage(2.0);
            arrow.shoot(dir.x, dir.y, dir.z, 3.0f, 0.6f);
            level.addFreshEntity(arrow);
            return FireResult.fired(6, true);
        }
    }

    /**
     * Best-effort adapter for popular gun mods without a compile-time dependency.
     * It swaps the weapon into the main hand and calls known server-side fire hooks
     * through reflection. If a mod exposes a different API, ship a dedicated
     * {@link WeaponAdapter} via {@link #register} or ServiceLoader instead.
     */
    private static final class ReflectiveModAdapter implements WeaponAdapter {
        private final String id;
        private final String[] tokens;
        private final boolean taczOperator;
        private final String[] methods;

        ReflectiveModAdapter(String id, String[] tokens, boolean taczOperator, String[] methods) {
            this.id = id;
            this.tokens = tokens;
            this.taczOperator = taczOperator;
            this.methods = methods;
        }

        @Override public String id() { return id; }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            if (weapon.isEmpty()) return false;
            String cls = weapon.getItem().getClass().getName().toLowerCase(java.util.Locale.ROOT);
            String reg = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(weapon.getItem()).toString().toLowerCase(java.util.Locale.ROOT);
            for (String token : tokens) {
                if (cls.contains(token) || reg.contains(token)) return true;
            }
            return false;
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            ItemStack original = player.getMainHandItem().copy();
            ItemStack originalOff = player.getOffhandItem().copy();
            ItemStack useStack = weapon.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
            boolean fired = false;
            boolean consumedFromSlot = false;
            try {
                if (taczOperator) {
                    try {
                        consumedFromSlot = prepareTaczAmmo(player, ammo, useStack);
                        java.util.Set<Integer> before = taczBulletIds(level, player);
                        LOG.info("[FPV-WEAPON] tacz pre-shoot player=({},{},{}) origin=({},{},{})",
                            String.format(java.util.Locale.ROOT, "%.2f", player.getX()), String.format(java.util.Locale.ROOT, "%.2f", player.getY()), String.format(java.util.Locale.ROOT, "%.2f", player.getZ()),
                            String.format(java.util.Locale.ROOT, "%.2f", origin.x), String.format(java.util.Locale.ROOT, "%.2f", origin.y), String.format(java.util.Locale.ROOT, "%.2f", origin.z));
                        double eo = player.getEyeY() - player.getY();
                        player.setPos(origin.x, origin.y - eo, origin.z);
                        player.xo = origin.x; player.yo = origin.y - eo; player.zo = origin.z;
                        fired = tryTaczOperator(player);
                        if (fired) alignNewTaczBullets(level, player, before, origin);
                    } catch (Throwable t) {
                        LOG.warn("[FPV-WEAPON] tacz fire error: {}", describe(t));
                        fired = false;
                    }
                }
                if (!fired) fired = tryItemMethods(level, player, useStack, origin, dir);
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] {} fire error: {}", id, describe(t));
                fired = false;
            }
            ItemStack after = player.getMainHandItem().copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, original);
            player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
            if (!fired) {
                LOG.info("[FPV-WEAPON] {} fire failed", id);
                return FireResult.no();
            }
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            double cooldown = taczOperator ? taczCooldown(weapon) : 4.0;
            return new FireResult(true, cooldown, taczOperator ? consumedFromSlot : !ammo.isEmpty(), updated);
        }

        @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                              ItemStack ammo) {
            if (!taczOperator || !supports(weapon, ammo)) return ReloadResult.no();
            ItemStack original = player.getMainHandItem().copy();
            ItemStack originalOff = player.getOffhandItem().copy();
            ItemStack useStack = weapon.copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
            ItemStack after = ItemStack.EMPTY;
            int consumed = 0;
            boolean ok = false;
            try {
                Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
                Object gun = useStack.getItem();
                if (igunClass.isInstance(gun)) {
                    int cur = (int) igunClass.getMethod("getCurrentAmmoCount", ItemStack.class).invoke(gun, useStack);
                    int max = taczMaxAmmo(useStack);
                    boolean barrelBefore = false;
                    try {
                        barrelBefore = (boolean) igunClass.getMethod("hasBulletInBarrel", ItemStack.class).invoke(gun, useStack);
                    } catch (Throwable ignored) {}
                    if (cur < max || !barrelBefore) {
                        if (player.isCreative()) {
                            setTaczAmmo(igunClass, gun, useStack, max);
                            ok = true;
                        } else if (cur < max && !ammo.isEmpty()) {
                            Class<?> iammoClass = Class.forName("com.tacz.guns.api.item.IAmmo");
                            Object iammo = iammoClass.getMethod("getIAmmoOrNull", ItemStack.class).invoke(null, ammo);
                            if (iammo != null && (boolean) iammoClass.getMethod("isAmmoOfGun",
                                    ItemStack.class, ItemStack.class).invoke(iammo, useStack, ammo)) {
                                int load = Math.min(max - cur, ammo.getCount());
                                if (load > 0) {
                                    setTaczAmmo(igunClass, gun, useStack, cur + load);
                                    consumed = load;
                                    ok = true;
                                }
                            }
                        } else if (cur >= max && !barrelBefore) {
                            // Magazine is full but the chamber is empty: chamber a round.
                            setTaczAmmo(igunClass, gun, useStack, cur);
                            ok = true;
                        }
                    }
                    after = player.getMainHandItem().copy();
                    boolean barrelAfter = false;
                    try {
                        barrelAfter = (boolean) igunClass.getMethod("hasBulletInBarrel", ItemStack.class).invoke(gun, after);
                    } catch (Throwable ignored) {}
                    LOG.info("[FPV-WEAPON] tacz reload cur={} max={} barrel={}->{} ammo={} consumed={} ok={} creative={}",
                        cur, max, barrelBefore, barrelAfter,
                        ammo.isEmpty() ? "empty" : ammo.getItem() + " x" + ammo.getCount(),
                        consumed, ok, player.isCreative());
                }
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] tacz reload error: {}", describe(t));
                ok = false;
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, original);
            player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
            if (!ok) return ReloadResult.no();
            ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
            return new ReloadResult(true, 10, consumed, updated);
        }

        /** Load the rifle before a shot; returns true when one item should be taken from the rover ammo slot. */
        private static boolean prepareTaczAmmo(ServerPlayer player, ItemStack ammo, ItemStack stack) throws Exception {
            Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
            Object gun = stack.getItem();
            if (!igunClass.isInstance(gun)) return false;
            int cur = (int) igunClass.getMethod("getCurrentAmmoCount", ItemStack.class).invoke(gun, stack);
            boolean barrel = (boolean) igunClass.getMethod("hasBulletInBarrel", ItemStack.class).invoke(gun, stack);
            if (player.isCreative()) {
                int max = taczMaxAmmo(stack);
                if (cur < max || !barrel) {
                    setTaczAmmo(igunClass, gun, stack, Math.max(1, max));
                }
                return false;
            }
            if (cur <= 0 && !barrel) {
                if (ammo.isEmpty()) return false;
                Class<?> iammoClass = Class.forName("com.tacz.guns.api.item.IAmmo");
                Object iammo = iammoClass.getMethod("getIAmmoOrNull", ItemStack.class).invoke(null, ammo);
                if (iammo == null) return false;
                boolean compat = (boolean) iammoClass.getMethod("isAmmoOfGun", ItemStack.class, ItemStack.class)
                    .invoke(iammo, stack, ammo);
                if (!compat) return false;
                String bolt = taczBoltName(stack);
                boolean manual = bolt.contains("MANUAL_ACTION");
                boolean openBolt = bolt.contains("OPEN_BOLT");
                setTaczAmmo(igunClass, gun, stack, manual ? 0 : 1, manual || openBolt);
                return true;
            }
            return false;
        }

        private static void setTaczAmmo(Class<?> igunClass, Object gun, ItemStack stack, int amount) throws Exception {
            setTaczAmmo(igunClass, gun, stack, amount, true);
        }

        private static void setTaczAmmo(Class<?> igunClass, Object gun, ItemStack stack, int amount,
                                        boolean bulletInBarrel) throws Exception {
            igunClass.getMethod("setCurrentAmmoCount", ItemStack.class, int.class).invoke(gun, stack, amount);
            try {
                igunClass.getMethod("setBulletInBarrel", ItemStack.class, boolean.class).invoke(gun, stack, bulletInBarrel);
            } catch (Throwable ignored) {}
        }

        private static double taczCooldown(ItemStack stack) {
            double cooldown = 4.0;
            try {
                Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
                ItemStack probe = stack.copy();
                Object gun = probe.getItem();
                if (igunClass.isInstance(gun)) {
                    try {
                        igunClass.getMethod("setHeatAmount", ItemStack.class, float.class)
                            .invoke(gun, probe, 0.0f);
                    } catch (Throwable ignored) {}
                    Object rpm = igunClass.getMethod("getRPM", ItemStack.class).invoke(gun, probe);
                    if (rpm instanceof Integer i && i > 0) {
                        cooldown = 1200.0 / i;
                    }
                }
                Object gunData = taczGunData(stack);
                if (gunData != null) {
                    try {
                        Object bolt = gunData.getClass().getMethod("getBoltActionTime").invoke(gunData);
                        if (bolt instanceof Number n && n.doubleValue() > 0.0) {
                            cooldown = Math.max(cooldown, Math.ceil(n.doubleValue() * 20.0) + 2.0);
                        }
                    } catch (Throwable ignored) {}
                }
            } catch (Throwable ignored) {}
            return Math.max(1.0, cooldown);
        }

        private static java.util.List<net.minecraft.world.entity.Entity> taczBullets(
                ServerLevel level, ServerPlayer player) {
            net.minecraft.world.phys.AABB box = player.getBoundingBox().inflate(24.0);
            return level.getEntitiesOfClass(net.minecraft.world.entity.Entity.class, box,
                e -> e.getClass().getName().equals("com.tacz.guns.entity.EntityKineticBullet")
                    && e instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() == player);
        }

        private static java.util.Set<Integer> taczBulletIds(ServerLevel level, ServerPlayer player) {
            java.util.Set<Integer> ids = new java.util.HashSet<>();
            for (net.minecraft.world.entity.Entity e : taczBullets(level, player)) ids.add(e.getId());
            return ids;
        }

        private static void alignNewTaczBullets(ServerLevel level, ServerPlayer player,
                                                java.util.Set<Integer> before, Vec3 origin) {
            int moved = 0;
            for (net.minecraft.world.entity.Entity e : taczBullets(level, player)) {
                if (before.contains(e.getId())) continue;
                if (moved == 0) {
                    LOG.info("[FPV-WEAPON] align bullet id={} from=({},{},{}) to=({},{},{})",
                        e.getId(),
                        String.format(java.util.Locale.ROOT, "%.2f", e.getX()), String.format(java.util.Locale.ROOT, "%.2f", e.getY()), String.format(java.util.Locale.ROOT, "%.2f", e.getZ()),
                        String.format(java.util.Locale.ROOT, "%.2f", origin.x), String.format(java.util.Locale.ROOT, "%.2f", origin.y), String.format(java.util.Locale.ROOT, "%.2f", origin.z));
                }
                e.setPos(origin.x, origin.y, origin.z);
                e.xo = origin.x;
                e.yo = origin.y;
                e.zo = origin.z;
                moved++;
            }
            if (moved == 0) {
                LOG.info("[FPV-WEAPON] tacz align found no new bullets origin=({},{},{}) player=({},{},{})",
                    String.format("%.2f", origin.x), String.format("%.2f", origin.y), String.format("%.2f", origin.z),
                    String.format("%.2f", player.getX()), String.format("%.2f", player.getY()), String.format("%.2f", player.getZ()));
            }
        }

        private static Object taczGunData(ItemStack stack) {
            try {
                Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
                Object gun = stack.getItem();
                if (!igunClass.isInstance(gun)) return null;
                Object id = igunClass.getMethod("getGunId", ItemStack.class).invoke(gun, stack);
                if (id == null) return null;
                Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
                Object indexOpt = api.getMethod("getCommonGunIndex", id.getClass()).invoke(null, id);
                if (indexOpt instanceof java.util.Optional<?> o && o.isPresent()) {
                    return o.get().getClass().getMethod("getGunData").invoke(o.get());
                }
            } catch (Throwable ignored) {}
            return null;
        }

        private static String taczBoltName(ItemStack stack) {
            try {
                Object gunData = taczGunData(stack);
                if (gunData != null) {
                    return String.valueOf(gunData.getClass().getMethod("getBolt").invoke(gunData));
                }
            } catch (Throwable ignored) {}
            return "";
        }

        private static int taczMaxAmmo(ItemStack stack) {
            try {
                Object gunData = taczGunData(stack);
                if (gunData != null) {
                    Class<?> att = Class.forName("com.tacz.guns.util.AttachmentDataUtils");
                    for (java.lang.reflect.Method m : att.getMethods()) {
                        if (m.getName().equals("getAmmoCountWithAttachment") && m.getParameterCount() == 2) {
                            Object value = m.invoke(null, stack, gunData);
                            if (value instanceof Integer i && i > 0) return i;
                        }
                    }
                }
            } catch (Throwable ignored) {}
            return 30;
        }

        private static void tightenTaczAccuracy(Object cp) {
            try {
                Class<?> propClass = Class.forName("com.tacz.guns.api.GunProperty");
                Object key = Class.forName("com.tacz.guns.api.GunProperties").getField("INACCURACY").get(null);
                Object mapObj = cp.getClass().getMethod("getCache", propClass).invoke(cp, key);
                if (!(mapObj instanceof java.util.Map<?, ?> map) || map.isEmpty()) return;
                float aim = Float.MAX_VALUE;
                for (Object k : map.keySet()) {
                    if ("AIM".equals(String.valueOf(k)) && map.get(k) instanceof Number n) {
                        aim = n.floatValue();
                    }
                }
                if (aim == Float.MAX_VALUE) {
                    for (Object v : map.values()) {
                        if (v instanceof Number n) aim = Math.min(aim, n.floatValue());
                    }
                }
                if (aim == Float.MAX_VALUE) return;
                aim = Math.max(0.0f, aim);
                java.util.Map<Object, Float> tight = new java.util.HashMap<>();
                for (Object k : map.keySet()) tight.put(k, aim);
                cp.getClass().getMethod("setCache", propClass, Object.class).invoke(cp, key, tight);
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] tacz accuracy error: {}", describe(t));
            }
        }

        private static void ensureTaczCache(Object operator, Object holder, ItemStack stack) {
            try {
                Object cache = holder.getClass().getField("cacheProperty").get(holder);
                if (cache != null) {
                    tightenTaczAccuracy(cache);
                    return;
                }
                Object gunData = taczGunData(stack);
                if (gunData == null) return;
                Class<?> cpClass = Class.forName("com.tacz.guns.resource.modifier.AttachmentCacheProperty");
                Object cp = cpClass.getConstructor().newInstance();
                cpClass.getMethod("eval", ItemStack.class, gunData.getClass()).invoke(cp, stack, gunData);
                tightenTaczAccuracy(cp);
                holder.getClass().getField("cacheProperty").set(holder, cp);
                LOG.info("[FPV-WEAPON] tacz cache rebuilt");
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] tacz cache error: {}", describe(t));
            }
        }

        static boolean tryTaczOperator(ServerPlayer player) throws Exception {
            Class<?> opClass = Class.forName("com.tacz.guns.api.entity.IGunOperator");
            Object operator = opClass.getMethod("fromLivingEntity", net.minecraft.world.entity.LivingEntity.class)
                .invoke(null, player);
            if (operator == null) return false;
            ItemStack stack = player.getMainHandItem();
            try {
                Class<?> igunClass = Class.forName("com.tacz.guns.api.item.IGun");
                Object gun = stack.getItem();
                if (igunClass.isInstance(gun)) {
                    igunClass.getMethod("setHeatAmount", ItemStack.class, float.class).invoke(gun, stack, 0.0f);
                    igunClass.getMethod("setOverheatLocked", ItemStack.class, boolean.class).invoke(gun, stack, false);
                }
            } catch (Throwable ignored) {}
            java.util.function.Supplier<ItemStack> gunSupplier = () -> player.getMainHandItem();
            Throwable drawError = null;
            try {
                opClass.getMethod("draw", java.util.function.Supplier.class).invoke(operator, gunSupplier);
            } catch (Throwable t) {
                drawError = t;
            }
            Object holder = opClass.getMethod("getDataHolder").invoke(operator);
            Object cache = null;
            if (holder != null) {
                try {
                    holder.getClass().getMethod("setCurrentGunItem", java.util.function.Supplier.class)
                        .invoke(holder, gunSupplier);
                } catch (Throwable ignored) {}
                try { holder.getClass().getField("drawTimestamp").setLong(holder, 0L); } catch (Throwable ignored) {}
                try { holder.getClass().getField("shootTimestamp").setLong(holder, -1L); } catch (Throwable ignored) {}
                try { holder.getClass().getField("lastShootTimestamp").setLong(holder, -1L); } catch (Throwable ignored) {}
                try { holder.getClass().getField("reloadTimestamp").setLong(holder, -1L); } catch (Throwable ignored) {}
                try { holder.getClass().getField("boltTimestamp").setLong(holder, -1L); } catch (Throwable ignored) {}
                try {
                    Class<?> st = Class.forName("com.tacz.guns.api.entity.ReloadState$StateType");
                    Object notReloading = Enum.valueOf(st.asSubclass(Enum.class), "NOT_RELOADING");
                    holder.getClass().getField("reloadStateType").set(holder, notReloading);
                } catch (Throwable ignored) {}
                try { holder.getClass().getField("isBolting").setBoolean(holder, false); } catch (Throwable ignored) {}
                try { holder.getClass().getField("sprintTimeS").setFloat(holder, 0f); } catch (Throwable ignored) {}
                try { holder.getClass().getField("sprintTimestamp").setLong(holder, -1L); } catch (Throwable ignored) {}
                try { holder.getClass().getField("gunScriptFailed").setBoolean(holder, false); } catch (Throwable ignored) {}
                ensureTaczCache(operator, holder, stack);
                try { cache = holder.getClass().getField("cacheProperty").get(holder); } catch (Throwable ignored) {}
            }
            java.util.function.Supplier<Float> pitchSupplier = player::getXRot;
            java.util.function.Supplier<Float> yawSupplier = player::getYRot;
            java.lang.reflect.Method shoot = opClass.getMethod("shoot",
                java.util.function.Supplier.class, java.util.function.Supplier.class);
            double sx = player.getX(), sy = player.getY(), sz = player.getZ();
            LOG.info("[FPV-WEAPON] tacz tryShoot at=({},{},{})",
                String.format(java.util.Locale.ROOT, "%.2f", sx), String.format(java.util.Locale.ROOT, "%.2f", sy), String.format(java.util.Locale.ROOT, "%.2f", sz));
            Object result;
            try {
                player.setPos(sx, sy + 0.1, sz);
                result = shoot.invoke(operator, pitchSupplier, yawSupplier);
            } finally {
                LOG.info("[FPV-WEAPON] tacz post-shoot player=({},{},{})",
                    String.format(java.util.Locale.ROOT, "%.2f", player.getX()), String.format(java.util.Locale.ROOT, "%.2f", player.getY()), String.format(java.util.Locale.ROOT, "%.2f", player.getZ()));
                player.setPos(sx, sy, sz);
            }
            boolean success = result != null && "SUCCESS".equals(result.toString());
            LOG.info("[FPV-WEAPON] tacz result={} drawErr={} cache={} item={}",
                result, drawError == null ? "ok" : describe(drawError), cache != null,
                net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
            return success;
        }

        private boolean tryItemMethods(ServerLevel level, ServerPlayer player, ItemStack stack,
                                       Vec3 origin, Vec3 dir) throws Exception {
            Class<?> cls = stack.getItem().getClass();
            Object[] pool = new Object[]{player, level, stack, InteractionHand.MAIN_HAND, origin, dir};
            for (String name : methods) {
                for (java.lang.reflect.Method m : cls.getMethods()) {
                    if (!m.getName().equals(name) || m.getParameterCount() > 4) continue;
                    Object[] args = buildArgs(m.getParameterTypes(), pool);
                    if (args == null) continue;
                    Object result;
                    try {
                        m.setAccessible(true);
                        result = m.invoke(stack.getItem(), args);
                    } catch (Throwable ignored) {
                        continue;
                    }
                    if (result instanceof Boolean b) {
                        if (b) return true;
                    } else if (result instanceof InteractionResult ir) {
                        if (ir.consumesAction()) return true;
                    } else {
                        return true;
                    }
                }
            }
            return false;
        }

        private static Object[] buildArgs(Class<?>[] types, Object[] pool) {
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                Object found = null;
                for (Object candidate : pool) {
                    if (candidate != null && types[i].isInstance(candidate)) {
                        found = candidate;
                        break;
                    }
                }
                if (found == null) return null;
                args[i] = found;
            }
            return args;
        }
    }

    /** Modern Arsenal: GunItem.pull(Level, Player, ItemStack) shoots, AMMO/RELOAD components hold magazine state. */
    private static final class ModernArsenalAdapter implements WeaponAdapter {
        private static final String GUN_CLASS = "com.levls.modernarsenal.GunItem";
        private static final String MOD_CLASS = "com.levls.modernarsenal.ModernArsenal";

        static Class<?> gunClass(ItemStack weapon) {
            if (weapon == null || weapon.isEmpty()) return null;
            Class<?> c = weapon.getItem().getClass();
            while (c != null) {
                if (c.getName().equals(GUN_CLASS)) return c;
                c = c.getSuperclass();
            }
            return null;
        }

        private static Object component(String name) throws Exception {
            return Class.forName(MOD_CLASS).getField(name).get(null);
        }

        private static boolean hasComponent(ItemStack stack, String name) throws Exception {
            Object comp = component(name);
            return (boolean) ItemStack.class.getMethod("has", net.minecraft.core.component.DataComponentType.class)
                .invoke(stack, comp);
        }

        static int ammo(ItemStack stack) throws Exception {
            Object comp = component("AMMO");
            Object v = ItemStack.class.getMethod("getOrDefault",
                net.minecraft.core.component.DataComponentType.class, Object.class).invoke(stack, comp, 0);
            return v instanceof Number n ? n.intValue() : 0;
        }

        private static void setAmmo(ItemStack stack, int value) throws Exception {
            Object comp = component("AMMO");
            ItemStack.class.getMethod("set", net.minecraft.core.component.DataComponentType.class, Object.class)
                .invoke(stack, comp, value);
        }

        private static void clearReload(ItemStack stack) throws Exception {
            Object comp = component("RELOAD");
            ItemStack.class.getMethod("remove", net.minecraft.core.component.DataComponentType.class)
                .invoke(stack, comp);
        }

        private static Object stats(Object gun) throws Exception {
            return gun.getClass().getField("stats").get(gun);
        }

        static int capacity(Object gun) throws Exception {
            Object s = stats(gun);
            return (int) s.getClass().getMethod("capacity").invoke(s);
        }

        static boolean automatic(ItemStack weapon) throws Exception {
            Object s = stats(weapon.getItem());
            return (boolean) s.getClass().getMethod("automatic").invoke(s);
        }

        private static int fireInterval(Object gun) throws Exception {
            Object s = stats(gun);
            return (int) s.getClass().getMethod("fireInterval").invoke(s);
        }

        private static int reloadTicks(Object gun) throws Exception {
            Object s = stats(gun);
            return (int) s.getClass().getMethod("reloadTicks").invoke(s);
        }

        private static boolean loadsSingly(Object gun) throws Exception {
            Object s = stats(gun);
            return (boolean) s.getClass().getMethod("loadsSingly").invoke(s);
        }

        private static void playShotSound(ServerLevel level, ServerPlayer player, Object gun, Vec3 origin) {
            try {
                Object s = stats(gun);
                Object sound = s.getClass().getMethod("shotSound").invoke(s);
                if (sound instanceof net.minecraft.sounds.SoundEvent event) {
                    // pull() plays the sound excluding the shooter; the rover pilot needs his own copy.
                    // Emit it at the muzzle so it is positional in the world, not at the pilot's body.
                    double sx = origin != null ? origin.x : player.getX();
                    double sy = origin != null ? origin.y : player.getEyeY();
                    double sz = origin != null ? origin.z : player.getZ();
                    level.playSound(null, sx, sy, sz, event,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0f,
                        0.95f + level.getRandom().nextFloat() * 0.1f);
                }
            } catch (Throwable ignored) {}
        }

        @Override public String id() { return "fpv:modern_arsenal"; }
        @Override public boolean authoritative() { return true; }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return gunClass(weapon) != null;
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            Class<?> gc = gunClass(weapon);
            if (gc == null) return FireResult.no();
            ItemStack original = player.getMainHandItem().copy();
            ItemStack useStack = weapon.copy();
            ItemStack after = ItemStack.EMPTY;
            boolean fired = false;
            double cooldown = 4.0;
            try {
                clearReload(useStack);
                Object gun = useStack.getItem();
                int cap = capacity(gun);
                if (!hasComponent(useStack, "AMMO") && cap > 0) setAmmo(useStack, cap);
                int before = ammo(useStack);
                if (before <= 0 && player.isCreative() && cap > 0) {
                    setAmmo(useStack, cap);
                    before = cap;
                }
                if (before <= 0) {
                    LOG.info("[FPV-WEAPON] modern arsenal dry mag gun={}", weapon.getItem());
                    return FireResult.no();
                }
                player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                gc.getMethod("pull", net.minecraft.world.level.Level.class,
                    net.minecraft.world.entity.player.Player.class, ItemStack.class)
                    .invoke(gun, level, player, useStack);
                after = player.getMainHandItem().copy();
                int afterAmmo = ammo(after);
                fired = afterAmmo < before;
                if (fired) {
                    int interval = fireInterval(gun);
                    cooldown = Math.max(1.0, interval);
                }
                if (fired) playShotSound(level, player, gun, origin);
                LOG.info("[FPV-WEAPON] modern arsenal fire gun={} ammo {}->{} fired={} cd={}",
                    weapon.getItem(), before, afterAmmo, fired, cooldown);
            } catch (Throwable t) {
                fired = false;
                LOG.warn("[FPV-WEAPON] modern arsenal fire error: {}", describe(t));
            } finally {
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
            }
            if (!fired) return FireResult.no();
            ItemStack updated = ItemStack.matches(after, weapon) ? null : after;
            return new FireResult(true, cooldown, false, updated);
        }

        @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                              ItemStack ammo) {
            Class<?> gc = gunClass(weapon);
            if (gc == null) return ReloadResult.no();
            try {
                ItemStack useStack = weapon.copy();
                clearReload(useStack);
                Object gun = useStack.getItem();
                int cap = capacity(gun);
                int cur = ammo(useStack);
                if (cap <= 0 || cur >= cap) return ReloadResult.no();
                int loaded = 0;
                ItemStack updatedAmmo = null;
                if (player.isCreative()) {
                    loaded = cap - cur;
                } else {
                    if (ammo.isEmpty()) return ReloadResult.no();
                    Object ammoItem = gc.getField("ammoItem").get(gun);
                    if (ammo.getItem() != ammoItem) {
                        LOG.info("[FPV-WEAPON] modern arsenal reload wrong ammo gun={} ammo={} expected={}",
                            weapon.getItem(), ammo.getItem(), ammoItem);
                        return ReloadResult.no();
                    }
                    ItemStack ammoCopy = ammo.copy();
                    if (loadsSingly(gun)) {
                        int load = Math.min(cap - cur, ammoCopy.getCount());
                        if (load <= 0) return ReloadResult.no();
                        ammoCopy.shrink(load);
                        loaded = load;
                    } else {
                        ammoCopy.shrink(1);
                        loaded = cap - cur;
                    }
                    updatedAmmo = ammoCopy.isEmpty() ? ItemStack.EMPTY : ammoCopy.copy();
                }
                if (loaded <= 0) return ReloadResult.no();
                setAmmo(useStack, Math.min(cap, cur + loaded));
                int rt = reloadTicks(gun);
                int cooldown = rt > 0 ? Math.max(4, Math.min(rt, 80)) : 10;
                LOG.info("[FPV-WEAPON] modern arsenal reload gun={} ammo {}->{}/{} loaded={} updatedAmmo={}",
                    weapon.getItem(), cur, Math.min(cap, cur + loaded), cap, loaded,
                    updatedAmmo == null ? "none" : updatedAmmo.getCount());
                return new ReloadResult(true, cooldown, 0, useStack.copy(), updatedAmmo);
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] modern arsenal reload error: {}", describe(t));
                return ReloadResult.no();
            }
        }
    }

    /** A.V.A: replicate the client fire packet through ServerGunFire so its own hit-scan/projectile logic runs. */
    private static final class AVAAdapter implements WeaponAdapter {
        private static final String GUN_CLASS = "dice.ava.item.gun.AVAGunItem";
        private static final java.util.concurrent.atomic.AtomicLong SEQUENCE =
            new java.util.concurrent.atomic.AtomicLong(0L);
        private static boolean soundLogged;

        static Class<?> gunClass(ItemStack weapon) {
            if (weapon == null || weapon.isEmpty()) return null;
            Class<?> c = weapon.getItem().getClass();
            while (c != null) {
                if (c.getName().equals(GUN_CLASS)) return c;
                c = c.getSuperclass();
            }
            return null;
        }

        private static Object component(String name) throws Exception {
            Object holder = Class.forName("dice.ava.data_attachment.AVADataComponents")
                .getField(name).get(null);
            return holder.getClass().getMethod("get").invoke(holder);
        }

        private static boolean has(ItemStack stack, String name) throws Exception {
            Object comp = component(name);
            return (boolean) ItemStack.class.getMethod("has", net.minecraft.core.component.DataComponentType.class)
                .invoke(stack, comp);
        }

        private static int getInt(ItemStack stack, String name, int def) throws Exception {
            Object comp = component(name);
            Object v = ItemStack.class.getMethod("getOrDefault",
                net.minecraft.core.component.DataComponentType.class, Object.class).invoke(stack, comp, def);
            return v instanceof Number n ? n.intValue() : def;
        }

        private static void setValue(ItemStack stack, String name, Object value) throws Exception {
            Object comp = component(name);
            ItemStack.class.getMethod("set", net.minecraft.core.component.DataComponentType.class, Object.class)
                .invoke(stack, comp, value);
        }

        private static void clearTimers(ItemStack stack) throws Exception {
            for (String name : new String[]{"TAG_ITEM_DRAW", "TAG_ITEM_PRE_RELOAD", "TAG_ITEM_POST_RELOAD",
                "TAG_ITEM_RELOAD", "TAG_ITEM_SILENCER_INSTALL", "TAG_ITEM_FIRE"}) {
                setValue(stack, name, 0);
            }
            setValue(stack, "TAG_ITEM_TICKS", 0.0f);
        }

        private static java.util.UUID ensureUuid(ItemStack stack) throws Exception {
            Object comp = component("TAG_ITEM_UUID");
            Object cur = ItemStack.class.getMethod("get", net.minecraft.core.component.DataComponentType.class)
                .invoke(stack, comp);
            if (cur instanceof java.util.UUID id) return id;
            java.util.UUID id = java.util.UUID.randomUUID();
            ItemStack.class.getMethod("set", net.minecraft.core.component.DataComponentType.class, Object.class)
                .invoke(stack, comp, id);
            return id;
        }

        static int ammo(ItemStack stack) throws Exception {
            return getInt(stack, "TAG_ITEM_AMMO", 0);
        }

        static int capacity(ItemStack stack) throws Exception {
            Class<?> gc = gunClass(stack);
            if (gc == null) return 0;
            return (int) gc.getMethod("getCapacity", ItemStack.class, boolean.class)
                .invoke(stack.getItem(), stack, true);
        }

        static boolean isAuto(ItemStack weapon) throws Exception {
            Class<?> gc = gunClass(weapon);
            if (gc == null) return false;
            return (boolean) gc.getMethod("isAuto", ItemStack.class).invoke(weapon.getItem(), weapon);
        }

        static boolean isAmmoKit(ItemStack stack) {
            if (stack == null || stack.isEmpty()) return false;
            Class<?> c = stack.getItem().getClass();
            while (c != null) {
                if (c.getName().equals("dice.ava.item.tool.AmmoKitItem")) return true;
                c = c.getSuperclass();
            }
            return false;
        }

        private static Object playerData(ServerPlayer player) throws Exception {
            Class<?> pd = Class.forName("dice.ava.data_attachment.AVAPlayerData");
            return pd.getMethod("player", net.minecraft.world.entity.player.Player.class).invoke(null, player);
        }

        private static long nextSequence() {
            long now = System.nanoTime();
            return SEQUENCE.updateAndGet(prev -> Math.max(now, prev + 1L));
        }

        private static void playShootSound(ServerLevel level, ServerPlayer player, Object gun,
                                           Class<?> gc, ItemStack stack, Vec3 origin) {
            try {
                Object track = gc.getMethod("getShootSound", ItemStack.class).invoke(gun, stack);
                if (track == null || (boolean) track.getClass().getMethod("isEmpty").invoke(track)) return;
                int idx = 0;
                boolean has = (boolean) track.getClass().getMethod("hasSoundAt", int.class).invoke(track, idx);
                if (!has) {
                    java.lang.reflect.Field st = track.getClass().getDeclaredField("soundTrack");
                    st.setAccessible(true);
                    Object mapObj = st.get(track);
                    if (!(mapObj instanceof java.util.Map<?, ?> map) || map.isEmpty()) return;
                    idx = Integer.MAX_VALUE;
                    for (Object k : map.keySet()) {
                        if (k instanceof Number n) idx = Math.min(idx, n.intValue());
                    }
                    if (idx == Integer.MAX_VALUE) return;
                }
                Object t = track.getClass().getMethod("get", int.class).invoke(track, idx);
                float vol = 1.0f, pitch = 1.0f;
                try { vol = (float) t.getClass().getMethod("volume").invoke(t); } catch (Throwable ignored) {}
                try { pitch = (float) t.getClass().getMethod("pitch").invoke(t); } catch (Throwable ignored) {}
                Object supplier = t.getClass().getMethod("sound").invoke(t);
                if (!(supplier instanceof java.util.function.Supplier<?> sup)) return;
                Object sound = sup.get();
                if (!(sound instanceof net.minecraft.sounds.SoundEvent event)) return;
                pitch += player.getRandom().nextFloat() * 0.4f - 0.15f;
                // Position the shot at the muzzle/weapon of the craft, never at the pilot's body.
                double sx = origin != null ? origin.x : player.getX();
                double sy = origin != null ? origin.y : player.getEyeY();
                double sz = origin != null ? origin.z : player.getZ();
                level.playSound(null, sx, sy, sz, event, net.minecraft.sounds.SoundSource.PLAYERS, vol, pitch);
                if (!soundLogged) {
                    soundLogged = true;
                    LOG.info("[FPV-WEAPON] ava shoot sound idx={} event={} vol={} pitch={}", idx, event, vol, pitch);
                }
            } catch (Throwable t) {
                if (!soundLogged) {
                    soundLogged = true;
                    LOG.warn("[FPV-WEAPON] ava shoot sound error: {}", describe(t));
                }
            }
        }

        @Override public String id() { return "fpv:ava"; }
        @Override public boolean authoritative() { return true; }

        @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
            return gunClass(weapon) != null;
        }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            Class<?> gc = gunClass(weapon);
            if (gc == null) return FireResult.no();
            ItemStack original = player.getMainHandItem().copy();
            ItemStack useStack = weapon.copy();
            ItemStack after = ItemStack.EMPTY;
            boolean fired = false;
            double cooldown = 4.0;
            boolean oldSprint = player.isSprinting();
            Object data = null;
            boolean adsChanged = false;
            try {
                clearTimers(useStack);
                java.util.UUID uuid = ensureUuid(useStack);
                int cap = capacity(useStack);
                if (!has(useStack, "TAG_ITEM_AMMO") && cap > 0) setValue(useStack, "TAG_ITEM_AMMO", cap);
                int before = ammo(useStack);
                if (before <= 0 && player.isCreative() && cap > 0) {
                    setValue(useStack, "TAG_ITEM_AMMO", cap);
                    before = cap;
                }
                if (before <= 0) {
                    LOG.info("[FPV-WEAPON] ava dry mag gun={} cap={}", weapon.getItem(), cap);
                    return FireResult.no();
                }
                Object gun = useStack.getItem();
                if ((boolean) gc.getMethod("isRequireAim", ItemStack.class).invoke(gun, useStack)) {
                    data = playerData(player);
                    boolean ads = (boolean) data.getClass().getMethod("isADS").invoke(data);
                    if (!ads) {
                        data.getClass().getMethod("setIsADS", net.minecraft.world.level.Level.class, boolean.class)
                            .invoke(data, level, true);
                        adsChanged = true;
                    }
                }
                if (oldSprint) player.setSprinting(false);
                player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                Class<?> util = Class.forName("dice.ava.util.AVAGunUtil");
                if (!(boolean) util.getMethod("canPlayerFire", net.minecraft.world.entity.player.Player.class,
                        gc, ItemStack.class).invoke(null, player, gun, useStack)) {
                    LOG.info("[FPV-WEAPON] ava canPlayerFire=false gun={}", weapon.getItem());
                    return FireResult.no();
                }
                data = playerData(player);
                int shotsBefore = (int) data.getClass().getMethod("getAccumlatedShots").invoke(data);
                float fireRate = (float) gc.getMethod("getFireRate", ItemStack.class, boolean.class)
                    .invoke(gun, useStack, true);
                // Call the server-side shot routine directly (same path as the c2s fire packet handler)
                // and play the gunshot to everyone including the pilot; the vanilla helper excludes him.
                Object calc = data.getClass().getMethod("getFirePatternCalculator").invoke(data);
                Class<?> calculator = Class.forName("dice.ava.gun.fire_pattern.IFirePatternCalculator");
                Class<?> handler = Class.forName("dice.ava.gun.fire_pattern.IFirePatternHandler");
                Object serverHandler = Class.forName("dice.ava.gun.fire_pattern.ServerFirePatternHandler")
                    .getField("INSTANCE").get(null);
                gc.getMethod("fire", net.minecraft.world.level.Level.class,
                        net.minecraft.world.entity.LivingEntity.class,
                        net.minecraft.world.entity.LivingEntity.class, ItemStack.class,
                        calculator, handler)
                    .invoke(gun, level, player, null, useStack, calc, serverHandler);
                playShootSound(level, player, gun, gc, useStack, origin);
                after = player.getMainHandItem().copy();
                // A.V.A fire() leaves the fire animation component set on the stack; the rover-synced
                // item would otherwise stay stuck in the fire/recoil pose with a permanent muzzle flash.
                try { clearTimers(after); } catch (Throwable ignored) {}
                int shotsAfter = (int) data.getClass().getMethod("getAccumlatedShots").invoke(data);
                fired = shotsAfter > shotsBefore;
                if (fired) cooldown = fireRate > 0.001f ? Math.max(1.0, 20.0 / fireRate) : 4.0;
                LOG.info("[FPV-WEAPON] ava fire gun={} ammo={}->{} fired={} cd={}",
                    weapon.getItem(), before, ammo(after), fired, cooldown);
            } catch (Throwable t) {
                fired = false;
                LOG.warn("[FPV-WEAPON] ava fire error: {}", describe(t));
            } finally {
                if (adsChanged) {
                    try {
                        if (data == null) data = playerData(player);
                        data.getClass().getMethod("setIsADS", net.minecraft.world.level.Level.class, boolean.class)
                            .invoke(data, level, false);
                    } catch (Throwable ignored) {}
                }
                if (oldSprint) player.setSprinting(true);
                player.setItemInHand(InteractionHand.MAIN_HAND, original);
            }
            if (!fired) return FireResult.no();
            ItemStack updated = ItemStack.matches(after, weapon) ? null : after;
            return new FireResult(true, cooldown, false, updated);
        }

        @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                              ItemStack ammo) {
            Class<?> gc = gunClass(weapon);
            if (gc == null) return ReloadResult.no();
            try {
                ItemStack useStack = weapon.copy();
                clearTimers(useStack);
                ensureUuid(useStack);
                int cap = capacity(useStack);
                int cur = ammo(useStack);
                if (cap <= 0 || cur >= cap) return ReloadResult.no();
                int loaded = 0;
                ItemStack updatedAmmo = null;
                if (player.isCreative()) {
                    loaded = cap - cur;
                } else {
                    if (ammo.isEmpty()) return ReloadResult.no();
                    Object ammoType = gc.getMethod("getAmmoType", ItemStack.class)
                        .invoke(useStack.getItem(), useStack);
                    if (!isAmmoKit(ammo) && (ammoType == null || ammo.getItem() != ammoType)) {
                        LOG.info("[FPV-WEAPON] ava reload wrong ammo gun={} ammo={} expected={}",
                            weapon.getItem(), ammo.getItem(), ammoType);
                        return ReloadResult.no();
                    }
                    ItemStack ammoCopy = ammo.copy();
                    int needed = cap - cur;
                    if (ammoCopy.isDamageableItem()) {
                        int max = ammoCopy.getMaxDamage();
                        int dmg = ammoCopy.getDamageValue();
                        int per = max - dmg;
                        if (per <= 0) return ReloadResult.no();
                        int count = ammoCopy.getCount();
                        if (count <= 1) {
                            int load = Math.min(needed, per);
                            loaded = load;
                            int nd = dmg + load;
                            if (nd >= max) ammoCopy.setCount(0);
                            else ammoCopy.setDamageValue(nd);
                        } else {
                            long total = (long) per * count;
                            if (needed >= total) {
                                loaded = (int) total;
                                ammoCopy.setCount(0);
                            } else {
                                int full = needed / per;
                                int rem = needed % per;
                                if (rem == 0) {
                                    ammoCopy.shrink(full);
                                    loaded = needed;
                                } else {
                                    int use = full + 1;
                                    if (ammoCopy.getCount() < use) return ReloadResult.no();
                                    ammoCopy.shrink(use);
                                    loaded = needed;
                                }
                            }
                        }
                    } else {
                        int load = Math.min(needed, ammoCopy.getCount());
                        if (load <= 0) return ReloadResult.no();
                        ammoCopy.shrink(load);
                        loaded = load;
                    }
                    updatedAmmo = ammoCopy.isEmpty() ? ItemStack.EMPTY : ammoCopy.copy();
                }
                if (loaded <= 0) return ReloadResult.no();
                setValue(useStack, "TAG_ITEM_AMMO", Math.min(cap, cur + loaded));
                int rt = (int) gc.getMethod("getReloadTime", ItemStack.class)
                    .invoke(useStack.getItem(), useStack);
                int cooldown = rt > 0 ? Math.max(5, Math.min(rt, 80)) : 20;
                LOG.info("[FPV-WEAPON] ava reload gun={} ammo {}->{}/{} loaded={} updatedAmmo={}",
                    weapon.getItem(), cur, Math.min(cap, cur + loaded), cap, loaded,
                    updatedAmmo == null ? "none" : updatedAmmo.getCount());
                return new ReloadResult(true, cooldown, 0, useStack.copy(), updatedAmmo);
            } catch (Throwable t) {
                LOG.warn("[FPV-WEAPON] ava reload error: {}", describe(t));
                return ReloadResult.no();
            }
        }
    }

    private static final class GenericItemUseAdapter implements WeaponAdapter {
        @Override public String id() { return "fpv:generic_item_use"; }
        @Override public boolean supports(ItemStack weapon, ItemStack ammo) { return true; }

        @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                         ItemStack ammo, Vec3 origin, Vec3 dir) {
            ItemStack original = player.getMainHandItem().copy();
            ItemStack useStack = weapon.copy();
            InteractionResult result;
            player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
            try {
                result = useStack.use(level, player, InteractionHand.MAIN_HAND);
            } catch (Throwable ignored) {
                result = InteractionResult.PASS;
            }
            ItemStack after = player.getMainHandItem().copy();
            player.setItemInHand(InteractionHand.MAIN_HAND, original);
            if (result != null && result.consumesAction()) {
                ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
                return new FireResult(true, 4, !ammo.isEmpty(), updated);
            }
            return FireResult.no();
        }
    }

    /** Data-driven adapters loaded from config/fpv-weapon-adapters.json. */
    private static final class JsonAdapters {
        private static final java.nio.file.Path FILE =
            net.neoforged.fml.loading.FMLPaths.CONFIGDIR.get().resolve("fpv-weapon-adapters.json");
        private static long loadedMtime = -1L;
        private static boolean loadedOnce;

        static synchronized void refresh() {
            try {
                if (!java.nio.file.Files.exists(FILE)) writeDefault();
                long mtime = java.nio.file.Files.getLastModifiedTime(FILE).toMillis();
                if (loadedOnce && mtime == loadedMtime) return;
                loadedOnce = true;
                loadedMtime = mtime;
                String text = java.nio.file.Files.readString(FILE);
                var root = com.google.gson.JsonParser.parseString(text).getAsJsonObject();
                var arr = root.getAsJsonArray("adapters");
                java.util.List<WeaponAdapter> loaded = new java.util.ArrayList<>();
                if (arr != null) {
                    for (var el : arr) {
                        try {
                            var obj = el.getAsJsonObject();
                            if (obj.has("enabled") && !obj.get("enabled").getAsBoolean()) continue;
                            WeaponAdapter ad = parse(obj);
                            if (ad != null) loaded.add(ad);
                        } catch (Throwable ignored) {}
                    }
                }
                WeaponSupport.removeByPrefix("json:");
                for (int i = loaded.size() - 1; i >= 0; i--) WeaponSupport.register(loaded.get(i));
            } catch (Throwable ignored) {}
        }

        private static void writeDefault() {
            try {
                java.nio.file.Files.createDirectories(FILE.getParent());
                String sample = "{\n  \"adapters\": [\n    {\n      \"enabled\": false,\n      \"id\": \"example:my_gun\",\n      \"match\": {\n        \"items\": [\"mymod:rifle\"],\n        \"namespaces\": [\"mymod\"],\n        \"path_contains\": [\"gun\", \"rifle\"],\n        \"class_contains\": [\"GunItem\"]\n      },\n      \"handler\": \"reflect\",\n      \"class\": \"com.example.MyGunApi\",\n      \"method\": \"fire\",\n      \"args\": [\"player\", \"level\", \"weapon\", \"ammo\", \"origin\", \"dir\"],\n      \"cooldown_ticks\": 4,\n      \"consume_ammo\": true,\n      \"requires_ammo\": false,\n      \"reload_method\": \"reload\",\n      \"reload_args\": [\"player\", \"weapon\", \"ammo\"],\n      \"reload_cooldown_ticks\": 10,\n      \"reload_ammo_cost\": 1\n    }\n  ]\n}\n";
                java.nio.file.Files.writeString(FILE, sample);
            } catch (Throwable ignored) {}
        }

        private static java.util.List<String> strings(com.google.gson.JsonObject o, String key) {
            java.util.List<String> out = new java.util.ArrayList<>();
            if (o == null || !o.has(key) || !o.get(key).isJsonArray()) return out;
            for (var e : o.getAsJsonArray(key)) if (e.isJsonPrimitive()) out.add(e.getAsString());
            return out;
        }

        private static WeaponAdapter parse(com.google.gson.JsonObject obj) {
            String id = obj.has("id") ? obj.get("id").getAsString() : "json:adapter";
            if (!id.startsWith("json:")) id = "json:" + id;
            com.google.gson.JsonObject match = obj.has("match") && obj.get("match").isJsonObject()
                ? obj.getAsJsonObject("match") : new com.google.gson.JsonObject();
            java.util.List<String> items = strings(match, "items");
            java.util.List<String> namespaces = strings(match, "namespaces");
            java.util.List<String> paths = strings(match, "path_contains");
            java.util.List<String> classes = strings(match, "class_contains");
            if (items.isEmpty() && namespaces.isEmpty() && paths.isEmpty() && classes.isEmpty()) return null;
            String handler = obj.has("handler") ? obj.get("handler").getAsString() : "reflect";
            String className = obj.has("class") ? obj.get("class").getAsString() : null;
            String methodName = obj.has("method") ? obj.get("method").getAsString() : "shoot";
            java.util.List<String> args = obj.has("args") ? strings(obj, "args") : java.util.List.of();
            int cooldown = obj.has("cooldown_ticks") ? obj.get("cooldown_ticks").getAsInt() : 4;
            boolean consume = !obj.has("consume_ammo") || obj.get("consume_ammo").getAsBoolean();
            boolean requiresAmmo = obj.has("requires_ammo") && obj.get("requires_ammo").getAsBoolean();
            String reloadMethod = obj.has("reload_method") ? obj.get("reload_method").getAsString() : null;
            java.util.List<String> reloadArgs = obj.has("reload_args") ? strings(obj, "reload_args") : java.util.List.of();
            int reloadCooldown = obj.has("reload_cooldown_ticks") ? obj.get("reload_cooldown_ticks").getAsInt() : 10;
            int reloadAmmoCost = obj.has("reload_ammo_cost") ? obj.get("reload_ammo_cost").getAsInt() : 1;
            final String finalId = id;
            return new WeaponAdapter() {
                @Override public String id() { return finalId; }
                @Override public boolean supports(ItemStack weapon, ItemStack ammo) {
                    if (weapon.isEmpty()) return false;
                    var key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(weapon.getItem());
                    String full = key.toString();
                    if (items.contains(full)) return true;
                    if (namespaces.contains(key.getNamespace())) return true;
                    String path = key.getPath().toLowerCase(java.util.Locale.ROOT);
                    for (String needle : paths) if (path.contains(needle.toLowerCase(java.util.Locale.ROOT))) return true;
                    String cls = weapon.getItem().getClass().getName().toLowerCase(java.util.Locale.ROOT);
                    for (String needle : classes) if (cls.contains(needle.toLowerCase(java.util.Locale.ROOT))) return true;
                    return false;
                }
                @Override public FireResult fire(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                                 ItemStack ammo, Vec3 origin, Vec3 dir) {
                    if (requiresAmmo && ammo.isEmpty()) return FireResult.no();
                    if ("use".equalsIgnoreCase(handler)) {
                        FireResult base = new GenericItemUseAdapter().fire(level, player, weapon, ammo, origin, dir);
                        if (!base.fired()) return FireResult.no();
                        return new FireResult(true, cooldown, consume && !ammo.isEmpty(), base.updatedWeapon());
                    }
                    ItemStack original = player.getMainHandItem().copy();
                    ItemStack useStack = weapon.copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                    boolean fired = false;
                    try {
                        if ("tacz_operator".equalsIgnoreCase(handler)) {
                            fired = ReflectiveModAdapter.tryTaczOperator(player);
                        } else {
                            fired = invoke(level, player, useStack, ammo, origin, dir, className, methodName, args);
                        }
                    } catch (Throwable ignored) { fired = false; }
                    ItemStack after = player.getMainHandItem().copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, original);
                    if (!fired) return FireResult.no();
                    ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
                    return new FireResult(true, cooldown, consume && !ammo.isEmpty(), updated);
                }

                @Override public ReloadResult reload(ServerLevel level, ServerPlayer player, ItemStack weapon,
                                                      ItemStack ammo) {
                    if (reloadMethod == null || reloadMethod.isBlank() || !supports(weapon, ammo)) return ReloadResult.no();
                    ItemStack original = player.getMainHandItem().copy();
                    ItemStack originalOff = player.getOffhandItem().copy();
                    ItemStack useStack = weapon.copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, useStack);
                    if (!ammo.isEmpty()) player.setItemInHand(InteractionHand.OFF_HAND, ammo.copy());
                    boolean ok = false;
                    try {
                        ok = invoke(level, player, useStack, ammo, Vec3.ZERO, Vec3.ZERO,
                            className, reloadMethod, reloadArgs);
                    } catch (Throwable ignored) { ok = false; }
                    ItemStack after = player.getMainHandItem().copy();
                    player.setItemInHand(InteractionHand.MAIN_HAND, original);
                    player.setItemInHand(InteractionHand.OFF_HAND, originalOff);
                    if (!ok) return ReloadResult.no();
                    ItemStack updated = java.util.Objects.equals(after, weapon) ? null : after;
                    return new ReloadResult(true, reloadCooldown, ammo.isEmpty() ? 0 : reloadAmmoCost, updated);
                }
            };
        }

        private static boolean invoke(ServerLevel level, ServerPlayer player, ItemStack weapon, ItemStack ammo,
                                      Vec3 origin, Vec3 dir, String className, String methodName,
                                      java.util.List<String> argNames) throws Exception {
            Class<?> cls;
            Object target;
            if (className != null && !className.isBlank()) {
                cls = Class.forName(className);
                target = null;
            } else {
                cls = weapon.getItem().getClass();
                target = weapon.getItem();
            }
            Object[] values = new Object[argNames.size()];
            for (int i = 0; i < argNames.size(); i++) {
                values[i] = switch (argNames.get(i).toLowerCase(java.util.Locale.ROOT)) {
                    case "player" -> player;
                    case "level" -> level;
                    case "weapon" -> weapon;
                    case "ammo" -> ammo;
                    case "origin" -> origin;
                    case "dir" -> dir;
                    case "hand" -> InteractionHand.MAIN_HAND;
                    default -> null;
                };
            }
            for (java.lang.reflect.Method m : cls.getMethods()) {
                if (!m.getName().equals(methodName) || m.getParameterCount() != values.length) continue;
                Class<?>[] types = m.getParameterTypes();
                boolean ok = true;
                for (int i = 0; i < types.length; i++) {
                    if (values[i] == null || !types[i].isAssignableFrom(values[i].getClass())) { ok = false; break; }
                }
                if (!ok) continue;
                try {
                    m.setAccessible(true);
                    Object result = m.invoke(target, values);
                    if (result instanceof Boolean b) return b;
                    if (result instanceof InteractionResult ir) return ir.consumesAction();
                    if (result != null && result.getClass().getName().endsWith("InteractionResultHolder")) {
                        Object inner = result.getClass().getMethod("getResult").invoke(result);
                        return inner instanceof InteractionResult ir && ir.consumesAction();
                    }
                    return true;
                } catch (Throwable ignored) {}
            }
            return false;
        }
    }
}
