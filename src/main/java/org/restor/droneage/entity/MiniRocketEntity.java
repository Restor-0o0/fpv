package org.restor.droneage.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.rules.Explosive;

public class MiniRocketEntity extends net.minecraft.world.entity.projectile.ThrowableItemProjectile {

    private static final int MAX_LIFE = 200;

    public MiniRocketEntity(EntityType<? extends MiniRocketEntity> type, Level level) {
        super(type, level);
    }

    public MiniRocketEntity(Level level, double x, double y, double z) {
        super(ModEntities.MINI_ROCKET.get(), level);
        setPos(x, y, z);
    }

    protected Explosive explosive() { return Explosive.MINI_ROCKET; }
    protected float impactDamageMultiplier() { return 1.0f; }
    protected float knockbackMultiplier() { return 0.18f; }

    protected float blastRadiusMultiplier() { return 1.0f; }
    protected net.minecraft.world.level.Level.ExplosionInteraction explosionInteraction() {
        return net.minecraft.world.level.Level.ExplosionInteraction.NONE;
    }
    protected int maxLifeTicks() { return MAX_LIFE; }

    public static float blastRadius() {
        return Explosive.MINI_ROCKET.param(Explosive.Stat.POWER).f();
    }

    public static float impactDamage() {
        return Explosive.MINI_ROCKET.param(Explosive.Stat.IMPACT_DAMAGE).f();
    }

    public static int blocksPunched() {
        return Explosive.MINI_ROCKET.param(Explosive.Stat.BLOCKS).i();
    }

    @Override
    protected Item getDefaultItem() {
        return org.restor.droneage.item.ModItems.MINI_ROCKET.get();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 512.0 * 512.0;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.008;
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return super.canHitEntity(target) && !(target instanceof Pilotable);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isAlive()) return;
        if (level().isClientSide) {
            Vec3 back = getDeltaMovement().scale(-0.45);
            level().addParticle(ParticleTypes.SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 0, 0, 0);
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            level().addParticle(ParticleTypes.LARGE_SMOKE, getX() + back.x * 1.8, getY() + back.y * 1.8, getZ() + back.z * 1.8, 0, 0.01, 0);
        } else {
            if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
                Vec3 back = getDeltaMovement().scale(-0.55);
                sl.sendParticles(ParticleTypes.SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 2, 0.04, 0.04, 0.04, 0.01);
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY(), getZ(), 1, 0.03, 0.03, 0.03, 0.005);
                if (tickCount % 2 == 0) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX() + back.x, getY() + back.y, getZ() + back.z, 1, 0.06, 0.06, 0.06, 0.01);
                }
            }
            if (tickCount > maxLifeTicks()) discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity owner = getOwner();
        float damage = explosive().param(Explosive.Stat.IMPACT_DAMAGE).f() * impactDamageMultiplier();
        if (damage > 0.0f) {
            result.getEntity().hurt(owner instanceof net.minecraft.world.entity.LivingEntity living
                ? damageSources().mobProjectile(this, living)
                : damageSources().explosion(this, owner), damage);
        }
        detonate(result.getLocation(), null);
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        if (level().isClientSide) return;
        detonate(result.getLocation(), result.getBlockPos());
    }

    protected void detonate(Vec3 at, BlockPos hit) {
        if (!isAlive()) return;
        Entity owner = getOwner() != null ? getOwner() : this;
        Vec3 heading = getDeltaMovement();
        discard();
        Level lvl = level();
        Explosive ex = explosive();
        float radius = ex.param(Explosive.Stat.POWER).f() * blastRadiusMultiplier();
        if (lvl instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 2, 0.9, 0.45, 0.9, 0.0);
            sl.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, 40, 1.2, 0.7, 1.2, 0.09);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + 0.3, at.z, 30, 1.3, 0.8, 1.3, 0.05);
            sl.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.5, at.z, 24, 1.5, 0.9, 1.5, 0.08);
        }
        if (radius > 0.0f) Explosive.explodeWithKnockback(lvl, owner, at.x, at.y, at.z, radius,
            explosionInteraction(), knockbackMultiplier());
        if (hit != null) punchThrough(lvl, hit, heading, owner, ex);
    }

    // Walks the flight line from the struck block and stops at the first block too tough to break.
    private static void punchThrough(Level lvl, BlockPos first, Vec3 heading, Entity owner, Explosive ex) {
        int budget = ex.param(Explosive.Stat.BLOCKS).i();
        if (budget <= 0) return;
        float maxHardness = ex.param(Explosive.Stat.HARDNESS).f();
        Vec3 dir = heading.lengthSqr() > 1.0e-6 ? heading.normalize() : Vec3.ZERO;
        Vec3 start = first.getCenter();
        BlockPos last = null;
        double reach = budget * 2.0 + 1.0;
        for (double t = 0; budget > 0 && t <= reach; t += 0.25) {
            BlockPos pos = BlockPos.containing(start.add(dir.scale(t)));
            if (pos.equals(last)) continue;
            last = pos;
            BlockState state = lvl.getBlockState(pos);
            if (state.isAir() || !state.getFluidState().isEmpty()) continue;
            if (!breakable(lvl, pos, state, maxHardness)) return;
            lvl.destroyBlock(pos, true, owner);
            budget--;
            if (dir == Vec3.ZERO) return;
        }
    }

    private static boolean breakable(Level lvl, BlockPos pos, BlockState state, float maxHardness) {
        float hardness = state.getDestroySpeed(lvl, pos);
        if (hardness < 0f || hardness > maxHardness) return false;
        return state.getBlock().getExplosionResistance() < 100f || maxHardness >= 50f;
    }
}
