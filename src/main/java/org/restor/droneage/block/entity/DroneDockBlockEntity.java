package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.ModularDroneEntity;
import org.restor.droneage.block.DroneDockBlock;
import org.restor.droneage.component.BatteryItem;
import org.restor.droneage.energy.EnergyBuffer;
import org.restor.droneage.energy.SolarEnergy;
import org.restor.droneage.energy.SolarEnergyReceiver;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.item.BatteryCharge;
import org.restor.droneage.menu.ChargingStationMenu;

/**
 * Dock block entity. It does the same loose-pack charging as the charging station, plus a
 * service pad for drones: recharges/repairs them and swaps a nearly empty modular pack for a
 * charged pack from its inventory.
 */
public class DroneDockBlockEntity extends BlockEntity implements Container, MenuProvider, SolarEnergyReceiver {
    public static final int SLOTS = 6;
    private static final float ITEM_RATE = 1f / 450f;
    private static final float PAD_RATE = 0.03f;
    private static final double PAD_RADIUS = 4.0;
    public static final float SWAP_THRESHOLD = 0.25f;
    public static final float SWAP_MIN_CHARGE = 0.8f;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final EnergyBuffer energy = new EnergyBuffer(8_000);
    private int padCooldown;

    public DroneDockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DRONE_DOCK.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DroneDockBlockEntity be) {
        be.tick(level, pos, state);
    }

    private void tick(Level level, BlockPos pos, BlockState state) {
        boolean working = false;

        boolean anyItem = false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && BatteryCharge.isChargeable(stack) && BatteryCharge.get(stack) < 0.999f) {
                anyItem = true;
                break;
            }
        }
        boolean boosted = anyItem && energy.stored() > 0 && energy.tryConsume(1);
        float rate = ITEM_RATE * SolarEnergy.boostMultiplier(boosted);
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            if (BatteryCharge.add(stack, rate * stack.getCount())) working = true;
        }

        if (++padCooldown >= 20) {
            padCooldown = 0;
            AABB box = new AABB(pos).inflate(PAD_RADIUS, 2.5, PAD_RADIUS);
            boolean anyDroneWork = false;
            for (DroneEntity drone : level.getEntitiesOfClass(DroneEntity.class, box, DroneEntity::isAlive)) {
                boolean needsWear = drone instanceof ModularDroneEntity md
                    && md.getAssembly() != null && md.getAssembly().repairTarget() != null;
                if ((drone.battery != null && drone.battery.getPercentRemaining() < 0.999f)
                    || needsWear
                    || (drone instanceof ModularDroneEntity md2 && md2.batteryCharge() < SWAP_THRESHOLD)) {
                    anyDroneWork = true;
                    break;
                }
            }
            boolean padBoost = anyDroneWork && energy.stored() > 0 && energy.tryConsume(4);
            float padRate = PAD_RATE * SolarEnergy.boostMultiplier(padBoost);
            for (DroneEntity drone : level.getEntitiesOfClass(DroneEntity.class, box, DroneEntity::isAlive)) {
                boolean changed = false;
                if (drone instanceof ModularDroneEntity modular
                    && modular.batteryCharge() < SWAP_THRESHOLD && swapBattery(modular)) {
                    changed = true;
                }
                if (drone.battery != null && drone.battery.getPercentRemaining() < 0.999f) {
                    drone.battery.charge(padRate);
                    changed = true;
                }
                if (drone instanceof ModularDroneEntity modular && repairAssembly(modular, padBoost ? 25 : 10)) {
                    changed = true;
                }
                if (changed) working = true;
            }
        }

        if (working) setChanged();
        if (state.getValue(DroneDockBlock.ACTIVE) != working) {
            level.setBlock(pos, state.setValue(DroneDockBlock.ACTIVE, working), 3);
            if (working) {
                level.playSound(null, pos, org.restor.droneage.sound.ModSounds.STATION_CHARGE.get(),
                    SoundSource.BLOCKS, 0.25f, 1.5f);
            }
        }
    }

    /** Slowly restores the most worn component of a parked modular build. */
    private boolean repairAssembly(ModularDroneEntity drone, int amount) {
        DroneAssembly assembly = drone.getAssembly();
        if (assembly == null) return false;
        DroneAssembly.RepairTarget target = assembly.repairTarget();
        if (target == null) return false;
        org.restor.droneage.assembly.ComponentCondition.repair(target.stack(), amount);
        drone.setAssembly(assembly);
        setChanged();
        return true;
    }

    /** Tries to put a charged loose pack into a modular drone that is almost out of power. */
    private boolean swapBattery(ModularDroneEntity drone) {
        DroneAssembly assembly = drone.getAssembly();
        if (assembly == null || assembly.battery.isEmpty()) return false;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.get(i);
            if (!(stack.getItem() instanceof BatteryItem)) continue;
            float charge = BatteryCharge.get(stack);
            if (charge < SWAP_MIN_CHARGE) continue;

            ItemStack oldPack = assembly.battery.copy();
            float oldCharge = Math.max(0f, Math.min(1f, drone.batteryCharge()));
            ItemStack replacement = stack.copyWithCount(1);
            stack.shrink(1);
            if (stack.isEmpty()) items.set(i, ItemStack.EMPTY);
            BatteryCharge.set(oldPack, oldCharge);
            int slot = i;
            if (!items.get(slot).isEmpty()) slot = firstEmptySlot();
            if (slot >= 0) items.set(slot, oldPack);
            else if (level != null) {
                net.minecraft.world.Containers.dropItemStack(level,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, oldPack);
            }

            assembly.battery = replacement;
            drone.setAssembly(assembly);
            if (drone.battery != null) drone.battery.setChargeFraction(charge);
            setChanged();
            return true;
        }
        return false;
    }

    private int firstEmptySlot() {
        for (int i = 0; i < SLOTS; i++) if (items.get(i).isEmpty()) return i;
        return -1;
    }

    @Override
    public int receiveSolarEnergy(int amount) {
        int accepted = energy.receive(amount);
        if (accepted > 0) setChanged();
        return accepted;
    }

    @Override
    public int storedSolarEnergy() {
        return energy.stored();
    }

    public int storedEnergy() {
        return energy.stored();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        if (tag.contains("Energy")) energy.load(tag.getCompound("Energy"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.put("Energy", energy.save());
    }

    @Override public int getContainerSize() { return SLOTS; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { return ContainerHelper.removeItem(items, slot, amount); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return BatteryCharge.isChargeable(stack);
    }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
            && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5) <= 64;
    }

    @Override public void clearContent() { items.clear(); }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.droneage.drone_dock");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ChargingStationMenu(id, inv, this);
    }

    public void openFor(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeBlockPos(worldPosition));
    }
}
