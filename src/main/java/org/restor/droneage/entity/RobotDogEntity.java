package org.restor.droneage.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Quadruped cargo robot (Phase 5). Follows its owner, climbs one-block steps via its step
 * height, carries four stacks and hoovers nearby dropped items into its rack.
 */
public class RobotDogEntity extends RobotUnitEntity {
    public RobotDogEntity(EntityType<? extends RobotDogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMobAttributes()
            .add(Attributes.MAX_HEALTH, 30.0)
            .add(Attributes.MOVEMENT_SPEED, 0.32)
            .add(Attributes.FOLLOW_RANGE, 32.0)
            .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected boolean canPickUpItems() {
        return true;
    }
}
