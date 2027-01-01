package org.restor.droneage.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.combat.ModGunItem;

/** Ballistic or homing shell used by the AGS, mortar and anti-air launcher. */
public class WeaponShellEntity extends net.minecraft.world.entity.projectile.ThrowableItemProjectile {
    private static final int MAX_LIFE = 500;
    private static final EntityDataAccessor<Integer> DATA_KIND =
        SynchedEntityData.defineId(WeaponShellEntity.class, EntityDataSerializers.INT);

    private float damage = 8.0f;
    private float power = 2.0f;
    private int targetId = -1;
    private int retargetCooldown;

    public WeaponShellEntity(EntityType<? extends WeaponShellEntity> type, Level level) {
        super(type, level);
    }

    public WeaponShellEntity(Level level, double x, double y, double z, Entity owner,
                             ModGunItem.Kind kind, float damage, float power) {
        super(ModEntities.WEAPON_SHELL.get(), level);
        setPos(x, y, z);
        setOwner(owner);
        entityData.set(DATA_KIND, kind.ordinal());
        this.damage = damage;
        this.power = power;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
    }

    public ModGunItem.Kind kind() {
        int ord = entityData.get(DATA_KIND);
        ModGunItem.Kind[] values = ModGunItem.Kind.values();
        return values[Math.max(0, Math.min(values.length - 1, ord))];
    }

    @Override
    protected Item getDefaultItem() {
        return net.minecraft.world.item.Items.FIRE_CHARGE;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 512.0 * 512.0;
    }

    @Override
    protected double getDefaultGravity() {
        ModGunItem.Kind k = kind();
        if (k == ModGunItem.Kind.SAM) return 0.0;
        if (k == ModGunItem.Kind.MORTAR) return 0.035;
        if (k == ModGunItem.Kind.AGS) return 0.020;
        return 0.012;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        Entity owner = getOwner();
        if (!super.canHitEntity(target) || target == owner) return false;
        if (owner != null && owner.getVehicle() == target) return false;
        if (tickCount <= 2) return false;
        if (kind() == ModGunItem.Kind.SAM) {
            return target instanceof DroneEntity || target instanceof PlaneEntity;
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        if (level().isClientSide) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(), getZ(), 0, 0.01, 0);
            if (kind() != ModGunItem.Kind.MG) {
                level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            }
            return;
        }
        if (tickCount > MAX_LIFE) {
            discard();
            return;
        }
        if (kind() == ModGunItem.Kind.SAM) {
            steerSam();
        }
    }

    private void steerSam() {
        Entity target = resolveTarget();
        if (target == null) return;
        Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0).subtract(position());
        if (to.lengthSqr() < 0.01) return;
        Vec3 desired = to.normalize().scale(3.6);
        Vec3 cur = getDeltaMovement();
        setDeltaMovement(cur.scale(0.72).add(desired.scale(0.28)));
    }

    private Entity resolveTarget() {
        Entity current = targetId >= 0 ? level().getEntity(targetId) : null;
        if (current != null && current.isAlive() && validAirTarget(current)) return current;
        if (retargetCooldown-- > 0) return null;
        retargetCooldown = 5;
        Entity owner = getOwner();
        double best = 72.0 * 72.0;
        Entity bestEntity = null;
        for (Entity e : level().getEntities(this, getBoundingBox().inflate(72.0),
                e -> e != owner && e.isAlive() && validAirTarget(e))) {
            double d = distanceToSqr(e);
            if (d < best) { best = d; bestEntity = e; }
        }
        targetId = bestEntity != null ? bestEntity.getId() : -1;
        return bestEntity;
    }

    private boolean validAirTarget(Entity e) {
        if (!(e instanceof DroneEntity || e instanceof PlaneEntity)) return false;
        return !e.onGround() || e.getY() > getY() + 1.0;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity owner = getOwner();
        Entity hit = result.getEntity();
        if (damage > 0.0f) {
            hit.hurt(owner instanceof LivingEntity living
                ? damageSources().mobProjectile(this, living)
                : damageSources().explosion(this, owner), damage);
        }
        detonate(result.getLocation());
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        detonate(result.getLocation());
    }

    protected void detonate(Vec3 at) {
        if (!isAlive()) return;
        Entity owner = getOwner() != null ? getOwner() : this;
        discard();
        Level lvl = level();
        if (power > 0.0f) {
            org.restor.droneage.rules.Explosive.explodeWithKnockback(lvl, owner, at.x, at.y, at.z, power,
                kind() == ModGunItem.Kind.SAM ? Level.ExplosionInteraction.NONE : Level.ExplosionInteraction.MOB,
                0.14f);
        }
    }
}
