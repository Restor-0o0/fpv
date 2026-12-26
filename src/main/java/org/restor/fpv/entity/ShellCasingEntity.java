package org.restor.fpv.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Small ejected casing: purely visual physics prop spawned for PointBlank shots. */
public class ShellCasingEntity extends Entity {
    private static final int MAX_LIFE = 60;

    public ShellCasingEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public static void eject(ServerLevel level, Vec3 muzzle, Vec3 dir, Vec3 craftVel, float craftYaw) {
        Vec3 d = dir.lengthSqr() > 1.0e-6 ? dir.normalize() : new Vec3(0, 0, 1);
        Vec3 right = d.cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0e-4) {
            double yr = Math.toRadians(craftYaw);
            right = new Vec3(Math.cos(yr), 0, Math.sin(yr));
        } else {
            right = right.normalize();
        }
        net.minecraft.util.RandomSource rnd = level.getRandom();
        Vec3 spawn = muzzle.add(d.scale(-0.35)).add(right.scale(0.08));
        Vec3 vel = right.scale(0.75 + rnd.nextDouble() * 0.35)
            .add(0, 0.62 + rnd.nextDouble() * 0.30, 0)
            .add(d.scale(-0.12 - rnd.nextDouble() * 0.12));
        if (craftVel != null) vel = vel.add(craftVel.scale(0.85));
        ShellCasingEntity e = new ShellCasingEntity(ModEntities.SHELL_CASING.get(), level);
        e.setPos(spawn.x, spawn.y, spawn.z);
        e.setDeltaMovement(vel);
        level.addFreshEntity(e);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (tickCount > MAX_LIFE) { discard(); return; }
        Vec3 dm = getDeltaMovement();
        if (!onGround()) dm = dm.add(0.0, -0.045, 0.0);
        setDeltaMovement(dm);
        move(MoverType.SELF, dm);
        Vec3 after = getDeltaMovement();
        if (onGround()) {
            setDeltaMovement(after.x * 0.55, 0.0, after.z * 0.55);
        } else if (horizontalCollision) {
            setDeltaMovement(-after.x * 0.35, after.y * 0.8, -after.z * 0.35);
        } else {
            setDeltaMovement(after.x * 0.995, after.y * 0.995, after.z * 0.995);
        }
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {}

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {}

    @Override
    public boolean shouldBeSaved() { return false; }
}
