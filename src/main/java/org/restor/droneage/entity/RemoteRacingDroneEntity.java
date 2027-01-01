package org.restor.droneage.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.restor.droneage.data.DroneData;

public class RemoteRacingDroneEntity extends RemoteDroneEntity {
    public RemoteRacingDroneEntity(EntityType<? extends DroneEntity> type, Level level) {
        super(type, level, DroneData.RACING);
    }

    @Override
    protected net.minecraft.world.item.Item getDropItem() {
        return org.restor.droneage.item.ModItems.REMOTE_RACING_DRONE.get();
    }
}
