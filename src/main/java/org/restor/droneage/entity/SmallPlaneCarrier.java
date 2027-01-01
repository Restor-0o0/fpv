package org.restor.droneage.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;

/** A craft that can transport and deploy small fixed-wing aircraft. */
public interface SmallPlaneCarrier {
    Container[] carrierContainers();

    boolean canDeployCraft(ServerPlayer player);

    default boolean hasSmallPlane() {
        return CraftTransport.has(carrierContainers(), CraftTransport.CraftType.SMALL_PLANE);
    }

    default void deploySmallPlane(ServerPlayer player) {
        CraftTransport.deploy(this, player, CraftTransport.CraftType.SMALL_PLANE, carrierContainers());
    }
}
