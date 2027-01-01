package org.restor.droneage.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.restor.droneage.rules.Explosive;

/** Heavy unguided assault rocket fired from rover/boat rocket pods. */
public class AssaultRocketEntity extends MiniRocketEntity {
    public AssaultRocketEntity(EntityType<? extends AssaultRocketEntity> type, Level level) {
        super(type, level);
    }

    public AssaultRocketEntity(Level level, double x, double y, double z) {
        super(ModEntities.ASSAULT_ROCKET.get(), level);
        setPos(x, y, z);
    }

    @Override
    protected Explosive explosive() { return Explosive.ASSAULT_ROCKET; }

    @Override
    protected float impactDamageMultiplier() { return 1.5f; }

    @Override
    protected float blastRadiusMultiplier() { return 1.40f; }

    @Override
    protected float knockbackMultiplier() { return 0.10f; }

    @Override
    protected double getDefaultGravity() { return 0.030; }

    @Override
    protected int maxLifeTicks() { return 420; }

    @Override
    protected net.minecraft.world.level.Level.ExplosionInteraction explosionInteraction() {
        return net.minecraft.world.level.Level.ExplosionInteraction.TNT;
    }

    @Override
    protected Item getDefaultItem() { return org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get(); }
}
