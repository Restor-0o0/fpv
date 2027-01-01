package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/** A craft that can transport and deploy large transport/mothership aircraft. */
public interface LargePlaneCarrier {
    Container[] carrierContainers();

    boolean canDeployCraft(ServerPlayer player);

    default boolean hasLargePlane() {
        return CraftTransport.has(carrierContainers(), CraftTransport.CraftType.LARGE_PLANE);
    }

    default void deployLargePlane(ServerPlayer player) {
        CraftTransport.deploy(this, player, CraftTransport.CraftType.LARGE_PLANE, carrierContainers());
    }
}
