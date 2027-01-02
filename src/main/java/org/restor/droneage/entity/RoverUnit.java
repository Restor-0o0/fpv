package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.component.FirmwareType;

/**
 * Capabilities shared by the land rovers and the water drone: cargo/module slots, the gun mount,
 * firmware-driven AI and the HUD/renderer telemetry. It lets menus and renderers work with a
 * water drone that extends Minecraft's boat entity instead of RoverEntity.
 */
public interface RoverUnit extends DroneCraft {
    int SLOT_MODULE = 0;
    int SLOT_MODULE_AUX = 1;
    int SLOT_CARGO_0 = 2;
    int SLOT_CARGO_1 = 3;
    int SLOT_WEAPON = 4;
    int SLOT_AMMO = 5;
    int AMMO_SLOT_COUNT = 6;
    int SLOT_AMMO_END = SLOT_AMMO + AMMO_SLOT_COUNT - 1;
    int SLOT_WEAPON_2 = 11;
    int SLOT_COUNT = SLOT_WEAPON_2 + 1;
    int CONTAINER_SLOTS = 4;

    int AGS_BELT_PER_MODULE = 50;
    int AGS_RELOAD_TICKS = 70;
    int MORTAR_RELOAD_TICKS = 65;

    float MAX_AIM_YAW = 180f;
    float MAX_CAMERA_YAW = 70f;
    float MAX_AIM_UP = 85f;
    float MAX_AIM_DOWN = 60f;
    float MORTAR_MIN_RANGE = 48f;
    float MORTAR_MAX_RANGE = 240f;   // 15 chunks
    float MORTAR_CANNON_MAX_ELEV = 60f;
    double MORTAR_CANNON_SPEED = 6.0;
    float MORTAR_PITCH_UP = -78f;
    float MORTAR_PITCH_DOWN = 35f;

    static int clampMortarRange(int meters) {
        return Math.max((int) MORTAR_MIN_RANGE, Math.min((int) MORTAR_MAX_RANGE, meters));
    }

    /** Barrel elevation follows selected range: steep for close targets, flatter for long shots. */
    static float mortarElevationDegrees(int rangeMeters) {
        int r = clampMortarRange(rangeMeters);
        float t = (r - MORTAR_MIN_RANGE) / (MORTAR_MAX_RANGE - MORTAR_MIN_RANGE);
        return 72.0f + t * (55.0f - 72.0f);
    }

    /** High-angle mortar arc matching WeaponShellEntity drag (0.99) and gravity (0.035). */
    static net.minecraft.world.phys.Vec3 solveMortarVelocity(
        net.minecraft.world.phys.Vec3 horizontalDir, double range, double launchY, double targetY) {
        double elev = Math.toRadians(mortarElevationDegrees((int) Math.round(range)));
        double cos = Math.cos(elev), sin = Math.sin(elev);
        double lo = 0.2, hi = 8.0;
        for (int it = 0; it < 30; it++) {
            double mid = (lo + hi) * 0.5;
            double vx = mid * cos, vy = mid * sin, x = 0.0, y = launchY;
            for (int t = 0; t < 400; t++) {
                x += vx;
                y += vy;
                vx *= 0.99;
                vy = vy * 0.99 - 0.035;
                if (t > 3 && y <= targetY) break;
            }
            if (x < range) lo = mid; else hi = mid;
        }
        double v = (lo + hi) * 0.5;
        return new net.minecraft.world.phys.Vec3(horizontalDir.x * v * cos, v * sin,
            horizontalDir.z * v * cos);
    }

    default boolean hasMortarCannonMode() { return false; }
    default void setMortarCannonMode(boolean value) { }

    /** Barrel elevation used for firing: arc mode follows selected range, cannon mode follows aim pitch. */
    static float mortarAimingElevation(boolean cannon, int rangeMeters, float playerPitchDeg) {
        if (cannon) return Math.max(0f, Math.min(MORTAR_CANNON_MAX_ELEV, -playerPitchDeg));
        return mortarElevationDegrees(rangeMeters);
    }

    /** World-space muzzle position and barrel direction matching RoverRenderer's mortar pose. */
    static net.minecraft.world.phys.Vec3[] mortarLaunchPose(
        double ex, double ey, double ez, float yRot, float bbHeight, float modelScale,
        boolean boat, boolean tracked, float bodyPitch, float bodyRoll, boolean dual,
        float playerYaw, float elevDeg) {
        float combatDeck = boat ? -0.08125f : tracked ? 0.034f : -0.02375f;
        float ms = tracked ? 0.82f : 0.75f;
        float moduleY = combatDeck + (dual ? 0.253125f : 0.2375f) * ms;
        float baseYaw = net.minecraft.util.Mth.clamp(
            net.minecraft.util.Mth.wrapDegrees(playerYaw - yRot), -180f, 180f);
        org.joml.Matrix4f m = new org.joml.Matrix4f();
        m.translate(0f, bbHeight / 2f + (boat ? 0.25f : 0f), 0f);
        m.rotateY((float) Math.toRadians(180.0 - yRot));
        m.scale(modelScale);
        if (Math.abs(bodyPitch) > 0.01f) m.rotateX((float) Math.toRadians(bodyPitch));
        if (Math.abs(bodyRoll) > 0.01f) m.rotateZ((float) Math.toRadians(bodyRoll));
        m.translate(-0.06f, moduleY, -0.03f);
        m.rotateY((float) Math.toRadians(-baseYaw));
        m.scale(ms);
        double e = Math.toRadians(elevDeg);
        double sy = Math.sin(e), cz = Math.cos(e);
        double len = 8.80 + 0.16;
        org.joml.Vector3f p = new org.joml.Vector3f(0f,
            (float) ((7.40 + len * sy - 8.0) / 16.0),
            (float) ((8.20 - len * cz - 8.0) / 16.0));
        m.transformPosition(p);
        org.joml.Vector3f d = new org.joml.Vector3f(0f, (float) sy, (float) -cz);
        m.transformDirection(d);
        d.normalize();
        return new net.minecraft.world.phys.Vec3[]{
            new net.minecraft.world.phys.Vec3(ex + p.x, ey + p.y, ez + p.z),
            new net.minecraft.world.phys.Vec3(d.x, d.y, d.z)};
    }

    ItemStack getSlotItem(int index);
    SimpleContainer slotItemContainer(int index);
    SimpleContainer slotInventory(int index);
    default SimpleContainer builtinCargo() { return null; }
    default boolean isMobileChest() { return false; }
    boolean isSlotUnlocked(int index);
    boolean hasOpenableInSlot(int index);
    boolean hasCargoModule();
    boolean hasCombatModule();
    boolean hasMineModule();
    boolean hasAnyModule();

    default int rocketPodCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get())) n++;
        }
        return n;
    }
    default boolean hasRocketModule() { return rocketPodCount() > 0; }
    default int rocketCapacity() { return rocketPodCount() * (isTracked() ? 8 : isBoat() ? 4 : 2); }
    default boolean hasWarheadModule() {
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.component.ModComponents.MODULE_WARHEAD.get())) return true;
        }
        return false;
    }
    int getRocketAmmo();
    void setRocketAmmo(int value);

    default int mineLayerCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_MINE_LAYER.get())) n++;
        }
        return n;
    }
    default int mineRackCount() { return mineLayerCount() * (isTracked() ? 2 : 1); }
    default int mineCapacity() { return mineRackCount() * (isTracked() || isBoat() ? 24 : 12); }
    int getMineApAmmo();
    void setMineApAmmo(int value);
    int getMineAtAmmo();
    void setMineAtAmmo(int value);
    default int mineAmmo() { return getMineApAmmo() + getMineAtAmmo() * 4; }
    void loadMines(ServerPlayer player, ItemStack held);
    void dropMine(ServerPlayer player);
    boolean isRemotePilot(ServerPlayer player);
    default boolean hasDualGunModule() {
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_DUAL_GUN.get())) return true;
        }
        return false;
    }
    default int grenadeLauncherCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_GRENADE_LAUNCHER.get())) n++;
        }
        return n;
    }
    default boolean hasGrenadeLauncherModule() { return grenadeLauncherCount() > 0; }
    default int agsCapacity() { return grenadeLauncherCount() * (isTracked() || isBoat() ? AGS_BELT_PER_MODULE : AGS_BELT_PER_MODULE / 2); }
    int getAgsAmmo();
    void setAgsAmmo(int value);
    default boolean hasHeavyMortarModule() {
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_MORTAR.get())) return true;
        }
        return false;
    }
    default boolean hasMortar82Module() {
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_MORTAR_82.get())) return true;
        }
        return false;
    }
    default boolean hasMortarModule() {
        return hasHeavyMortarModule() || hasMortar82Module();
    }
    default boolean isCourierBody() { return !isTracked() && !isBoat(); }
    default int mortarMinRangeMeters() { return hasHeavyMortarModule() ? (int) MORTAR_MIN_RANGE : 32; }
    default int mortarMaxRangeMeters() { return hasHeavyMortarModule() ? (int) MORTAR_MAX_RANGE : 160; }
    default int clampMortarRangeForType(int meters) {
        return Math.max(mortarMinRangeMeters(), Math.min(mortarMaxRangeMeters(), meters));
    }
    default int droneLauncherCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.droneage.item.ModItems.MODULE_DRONE_LAUNCHER.get())) n++;
        }
        return n;
    }
    default boolean hasDroneLauncherModule() { return droneLauncherCount() > 0; }
    default int droneCapacity() { return droneLauncherCount() * (isTracked() || isBoat() ? 4 : 2); }
    int getDroneLauncherAmmo();
    void setDroneLauncherAmmo(int value);
    void loadDroneLauncher(ServerPlayer player, ItemStack held);
    int getActiveGunIndex();
    void setActiveGunIndex(int value);
    void switchActiveGun(ServerPlayer player);
    default int getWeaponReloadTicks() { return 0; }
    int getMortarRange();
    void setMortarRange(int meters);


    org.restor.droneage.warhead.WarheadType getWarhead();
    void setWarhead(org.restor.droneage.warhead.WarheadType type);
    float warheadCapacityKg();
    void loadRockets(ServerPlayer player, ItemStack held);
    void fireRocket(ServerPlayer player);
    void selfDestructWarhead(ServerPlayer actor);
    void openChestMenu(ServerPlayer player, int index);
    void openCargoMenu(ServerPlayer player);
    ItemStack dropItemStack();

    default int findCompatibleAmmoSlot(ItemStack weapon) {
        for (int i = SLOT_AMMO; i <= SLOT_AMMO_END; i++) {
            ItemStack stack = slotItemContainer(i).getItem(0);
            if (!stack.isEmpty() && org.restor.droneage.combat.WeaponSupport.isCompatibleAmmo(weapon, stack)) return i;
        }
        return -1;
    }

    FirmwareType firmware();
    DroneMode getAutoMode();
    boolean isAutonomous();
    void cycleMode(Player player);

    float getSpeed();
    float getSteer();
    float getBodyPitch();
    float getBodyRoll();
    default float getBodyPitch(float partialTick) { return getBodyPitch(); }
    default float getBodyRoll(float partialTick) { return getBodyRoll(); }
    float getCamYaw();
    float getCamPitch();
    float getWheelSpinDegrees(float partialTick);
    float getLeftWheelSpinDegrees(float partialTick);
    float getRightWheelSpinDegrees(float partialTick);
    float maxForwardSpeed();
    float maxReverseSpeed();
    float acceleration();
    float turnRate();
    float trackHalf();
    float modelScale();
    boolean isBoat();
    boolean isTracked();
}
