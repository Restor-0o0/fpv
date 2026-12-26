package org.restor.fpv.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lancet-style loitering munition: cruises a wide circle above the launch area,
 * searches for hostile targets and dives into the nearest one.
 */
public class LancetMunitionEntity extends LoiterPlaneEntity {
    private Vec3 loiterCenter;
    private double loiterAngle;
    private int lifeTicks;
    private int scanCooldown;

    public LancetMunitionEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.maxSpeedBt = 1.9f;
        this.maxThrust = 220f;
        this.stallSpeed = 3.0f;
        this.liftCoeff = 1.05f;
        this.maxLiftAccel = GRAVITY * 1.25f;
        this.dryMass = 32f;
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && !isAttackRun() && !exploded) {
            loiterTick();
            return;
        }
        super.tick();
    }

    private void loiterTick() {
        if (loiterCenter == null) {
            loiterCenter = position();
            loiterAngle = Math.atan2(getZ() - loiterCenter.z, getX() - loiterCenter.x);
        }
        lifeTicks++;
        if (lifeTicks > 2400) {
            explodeNow();
            return;
        }
        if (--scanCooldown <= 0) {
            scanCooldown = 10;
            LivingEntity target = findTarget();
            if (target != null) {
                Vec3 aim = target.position().add(0, target.getBbHeight() * 0.5, 0);
                beginAttackRun(aim, position());
                return;
            }
        }
        loiterAngle += 0.016;
        double radius = 26.0;
        double altitude = Math.max(loiterCenter.y + 12.0, 32.0);
        Vec3 goal = new Vec3(loiterCenter.x + Math.cos(loiterAngle) * radius, altitude,
            loiterCenter.z + Math.sin(loiterAngle) * radius);
        Vec3 toGoal = goal.subtract(position());
        double dist = toGoal.length();
        Vec3 cruise;
        if (dist < 0.5) {
            cruise = new Vec3(-Math.sin(loiterAngle), 0, Math.cos(loiterAngle)).scale(0.85);
        } else {
            double speed = Math.min(1.0, Math.max(0.6, dist * 0.07));
            cruise = toGoal.normalize().scale(speed);
        }
        Vec3 current = getDeltaMovement();
        Vec3 vel = current.scale(0.82).add(cruise.scale(0.18));
        if (vel.lengthSqr() < 0.25) vel = cruise.normalize().scale(0.6);
        Vec3 next = position().add(vel);
        HitResult hit = level().clip(new ClipContext(position(), next,
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.BLOCK) {
            setPos(hit.getLocation().x, hit.getLocation().y, hit.getLocation().z);
            explodeNow();
            return;
        }
        setDeltaMovement(vel);
        aimAlong(vel);
        move(MoverType.SELF, vel);
        if (lifeTicks > 20) {
            var touching = level().getEntities(this, getBoundingBox().inflate(0.35),
                e -> e instanceof LivingEntity && !(e instanceof Player) && !(e instanceof DroneCraft));
            if (!touching.isEmpty()) explodeNow();
        }
    }

    private LivingEntity findTarget() {
        double radius = 72.0;
        LivingEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (LivingEntity candidate : level().getEntitiesOfClass(LivingEntity.class,
                getBoundingBox().inflate(radius),
                e -> e.isAlive() && !e.isSpectator() && !(e instanceof Player)
                    && !(e instanceof DroneCraft) && !hasPassenger(e))) {
            double d = candidate.distanceToSqr(this);
            if (d < bestDist) {
                bestDist = d;
                best = candidate;
            }
        }
        return best;
    }

    private void aimAlong(Vec3 d) {
        double len = d.length();
        if (len < 1.0e-4) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, d.y / len))));
        syncVisualAttitude(yaw, pitch, 0f);
        yRotO = yaw;
        xRotO = pitch;
    }

    @Override
    protected net.minecraft.world.item.Item getDropItem() {
        return org.restor.fpv.item.ModItems.LOITER_MUNITION.get();
    }
}
