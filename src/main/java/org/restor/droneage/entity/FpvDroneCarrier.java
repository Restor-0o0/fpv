package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/** A craft that can transport and deploy FPV drones (including modular/card-built drones). */
public interface FpvDroneCarrier extends DroneCarrier {
    Container[] carrierContainers();

    boolean canDeployCraft(ServerPlayer player);

    default boolean hasFpvDrone() {
        return CraftTransport.has(carrierContainers(), CraftTransport.CraftType.FPV_DRONE);
    }

    default void deployFpvDrone(ServerPlayer player) {
        CraftTransport.deploy(this, player, CraftTransport.CraftType.FPV_DRONE, carrierContainers());
    }

    @Override
    default boolean canDeployDrone(ServerPlayer player) {
        return canDeployCraft(player);
    }

    @Override
    default boolean hasDeployableDrone() {
        return hasFpvDrone();
    }

    @Override
    default void deployDrone(ServerPlayer player) {
        deployFpvDrone(player);
    }
}
