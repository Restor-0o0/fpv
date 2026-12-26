package org.restor.fpv.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.Container;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Helpers for picking up, carrying, dropping and returning drone cargo containers. */
public final class CargoCarry {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fpv-cargo");
    private CargoCarry() {}

    public static CarriedCargoEntity findCarried(Player player) {
        if (player == null) return null;
        for (Entity e : player.getPassengers()) {
            if (e instanceof CarriedCargoEntity cargo) return cargo;
        }
        return null;
    }

    public static void syncCarried(CarriedCargoEntity cargo, Player player) {
        if (cargo.level().isClientSide()) return;
        cargo.setNoGravity(true);
        cargo.noPhysics = true;
    }

    public static boolean takeFromRover(RoverUnit rover, int index, ServerPlayer player) {
        if (!(rover instanceof Entity craft) || player == null) return false;
        if (findCarried(player) != null) {
            player.displayClientMessage(Component.translatable("msg.fpv.cargo_hands_full"), true);
            return false;
        }
        if (!rover.hasOpenableInSlot(index) || player.distanceToSqr(craft) > 100.0) return false;
        if (!(craft.level() instanceof ServerLevel sl)) return false;
        ItemStack stack = rover.slotItemContainer(index).getItem(0).copy();
        if (stack.isEmpty()) return false;
        SimpleContainer source = rover.slotInventory(index);
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < source.getContainerSize(); i++) items.add(source.getItem(i).copy());
        // Empty the inventory first so the slot listener does not spill the contents on the floor.
        source.clearContent();
        rover.slotItemContainer(index).clearContent();
        CarriedCargoEntity cargo = ModEntities.CARRIED_CARGO.get().create(sl, EntitySpawnReason.EVENT);
        if (cargo == null) return false;
        cargo.setPos(craft.getX(), craft.getY() + craft.getBbHeight() * 0.6, craft.getZ());
        cargo.setContainer(stack, items);
        sl.addFreshEntity(cargo);
        cargo.startRiding(player, true, false);
        cargo.setNoGravity(true);
        cargo.noPhysics = true;
        return true;
    }

    public static boolean putIntoRover(RoverUnit rover, CarriedCargoEntity cargo, ServerPlayer player) {
        if (!(rover instanceof Entity craft) || cargo == null || cargo.isRemoved()) return false;
        if (craft.level().isClientSide()) return false;
        ItemStack stack = cargo.getContainerItem().copy();
        if (stack.isEmpty()) return false;
        for (int index = RoverUnit.SLOT_CARGO_0; index <= RoverUnit.SLOT_CARGO_1; index++) {
            if (!rover.isSlotUnlocked(index)) continue;
            if (!rover.slotItemContainer(index).getItem(0).isEmpty()) continue;
            SimpleContainer target = rover.slotInventory(index);
            target.clearContent();
            rover.slotItemContainer(index).setItem(0, stack.copy());
            for (int i = 0; i < Math.min(target.getContainerSize(), cargo.container().getContainerSize()); i++) {
                target.setItem(i, cargo.container().getItem(i).copy());
            }
            target.setChanged();
            cargo.removeSlowdown();
            cargo.stopRiding();
            cargo.discard();
            return true;
        }
        if (player != null) {
            player.displayClientMessage(Component.translatable("msg.fpv.cargo_no_space"), true);
        }
        return false;
    }

    public static boolean placeBlock(ServerPlayer player, CarriedCargoEntity cargo) {
        if (player == null || cargo == null || cargo.getVehicle() != player) return false;
        ItemStack stack = cargo.getContainerItem();
        if (!(stack.getItem() instanceof BlockItem bi)) {
            player.displayClientMessage(Component.translatable("msg.fpv.cargo_cannot_place"), true);
            return false;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0f);
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(view.scale(5.0)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) return false;
        BlockPos placePos = hit.getBlockPos().relative(hit.getDirection());
        if (!player.level().isInWorldBounds(placePos)) return false;
        BlockState existing = player.level().getBlockState(placePos);
        if (!existing.canBeReplaced()) return false;
        if (!player.level().mayInteract(player, placePos)) return false;
        BlockState state = bi.getBlock().defaultBlockState();
        if (!state.canSurvive(player.level(), placePos)) return false;
        CompoundTag saved = cargo.getBlockEntityTag();
        if (!player.level().setBlock(placePos, state, 3)) return false;
        BlockEntity be = player.level().getBlockEntity(placePos);
        if (saved != null && be != null) {
            be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                player.level().registryAccess(), saved));
            be.setChanged();
            player.level().sendBlockUpdated(placePos, state, state, 3);
        } else if (be instanceof Container container) {
            int n = Math.min(container.getContainerSize(), cargo.container().getContainerSize());
            for (int i = 0; i < n; i++) container.setItem(i, cargo.container().getItem(i).copy());
            container.setChanged();
        }
        player.level().playSound(null, placePos, state.getSoundType().getPlaceSound(),
            net.minecraft.sounds.SoundSource.BLOCKS, 1.0f, 1.0f);
        cargo.removeSlowdown();
        cargo.stopRiding();
        cargo.discard();
        return true;
    }

    /** Any block entity exposing item or fluid storage, vanilla or modded. */
    public static boolean hasStorage(net.minecraft.world.level.Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return false;
        if (be instanceof Container) return true;
        try {
            Object items = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null);
            if (hasAnySlot(items)) return true;
            Object fluids = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, pos, null);
            if (hasAnySlot(fluids)) return true;
        } catch (Throwable ignored) {}
        return false;
    }

    private static int handlerSize(Object handler) {
        if (handler == null) return 0;
        try { return ((Number) handler.getClass().getMethod("getSlots").invoke(handler)).intValue(); }
        catch (Throwable ignored) {}
        try { return ((Number) handler.getClass().getMethod("size").invoke(handler)).intValue(); }
        catch (Throwable ignored) { return 0; }
    }

    private static boolean hasAnySlot(Object handler) {
        return handlerSize(handler) > 0;
    }

    private static double storageFill(net.minecraft.world.level.Level level, BlockPos pos) {
        double total = 0.0;
        int parts = 0;
        try {
            Object items = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Item.BLOCK, pos, null);
            int slots = handlerSize(items);
            if (slots > 0) {
                double filled = 0.0;
                try {
                    var getStack = items.getClass().getMethod("getStackInSlot", int.class);
                    for (int i = 0; i < slots; i++) {
                        ItemStack s = (ItemStack) getStack.invoke(items, i);
                        if (s != null && !s.isEmpty()) filled += Math.min(1.0, s.getCount() / (double) Math.max(1, s.getMaxStackSize()));
                    }
                } catch (Throwable ignored) {
                    try {
                        var getAmount = items.getClass().getMethod("getAmountAsLong", int.class);
                        for (int i = 0; i < slots; i++) {
                            long amt = ((Number) getAmount.invoke(items, i)).longValue();
                            if (amt > 0) filled += 1.0;
                        }
                    } catch (Throwable ignored2) {}
                }
                total += Math.min(1.0, filled / slots);
                parts++;
            }
        } catch (Throwable ignored) {}
        try {
            Object fluids = level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.Fluid.BLOCK, pos, null);
            int tanks = handlerSize(fluids);
            if (tanks > 0) {
                double filled = 0.0;
                long capacity = 0;
                try {
                    var getTanks = fluids.getClass().getMethod("getTanks");
                    var getFluid = fluids.getClass().getMethod("getFluidInTank", int.class);
                    var getCap = fluids.getClass().getMethod("getTankCapacity", int.class);
                    int n = ((Number) getTanks.invoke(fluids)).intValue();
                    for (int i = 0; i < n; i++) {
                        Object fluid = getFluid.invoke(fluids, i);
                        long amt = 0;
                        try { amt = ((Number) fluid.getClass().getMethod("getAmount").invoke(fluid)).longValue(); }
                        catch (Throwable ignored) {}
                        long cap = ((Number) getCap.invoke(fluids, i)).longValue();
                        filled += amt;
                        capacity += cap;
                    }
                } catch (Throwable ignored) {
                    try {
                        var getAmount = fluids.getClass().getMethod("getAmountAsLong", int.class);
                        for (int i = 0; i < tanks; i++) filled += ((Number) getAmount.invoke(fluids, i)).longValue();
                        capacity = tanks * 16000L;
                    } catch (Throwable ignored2) {}
                }
                if (capacity > 0) {
                    total += Math.max(0.0, Math.min(1.0, filled / (double) capacity));
                    parts++;
                }
            }
        } catch (Throwable ignored) {}
        return parts == 0 ? 0.0 : total / parts;
    }

    public static boolean takeBlockContainer(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (findCarried(player) != null) {
            player.displayClientMessage(Component.translatable("msg.fpv.cargo_hands_full"), true);
            return false;
        }
        if (!hasStorage(level, pos)) {
            LOG.info("[FPV-CARGO] take rejected: no storage at pos={} be={}", pos,
                level.getBlockEntity(pos) == null ? "null" : level.getBlockEntity(pos).getClass().getName());
            return false;
        }
        if (!level.mayInteract(player, pos)) return false;
        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (be == null) return false;
        if (state.getBlock() instanceof ChestBlock) {
            for (net.minecraft.core.Direction dir : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(dir)).getBlock() == state.getBlock()) {
                    player.displayClientMessage(Component.translatable("msg.fpv.cargo_double_chest"), true);
                    return false;
                }
            }
        }
        ItemStack display = new ItemStack(state.getBlock().asItem());
        LOG.info("[FPV-CARGO] take pos={} block={} be={} display={}", pos, state.getBlock(), be.getClass().getName(), display);
        CompoundTag snapshot = be.saveWithFullMetadata(level.registryAccess());
        double fill = storageFill(level, pos);
        level.removeBlock(pos, false);
        CarriedCargoEntity cargo = ModEntities.CARRIED_CARGO.get().create(level, EntitySpawnReason.EVENT);
        if (cargo == null) return false;
        cargo.setPos(player.getX(), player.getY() + 0.5, player.getZ());
        cargo.setBlockSnapshot(display, snapshot, fill);
        level.addFreshEntity(cargo);
        cargo.startRiding(player, true, false);
        cargo.setNoGravity(true);
        cargo.noPhysics = true;
        return true;
    }

    public static boolean tryPickupCraft(Player player, net.minecraft.world.InteractionHand hand, Entity craft) {
        ItemStack held = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || !held.isEmpty()) return false;
        if (!(craft instanceof DroneCraft) && !(craft instanceof PlaneEntity)) return false;
        if (player.level().isClientSide()) return true;
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) pickupCraft(sp, craft);
        return true;
    }

    public static boolean pickupCraft(net.minecraft.server.level.ServerPlayer sp, Entity craft) {
        if (!(craft instanceof org.restor.fpv.entity.DroneCraft) && !(craft instanceof org.restor.fpv.entity.PlaneEntity)) return false;
        if (sp.level().isClientSide()) return false;
        if (findCarried(sp) != null) {
            sp.displayClientMessage(Component.translatable("msg.fpv.cargo_hands_full"), true);
            return true;
        }
        if (!craft.getPassengers().isEmpty()) return true;
        if (!(craft.level() instanceof ServerLevel sl)) return true;
        net.minecraft.nbt.CompoundTag tag;
        net.minecraft.world.level.storage.TagValueOutput out = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, sl.registryAccess());
        craft.saveWithoutId(out);
        tag = out.buildResult();
        tag.putString("id", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(craft.getType()).toString());
        ItemStack display;
        if (craft instanceof DroneEntity d) display = d.toItemStack();
        else if (craft instanceof RoverUnit r) display = r.dropItemStack();
        else if (craft instanceof PlaneEntity p) display = new ItemStack(p.getModelItem());
        else display = new ItemStack(net.minecraft.world.item.Items.CHEST);
        double fill = craft instanceof RoverUnit ? 0.45 : 0.35;
        craft.ejectPassengers();
        craft.discard();
        CarriedCargoEntity cargo = ModEntities.CARRIED_CARGO.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (cargo == null) return true;
        cargo.setPos(sp.getX(), sp.getY() + 0.5, sp.getZ());
        cargo.setCraftSnapshot(display, tag, fill);
        sl.addFreshEntity(cargo);
        cargo.startRiding(sp, true, false);
        cargo.setNoGravity(true);
        cargo.noPhysics = true;
        LOG.info("[FPV-CARGO] craft picked up type={} display={}", craft.getType(), display);
        return true;
    }

    public static void drop(ServerPlayer player, CarriedCargoEntity cargo) {
        if (player == null || cargo == null || cargo.getVehicle() != player) return;
        cargo.removeSlowdown();
        cargo.stopRiding();
        Vec3 view = player.getViewVector(1.0f);
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(view.scale(1.8));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 target;
        if (hit.getType() != HitResult.Type.MISS) {
            target = hit.getLocation().add(hit.getDirection().getUnitVec3().scale(0.35));
        } else {
            target = new Vec3(player.getX() + view.x * 1.35, player.getY() + 0.35,
                player.getZ() + view.z * 1.35);
        }
        cargo.setPos(target.x, target.y, target.z);
        if (cargo.getCarriedEntityTag() != null) {
            net.minecraft.nbt.CompoundTag tag = cargo.getCarriedEntityTag();
            Entity restored = null;
            restored = net.minecraft.world.entity.EntityType.create(
                net.minecraft.world.level.storage.TagValueInput.create(
                    net.minecraft.util.ProblemReporter.DISCARDING, player.level().registryAccess(), tag),
                player.level(), net.minecraft.world.entity.EntitySpawnReason.EVENT).orElse(null);
            if (restored != null) {
                restored.setPos(target.x, target.y, target.z);
                player.level().addFreshEntity(restored);
                cargo.discard();
                LOG.info("[FPV-CARGO] craft restored type={}", restored.getType());
                return;
            }
        }
        cargo.setDeltaMovement(view.x * 0.22, 0.10, view.z * 0.22);
        cargo.setYRot(player.getYRot());
        cargo.setXRot(0f);
        cargo.noPhysics = false;
        cargo.setNoGravity(false);
        cargo.setOnGround(false);
    }
}

