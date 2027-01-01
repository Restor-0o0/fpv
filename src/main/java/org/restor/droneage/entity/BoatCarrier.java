package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/** A craft that can transport and deploy the water drone boat. */
public interface BoatCarrier {
    Container[] carrierContainers();

    boolean canDeployCraft(ServerPlayer player);

    default boolean hasBoat() {
        return CraftTransport.has(carrierContainers(), CraftTransport.CraftType.BOAT);
    }

    default void deployBoat(ServerPlayer player) {
        CraftTransport.deploy(this, player, CraftTransport.CraftType.BOAT, carrierContainers());
    }
}
