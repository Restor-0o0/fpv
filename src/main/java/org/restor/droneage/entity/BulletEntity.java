package org.restor.droneage.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Fast low-caliber projectile fired by the built-in drone machine guns. */
public class BulletEntity extends net.minecraft.world.entity.projectile.ThrowableItemProjectile {
    private static final int MAX_LIFE = 80;
    private float damage = 4.0f;

    public BulletEntity(EntityType<? extends BulletEntity> type, Level level) {
        super(type, level);
    }

    public BulletEntity(Level level, double x, double y, double z) {
        super(ModEntities.BULLET.get(), level);
        setPos(x, y, z);
    }

    public void setDamage(float damage) { this.damage = damage; }
    public float damage() { return damage; }

    @Override
    protected Item getDefaultItem() {
        return net.minecraft.world.item.Items.IRON_NUGGET;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.0;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        return super.canHitEntity(target) && target != owner
            && !(owner != null && owner.getVehicle() == target);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 back = getDeltaMovement().scale(-0.2);
            level().addParticle(ParticleTypes.SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 0, 0, 0);
        } else if (tickCount > MAX_LIFE) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity owner = getOwner();
        result.getEntity().hurt(owner instanceof net.minecraft.world.entity.LivingEntity living
                ? damageSources().mobProjectile(this, living)
                : damageSources().explosion(this, owner), damage);
        discard();
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (!level().isClientSide) discard();
    }
}
