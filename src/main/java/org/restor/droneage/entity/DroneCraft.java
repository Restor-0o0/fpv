package org.restor.droneage.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

/**
 * Shared contract for every player-buildable craft (FPV drones, planes, rovers and the water
 * drone). Common cross-cutting behaviour such as ownership and being pushed by a walking player
 * lives here so new craft types only need to implement a couple of hooks.
 */
public interface DroneCraft {
    default boolean isAutonomousCraft() {
        return false;
    }

    default UUID getDroneOwnerId() {
        return null;
    }

    default void claimDroneOwner(Player player) {
    }

    /** Whether a walking player may shove this craft out of the way. */
    default boolean acceptsPlayerPush() {
        return true;
    }

    default double playerPushForce() {
        return 0.05D;
    }

    /** Apply a horizontal shove to this craft. Called server-side only. */
    default void applyPlayerPush(double dx, double dz) {
        if (this instanceof Entity self) self.push(dx, 0.0D, dz);
    }

    /**
     * Called from Entity#push(Entity). When the pusher is a player, only the craft moves:
     * the player does not get knocked back by touching a parked drone.
     *
     * @return true when the push was handled here and super.push should not also run.
     */
    static boolean handleEntityPush(Entity self, Entity pusher) {
        if (!(self instanceof DroneCraft craft) || !(pusher instanceof Player player)) return false;
        if (!craft.acceptsPlayerPush() || self.isPassengerOfSameVehicle(player)) return true;
        if (player.isSpectator()) return true;
        if (self.level().isClientSide()) return true;
        if (!(self.level() instanceof ServerLevel)) return true;

        double dx = self.getX() - player.getX();
        double dz = self.getZ() - player.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0e-4D) {
            float yaw = (float) Math.toRadians(player.getYRot());
            dx = -Mth.sin(yaw);
            dz = Mth.cos(yaw);
            len = 1.0D;
        }
        double force = craft.playerPushForce();
        craft.applyPlayerPush(dx / len * force, dz / len * force);
        return true;
    }
}
