package org.restor.droneage.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.agriculture.CropType;
import org.restor.droneage.assembly.ComponentCondition;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.ModularDroneEntity;
import org.restor.droneage.block.ModBlocks;
import org.restor.droneage.block.entity.ChargingStationBlockEntity;
import org.restor.droneage.block.entity.DroneDockBlockEntity;
import org.restor.droneage.component.BatteryItem;
import org.restor.droneage.item.BatteryCharge;
import org.restor.droneage.robot.RobotRules;

/**
 * Biped service robot (Phase 5). Sneak-right-click toggles work mode: it walks to the nearest
 * dock/charging/assembly station to repair and battery-swap drones, or finds the nearest field
 * marker to do small manual farm jobs (water, seed, harvest/weed, plant saplings/blocks) and
 * toggle nearby levers. Two hand slots (0 right, 1 left) plus two cargo slots share one carry UI.
 */
public class HumanoidRobotEntity extends RobotUnitEntity {
    private BlockPos serviceTarget;
    private int scanCooldown;
    private int workCycle;

    public HumanoidRobotEntity(EntityType<? extends HumanoidRobotEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.28)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void onSneakInteract(Player player) {
        working = !working;
        following = !working;
        if (working) serviceTarget = null;
        player.displayClientMessage(Component.translatable(
            working ? "msg.droneage.humanoid.working" : "msg.droneage.robot.following"), true);
    }

    @Override
    protected void workTick() {
        if (!(level() instanceof ServerLevel sl)) return;
        if (--scanCooldown <= 0 || serviceTarget == null || !isServiceStation(sl, serviceTarget)) {
            scanCooldown = 40;
            serviceTarget = findServiceStation(sl);
        }
        if (serviceTarget != null) {
            if (!RobotRules.inReach(getX() - (serviceTarget.getX() + 0.5),
                getY() - serviceTarget.getY(), getZ() - (serviceTarget.getZ() + 0.5),
                RobotRules.SERVICE_REACH)) {
                getNavigation().moveTo(serviceTarget.getX() + 0.5, serviceTarget.getY(),
                    serviceTarget.getZ() + 0.5, 1.0);
            } else {
                getNavigation().stop();
                if (aiCooldown % 20 == 0) serveStation(sl, serviceTarget);
            }
            return;
        }
        BlockPos field = findFieldMarker(sl);
        if (field != null) {
            if (!RobotRules.inReach(getX() - (field.getX() + 0.5), getY() - field.getY(),
                getZ() - (field.getZ() + 0.5), RobotRules.SERVICE_REACH)) {
                getNavigation().moveTo(field.getX() + 0.5, field.getY(), field.getZ() + 0.5, 1.0);
            } else {
                getNavigation().stop();
                if (aiCooldown % 20 == 0) manualFarm(sl);
            }
        }
    }

    private boolean isServiceStation(ServerLevel level, BlockPos pos) {
        var block = level.getBlockState(pos).getBlock();
        return block == ModBlocks.CHARGING_STATION.get() || block == ModBlocks.DRONE_DOCK.get()
            || block == ModBlocks.ASSEMBLY_STATION.get();
    }

    private BlockPos findServiceStation(ServerLevel level) {
        BlockPos origin = blockPosition();
        int r = (int) RobotRules.STATION_SCAN_RADIUS;
        BlockPos best = null;
        double bestSqr = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -4, -r), origin.offset(r, 4, r))) {
            if (!isServiceStation(level, pos)) continue;
            double d = pos.distSqr(origin);
            if (d < bestSqr) {
                bestSqr = d;
                best = pos.immutable();
            }
        }
        return best;
    }

    private BlockPos findFieldMarker(ServerLevel level) {
        BlockPos origin = blockPosition();
        int r = 16;
        BlockPos best = null;
        double bestSqr = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-r, -4, -r), origin.offset(r, 4, r))) {
            if (level.getBlockState(pos).getBlock() != ModBlocks.FIELD_MARKER.get()) continue;
            double d = pos.distSqr(origin);
            if (d < bestSqr) {
                bestSqr = d;
                best = pos.immutable();
            }
        }
        return best;
    }

    private void serveStation(ServerLevel level, BlockPos pos) {
        var be = level.getBlockEntity(pos);
        if (!(be instanceof ChargingStationBlockEntity) && !(be instanceof DroneDockBlockEntity)) return;
        ModularDroneEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ModularDroneEntity drone : level.getEntitiesOfClass(ModularDroneEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(6.0, 3.0, 6.0), ModularDroneEntity::isAlive)) {
            double d = drone.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
            if (d < best) {
                best = d;
                nearest = drone;
            }
        }
        if (nearest == null) return;
        DroneAssembly assembly = nearest.getAssembly();
        DroneAssembly.RepairTarget repair = assembly.repairTarget();
        boolean changed = false;
        if (repair != null) {
            ComponentCondition.repair(repair.stack(), (int) RobotRules.HUMAN_REPAIR_AMOUNT);
            changed = true;
        }
        // Swap a charged pack from either hand into a depleted modular drone.
        for (int slot = 0; slot < 2; slot++) {
            ItemStack pack = inventory.getItem(slot);
            if (!(pack.getItem() instanceof BatteryItem) || pack.isEmpty()) continue;
            float packCharge = BatteryCharge.get(pack);
            if (!RobotRules.canSwapBattery(nearest.batteryCharge(), packCharge)) continue;
            ItemStack oldPack = assembly.battery.copy();
            if (oldPack.isEmpty()) continue;
            float oldCharge = Math.max(0f, Math.min(1f, nearest.batteryCharge()));
            BatteryCharge.set(oldPack, oldCharge);
            ItemStack replacement = pack.copyWithCount(1);
            pack.shrink(1);
            if (pack.isEmpty()) inventory.setItem(slot, ItemStack.EMPTY);
            assembly.battery = replacement;
            nearest.setAssembly(assembly);
            if (nearest.battery != null) nearest.battery.setChargeFraction(packCharge);
            if (inventory.getItem(slot).isEmpty()) inventory.setItem(slot, oldPack);
            else if (!inventory.canAddItem(oldPack)) {
                Containers.dropItemStack(level, nearest.getX(), nearest.getY() + 0.5, nearest.getZ(), oldPack);
            } else {
                inventory.addItem(oldPack);
            }
            changed = false; // assembly already synced with the swap
            break;
        }
        if (changed) {
            nearest.setAssembly(assembly);
        }
    }

    private void manualFarm(ServerLevel level) {
        workCycle++;
        ItemStack hand = inventory.getItem(0);
        if (hand.is(Items.WATER_BUCKET)) {
            int done = 0;
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-4, -1, -4), blockPosition().offset(4, 1, 4))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof FarmBlock && state.getValue(FarmBlock.MOISTURE) < 7) {
                    level.setBlock(pos, state.setValue(FarmBlock.MOISTURE, 7), 3);
                    if (++done >= 4) break;
                }
            }
            if (done > 0) {
                inventory.setItem(0, new ItemStack(Items.BUCKET));
                inventory.setChanged();
            }
            return;
        }
        CropType seed = CropType.bySeed(hand);
        if (seed != null) {
            int done = 0;
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-4, -1, -4), blockPosition().offset(4, 1, 4))) {
                BlockState below = level.getBlockState(pos.below());
                if (below.getBlock() instanceof FarmBlock && level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, seed.defaultState(), 3);
                    hand.shrink(1);
                    if (++done >= 3) break;
                }
            }
            if (done > 0) inventory.setChanged();
            return;
        }
        if (hand.getItem() instanceof BlockItem bi && !hand.isEmpty()) {
            // Place the held block (sapling, torch, building block) on the block in front.
            Direction facing = getDirection();
            BlockPos target = blockPosition().relative(facing);
            if (level.getBlockState(target).isAir()
                && level.getBlockState(target.below()).isSolidRender(level, target.below())) {
                var state = bi.getBlock().defaultBlockState();
                if (state.canSurvive(level, target)) {
                    level.setBlock(target, state, 3);
                    hand.shrink(1);
                    if (hand.isEmpty()) inventory.setItem(0, ItemStack.EMPTY);
                    inventory.setChanged();
                }
            }
            return;
        }
        if (hand.isEmpty()) {
            int done = 0;
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-4, -1, -4), blockPosition().offset(4, 1, 4))) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                    net.minecraft.world.level.block.Block.dropResources(state, level, pos, null, null, ItemStack.EMPTY);
                    level.setBlock(pos, state.setValue(CropBlock.AGE, 0), 3);
                    if (++done >= 3) break;
                } else if (workCycle % 3 == 0 && (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)
                    || state.is(Blocks.FERN) || state.is(Blocks.DEAD_BUSH))) {
                    level.destroyBlock(pos, false);
                    if (++done >= 3) break;
                }
            }
            if (done == 0) toggleNearbyLever(level);
        }
    }

    private void toggleNearbyLever(ServerLevel level) {
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-2, -1, -2), blockPosition().offset(2, 1, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LeverBlock) {
                level.setBlock(pos, state.cycle(LeverBlock.POWERED), 3);
                return;
            }
        }
    }
}
