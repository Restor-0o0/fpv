package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/** A craft that can transport and deploy land rovers (NRТK). */
public interface RoverCarrier {
    Container[] carrierContainers();

    boolean canDeployCraft(ServerPlayer player);

    default boolean hasRover() {
        return CraftTransport.has(carrierContainers(), CraftTransport.CraftType.ROVER);
    }

    default void deployRover(ServerPlayer player) {
        CraftTransport.deploy(this, player, CraftTransport.CraftType.ROVER, carrierContainers());
    }
}
