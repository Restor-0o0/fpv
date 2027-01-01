package org.restor.droneage.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Ground mine laid by a player or by the rover mine-layer module. */
public class MineEntity extends Entity {
    private static final EntityDataAccessor<Boolean> DATA_ANTI_TANK =
        SynchedEntityData.defineId(MineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ARMED =
        SynchedEntityData.defineId(MineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int ARM_TICKS = 40;

    @Nullable
    private UUID ownerUuid;

    public MineEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ANTI_TANK, false);
        builder.define(DATA_ARMED, false);
    }

    public boolean isAntiTank() { return entityData.get(DATA_ANTI_TANK); }
    public void setAntiTank(boolean value) { entityData.set(DATA_ANTI_TANK, value); }
    public boolean isArmed() { return entityData.get(DATA_ARMED); }
    private void setArmed(boolean value) { entityData.set(DATA_ARMED, value); }

    public void setOwnerUuid(@Nullable UUID uuid) { this.ownerUuid = uuid; }
    @Nullable public UUID getOwnerUuid() { return ownerUuid; }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        if (!hasSupport()) {
            settleOrDrop();
            if (isRemoved()) return;
        }
        if (!isArmed()) {
            if (tickCount >= ARM_TICKS) setArmed(true);
            return;
        }
        if (!(level() instanceof ServerLevel sl)) return;
        if (isAntiTank()) {
            AABB tankBox = new AABB(getX() - 2.0, getY() - 0.5, getZ() - 2.0,
                getX() + 2.0, getY() + 1.8, getZ() + 2.0);
            boolean armoured = !sl.getEntitiesOfClass(RoverEntity.class, tankBox,
                e -> e.isAlive() && !isOwnerSide(e)).isEmpty();
            AABB stepBox = new AABB(getX() - 1.3, getY() - 0.5, getZ() - 1.3,
                getX() + 1.3, getY() + 1.5, getZ() + 1.3);
            boolean foot = !sl.getEntitiesOfClass(LivingEntity.class, stepBox,
                e -> e.isAlive() && !isOwnerSide(e)).isEmpty();
            if (armoured || foot) explode(sl);
        } else {
            AABB stepBox = new AABB(getX() - 1.3, getY() - 0.5, getZ() - 1.3,
                getX() + 1.3, getY() + 1.4, getZ() + 1.3);
            List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, stepBox,
                e -> e.isAlive() && !isOwnerSide(e));
            if (!near.isEmpty()) explode(sl);
        }
    }

    private boolean hasSupport() {
        net.minecraft.core.BlockPos below = net.minecraft.core.BlockPos.containing(getX(), getY() - 0.05, getZ());
        if (!level().hasChunkAt(below)) return true;
        return !level().getBlockState(below).getCollisionShape(level(), below).isEmpty();
    }

    /** A nearby blast can remove the block under a mine; let it drop onto whatever is below. */
    private void settleOrDrop() {
        double y = getY();
        if (y < level().getMinBuildHeight() - 8) {
            discard();
            return;
        }
        net.minecraft.world.phys.BlockHitResult hit = level().clip(new net.minecraft.world.level.ClipContext(
            new Vec3(getX(), y + 0.01, getZ()), new Vec3(getX(), y - 0.75, getZ()),
            net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            setPos(getX(), hit.getLocation().y + 0.02, getZ());
        } else {
            setPos(getX(), y - 0.30, getZ());
        }
    }

    private boolean isOwnerSide(Entity e) {
        if (ownerUuid == null) return false;
        if (ownerUuid.equals(e.getUUID())) return true;
        Entity root = e.getRootVehicle();
        return root.getControllingPassenger() instanceof Player p && ownerUuid.equals(p.getUUID());
    }

    private void explode(ServerLevel sl) {
        if (!isAlive()) return;
        float radius = isAntiTank() ? 4.0f : 2.3f;
        float maxDamage = isAntiTank() ? 26.0f : 13.0f;
        float fxPower = isAntiTank() ? 2.8f : 1.5f;
        Vec3 center = position().add(0.0, 0.25, 0.0);
        Entity owner = ownerUuid != null ? sl.getPlayerByUUID(ownerUuid) : null;
        DamageSource source = sl.damageSources().explosion(this, owner != null ? owner : this);
        AABB box = new AABB(center.x - radius, center.y - radius, center.z - radius,
            center.x + radius, center.y + radius, center.z + radius);

        for (LivingEntity living : sl.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (isOwnerSide(living)) continue;
            double dist = Math.sqrt(living.distanceToSqr(center));
            if (dist > radius) continue;
            double falloff = Math.max(0.0, 1.0 - dist / radius);
            float damage = (float) (maxDamage * falloff);
            if (damage > 0.5f) living.hurt(source, damage);
            Vec3 away = living.position().subtract(center);
            if (away.lengthSqr() > 1.0e-5) away = away.normalize();
            double push = (isAntiTank() ? 0.9 : 0.45) * falloff;
            living.push(away.x * push, 0.35 * falloff, away.z * push);
        }

        for (RoverEntity rover : sl.getEntitiesOfClass(RoverEntity.class, box,
                e -> e.isAlive() && !isOwnerSide(e))) {
            double dist = Math.sqrt(rover.distanceToSqr(center));
            if (dist > radius) continue;
            double falloff = Math.max(0.0, 1.0 - dist / radius);
            float damage = (float) (maxDamage * falloff);
            if (damage > 0.5f) rover.hurt(source, damage);
            Vec3 away = rover.position().subtract(center);
            if (away.lengthSqr() > 1.0e-5) away = away.normalize();
            double push = (isAntiTank() ? 1.2 : 0.5) * falloff;
            rover.push(away.x * push, 0.15 * falloff, away.z * push);
        }

        if (isAntiTank()) {
            int br = 3;
            net.minecraft.core.BlockPos origin = net.minecraft.core.BlockPos.containing(center);
            for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(
                    origin.offset(-br, -br, -br), origin.offset(br, br, br))) {
                double d = pos.getCenter().distanceTo(center);
                if (d > 2.7) continue;
                net.minecraft.world.level.block.state.BlockState state = sl.getBlockState(pos);
                if (state.isAir() || !state.getFluidState().isEmpty()) continue;
                float hardness = state.getDestroySpeed(sl, pos);
                if (hardness < 0f || hardness > 20f) continue;
                sl.destroyBlock(pos, true, owner != null ? owner : this);
            }
        }
        KamikazeExplosionEffects.spawn(sl, center.x, center.y, center.z, fxPower);
        discard();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.getBoolean("AntiTank")) setAntiTank(true);
        if (tag.getBoolean("Armed")) setArmed(true);
        String owner = tag.getString("Owner");
        if (!owner.isEmpty()) {
            try { ownerUuid = UUID.fromString(owner); } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("AntiTank", isAntiTank());
        tag.putBoolean("Armed", isArmed());
        if (ownerUuid != null) tag.putString("Owner", ownerUuid.toString());
    }
}
