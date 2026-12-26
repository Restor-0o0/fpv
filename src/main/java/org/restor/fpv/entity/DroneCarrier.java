package org.restor.fpv.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.restor.fpv.item.DroneItem;

/** A vehicle that can carry and leave FPV drones behind it. */
public interface DroneCarrier {
    boolean canDeployDrone(ServerPlayer player);
    boolean hasDeployableDrone();
    void deployDrone(ServerPlayer player);

    static boolean isDroneStack(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof DroneItem;
    }

    @Nullable
    static DroneEntity spawnDrone(ServerLevel level, ServerPlayer player, ItemStack stack,
                                  Vec3 pos, float yRot, Vec3 velocity) {
        if (!(stack.getItem() instanceof DroneItem item)) return null;
        DroneEntity drone = item.spawn(level, pos, yRot, stack.copy(), player);
        if (drone != null && velocity != null && velocity.lengthSqr() > 1.0e-6) {
            drone.setDeltaMovement(velocity);
        }
        return drone;
    }
}
