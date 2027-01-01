package org.restor.droneage.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.restor.droneage.assembly.ModularPlaneEntity;
import org.restor.droneage.assembly.ModularPlaneItem;
import org.restor.droneage.item.DroneBoatItem;
import org.restor.droneage.item.DroneItem;
import org.restor.droneage.item.ModItems;
import org.restor.droneage.item.PlaneItem;
import org.restor.droneage.item.RoverItem;

/**
 * Shared implementation for the five craft transport interfaces (FPV, small plane, large
 * plane, rover, boat). Carriers only expose their cargo containers; matching, spawning and
 * shrinking the deployed stack happen here.
 */
public final class CraftTransport {
    private CraftTransport() {}

    public enum CraftType {
        FPV_DRONE,
        SMALL_PLANE,
        LARGE_PLANE,
        ROVER,
        BOAT
    }

    public static boolean matches(ItemStack stack, CraftType type) {
        if (stack == null || stack.isEmpty()) return false;
        return switch (type) {
            case FPV_DRONE -> stack.getItem() instanceof DroneItem;
            case SMALL_PLANE -> isSmallPlane(stack);
            case LARGE_PLANE -> isLargePlane(stack);
            case ROVER -> stack.getItem() instanceof RoverItem;
            case BOAT -> stack.getItem() instanceof DroneBoatItem;
        };
    }

    public static boolean isCraft(ItemStack stack) {
        for (CraftType t : CraftType.values()) if (matches(stack, t)) return true;
        return false;
    }

    public static boolean isSmallPlane(ItemStack stack) {
        if (isLargePlane(stack)) return false;
        return stack.getItem() instanceof PlaneItem || stack.getItem() instanceof ModularPlaneItem;
    }

    public static boolean isLargePlane(ItemStack stack) {
        return stack.is(ModItems.PLANE_CARGO.get()) || stack.is(ModItems.PLANE_CARRIER.get());
    }

    public static boolean has(Container[] containers, CraftType type) {
        if (containers == null) return false;
        for (Container c : containers) {
            if (c == null) continue;
            for (int i = 0; i < c.getContainerSize(); i++) {
                if (matches(c.getItem(i), type)) return true;
            }
        }
        return false;
    }

    public static void deploy(Object carrier, ServerPlayer player, CraftType type, Container[] containers) {
        if (!(carrier instanceof Entity self)) return;
        if (self.level().isClientSide() || !(self.level() instanceof ServerLevel sl)) return;
        if (!canDeploy(Object.class.cast(carrier), player)) return;

        for (Container c : containers) {
            if (c == null) continue;
            for (int i = 0; i < c.getContainerSize(); i++) {
                ItemStack stack = c.getItem(i);
                if (!matches(stack, type)) continue;
                Vec3 at = deploymentPoint(self, type);
                Vec3 velocity = self.getDeltaMovement().scale(self instanceof PlaneEntity ? 0.6 : 0.4);
                Entity spawned = spawn(sl, player, stack.copy(), at, self.getYRot(), velocity, type);
                if (spawned == null) return;
                ItemStack rest = stack.copy();
                rest.shrink(1);
                c.setItem(i, rest.isEmpty() ? ItemStack.EMPTY : rest);
                c.setChanged();
                player.displayClientMessage(Component.translatable("msg.droneage.craft_deployed"), true);
                return;
            }
        }
        player.displayClientMessage(Component.translatable("msg.droneage.no_drone"), true);
    }

    /** Calls the shared canDeployCraft hook implemented by every transport interface. */
    private static boolean canDeploy(Object carrier, ServerPlayer player) {
        if (carrier instanceof FpvDroneCarrier c) return c.canDeployCraft(player);
        if (carrier instanceof SmallPlaneCarrier c) return c.canDeployCraft(player);
        if (carrier instanceof LargePlaneCarrier c) return c.canDeployCraft(player);
        if (carrier instanceof RoverCarrier c) return c.canDeployCraft(player);
        if (carrier instanceof BoatCarrier c) return c.canDeployCraft(player);
        return false;
    }

    public static Vec3 deploymentPoint(Entity self, CraftType type) {
        if (self instanceof PlaneEntity) {
            return self.position().subtract(0.0, 1.5, 0.0);
        }
        double yawRad = Math.toRadians(self.getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double bx = self.getX() - fx * 1.9, bz = self.getZ() - fz * 1.9;
        BlockPos bp = BlockPos.containing(bx, self.getY(), bz);
        boolean water = self.level().getFluidState(bp).is(FluidTags.WATER)
            || self.level().getFluidState(bp.below()).is(FluidTags.WATER);
        if (type == CraftType.BOAT && water) {
            return new Vec3(bx, self.getY() + 0.2, bz);
        }
        Vec3 from = new Vec3(bx, self.getY() + 0.8, bz);
        Vec3 to = new Vec3(bx, self.getY() - 2.5, bz);
        BlockHitResult hit = self.level().clip(new ClipContext(from, to,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, self));
        return hit.getType() == HitResult.Type.BLOCK
            ? hit.getLocation().add(0.0, 0.08, 0.0)
            : new Vec3(bx, self.getY() + 0.25, bz);
    }

    @Nullable
    public static Entity spawn(ServerLevel level, ServerPlayer player, ItemStack stack,
                               Vec3 pos, float yRot, Vec3 velocity, CraftType type) {
        Entity spawned = null;
        if (type == CraftType.FPV_DRONE && stack.getItem() instanceof DroneItem item) {
            spawned = item.spawn(level, pos, yRot, stack, player);
        } else if (type == CraftType.SMALL_PLANE || type == CraftType.LARGE_PLANE) {
            if (stack.getItem() instanceof ModularPlaneItem) {
                spawned = ModularPlaneItem.spawn(level, stack, pos, yRot);
            } else if (stack.getItem() instanceof PlaneItem item) {
                spawned = item.spawn(level, pos, yRot);
            }
        } else if (type == CraftType.ROVER && stack.getItem() instanceof RoverItem item) {
            spawned = item.spawn(level, pos, yRot);
        } else if (type == CraftType.BOAT && stack.getItem() instanceof DroneBoatItem item) {
            spawned = item.spawn(level, pos, yRot);
        }
        if (spawned != null && velocity != null && velocity.lengthSqr() > 1.0e-6) {
            spawned.setDeltaMovement(velocity);
        }
        return spawned;
    }
}
