package org.restor.fpv.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.component.FirmwareType;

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

    float MAX_AIM_YAW = 180f;
    float MAX_AIM_UP = 85f;
    float MAX_AIM_DOWN = 60f;

    ItemStack getSlotItem(int index);
    SimpleContainer slotItemContainer(int index);
    SimpleContainer slotInventory(int index);
    boolean isSlotUnlocked(int index);
    boolean hasOpenableInSlot(int index);
    boolean hasCargoModule();
    boolean hasCombatModule();
    boolean hasMineModule();
    boolean hasAnyModule();

    default int rocketPodCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.fpv.component.ModComponents.MODULE_ROCKET_POD.get())) n++;
        }
        return n;
    }
    default boolean hasRocketModule() { return rocketPodCount() > 0; }
    default int rocketCapacity() { return rocketPodCount() * (isTracked() ? 8 : 4); }
    default boolean hasWarheadModule() {
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.fpv.component.ModComponents.MODULE_WARHEAD.get())) return true;
        }
        return false;
    }
    int getRocketAmmo();
    void setRocketAmmo(int value);

    default int mineLayerCount() {
        int n = 0;
        for (int i = 0; i < 2; i++) {
            if (getSlotItem(i).is(org.restor.fpv.item.ModItems.MODULE_MINE_LAYER.get())) n++;
        }
        return n;
    }
    default int mineRackCount() { return mineLayerCount() * (isTracked() ? 2 : 1); }
    default int mineCapacity() { return mineRackCount() * 24; }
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
            if (getSlotItem(i).is(org.restor.fpv.item.ModItems.MODULE_DUAL_GUN.get())) return true;
        }
        return false;
    }
    int getActiveGunIndex();
    void setActiveGunIndex(int value);
    void switchActiveGun(ServerPlayer player);
    org.restor.fpv.warhead.WarheadType getWarhead();
    void setWarhead(org.restor.fpv.warhead.WarheadType type);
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
            if (!stack.isEmpty() && org.restor.fpv.combat.WeaponSupport.isCompatibleAmmo(weapon, stack)) return i;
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
