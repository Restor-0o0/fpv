package org.restor.fpv.entity;

import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

// Visible stand-in for the pilot: rendered with the pilot's own player skin. The
// real player body is projected along with the drone (that's what streams chunks),
// so this dummy stands where the pilot entered/connected for the whole session.
public class OperatorDummyEntity extends Entity {
    private static final net.minecraft.network.syncher.EntityDataAccessor<String> DATA_PILOT =
        net.minecraft.network.syncher.SynchedEntityData.defineId(OperatorDummyEntity.class,
            net.minecraft.network.syncher.EntityDataSerializers.STRING);

    private static final net.minecraft.network.syncher.EntityDataAccessor<net.minecraft.world.item.ItemStack> DATA_RADIO =
        net.minecraft.network.syncher.SynchedEntityData.defineId(OperatorDummyEntity.class,
            net.minecraft.network.syncher.EntityDataSerializers.ITEM_STACK);

    private static final net.minecraft.network.syncher.EntityDataAccessor<net.minecraft.world.item.ItemStack> DATA_HEAD =
        net.minecraft.network.syncher.SynchedEntityData.defineId(OperatorDummyEntity.class,
            net.minecraft.network.syncher.EntityDataSerializers.ITEM_STACK);

    private UUID vehicleUuid;
    private int checkTimer;

    public OperatorDummyEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public void bindTo(Entity vehicle, UUID pilot) {
        this.vehicleUuid = vehicle.getUUID();
        entityData.set(DATA_PILOT, pilot.toString());
    }

    public void setRadio(net.minecraft.world.item.ItemStack stack) {
        entityData.set(DATA_RADIO, stack.copyWithCount(1));
    }

    public net.minecraft.world.item.ItemStack getRadio() { return entityData.get(DATA_RADIO); }

    public void setHeadGear(net.minecraft.world.item.ItemStack stack) {
        entityData.set(DATA_HEAD, stack.copyWithCount(1));
    }

    public net.minecraft.world.item.ItemStack getHeadGear() { return entityData.get(DATA_HEAD); }

    /** Pilot UUID for skin lookup on the client; null until synced. */
    @org.jetbrains.annotations.Nullable
    public UUID getPilotId() {
        try {
            String s = entityData.get(DATA_PILOT);
            return s.isEmpty() ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        // Simple body physics so the stand-in can be pushed/knocked around by players,
        // mobs and explosions instead of being a frozen statue.
        Vec3 dm = getDeltaMovement();
        if (!onGround()) dm = dm.add(0.0, -0.08, 0.0);
        move(MoverType.SELF, dm);
        double drag = onGround() ? 0.55 : 0.98;
        setDeltaMovement(dm.x * drag, onGround() ? 0.0 : dm.y * 0.98, dm.z * drag);
        if (onGround()) setDeltaMovement(getDeltaMovement().x, 0.0, getDeltaMovement().z);
        // Self-cleanup: only exists while its vehicle has a pilot (rider or remote).
        if (++checkTimer >= 20) {
            checkTimer = 0;
            if (!(level() instanceof ServerLevel sl) || vehicleUuid == null
                || !(sl.getEntity(vehicleUuid) instanceof Pilotable p) || !p.hasAnyPilot()
                || !p.isActiveDummy(getUUID())) {
                discard();
            }
        }
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        builder.define(DATA_PILOT, "");
        builder.define(DATA_RADIO, net.minecraft.world.item.ItemStack.EMPTY);
        builder.define(DATA_HEAD, net.minecraft.world.item.ItemStack.EMPTY);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean isPushable() { return true; }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) {
        // Push the stand-in a little (so it can be moved/knocked around), then pass the
        // damage to the real pilot while bypassing the invulnerability used in FPV.
        Vec3 src = source.getSourcePosition();
        if (src != null) {
            Vec3 away = position().subtract(src);
            double len = Math.hypot(away.x, away.z);
            if (len > 1.0e-4) {
                double k = 0.35 * Math.min(1.0, amount / 4.0);
                setDeltaMovement(getDeltaMovement().add(away.x / len * k, 0.18, away.z / len * k));
            }
        }
        UUID id = getPilotId();
        net.minecraft.server.level.ServerPlayer pilot = id == null || level.getServer() == null
            ? null : level.getServer().getPlayerList().getPlayer(id);
        if (pilot == null || !pilot.isAlive()) return false;
        boolean wasInv = pilot.isInvulnerable();
        pilot.setPermanentlyInvulnerable(false);
        boolean hurt;
        try {
            hurt = pilot.hurtServer(level, source, amount);
        } finally {
            if (!pilot.isRemoved()) pilot.setPermanentlyInvulnerable(wasInv);
        }
        return hurt;
    }

}
