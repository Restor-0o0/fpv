package org.restor.droneage.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Larger tracked НРТК: heavier, slower, wider tracks and a bigger hull. */
public class TrackedRoverEntity extends RoverEntity {
    public TrackedRoverEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Override public float maxForwardSpeed() { return 5.8f; }
    @Override public float maxReverseSpeed() { return 2.6f; }
    @Override public float acceleration() { return 5.2f; }
    @Override public float turnRate() { return 72f; }
    @Override public float trackHalf() { return 0.95f; }
    @Override public float modelScale() { return 1.95f; }
    @Override public boolean isTracked() { return true; }
    @Override public ItemStack dropItemStack() {
        return new ItemStack(org.restor.droneage.item.ModItems.ROVER_TRACKED.get());
    }
}
