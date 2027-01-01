package org.restor.droneage.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Armed drone boat: a real vanilla boat (so boat-aware mods and buoyancy work) with the same
 * cargo/module, weapon, deployable-drone and firmware-AI features as the land rover. It is
 * deliberately not rideable: it is driven by firmware or remote means.
 */
public class DroneBoatEntity extends Boat implements RoverUnit, MenuProvider, Pilotable,
        FpvDroneCarrier, SmallPlaneCarrier, LargePlaneCarrier, RoverCarrier, BoatCarrier {
    private static final EntityDataAccessor<Float> DATA_SPEED =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_STEER =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WHEEL_SPIN =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WHEEL_SPIN_R =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BODY_PITCH =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BODY_ROLL =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CAM_YAW =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CAM_PITCH =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_HAS_MODULE =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_COMBAT =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_MINE =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ROCKET_AMMO =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MINE_AP =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MINE_AT =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DRONE_AMMO =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AGS_AMMO =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_WARHEAD =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_0 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_1 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_2 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_3 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_4 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_5 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_6 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_7 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_8 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_9 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_10 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_11 =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_ACTIVE_GUN =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WEAPON_RELOAD =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MORTAR_RANGE =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MORTAR_CANNON =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_AUTO_MODE =
        SynchedEntityData.defineId(DroneBoatEntity.class, EntityDataSerializers.INT);

    private static final float GRAVITY = 9.81f;
    private static final float MAX_FORWARD = 10.5f;
    private static final float MAX_REVERSE = 3.0f;
    private static final float ACCEL = 7.0f;
    private static final float BRAKE = 12f;
    private static final float DRAG = 3.5f;
    private static final float WHEEL_RADIUS_M = 0.216f;
    private static final float TURN_RATE = 95f;
    private static final float TRACK_HALF = 0.5f;
    private static final float MODEL_SCALE = 1.72f;
    private static final float WEAPON_PIVOT_X = 5.4f;
    private java.util.UUID dummyId;
    private boolean dummyPilotWasInvulnerable;
    private static final float WEAPON_PIVOT_Y = 11.55f;
    private static final float WEAPON_PIVOT_Z = 10.15f;

    private final SimpleContainer[] slotItems = new SimpleContainer[SLOT_COUNT];
    private final SimpleContainer[] slotInventories = {
        new SimpleContainer(27), new SimpleContainer(27), new SimpleContainer(27), new SimpleContainer(27)
    };
    private final net.minecraft.world.item.Item[] lastSlotItems = new net.minecraft.world.item.Item[SLOT_COUNT];
    private final SimpleContainer droneBay = new SimpleContainer(8);
    private boolean agsBeltFilling;
    private double weaponCooldown;
    private double weaponCooldown2;
    private int mineCooldown;
    private double rocketCooldown;
    private long projectilePickImmuneUntil = Long.MIN_VALUE;
    private UUID companionOwnerId;
    private LivingEntity autoTarget;
    private BlockPos anchor;
    private int targetScanCooldown;
    private float patrolPhase;
    private int aiStuckTicks;
    private double aiLastX, aiLastZ;
    private int aiReverseTicks;
    private boolean recalled;
    private float serverSimSpeed;
    private float serverSimSteer;
    private float serverBodyPitch;
    private float serverBodyRoll;
    private float serverWheelSpin;
    private float serverWheelSpinR;
    private UUID remotePilotId;
    private float remoteThrottle;
    private float remoteSteer;
    private int remoteInputTimeout;
    private boolean remoteCameraOnCraft;
    private final CraftChunkLoader remoteChunkLoader = new CraftChunkLoader();
    private final RemoteChunkStream remoteStream = new RemoteChunkStream();
    private int resyncTicks;
    private java.util.UUID resyncPilotId;

    private static final double GUARD_RADIUS = 20.0;
    private static final int MARK_DURATION = 45;

    public DroneBoatEntity(EntityType<? extends Boat> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        for (int i = 0; i < SLOT_COUNT; i++) {
            final int idx = i;
            slotItems[i] = new SimpleContainer(1);
            slotItems[i].addListener(c -> onSlotChanged(idx));
            lastSlotItems[i] = net.minecraft.world.item.Items.AIR;
        }
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPEED, 0f);
        builder.define(DATA_STEER, 0f);
        builder.define(DATA_WHEEL_SPIN, 0f);
        builder.define(DATA_WHEEL_SPIN_R, 0f);
        builder.define(DATA_BODY_PITCH, 0f);
        builder.define(DATA_BODY_ROLL, 0f);
        builder.define(DATA_CAM_YAW, 0f);
        builder.define(DATA_CAM_PITCH, 0f);
        builder.define(DATA_HAS_MODULE, false);
        builder.define(DATA_HAS_COMBAT, false);
        builder.define(DATA_HAS_MINE, false);
        builder.define(DATA_ROCKET_AMMO, 0);
        builder.define(DATA_MINE_AP, 0);
        builder.define(DATA_MINE_AT, 0);
        builder.define(DATA_DRONE_AMMO, 0);
        builder.define(DATA_AGS_AMMO, 0);
        builder.define(DATA_WARHEAD, "he");
        builder.define(DATA_SLOT_ITEM_0, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_1, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_2, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_3, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_4, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_5, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_6, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_7, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_8, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_9, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_10, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_11, ItemStack.EMPTY);
        builder.define(DATA_ACTIVE_GUN, 0);
        builder.define(DATA_WEAPON_RELOAD, 0);
        builder.define(DATA_MORTAR_RANGE, 112);
        builder.define(DATA_MORTAR_CANNON, false);
        builder.define(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
    }

    @Override
    public boolean isBoat() { return true; }
    @Override public boolean isTracked() { return false; }
    @Override public float maxForwardSpeed() { return MAX_FORWARD; }
    @Override public float maxReverseSpeed() { return MAX_REVERSE; }
    @Override public float acceleration() { return ACCEL; }
    @Override public float turnRate() { return TURN_RATE; }
    @Override public float trackHalf() { return TRACK_HALF; }
    @Override public float modelScale() { return MODEL_SCALE; }
    @Override public float maxUpStep() { return 0.6f; }
    @Override public ItemStack dropItemStack() { return new ItemStack(org.restor.droneage.item.ModItems.DRONE_BOAT.get()); }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        net.minecraft.world.entity.EntityDimensions d = super.getDimensions(pose);
        return d.withEyeHeight(d.height() * 0.5f + 0.25f + (9.15f / 16.0f) * modelScale());
    }

    @Override
    public boolean canAddPassenger(Entity passenger) {
        return false;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    public void tick() {
        if (level().isClientSide()) {
            super.tick();
            return;
        }
        if (weaponCooldown > 0) weaponCooldown -= 1.0;
        if (weaponCooldown < -1.0) weaponCooldown = -1.0;
        if (weaponCooldown2 > 0) weaponCooldown2 -= 1.0;
        if (weaponCooldown2 < -1.0) weaponCooldown2 = -1.0;
        {
            int reload = entityData.get(DATA_WEAPON_RELOAD);
            if (reload > 0) entityData.set(DATA_WEAPON_RELOAD, reload - 1);
        }
        if (mineCooldown > 0) mineCooldown--;
        if (rocketCooldown > 0) rocketCooldown -= 1.0;

        tickChunkResync();
        if (remotePilotId != null) {
            ServerPlayer rp = resolveRemotePilot();
            if (rp != null) {
                if (remoteInputTimeout > 0) remoteInputTimeout--;
                float t = remoteInputTimeout > 0 ? remoteThrottle : 0f;
                float st = remoteInputTimeout > 0 ? remoteSteer : 0f;
                entityData.set(DATA_CAM_YAW, Mth.clamp(Mth.wrapDegrees(rp.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW));
                entityData.set(DATA_CAM_PITCH, Mth.clamp(rp.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN));
                driveBoat(t, st, false);
                if (level() instanceof ServerLevel sl) {
                    remoteChunkLoader.update(sl, chunkPosition());
                    if (remoteCameraOnCraft) streamCameraChunks(sl, rp);
                }
            } else {
                if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
                driveBoat(0f, 0f, true);
            }
        } else {
            if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
            DroneMode mode = getAutoMode();
            org.restor.droneage.component.FirmwareType fw = firmware();
            if (mode.isAutonomous() && fw != null) {
                ServerPlayer owner = resolveCompanionOwner();
                if (!autonomousTick(owner, fw)) {
                    driveBoat(0f, 0f, true);
                }
            } else {
                if (mode.isAutonomous()) entityData.set(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
                driveBoat(0f, 0f, true);
            }
        }
        super.tick();
        keepAfloat();
        syncBoatVisuals();
    }

    private void keepAfloat() {
        double target = boatWaterY();
        if (Double.isNaN(target)) return;
        double newY = Math.abs(getY() - target) <= 0.015 ? target : getY() + (target - getY()) * 0.5;
        if (Math.abs(newY - getY()) > 1.0e-4) setPos(getX(), newY, getZ());
        Vec3 dm = getDeltaMovement();
        if (Math.abs(dm.y) > 1.0e-4) setDeltaMovement(dm.x, 0.0, dm.z);
    }

    private double boatWaterY() {
        BlockPos p = blockPosition();
        if (level().getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) return p.getY() + 0.82;
        if (level().getFluidState(p.below()).is(net.minecraft.tags.FluidTags.WATER)) return p.getY() - 0.18;
        return Double.NaN;
    }

    private void syncBoatVisuals() {
        entityData.set(DATA_SPEED, serverSimSpeed);
        entityData.set(DATA_STEER, serverSimSteer);
        entityData.set(DATA_BODY_PITCH, serverBodyPitch);
        entityData.set(DATA_BODY_ROLL, serverBodyRoll);
        entityData.set(DATA_WHEEL_SPIN, serverWheelSpin);
        entityData.set(DATA_WHEEL_SPIN_R, serverWheelSpinR);
    }

    private void driveBoat(float throttle, float steer, boolean brake) {
        float dt = 0.05f;
        BlockPos bp = blockPosition();
        boolean onWater = level().getFluidState(bp).is(net.minecraft.tags.FluidTags.WATER)
            || level().getFluidState(bp.below()).is(net.minecraft.tags.FluidTags.WATER);
        if (!onWater) {
            serverSimSpeed = 0f;
            serverSimSteer = 0f;
            throttle = 0f;
            steer = 0f;
            brake = true;
        }
        float speed = serverSimSpeed;
        float accel = 0f;
        if (throttle > 0.05f) {
            if (speed < 0f) accel += BRAKE * throttle;
            else if (speed < maxForwardSpeed()) accel += acceleration() * throttle;
        } else if (throttle < -0.05f) {
            float reverse = -throttle;
            if (speed > 0.15f) accel -= BRAKE * reverse;
            else if (speed > -maxReverseSpeed()) accel -= acceleration() * 0.7f * reverse;
        }
        if (Math.abs(throttle) <= 0.05f && !brake) {
            float drag = Math.min(Math.abs(speed) / dt, DRAG);
            accel -= Math.signum(speed) * drag;
        }
        if (brake) {
            float brakeStep = BRAKE * dt;
            if (Math.abs(speed) <= brakeStep) {
                speed = 0f;
                accel = 0f;
            } else {
                accel -= Math.signum(speed) * BRAKE;
            }
        }
        speed = Mth.clamp(speed + accel * dt, -maxReverseSpeed(), maxForwardSpeed());
        if (Math.abs(speed) < 0.03f && Math.abs(throttle) <= 0.05f) speed = 0f;

        steer = Mth.clamp(steer, -1f, 1f);
        float yawRate = 0f;
        if (Math.abs(steer) > 0.05f) {
            float speedFactor = Mth.clamp((Math.abs(speed) + 0.5f) / 2.2f, 0.35f, 1f);
            yawRate = steer * turnRate() * speedFactor * (speed < -0.05f ? -1f : 1f);
            setYRot(Mth.wrapDegrees(getYRot() + yawRate * dt));
        }
        serverSimSpeed = speed;
        serverSimSteer = steer;
        float targetPitch = Math.abs(speed) < 0.1f ? 0f : Mth.clamp(accel * 0.25f, -3.5f, 3.5f);
        float targetRoll = -steer * Mth.clamp(Math.abs(speed) / 4f, 0f, 1f) * 5f;
        serverBodyPitch += (targetPitch - serverBodyPitch) * 0.18f;
        serverBodyRoll += (targetRoll - serverBodyRoll) * 0.18f;
        float turnSpeed = (float) Math.toRadians(yawRate) * trackHalf();
        float spinL = (float) Math.toDegrees((speed + turnSpeed) * dt / WHEEL_RADIUS_M);
        float spinR = (float) Math.toDegrees((speed - turnSpeed) * dt / WHEEL_RADIUS_M);
        serverWheelSpin = Mth.wrapDegrees(serverWheelSpin + spinL);
        serverWheelSpinR = Mth.wrapDegrees(serverWheelSpinR + spinR);
        double yawRad = Math.toRadians(getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        Vec3 cur = getDeltaMovement();
        setDeltaMovement(fx * speed * dt, cur.y, fz * speed * dt);
    }

    // ------------------------------------------------------------------ modules / cargo

    private static EntityDataAccessor<ItemStack> slotData(int index) {
        return switch (index) {
            case SLOT_MODULE_AUX -> DATA_SLOT_ITEM_1;
            case SLOT_CARGO_0 -> DATA_SLOT_ITEM_2;
            case SLOT_CARGO_1 -> DATA_SLOT_ITEM_3;
            case SLOT_WEAPON -> DATA_SLOT_ITEM_4;
            case SLOT_AMMO -> DATA_SLOT_ITEM_5;
            case 6 -> DATA_SLOT_ITEM_6;
            case 7 -> DATA_SLOT_ITEM_7;
            case 8 -> DATA_SLOT_ITEM_8;
            case 9 -> DATA_SLOT_ITEM_9;
            case 10 -> DATA_SLOT_ITEM_10;
            case SLOT_WEAPON_2 -> DATA_SLOT_ITEM_11;
            default -> DATA_SLOT_ITEM_0;
        };
    }

    @Override public SimpleContainer slotItemContainer(int index) { return slotItems[index]; }
    @Override public SimpleContainer slotInventory(int index) { return slotInventories[index]; }
    @Override public boolean hasCargoModule() { return entityData.get(DATA_HAS_MODULE); }
    @Override public boolean hasCombatModule() { return entityData.get(DATA_HAS_COMBAT); }
    @Override public boolean hasMineModule() { return entityData.get(DATA_HAS_MINE); }
    @Override public boolean hasAnyModule() { return hasCargoModule() || hasCombatModule() || hasMineModule() || hasRocketModule() || hasWarheadModule() || hasDroneLauncherModule(); }
    @Override public boolean isSlotUnlocked(int index) {
        if (index == SLOT_MODULE || index == SLOT_MODULE_AUX) return true;
        if (index == SLOT_CARGO_0 || index == SLOT_CARGO_1) return hasCargoModule();
        if (index == SLOT_WEAPON_2) return hasDualGunModule();
        return index == SLOT_WEAPON || (index >= SLOT_AMMO && index <= SLOT_AMMO_END) ? hasCombatModule() : false;
    }
    @Override public ItemStack getSlotItem(int index) {
        if (index < 0 || index >= SLOT_COUNT) return ItemStack.EMPTY;
        return entityData.get(slotData(index)).copy();
    }
    @Override public boolean hasOpenableInSlot(int index) {
        return index >= 0 && index < CONTAINER_SLOTS && isSlotUnlocked(index)
            && RoverEntity.isOpenable(slotItems[index].getItem(0));
    }

    private void onSlotChanged(int index) {
        if (level().isClientSide()) return;
        ItemStack now = slotItems[index].getItem(0);
        if (index <= SLOT_AMMO_END || index == SLOT_WEAPON_2) entityData.set(slotData(index), now.copy());
        net.minecraft.world.item.Item nowItem = now.getItem();
        if (lastSlotItems[index] != nowItem) {
            if (index < CONTAINER_SLOTS && !slotInventories[index].isEmpty()) {
                Containers.dropContents(level(), blockPosition(), slotInventories[index]);
                slotInventories[index].clearContent();
            }
            lastSlotItems[index] = nowItem;
        }
        if (index == SLOT_MODULE || index == SLOT_MODULE_AUX) {
            ItemStack m0 = slotItems[SLOT_MODULE].getItem(0);
            ItemStack m1 = slotItems[SLOT_MODULE_AUX].getItem(0);
            boolean nowCargo = RoverEntity.isCargoModule(m0) || RoverEntity.isCargoModule(m1);
            boolean nowCombat = RoverEntity.isCombatModule(m0) || RoverEntity.isCombatModule(m1);
            boolean nowMine = RoverEntity.isMineModule(m0) || RoverEntity.isMineModule(m1);
            if (nowCargo != entityData.get(DATA_HAS_MODULE)) {
                entityData.set(DATA_HAS_MODULE, nowCargo);
                if (!nowCargo) { dropSlot(SLOT_CARGO_0); dropSlot(SLOT_CARGO_1); }
            }
            if (nowCombat != entityData.get(DATA_HAS_COMBAT)) {
                entityData.set(DATA_HAS_COMBAT, nowCombat);
                if (!nowCombat) {
                    dropSlot(SLOT_WEAPON);
                    for (int i = SLOT_AMMO; i < SLOT_COUNT; i++) dropSlot(i);
                }
            }
            entityData.set(DATA_HAS_MINE, nowMine);
            dropExcessMines();
            dropExcessDrones();
            dropExcessAgs();
            if (hasGrenadeLauncherModule() && getAgsAmmo() < agsCapacity()
                && (index <= SLOT_MODULE_AUX || (index >= SLOT_AMMO && index <= SLOT_AMMO_END))) {
                fillAgsBelt(null);
            }
            if (!hasDualGunModule()) {
                entityData.set(DATA_ACTIVE_GUN, 0);
                if (!slotItems[SLOT_WEAPON_2].isEmpty()) dropSlot(SLOT_WEAPON_2);
            }
            if (firmware() == null && getAutoMode().isAutonomous()) {
                entityData.set(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
                autoTarget = null;
            }
        }
    }

    private void dropSlot(int index) {
        if (level().isClientSide()) return;
        if (!slotItems[index].isEmpty()) Containers.dropContents(level(), blockPosition(), slotItems[index]);
        if (index < CONTAINER_SLOTS && !slotInventories[index].isEmpty()) {
            Containers.dropContents(level(), blockPosition(), slotInventories[index]);
            slotInventories[index].clearContent();
        }
        slotItems[index].clearContent();
        if (index <= SLOT_AMMO_END || index == SLOT_WEAPON_2) entityData.set(slotData(index), ItemStack.EMPTY);
        lastSlotItems[index] = net.minecraft.world.item.Items.AIR;
    }

    private void dropCargo() {
        if (level().isClientSide()) return;
        for (int i = 0; i < SLOT_COUNT; i++) dropSlot(i);
        entityData.set(DATA_HAS_MODULE, false);
        entityData.set(DATA_HAS_COMBAT, false);
        entityData.set(DATA_HAS_MINE, false);
        dropExcessMines();
        dropExcessDrones();
        dropExcessAgs();
        entityData.set(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
        autoTarget = null;
    }

    // ------------------------------------------------------------------ firmware / AI

    @Override
    public org.restor.droneage.component.FirmwareType firmware() {
        for (int i = 0; i < 2; i++) {
            ItemStack stack = entityData.get(slotData(i));
            if (!stack.isEmpty() && stack.getItem() instanceof org.restor.droneage.component.FirmwareItem fi) {
                return fi.getFirmwareType();
            }
        }
        return null;
    }

    @Override public DroneMode getAutoMode() { return DroneMode.byOrdinal(entityData.get(DATA_AUTO_MODE)); }
    @Override public boolean isAutonomous() { return getAutoMode().isAutonomous(); }

    public void claimOwner(Player player) {
        if (!level().isClientSide() && companionOwnerId == null && player != null) {
            companionOwnerId = player.getUUID();
        }
    }

    @Override public boolean isAutonomousCraft() { return getAutoMode().isAutonomous(); }
    @Override public UUID getDroneOwnerId() { return companionOwnerId; }
    @Override public void claimDroneOwner(Player player) { claimOwner(player); }

    private ServerPlayer resolveCompanionOwner() {
        if (companionOwnerId == null || level().getServer() == null) return null;
        ServerPlayer p = level().getServer().getPlayerList().getPlayer(companionOwnerId);
        return p != null && !p.isRemoved() && p.level() == level() ? p : null;
    }

    public void setGuardAnchor(BlockPos pos) { anchor = pos; }
    public boolean isRecalled() {
        return recalled;
    }

    public void setRecalled(boolean value) {
        recalled = value;
        if (value) autoTarget = null;
    }

    @Override
    public void cycleMode(Player player) {
        org.restor.droneage.component.FirmwareType fw = firmware();
        if (fw == null) {
            player.displayClientMessage(Component.translatable("msg.droneage.mode_needs_firmware"), true);
            return;
        }
        setAutoMode(fw.next(getAutoMode()), player);
    }

    public void setAutoMode(DroneMode mode, Player player) {
        if (level().isClientSide()) return;
        autoTarget = null;
        targetScanCooldown = 0;
        aiStuckTicks = 0;
        aiReverseTicks = 0;
        if (mode.isAutonomous()) {
            claimOwner(player);
            if (mode.isAnchored() && anchor == null) anchor = blockPosition();
        } else {
            recalled = false;
        }
        entityData.set(DATA_AUTO_MODE, mode.ordinal());
        if (player != null) {
            player.displayClientMessage(Component.translatable("msg.droneage.mode_set",
                Component.translatable(mode.translationKey())), true);
        }
    }

    private boolean autonomousTick(ServerPlayer owner, org.restor.droneage.component.FirmwareType fw) {
        DroneMode mode = getAutoMode();
        boolean needsOwner = mode == DroneMode.FOLLOW || mode == DroneMode.GUARD_PLAYER;
        if (needsOwner && owner == null) return false;
        if (mode.isAnchored() && anchor == null) anchor = blockPosition();

        if (!recalled && (mode.engagesHostiles() || mode == DroneMode.PATROL)) {
            refreshAutoTarget(owner, fw);
        }
        Vec3 center = mode.isAnchored()
            ? Vec3.atCenterOf(anchor)
            : owner != null ? owner.position() : position();
        boolean engaging = autoTarget != null && autoTarget.isAlive() && fw.canFight();
        Vec3 goal = null;
        if (engaging) {
            Vec3 to = autoTarget.position().subtract(position());
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            if (flat > 10.0) goal = autoTarget.position();
        } else if (mode == DroneMode.PATROL || mode == DroneMode.GUARD_AREA) {
            patrolPhase += 0.025f;
            double radius = mode == DroneMode.PATROL ? 8.0 : 5.0;
            goal = center.add(Math.cos(patrolPhase) * radius, 0.0, Math.sin(patrolPhase) * radius);
        } else if (mode == DroneMode.GUARD_PLAYER) {
            if (center.distanceToSqr(position()) > 49.0) goal = center;
        } else if (mode == DroneMode.FOLLOW) {
            if (owner != null && owner.position().distanceToSqr(position()) > 20.25) goal = owner.position();
        }

        double beforeX = getX();
        double beforeZ = getZ();
        float throttle = 0f;
        float steer = 0f;
        boolean brake = false;
        if (engaging) {
            Vec3 to = autoTarget.position().subtract(position());
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            float yawErr = Mth.wrapDegrees(desiredYaw - getYRot());
            steer = Mth.clamp(yawErr / 30f, -1f, 1f);
            boolean inRange = to.lengthSqr() <= 14.0 * 14.0;
            brake = inRange;
            if (!inRange) throttle = 0.55f;
        } else if (goal != null) {
            Vec3 delta = goal.subtract(position());
            double flat = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
            if (flat > 1.8) {
                float desiredYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
                float yawErr = Mth.wrapDegrees(desiredYaw - getYRot());
                steer = Mth.clamp(yawErr / 35f, -1f, 1f);
                throttle = Math.abs(yawErr) > 75f ? 0.18f : Mth.clamp((float) (flat / 6.0), 0.25f, 0.75f);
                if (flat < 3.5) throttle = 0.2f;
            } else {
                brake = true;
            }
        } else {
            brake = true;
        }

        if (aiReverseTicks > 0) {
            aiReverseTicks--;
            throttle = -0.65f;
            steer = -steer;
            brake = false;
        } else {
            double moved = Math.hypot(getX() - aiLastX, getZ() - aiLastZ);
            if (Math.abs(throttle) > 0.05f && moved < 0.02) {
                aiStuckTicks++;
                if (aiStuckTicks > 30) {
                    aiStuckTicks = 0;
                    aiReverseTicks = 22;
                    patrolPhase += 1.1f;
                }
            } else {
                aiStuckTicks = 0;
            }
        }
        driveBoat(throttle, steer, brake);
        aiLastX = beforeX;
        aiLastZ = beforeZ;

        if (owner != null && engaging && hasCombatModule()) {
            aiWeaponTick(owner, autoTarget);
        }
        return true;
    }

    private void refreshAutoTarget(ServerPlayer owner, org.restor.droneage.component.FirmwareType fw) {
        Vec3 post = getAutoMode().isAnchored() && anchor != null
            ? Vec3.atCenterOf(anchor) : owner != null ? owner.position() : position();
        if (autoTarget != null && (autoTarget.isRemoved() || !autoTarget.isAlive()
            || autoTarget.distanceToSqr(post) > GUARD_RADIUS * GUARD_RADIUS * 2.25)) {
            autoTarget = null;
        }
        if (--targetScanCooldown > 0) return;
        targetScanCooldown = 10;
        if (fw == null || !(fw.canFight() || fw.marksTargets())) {
            autoTarget = null;
            return;
        }
        LivingEntity best = null;
        double bestSqr = Double.MAX_VALUE;
        AABB area = AABB.ofSize(post, GUARD_RADIUS * 2, GUARD_RADIUS, GUARD_RADIUS * 2);
        for (Monster m : level().getEntitiesOfClass(Monster.class, area)) {
            if (!m.isAlive()) continue;
            if (owner != null && (owner.isAlliedTo(m) || m.isAlliedTo(owner))) continue;
            if (m.distanceToSqr(post) > GUARD_RADIUS * GUARD_RADIUS) continue;
            if (fw.marksTargets()) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK_DURATION, 0, false, false));
            }
            double d = m.distanceToSqr(this);
            if (d < bestSqr) { bestSqr = d; best = m; }
        }
        autoTarget = fw.canFight() ? best : null;
    }

    private void aiWeaponTick(ServerPlayer owner, LivingEntity target) {
        if (weaponCooldown > 0) return;
        if (distanceToSqr(target) > 14.0 * 14.0) return;
        Vec3 from = weaponPivotWorld();
        Vec3 to = target.getEyePosition();
        boolean clear = level().clip(new net.minecraft.world.level.ClipContext(from, to,
            net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType()
            == net.minecraft.world.phys.HitResult.Type.MISS;
        if (!clear) return;
        fireCombatToward(owner, to);
    }

    // ------------------------------------------------------------------ weapon / interaction

    @Override public int getActiveGunIndex() { return entityData.get(DATA_ACTIVE_GUN); }
    @Override public void setActiveGunIndex(int value) {
        entityData.set(DATA_ACTIVE_GUN, hasDualGunModule() ? (Math.max(0, value) & 1) : 0);
    }
    private int activeWeaponSlot() {
        return SLOT_WEAPON;
    }
    private ItemStack activeWeaponStack() { return slotItems[activeWeaponSlot()].getItem(0); }
    @Override public int getWeaponReloadTicks() { return entityData.get(DATA_WEAPON_RELOAD); }
    @Override public int getMortarRange() { return entityData.get(DATA_MORTAR_RANGE); }
    @Override public void setMortarRange(int meters) {
        entityData.set(DATA_MORTAR_RANGE, RoverUnit.clampMortarRange(meters));
    }
    @Override public boolean hasMortarCannonMode() { return entityData.get(DATA_MORTAR_CANNON); }
    @Override public void setMortarCannonMode(boolean value) { entityData.set(DATA_MORTAR_CANNON, value); }

    @Override
    public void switchActiveGun(ServerPlayer player) {
        if (level().isClientSide() || !hasDualGunModule()) return;
        int next = 1 - getActiveGunIndex();
        setActiveGunIndex(next);
        if (player != null) {
            ItemStack stack = activeWeaponStack();
            Component name = stack.isEmpty() ? Component.translatable("msg.droneage.no_weapon") : stack.getHoverName();
            player.sendSystemMessage(Component.translatable("msg.droneage.gun_switched", name));
        }
        level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.DART.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.6f);
    }

    // ------------------------------------------------------------------ rocket pod / warhead

    @Override public int getRocketAmmo() { return entityData.get(DATA_ROCKET_AMMO); }
    @Override public void setRocketAmmo(int value) { entityData.set(DATA_ROCKET_AMMO, Math.max(0, Math.min(rocketCapacity(), value))); }
    @Override public int getMineApAmmo() { return entityData.get(DATA_MINE_AP); }
    @Override public void setMineApAmmo(int value) { entityData.set(DATA_MINE_AP, Math.max(0, Math.min(mineCapacity(), value))); }
    @Override public int getMineAtAmmo() { return entityData.get(DATA_MINE_AT); }
    @Override public void setMineAtAmmo(int value) { entityData.set(DATA_MINE_AT, Math.max(0, Math.min(mineCapacity(), value))); }

    @Override public int getDroneLauncherAmmo() { return entityData.get(DATA_DRONE_AMMO); }
    @Override public void setDroneLauncherAmmo(int value) {
        entityData.set(DATA_DRONE_AMMO, Math.max(0, Math.min(droneCapacity(), value)));
    }

    @Override public int getAgsAmmo() { return entityData.get(DATA_AGS_AMMO); }
    @Override public void setAgsAmmo(int value) {
        entityData.set(DATA_AGS_AMMO, Math.max(0, Math.min(agsCapacity(), value)));
    }

    private int fillAgsBelt(ServerPlayer player) {
        if (agsBeltFilling) return 0;
        int cap = agsCapacity();
        int need = cap - getAgsAmmo();
        if (need <= 0) return 0;
        agsBeltFilling = true;
        int loaded = 0;
        try {
            for (int i = SLOT_AMMO; i <= SLOT_AMMO_END && loaded < need; i++) {
                ItemStack st = slotItems[i].getItem(0);
                if (!st.isEmpty() && st.is(org.restor.droneage.item.ModItems.AMMO_AGS.get())) {
                    int take = Math.min(st.getCount(), need - loaded);
                    ItemStack rest = st.copy();
                    rest.shrink(take);
                    slotItems[i].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
                    loaded += take;
                }
            }
            if (loaded < need && player != null) {
                var inv = player.getInventory();
                for (int i = 0; i < inv.getContainerSize() && loaded < need; i++) {
                    ItemStack st = inv.getItem(i);
                    if (!st.isEmpty() && st.is(org.restor.droneage.item.ModItems.AMMO_AGS.get())) {
                        int take = Math.min(st.getCount(), need - loaded);
                        st.shrink(take);
                        inv.setChanged();
                        loaded += take;
                    }
                }
            }
            if (loaded > 0) setAgsAmmo(getAgsAmmo() + loaded);
        } finally {
            agsBeltFilling = false;
        }
        return loaded;
    }

    private boolean reloadAgsModule(ServerPlayer player) {
        if (!hasGrenadeLauncherModule() || getAgsAmmo() >= agsCapacity()) return false;
        if (fillAgsBelt(player) <= 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.gun_no_ammo",
                Component.translatable(org.restor.droneage.item.ModItems.AMMO_AGS.get().getDescriptionId())));
            return false;
        }
        weaponCooldown = AGS_RELOAD_TICKS;
        player.displayClientMessage(Component.translatable("msg.droneage.ags_reload"), true);
        return true;
    }

    private void dropExcessAgs() {
        if (level().isClientSide()) return;
        int cap = agsCapacity();
        int cur = getAgsAmmo();
        if (cur > cap) {
            int excess = cur - cap;
            setAgsAmmo(cap);
            while (excess > 0) {
                int n = Math.min(64, excess);
                spawnAtLocation(new ItemStack(org.restor.droneage.item.ModItems.AMMO_AGS.get(), n));
                excess -= n;
            }
        }
    }

    @Override
    public void loadDroneLauncher(ServerPlayer player, ItemStack held) {
        if (level().isClientSide() || held == null || held.isEmpty()) return;
        if (!hasDroneLauncherModule()) {
            player.sendSystemMessage(Component.translatable("msg.droneage.drone_launcher_no_module"));
            return;
        }
        if (!(held.getItem() instanceof org.restor.droneage.item.DroneItem)) return;
        if (getDroneLauncherAmmo() >= droneCapacity()) {
            player.sendSystemMessage(Component.translatable("msg.droneage.drone_launcher_full"));
            return;
        }
        int slot = -1;
        for (int i = 0; i < droneBay.getContainerSize(); i++) {
            if (droneBay.getItem(i).isEmpty()) { slot = i; break; }
        }
        if (slot < 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.drone_launcher_full"));
            return;
        }
        ItemStack stored = held.copy();
        stored.setCount(1);
        droneBay.setItem(slot, stored);
        if (!player.getAbilities().instabuild) held.shrink(1);
        int n = 0;
        for (int i = 0; i < droneBay.getContainerSize(); i++) if (!droneBay.getItem(i).isEmpty()) n++;
        setDroneLauncherAmmo(n);
        player.sendSystemMessage(Component.translatable("msg.droneage.drone_launcher_loaded",
            getDroneLauncherAmmo(), droneCapacity()));
        level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.PAYLOAD_RELEASE.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.15f);
    }

    private void dropExcessDrones() {
        if (level().isClientSide()) return;
        int cap = droneCapacity();
        int n = 0;
        for (int i = 0; i < droneBay.getContainerSize(); i++) if (!droneBay.getItem(i).isEmpty()) n++;
        for (int i = droneBay.getContainerSize() - 1; i >= 0 && n > cap; i--) {
            ItemStack st = droneBay.getItem(i);
            if (st.isEmpty()) continue;
            droneBay.setItem(i, ItemStack.EMPTY);
            spawnAtLocation(st);
            n--;
        }
        setDroneLauncherAmmo(n);
    }

    @Override
    public void loadMines(ServerPlayer player, ItemStack held) {
        if (level().isClientSide() || held == null || held.isEmpty()) return;
        boolean isAp = held.is(org.restor.droneage.item.ModItems.MINE_AP.get());
        boolean isAt = held.is(org.restor.droneage.item.ModItems.MINE_AT.get());
        if (!isAp && !isAt) return;
        if (!hasMineModule()) {
            player.sendSystemMessage(Component.translatable("msg.droneage.mine_no_module"));
            return;
        }
        int cost = isAt ? 4 : 1;
        int space = mineCapacity() - mineAmmo();
        int maxCount = space / cost;
        if (maxCount <= 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.mine_full"));
            return;
        }
        int take = Math.min(maxCount, held.getCount());
        if (take <= 0) return;
        if (isAp) setMineApAmmo(getMineApAmmo() + take);
        else setMineAtAmmo(getMineAtAmmo() + take);
        if (!player.getAbilities().instabuild) held.shrink(take);
        player.sendSystemMessage(Component.translatable("msg.droneage.mine_loaded",
            getMineApAmmo(), getMineAtAmmo(), mineAmmo(), mineCapacity()));
        level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.PAYLOAD_RELEASE.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.1f);
    }

    @Override public org.restor.droneage.warhead.WarheadType getWarhead() { return org.restor.droneage.warhead.WarheadType.byId(entityData.get(DATA_WARHEAD)); }
    @Override public void setWarhead(org.restor.droneage.warhead.WarheadType type) { if (type != null) entityData.set(DATA_WARHEAD, type.id()); }
    @Override public float warheadCapacityKg() { return 64.0f; }

    @Override
    public void loadRockets(ServerPlayer player, ItemStack held) {
        if (level().isClientSide() || held == null || held.isEmpty()) return;
        if (!hasRocketModule()) {
            player.sendSystemMessage(Component.translatable("msg.droneage.rocket_no_pod"));
            return;
        }
        int space = rocketCapacity() - getRocketAmmo();
        if (space <= 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.rocket_full"));
            return;
        }
        int take = Math.min(space, held.getCount());
        if (take <= 0) return;
        setRocketAmmo(getRocketAmmo() + take);
        if (!player.getAbilities().instabuild) held.shrink(take);
        player.sendSystemMessage(Component.translatable("msg.droneage.rocket_loaded", getRocketAmmo(), rocketCapacity()));
        level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.PAYLOAD_RELEASE.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.1f);
    }

    public void dropMine(ServerPlayer player) {
        if (level().isClientSide() || mineCooldown > 0 || !hasMineModule()) return;
        boolean wantAt = player.getMainHandItem().is(org.restor.droneage.item.ModItems.MINE_AT.get())
            || player.getOffhandItem().is(org.restor.droneage.item.ModItems.MINE_AT.get());
        int ap = getMineApAmmo(), at = getMineAtAmmo();
        boolean infinite = org.restor.droneage.rules.ServerRule.INFINITE_AMMO.on();
        boolean useAt;
        if (wantAt) useAt = at > 0 || ap <= 0;
        else useAt = ap <= 0 && at > 0;
        if (!infinite) {
            int available = useAt ? at : ap;
            if (available <= 0) {
                player.sendSystemMessage(Component.translatable("msg.droneage.mine_empty"));
                return;
            }
            if (useAt) setMineAtAmmo(at - 1);
            else setMineApAmmo(ap - 1);
        }
        double yawRad = Math.toRadians(getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double bx = getX() - fx * 1.45, bz = getZ() - fz * 1.45;
        Vec3 from = new Vec3(bx, getY() + 0.6, bz);
        Vec3 to = new Vec3(bx, getY() - 2.0, bz);
        net.minecraft.world.phys.BlockHitResult hit = level().clip(new net.minecraft.world.level.ClipContext(
            from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        Vec3 atPos = hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
            ? hit.getLocation().add(0.0, 0.02, 0.0) : new Vec3(bx, getY() + 0.05, bz);
        MineEntity mine = new MineEntity(ModEntities.MINE.get(), level());
        mine.setAntiTank(useAt);
        mine.setOwnerUuid(player.getUUID());
        mine.setPos(atPos);
        if (!level().addFreshEntity(mine)) {
            if (!infinite) {
                if (useAt) setMineAtAmmo(getMineAtAmmo() + 1);
                else setMineApAmmo(getMineApAmmo() + 1);
            }
            return;
        }
        mineCooldown = 10;
    }

    private void dropMineStack(net.minecraft.world.item.Item item, int count) {
        if (count <= 0 || level().isClientSide()) return;
        ItemStack stack = new ItemStack(item, count);
        spawnAtLocation(stack);
    }

    private void dropExcessMines() {
        if (level().isClientSide()) return;
        int cap = mineCapacity();
        int ap = getMineApAmmo(), at = getMineAtAmmo();
        while (ap + at * 4 > cap) {
            if (at > 0) { at--; dropMineStack(org.restor.droneage.item.ModItems.MINE_AT.get(), 1); }
            else if (ap > 0) { ap--; dropMineStack(org.restor.droneage.item.ModItems.MINE_AP.get(), 1); }
            else break;
        }
        setMineApAmmo(ap);
        setMineAtAmmo(at);
    }

    @Override
    public void fireRocket(ServerPlayer player) {
        if (level().isClientSide() || !hasRocketModule() || rocketCooldown > 0) return;
        boolean infinite = org.restor.droneage.rules.ServerRule.INFINITE_AMMO.on();
        if (!infinite && getRocketAmmo() <= 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.rocket_empty"));
            return;
        }
        if (!infinite) setRocketAmmo(getRocketAmmo() - 1);
        float podYaw = Mth.wrapDegrees(Math.round(Mth.wrapDegrees(player.getYRot() - getYRot()) / 5f) * 5f);
        float podElev = Math.round(Mth.clamp(-player.getXRot(), 0f, 45f) / 5f) * 5f;
        double yawRad = Math.toRadians(getYRot() + podYaw);
        double pitchRad = Math.toRadians(-podElev);
        Vec3 dir = new Vec3(-Math.sin(yawRad) * Math.cos(pitchRad),
            -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad)).normalize();
        float rs = rocketPodCount() > 1 ? 0.68f : 0.80f;
        float hullDeck = isBoat() ? -0.08125f : isTracked() ? 0.034f : -0.02375f;
        float pivotZ = isBoat() ? 0.03f : isTracked() ? 0.29f : 0.20f;
        float podLift = 0.0f;
        if (hasCargoModule()) {
            if (isBoat()) pivotZ -= 0.16f;
            else podLift = 0.22f;
        }
        double ms = modelScale();
        double entityYaw = Math.toRadians(getYRot());
        double localX = 0.0;
        double localZ = pivotZ * ms;
        double px = getX() - localX * Math.cos(entityYaw) + Math.sin(entityYaw) * localZ;
        double pz = getZ() - localX * Math.sin(entityYaw) - Math.cos(entityYaw) * localZ;
        double py = getY() + getBbHeight() * 0.5 + (hullDeck - 0.005f + podLift + 0.275f * rs) * ms
            + 0.12 * Math.sin(Math.toRadians(podElev));
        Vec3 launch = new Vec3(px, py, pz).add(dir.scale(0.40 + 0.25 * rs));
        AssaultRocketEntity rocket = new AssaultRocketEntity(level(), launch.x, launch.y, launch.z);
        rocket.setOwner(player);
        rocket.shoot(dir.x, dir.y, dir.z, 5.3f, 0.8f);
        rocket.setDeltaMovement(rocket.getDeltaMovement().add(getDeltaMovement()));
        level().addFreshEntity(rocket);
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, launch.x, launch.y, launch.z, 8, 0.12, 0.12, 0.12, 0.03);
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, launch.x, launch.y, launch.z, 14, 0.16, 0.16, 0.16, 0.05);
        }
        rocketCooldown = 10;
        level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.WARHEAD_ARM.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.0f, 1.3f);
    }

    @Override
    public void selfDestructWarhead(ServerPlayer actor) {
        if (level().isClientSide()) return;
        if (!hasWarheadModule()) {
            if (actor != null) actor.sendSystemMessage(Component.translatable("msg.droneage.warhead_no_module"));
            return;
        }
        org.restor.droneage.warhead.WarheadType type = getWarhead();
        if (!getPassengers().isEmpty()) ejectPassengers();
        if (remotePilotId != null) endRemoteControl();
        Vec3 at = position().add(0.0, getBbHeight() * 0.5, 0.0);
        WarheadDetonation.detonate(level(), this, at, type, 2.0f, 1.6f);
        discard();
    }

    public void fireCombatWeapon(ServerPlayer player, boolean freshClick) {
        fireCombatWeapon(player, freshClick, null);
    }

    public void fireCombatWeapon(ServerPlayer player, boolean freshClick, Vec3 muzzleLocal) {
        fireCombatWeapon(player, freshClick, muzzleLocal, false);
    }

    public void fireCombatWeapon(ServerPlayer player, boolean freshClick, Vec3 muzzleLocal, boolean secondary) {
        if (level().isClientSide() || !hasCombatModule()) return;
        if (secondary && (!hasDualGunModule() || slotItems[SLOT_WEAPON_2].getItem(0).isEmpty())) return;
        double cooldown = secondary ? weaponCooldown2 : weaponCooldown;
        if (cooldown > 0) return;
        ItemStack weapon = secondary ? slotItems[SLOT_WEAPON_2].getItem(0) : activeWeaponStack();
        if (weapon.isEmpty() && (secondary || (!hasGrenadeLauncherModule() && !hasMortarModule()))) return;
        if (!freshClick && !weapon.isEmpty() && org.restor.droneage.combat.WeaponSupport.requiresFreshClick(weapon)) return;
        float aimYaw = Mth.clamp(Mth.wrapDegrees(player.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW);
        float aimPitch = Mth.clamp(player.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN);
        double yawRad = Math.toRadians(getYRot() + aimYaw);
        double pitchRad = Math.toRadians(aimPitch);
        Vec3 dir = new Vec3(-Math.sin(yawRad) * Math.cos(pitchRad),
            -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad)).normalize();
        dischargeCombatWeapon(player, dir, muzzleLocal, aimYaw, aimPitch, secondary);
    }

    private boolean fireCombatToward(ServerPlayer player, Vec3 point) {
        if (level().isClientSide() || weaponCooldown > 0 || !hasCombatModule()) return false;
        ItemStack weapon = activeWeaponStack();
        if (weapon.isEmpty() && !hasGrenadeLauncherModule() && !hasMortarModule()) return false;
        Vec3 dir = point.subtract(weaponPivotWorld());
        if (dir.lengthSqr() < 1.0e-4) return false;
        return dischargeCombatWeapon(player, dir.normalize(), null, 0f, 0f, false);
    }

    private boolean dischargeCombatWeapon(ServerPlayer player, Vec3 dir, Vec3 muzzleLocal,
                                          float aimYaw, float aimPitch, boolean secondary) {
        if (level().isClientSide()) return false;
        if (!secondary && activeWeaponStack().isEmpty() && (hasGrenadeLauncherModule() || hasMortarModule())) {
            return fireBuiltInModule(player, dir);
        }
        int weaponSlot = secondary && hasDualGunModule() ? SLOT_WEAPON_2 : SLOT_WEAPON;
        ItemStack weapon = slotItems[weaponSlot].getItem(0);
        if (weapon.isEmpty() || level().isClientSide()) return false;
        double cooldown = secondary ? weaponCooldown2 : weaponCooldown;
        if (cooldown > 0) return false;
        int ammoSlot = findCompatibleAmmoSlot(weapon);
        ItemStack ammo = ammoSlot >= 0 ? slotItems[ammoSlot].getItem(0) : ItemStack.EMPTY;
        Vec3 muzzle = weaponMuzzle(dir, muzzleLocal, aimYaw, aimPitch, secondary);
        Vec3 shotOrigin = !secondary && weapon.getItem() instanceof org.restor.droneage.combat.ModGunItem
            ? shotCameraOrigin().add(dir.scale(0.2)) : muzzle;
        projectilePickImmuneUntil = level().getGameTime() + 4;
        org.restor.droneage.combat.WeaponSupport.FireResult result =
            org.restor.droneage.combat.WeaponSupport.fire((net.minecraft.server.level.ServerLevel) level(),
                player, weapon, ammo, shotOrigin, dir);
        if (!result.fired()) return false;
        double base = Math.max(0.0, result.cooldownTicks());
        double newCooldown = secondary ? weaponCooldown2 : weaponCooldown;
        newCooldown = Math.max(-1.0, Math.min(0.0, newCooldown)) + base;
        if (secondary) weaponCooldown2 = newCooldown; else weaponCooldown = newCooldown;
        if (result.updatedWeapon() != null) {
            slotItems[weaponSlot].setItem(0, result.updatedWeapon().isEmpty()
                ? ItemStack.EMPTY : result.updatedWeapon().copy());
        }
        if (result.consumeAmmo() && ammoSlot >= 0 && !ammo.isEmpty() && !player.getAbilities().instabuild) {
            ItemStack rest = ammo.copy();
            rest.shrink(1);
            slotItems[ammoSlot].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
        }
        if (level() instanceof ServerLevel sl) {
            spawnShotEffects(player, slotItems[weaponSlot].getItem(0), muzzle, dir, sl);
        }
        return true;
    }

    private boolean fireBuiltInModule(ServerPlayer player, Vec3 dir) {
        if (weaponCooldown > 0) return false;
        boolean mortar = hasMortarModule();
        if (!mortar && !hasGrenadeLauncherModule()) return false;
        net.minecraft.server.level.ServerLevel sl = (net.minecraft.server.level.ServerLevel) level();
        boolean freeAmmo = player.getAbilities().instabuild || org.restor.droneage.rules.ServerRule.INFINITE_AMMO.on();
        Vec3 origin;
        org.restor.droneage.entity.WeaponShellEntity shell;
        if (mortar) {
            if (!consumeModuleAmmo(player, org.restor.droneage.item.ModItems.MORTAR_SHELL.get())) {
                weaponCooldown = 10;
                return false;
            }
            boolean cannon = hasMortarCannonMode();
            double mortarYaw = Math.toRadians(player.getYRot());
            Vec3 hdir = new Vec3(-Math.sin(mortarYaw), 0.0, Math.cos(mortarYaw));
            double range = getMortarRange();
            float elevDeg = RoverUnit.mortarAimingElevation(cannon, getMortarRange(), player.getXRot());
            Vec3[] pose = RoverUnit.mortarLaunchPose(getX(), getY(), getZ(), getYRot(), getBbHeight(),
                modelScale(), isBoat(), isTracked(), getBodyPitch(), getBodyRoll(), hasDualGunModule(),
                player.getYRot(), elevDeg);
            origin = pose[0];
            shell = new org.restor.droneage.entity.WeaponShellEntity(
                sl, origin.x, origin.y, origin.z, player,
                org.restor.droneage.combat.ModGunItem.Kind.MORTAR, 32.0f, 4.0f);
            Vec3 launch = cannon
                ? pose[1].scale(RoverUnit.MORTAR_CANNON_SPEED)
                : RoverUnit.solveMortarVelocity(hdir, range, origin.y, getY() + 0.05);
            shell.setDeltaMovement(launch);
        } else {
            if (!freeAmmo && getAgsAmmo() <= 0) {
                if (fillAgsBelt(player) <= 0) {
                    player.sendSystemMessage(Component.translatable("msg.droneage.gun_no_ammo",
                        Component.translatable(org.restor.droneage.item.ModItems.AMMO_AGS.get().getDescriptionId())));
                    weaponCooldown = 10;
                    return false;
                }
                weaponCooldown = AGS_RELOAD_TICKS;
                player.displayClientMessage(Component.translatable("msg.droneage.ags_reload"), true);
                return false;
            }
            if (!freeAmmo) setAgsAmmo(getAgsAmmo() - 1);
            origin = weaponPivotWorld().add(dir.scale(0.35)).add(0.0, 0.12, 0.0);
            shell = new org.restor.droneage.entity.WeaponShellEntity(
                sl, origin.x, origin.y, origin.z, player,
                org.restor.droneage.combat.ModGunItem.Kind.AGS, 10.0f, 2.0f);
            shell.shoot(dir.x, dir.y, dir.z, 2.60f, 0.85f);
            shell.setDeltaMovement(shell.getDeltaMovement().add(0.0, 0.25, 0.0));
        }
        level().addFreshEntity(shell);
        sl.playSound(null, origin.x, origin.y, origin.z, org.restor.droneage.sound.ModSounds.DART.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.15f, mortar ? 0.55f : 0.85f);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, origin.x, origin.y, origin.z,
            8, 0.08, 0.08, 0.08, 0.02);
        if (mortar) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, origin.x, origin.y, origin.z,
                6, 0.12, 0.12, 0.12, 0.02);
        }
        weaponCooldown = mortar ? MORTAR_RELOAD_TICKS : 4.0;
        if (mortar) entityData.set(DATA_WEAPON_RELOAD, MORTAR_RELOAD_TICKS);
        return true;
    }

    private boolean consumeModuleAmmo(ServerPlayer player, net.minecraft.world.item.Item ammoItem) {
        if (player.getAbilities().instabuild || org.restor.droneage.rules.ServerRule.INFINITE_AMMO.on()) return true;
        for (int i = SLOT_AMMO; i <= SLOT_AMMO_END; i++) {
            ItemStack st = slotItems[i].getItem(0);
            if (!st.isEmpty() && st.is(ammoItem)) {
                ItemStack rest = st.copy();
                rest.shrink(1);
                slotItems[i].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
                return true;
            }
        }
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (!st.isEmpty() && st.is(ammoItem)) {
                st.shrink(1);
                inv.setChanged();
                return true;
            }
        }
        player.sendSystemMessage(Component.translatable("msg.droneage.gun_no_ammo",
            Component.translatable(ammoItem.getDescriptionId())));
        return false;
    }

    public void reloadCombatWeapon(ServerPlayer player) {
        if (level().isClientSide() || weaponCooldown > 0 || !hasCombatModule()) return;
        if (activeWeaponStack().isEmpty() && hasGrenadeLauncherModule()) {
            reloadAgsModule(player);
            return;
        }
        int weaponSlot = activeWeaponSlot();
        ItemStack weapon = slotItems[weaponSlot].getItem(0);
        if (weapon.isEmpty()) return;
        ServerLevel sl = (ServerLevel) level();
        int[] order = new int[SLOT_COUNT];
        int n = 0;
        for (int i = SLOT_AMMO; i < SLOT_COUNT; i++) {
            ItemStack st = slotItems[i].getItem(0);
            if (!st.isEmpty() && org.restor.droneage.combat.WeaponSupport.isCompatibleAmmo(weapon, st)) order[n++] = i;
        }
        for (int i = SLOT_AMMO; i < SLOT_COUNT; i++) {
            ItemStack st = slotItems[i].getItem(0);
            if (!st.isEmpty() && !org.restor.droneage.combat.WeaponSupport.isCompatibleAmmo(weapon, st)) order[n++] = i;
        }
        boolean any = false;
        int cooldown = 0;
        for (int k = 0; k < n; k++) {
            int slot = order[k];
            ItemStack candidate = slotItems[slot].getItem(0);
            if (candidate.isEmpty()) continue;
            org.restor.droneage.combat.WeaponSupport.ReloadResult result =
                org.restor.droneage.combat.WeaponSupport.reload(sl, player, weapon, candidate);
            if (!result.reloaded()) continue;
            any = true;
            cooldown = Math.max(cooldown, result.cooldownTicks());
            if (result.updatedWeapon() != null) {
                weapon = result.updatedWeapon().isEmpty() ? ItemStack.EMPTY : result.updatedWeapon().copy();
                slotItems[weaponSlot].setItem(0, weapon);
            }
            if (weapon.isEmpty()) break;
            if (result.updatedAmmo() != null) {
                slotItems[slot].setItem(0, result.updatedAmmo().isEmpty() ? ItemStack.EMPTY : result.updatedAmmo().copy());
            } else if (result.ammoConsumed() > 0) {
                ItemStack stack = slotItems[slot].getItem(0);
                if (!stack.isEmpty()) {
                    ItemStack rest = stack.copy();
                    rest.shrink(Math.min(rest.getCount(), result.ammoConsumed()));
                    slotItems[slot].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
                }
            }
        }
        if (!any) {
            org.restor.droneage.combat.WeaponSupport.ReloadResult result =
                org.restor.droneage.combat.WeaponSupport.reload(sl, player, weapon, ItemStack.EMPTY);
            if (result.reloaded()) {
                any = true;
                cooldown = result.cooldownTicks();
                if (result.updatedWeapon() != null) {
                    slotItems[weaponSlot].setItem(0, result.updatedWeapon().isEmpty()
                        ? ItemStack.EMPTY : result.updatedWeapon().copy());
                }
            }
        }
        if (any) weaponCooldown = Math.max(1, cooldown);
    }

    /** World-space camera-anchor lens used as the true crosshair ray origin for built-in guns. */
    private Vec3 shotCameraOrigin() {
        double s = modelScale() / 16.0;
        org.joml.Vector3f v = new org.joml.Vector3f(12.3f - 8.0f, 17.15f - 8.0f, 12.3f - 8.0f);
        v.rotateZ((float) Math.toRadians(getBodyRoll()));
        v.rotateX((float) Math.toRadians(getBodyPitch()));
        v.rotateY((float) Math.toRadians(180.0f - getYRot()));
        double baseY = getY() + getBbHeight() * 0.5 + (isBoat() ? 0.25 : 0.0);
        return new Vec3(getX() + v.x * s, baseY + v.y * s, getZ() + v.z * s);
    }

    private Vec3 weaponPivotWorld() {
        double yawRad = Math.toRadians(getYRot());
        boolean dual = hasDualGunModule();
        double moduleScale = 0.75;
        double deck = isBoat() ? -0.08125 : isTracked() ? 0.034 : -0.02375;
        double moduleY = deck + (dual ? 0.253125 : 0.2375) * moduleScale;
        double localY = moduleY + (dual ? -0.00625 : 0.021875) * moduleScale;
        double localZ = -0.03 + (dual ? -0.109375 : -0.134375) * moduleScale;
        double oy = localY * modelScale();
        double oz = localZ * modelScale();
        return new Vec3(getX() + oz * Math.sin(yawRad),
            getY() + getBbHeight() * 0.5 + 0.25 + oy,
            getZ() - oz * Math.cos(yawRad));
    }

    private Vec3 weaponMuzzle(Vec3 dir) {
        return weaponMuzzle(dir, 0f, false);
    }

    private Vec3 weaponMuzzle(Vec3 dir, float aimYaw, boolean secondary) {
        Vec3 base = weaponPivotWorld().add(0.0, 0.06, 0.0);
        if (hasDualGunModule()) {
            double yawRad = Math.toRadians(getYRot() + aimYaw);
            double off = (secondary ? 1.0 : -1.0) * 0.203125 * 0.75 * modelScale();
            base = base.add(-Math.cos(yawRad) * off, 0.0, -Math.sin(yawRad) * off);
        }
        return base.add(dir.scale(0.65));
    }

    /** Weapon muzzle: absolute world point captured from the client's rendered gun pose. */
    private Vec3 weaponMuzzle(Vec3 dir, Vec3 muzzleWorld, float aimYaw, float aimPitch, boolean secondary) {
        if (muzzleWorld != null) {
            double d2 = muzzleWorld.distanceToSqr(weaponPivotWorld());
            if (d2 > 0.01 && d2 < 49.0) return muzzleWorld;
        }
        return weaponMuzzle(dir, aimYaw, secondary);
    }

    private void spawnShotEffects(ServerPlayer player, ItemStack weapon, Vec3 muzzle, Vec3 dir, ServerLevel sl) {
        if (!RoverEntity.isModWeaponPublic(weapon)) return;
        Vec3 far = muzzle.add(dir.scale(120.0));
        net.minecraft.world.phys.BlockHitResult hit = sl.clip(new net.minecraft.world.level.ClipContext(
            muzzle, far, net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this));
        Vec3 target = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? far : hit.getLocation();
        boolean hitBlock = hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS;
        int hitDir = hit.getDirection().ordinal();
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
            new org.restor.droneage.network.RoverShotEffectPacket(weapon.copy(),
                muzzle.x, muzzle.y, muzzle.z, dir.x, dir.y, dir.z,
                target.x, target.y, target.z, hitBlock, hitDir, 1.0f));
        if (RoverEntity.isPointBlankWeaponPublic(weapon)) {
            ShellCasingEntity.eject(sl, muzzle, dir, getDeltaMovement(), getYRot());
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        org.restor.droneage.entity.CarriedCargoEntity carried = org.restor.droneage.entity.CargoCarry.findCarried(player);
        if (carried != null) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                org.restor.droneage.entity.CargoCarry.putIntoRover(this, carried, sp);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        net.minecraft.world.item.ItemStack held = player.getItemInHand(hand);
        if (org.restor.droneage.warhead.WarheadLoading.isWarhead(held)) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) {
                if (!hasWarheadModule()) sp.sendSystemMessage(Component.translatable("msg.droneage.warhead_no_module"));
                else org.restor.droneage.warhead.WarheadLoading.swap(sp, held, getWarhead(), warheadCapacityKg(), this::setWarhead);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.is(org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get())) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) loadRockets(sp, held);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.is(org.restor.droneage.item.ModItems.MINE_AP.get())
            || held.is(org.restor.droneage.item.ModItems.MINE_AT.get())) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) loadMines(sp, held);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.getItem() instanceof org.restor.droneage.item.RcTransmitterItem) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                claimOwner(sp);
                org.restor.droneage.item.RcLink.toggleBinding(sp, held, this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) openCargoMenu(sp);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            claimOwner(sp);
            if (firmware() != null) {
                cycleMode(sp);
            } else {
                sp.displayClientMessage(Component.translatable("msg.droneage.boat_no_firmware"), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ remote control

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-remote");

    public boolean hasRemotePilot() { return remotePilotId != null; }

    public boolean isRemotePilot(ServerPlayer player) {
        return remotePilotId != null && remotePilotId.equals(player.getUUID());
    }

    public void beginRemoteControl(ServerPlayer player) {
        LOG.info("[FPV-REMOTE] boat beginRemoteControl player={} existing={}", player.getGameProfile().getName(), remotePilotId);
        if (level().isClientSide || remotePilotId != null) return;
        claimOwner(player);
        remotePilotId = player.getUUID();
        remoteThrottle = 0f;
        remoteSteer = 0f;
        remoteInputTimeout = 0;
        remoteCameraOnCraft = false;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
            new org.restor.droneage.network.LineOfSightPacket(getId()));
    }

    @Override
    public boolean hasAnyPilot() { return remotePilotId != null; }

    @Override
    public boolean isActiveDummy(java.util.UUID dummy) {
        return dummyId != null && dummyId.equals(dummy);
    }

    private PilotReturn pilotHome(ServerPlayer pilot) {
        if (dummyId != null && level() instanceof ServerLevel sl
            && sl.getEntity(dummyId) instanceof OperatorDummyEntity dummy) {
            return PilotReturn.at(dummy);
        }
        return org.restor.droneage.entity.PilotSessions.home(pilot);
    }

    private void spawnDummy(ServerPlayer player, Vec3 at) {
        if (!(level() instanceof ServerLevel sl)) return;
        discardDummy();
        OperatorDummyEntity dummy = ModEntities.OPERATOR_DUMMY.get().create(sl);
        if (dummy == null) return;
        dummy.setPos(at.x, at.y, at.z);
        dummy.setYRot(player.getYRot());
        dummy.bindTo(this, player.getUUID());
        net.minecraft.world.item.ItemStack held = org.restor.droneage.item.RcLink.heldTransmitter(player);
        dummy.setRadio(held.isEmpty() ? new net.minecraft.world.item.ItemStack(org.restor.droneage.item.ModItems.RC_TRANSMITTER.get()) : held);
        dummy.setHeadGear(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        sl.addFreshEntity(dummy);
        dummyId = dummy.getUUID();
    }

    private void discardDummy() {
        if (dummyId != null && level() instanceof ServerLevel sl
            && sl.getEntity(dummyId) instanceof OperatorDummyEntity dummy) {
            dummy.discard();
        }
        dummyId = null;
    }

    public void endRemoteControl() {
        LOG.info("[FPV-REMOTE] boat endRemoteControl pilot={}", remotePilotId);
        if (remotePilotId == null) return;
        if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
        ServerPlayer p = level().getServer() != null
            ? level().getServer().getPlayerList().getPlayer(remotePilotId) : null;
        remotePilotId = null;
        remoteThrottle = 0f;
        remoteSteer = 0f;
        remoteInputTimeout = 0;
        if (remoteCameraOnCraft) {
            remoteCameraOnCraft = false;
            if (level() instanceof ServerLevel sl) {
                remoteStream.clear(sl);
                beginChunkResync(p);
            }
            if (p != null) {
                PilotReturn home = pilotHome(p);
                if (p.getCamera() == this) p.setCamera(p);
                if (home != null) sendBackWithoutChangingCamera(p, home);
                p.setInvisible(false);
                p.setInvulnerable(dummyPilotWasInvulnerable);
                PilotSessions.syncFlagsToSelf(p);
                discardDummy();
                LOG.info("[FPV-REMOTE] boat camera exit home={} now=({},{},{})",
                    home == null ? "null" : home.pos().toString(),
                    String.format("%.2f", p.getX()), String.format("%.2f", p.getY()), String.format("%.2f", p.getZ()));
                org.restor.droneage.entity.PilotSessions.close(p);
            }
        }
        if (p != null) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,
                new org.restor.droneage.network.LineOfSightPacket(-1));
        }
    }

    public void toggleRemoteCamera(ServerPlayer player) {
        LOG.info("[FPV-REMOTE] boat toggleRemoteCamera player={} onCraft={} goggles={} eye={} pose={} h={}",
            player.getScoreboardName(), remoteCameraOnCraft,
            org.restor.droneage.item.RcLink.hasGoggles(player), getEyeHeight(), getPose(), getBbHeight());
        if (level().isClientSide || !isRemotePilot(player)) return;
        if (!remoteCameraOnCraft) {
            if (!org.restor.droneage.item.RcLink.hasGoggles(player)) {
                player.displayClientMessage(
                    net.minecraft.network.chat.Component.translatable("msg.droneage.need_goggles"), true);
                return;
            }
            remoteCameraOnCraft = true;
            resyncTicks = 0;
            PilotReturn stationKeep = new PilotReturn(player.level().dimension(), player.position());
            org.restor.droneage.entity.PilotSessions.open(player, this, stationKeep);
            dummyPilotWasInvulnerable = player.isInvulnerable();
            player.setInvulnerable(true);
            player.setInvisible(true);
            PilotSessions.syncFlagsToSelf(player);
            spawnDummy(player, stationKeep.pos());
            player.setCamera(this);
            sendBackWithoutChangingCamera(player, stationKeep);
            player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable("msg.droneage.camera_drone"), true);
        } else {
            remoteCameraOnCraft = false;
            if (level() instanceof ServerLevel sl) {
                remoteStream.clear(sl);
                beginChunkResync(player);
            }
            PilotReturn home = pilotHome(player);
            org.restor.droneage.entity.PilotSessions.close(player);
            if (player.getCamera() == this) player.setCamera(player);
            if (home != null) sendBackWithoutChangingCamera(player, home);
            player.setInvisible(false);
            player.setInvulnerable(dummyPilotWasInvulnerable);
            PilotSessions.syncFlagsToSelf(player);
            discardDummy();
            LOG.info("[FPV-REMOTE] boat camera off home={} now=({},{},{})",
                home == null ? "null" : home.pos().toString(),
                String.format("%.2f", player.getX()), String.format("%.2f", player.getY()), String.format("%.2f", player.getZ()));
            player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable("msg.droneage.camera_player"), true);
        }
    }
    private void streamCameraChunks(ServerLevel sl, ServerPlayer pilot) {
        int vd = sl.getServer() != null ? sl.getServer().getPlayerList().getViewDistance() : 8;
        remoteStream.update(sl, pilot, chunkPosition(), Math.max(4, Math.min(vd, 12)), 16);
    }
    private void beginChunkResync(ServerPlayer pilot) {
        if (pilot == null) return;
        resyncPilotId = pilot.getUUID();
        resyncTicks = 40;
    }
    private void tickChunkResync() {
        if (resyncTicks <= 0 || !(level() instanceof ServerLevel sl)) return;
        if (resyncPilotId != null && sl.getServer() != null) {
            ServerPlayer p = sl.getServer().getPlayerList().getPlayer(resyncPilotId);
            if (p != null) {
                int vd = sl.getServer().getPlayerList().getViewDistance();
                remoteStream.update(sl, p, p.chunkPosition(), Math.max(4, Math.min(vd, 12)), 32);
            }
        }
        if (--resyncTicks <= 0) {
            remoteStream.clear(sl);
            resyncPilotId = null;
        }
    }
    /** NeoForge's ServerPlayer#setCamera teleports the body to the camera entity; undo that. */
    private static void sendBackWithoutChangingCamera(ServerPlayer player, PilotReturn home) {
        if (!(player.level() instanceof ServerLevel sl)) return;
        if (home == null) return;
        player.stopRiding();
        player.teleportTo(home.pos().x, home.pos().y, home.pos().z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }
    public void setRemoteDrive(float throttle, float steer) {
        remoteThrottle = Mth.clamp(throttle, -1f, 1f);
        remoteSteer = Mth.clamp(steer, -1f, 1f);
        remoteInputTimeout = 10;
    }

    private ServerPlayer resolveRemotePilot() {
        if (remotePilotId == null) return null;
        ServerPlayer p = level().getServer() != null
            ? level().getServer().getPlayerList().getPlayer(remotePilotId) : null;
        if (p == null || p.isRemoved() || p.level() != level()) {
            endRemoteControl();
            return null;
        }
        var tx = org.restor.droneage.item.RcLink.activeTransmitter(p);
        if (!org.restor.droneage.item.RcLink.hasTransmitter(p) || distanceTo(p) > org.restor.droneage.item.RcLink.range(tx)) {
            endRemoteControl();
            return null;
        }
        return p;
    }

    @Override
    public void openCargoMenu(ServerPlayer player) {
        if (!level().isClientSide()) player.openMenu(this, buf -> buf.writeInt(getId()));
    }

    @Override
    public void openChestMenu(ServerPlayer player, int index) {
        if (level().isClientSide() || index < 0 || index >= CONTAINER_SLOTS) return;
        if (!hasOpenableInSlot(index)) return;
        player.openMenu(new net.minecraft.world.SimpleMenuProvider(
            (id, inv, p) -> new net.minecraft.world.inventory.ChestMenu(
                net.minecraft.world.inventory.MenuType.GENERIC_9x3, id, inv, slotInventories[index], 3),
            Component.translatable("container.droneage.rover_cargo.chest_n", index + 1)));
    }

    @Override
    public Component getDisplayName() { return Component.translatable("container.droneage.rover_cargo"); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new org.restor.droneage.menu.RoverCargoMenu(id, inv, this);
    }

    // ------------------------------------------------------------------ drone deploy carrier

    @Override
    public net.minecraft.world.Container[] carrierContainers() {
        return slotItems;
    }

    @Override
    public boolean hasFpvDrone() {
        if (hasDroneLauncherModule() && getDroneLauncherAmmo() > 0) return true;
        return CraftTransport.has(slotItems, CraftTransport.CraftType.FPV_DRONE);
    }

    @Override
    public void deployFpvDrone(ServerPlayer player) {
        if (level().isClientSide()) return;
        if (hasDroneLauncherModule() && launchDroneFromBay(player)) return;
        CraftTransport.deploy(this, player, CraftTransport.CraftType.FPV_DRONE, slotItems);
    }

    private boolean launchDroneFromBay(ServerPlayer player) {
        for (int i = 0; i < droneBay.getContainerSize(); i++) {
            ItemStack st = droneBay.getItem(i);
            if (st.isEmpty() || !(st.getItem() instanceof org.restor.droneage.item.DroneItem)) continue;
            double yawRad = Math.toRadians(getYRot());
            double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
            Vec3 pos = new Vec3(getX() + fx * 1.7, getY() + getBbHeight() * 0.5 + 0.75, getZ() + fz * 1.7);
            Vec3 vel = new Vec3(fx * 0.85, 0.22, fz * 0.85);
            Entity spawned = CraftTransport.spawn((net.minecraft.server.level.ServerLevel) level(), player,
                st.copy(), pos, getYRot(), vel, CraftTransport.CraftType.FPV_DRONE);
            if (spawned == null) return false;
            ItemStack rest = st.copy();
            rest.shrink(1);
            droneBay.setItem(i, rest.isEmpty() ? ItemStack.EMPTY : rest);
            int n = 0;
            for (int k = 0; k < droneBay.getContainerSize(); k++) if (!droneBay.getItem(k).isEmpty()) n++;
            setDroneLauncherAmmo(n);
            player.displayClientMessage(Component.translatable("msg.droneage.drone_launched"), true);
            level().playSound(null, getX(), getY(), getZ(), org.restor.droneage.sound.ModSounds.LAUNCH.get(),
                net.minecraft.sounds.SoundSource.PLAYERS, 0.9f, 1.1f);
            return true;
        }
        player.displayClientMessage(Component.translatable("msg.droneage.drone_launcher_empty"), true);
        return false;
    }

    @Override
    public boolean canDeployCraft(ServerPlayer player) {
        return player.distanceToSqr(this) <= 36.0 && (companionOwnerId == null || companionOwnerId.equals(player.getUUID()));
    }

    // ------------------------------------------------------------------ telemetry / interface

    @Override public float getSpeed() { return entityData.get(DATA_SPEED); }
    @Override public float getSteer() { return entityData.get(DATA_STEER); }
    @Override public float getBodyPitch() { return entityData.get(DATA_BODY_PITCH); }
    @Override public float getBodyRoll() { return entityData.get(DATA_BODY_ROLL); }
    @Override public float getCamYaw() { return entityData.get(DATA_CAM_YAW); }
    @Override public float getCamPitch() { return entityData.get(DATA_CAM_PITCH); }
    @Override public float getWheelSpinDegrees(float partialTick) { return getLeftWheelSpinDegrees(partialTick); }
    @Override public float getLeftWheelSpinDegrees(float partialTick) {
        float base = entityData.get(DATA_WHEEL_SPIN);
        float track = getSpeed() * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
        return base + (Math.abs(track) < 0.03f ? 0f : track);
    }
    @Override public float getRightWheelSpinDegrees(float partialTick) {
        float base = entityData.get(DATA_WHEEL_SPIN_R);
        float track = getSpeed() * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
        return base + (Math.abs(track) < 0.03f ? 0f : track);
    }

    // ------------------------------------------------------------------ persistence / damage

    @Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("MortarCannonMode")) setMortarCannonMode(tag.getBoolean("MortarCannonMode"));
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_SPEED, 0f);
        serverSimSpeed = 0f;
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotItems[i].fromTag(tag.getList("Slot" + i, net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
            if (i < CONTAINER_SLOTS) {
                slotInventories[i].fromTag(tag.getList("SlotInv" + i, net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
            }
            lastSlotItems[i] = slotItems[i].getItem(0).getItem();
            if (i <= SLOT_AMMO_END || i == SLOT_WEAPON_2) entityData.set(slotData(i), slotItems[i].getItem(0).copy());
        }
        droneBay.fromTag(tag.getList("DroneBay", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        ItemStack m0 = slotItems[SLOT_MODULE].getItem(0);
        ItemStack m1 = slotItems[SLOT_MODULE_AUX].getItem(0);
        entityData.set(DATA_HAS_MODULE, RoverEntity.isCargoModule(m0) || RoverEntity.isCargoModule(m1));
        entityData.set(DATA_HAS_COMBAT, RoverEntity.isCombatModule(m0) || RoverEntity.isCombatModule(m1));
        entityData.set(DATA_HAS_MINE, RoverEntity.isMineModule(m0) || RoverEntity.isMineModule(m1));
        {
            int droneCount = 0;
            for (int i = 0; i < droneBay.getContainerSize(); i++) if (!droneBay.getItem(i).isEmpty()) droneCount++;
            setDroneLauncherAmmo(droneCount);
        }
        setAgsAmmo(tag.getInt("AgsAmmo"));
        entityData.set(DATA_ROCKET_AMMO, Math.max(0, Math.min(rocketCapacity(), tag.getInt("RocketAmmo"))));
        {
            int mineCap = mineCapacity();
            int savedAp = Math.max(0, tag.getInt("MineAP"));
            int savedAt = Math.max(0, tag.getInt("MineAT"));
            if (savedAt * 4 > mineCap) savedAt = mineCap / 4;
            if (savedAp > mineCap - savedAt * 4) savedAp = mineCap - savedAt * 4;
            setMineApAmmo(savedAp);
            setMineAtAmmo(savedAt);
        }
        if (tag.contains("Warhead")) setWarhead(org.restor.droneage.warhead.WarheadType.byId(tag.getString("Warhead")));
        entityData.set(DATA_ACTIVE_GUN, tag.getInt("ActiveGun") & 1);
        companionOwnerId = tag.hasUUID("CompanionOwner") ? tag.getUUID("CompanionOwner") : null;
        anchor = tag.contains("AnchorX")
            ? new BlockPos(tag.getInt("AnchorX"), tag.getInt("AnchorY"), tag.getInt("AnchorZ")) : null;
        entityData.set(DATA_AUTO_MODE, DroneMode.byOrdinal(tag.getInt("AutoMode")).ordinal());
        autoTarget = null;
        targetScanCooldown = 0;
        aiStuckTicks = 0;
        aiReverseTicks = 0;
        recalled = false;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        tag.putBoolean("MortarCannonMode", hasMortarCannonMode());
        super.addAdditionalSaveData(tag);
        for (int i = 0; i < SLOT_COUNT; i++) {
            tag.put("Slot" + i, slotItems[i].createTag(registryAccess()));
            if (i < CONTAINER_SLOTS) {
                tag.put("SlotInv" + i, slotInventories[i].createTag(registryAccess()));
            }
        }
        tag.put("DroneBay", droneBay.createTag(registryAccess()));
        tag.putInt("AgsAmmo", getAgsAmmo());
        tag.putInt("RocketAmmo", getRocketAmmo());
        tag.putInt("MineAP", getMineApAmmo());
        tag.putInt("MineAT", getMineAtAmmo());
        tag.putString("Warhead", getWarhead().id());
        tag.putInt("ActiveGun", getActiveGunIndex());
        if (companionOwnerId != null) tag.putUUID("CompanionOwner", companionOwnerId);
        if (anchor != null) {
            tag.putInt("AnchorX", anchor.getX());
            tag.putInt("AnchorY", anchor.getY());
            tag.putInt("AnchorZ", anchor.getZ());
        }
        tag.putInt("AutoMode", getAutoMode().ordinal());
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            if (!getPassengers().isEmpty()) ejectPassengers();
            if (reason.shouldDestroy()) dropCargo();
        }
        super.remove(reason);
    }

    @Override
    public boolean isPickable() {
        if (level() == null || level().isClientSide()) return true;
        return level().getGameTime() > projectilePickImmuneUntil;
    }

    @Override
    public boolean isPushable() { return true; }

    @Override
    public void push(Entity pusher) {
        if (remotePilotId != null) return;
        if (DroneCraft.handleEntityPush(this, pusher)) return;
        super.push(pusher);
    }

    @Override
    public void applyPlayerPush(double dx, double dz) {
        if (level().isClientSide()) return;
        if (remotePilotId != null) return;
        move(MoverType.SELF, new Vec3(dx, 0.0, dz));
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (source.getEntity() instanceof Player && hasPassenger(source.getEntity())) return false;
        if (level().isClientSide()) return true;
        boolean explosion = source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (!explosion) {
            ItemStack drop = dropItemStack();
            if (source.getEntity() instanceof Player p) {
                if (!p.getInventory().add(drop)) p.drop(drop, false);
            } else spawnAtLocation(drop);
        }
        dropCargo();
        discard();
        return true;
    }
}
