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
 * 4x4 ground rover. Client-authoritative while the local player drives it (vanilla
 * ServerboundMoveVehiclePacket keeps the server in sync); the server brakes and
 * settles the rover when it is parked.
 */
public class RoverEntity extends Entity implements Pilotable, MenuProvider, DroneCraft, RoverUnit,
        FpvDroneCarrier, SmallPlaneCarrier, LargePlaneCarrier, RoverCarrier, BoatCarrier {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-remote");
    private static final EntityDataAccessor<Float> DATA_SPEED =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_STEER =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WHEEL_SPIN =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_WHEEL_SPIN_R =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BODY_PITCH =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_BODY_ROLL =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CAM_YAW =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DATA_CAM_PITCH =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_HAS_MODULE =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_COMBAT =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HAS_MINE =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ROCKET_AMMO =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MINE_AP =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MINE_AT =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DRONE_AMMO =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_AGS_AMMO =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> DATA_WARHEAD =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_0 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_1 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_2 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_3 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_4 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_5 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_6 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_7 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_8 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_9 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_10 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<ItemStack> DATA_SLOT_ITEM_11 =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_ACTIVE_GUN =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_WEAPON_RELOAD =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MORTAR_RANGE =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MORTAR_CANNON =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_AUTO_MODE =
        SynchedEntityData.defineId(RoverEntity.class, EntityDataSerializers.INT);

    private static final float GRAVITY = 9.81f;
    public static final float MAX_FORWARD = 8f;
    private static final float MAX_REVERSE = 3.5f;
    private static final float ACCEL = 4.5f;
    private static final float BRAKE = 12f;
    private static final float DRAG = 3.5f;
    private static final float WHEEL_RADIUS_M = 0.216f;
    private static final float TANK_TURN_RATE = 85f;
    public static final float MAX_AIM_YAW = 180f;
    public static final float MAX_AIM_UP = 85f;
    public static final float MAX_AIM_DOWN = 60f;
    private static final float TRACK_HALF = 0.6f;

    // Camera sits on the tall front-right mast, looking forward over the hood.
    private static final float CAMERA_MODEL_X = 12.3f;
    private static final float CAMERA_MODEL_Y = 17.15f;
    private static final float CAMERA_MODEL_Z = 13.1f;
    private static final float CAMERA_SCALE = 1.65f;
    // Weapon mount pivot in the same chassis model space as the camera mast.
    private static final float WEAPON_PIVOT_X = 5.4f;
    private static final float WEAPON_PIVOT_Y = 11.55f;
    private static final float WEAPON_PIVOT_Z = 10.15f;

    // Slots 0 and 1 are module slots (cargo/combat/mine layer) or openable containers.
    // The cargo module unlocks slots 2 and 3, the combat module unlocks weapon and ammo.
    public static final int SLOT_MODULE = 0;
    public static final int SLOT_MODULE_AUX = 1;
    public static final int SLOT_CARGO_0 = 2;
    public static final int SLOT_CARGO_1 = 3;
    public static final int SLOT_WEAPON = 4;
    public static final int SLOT_AMMO = 5;
    public static final int AMMO_SLOT_COUNT = 6;
    public static final int SLOT_AMMO_END = SLOT_AMMO + AMMO_SLOT_COUNT - 1;
    public static final int SLOT_WEAPON_2 = 11;
    public static final int SLOT_COUNT = SLOT_WEAPON_2 + 1;
    public static final int CONTAINER_SLOTS = 4;
    public static final int CHEST_INV_SIZE = 27;
    public static final int BUILTIN_CARGO_SLOTS = CHEST_INV_SIZE;
    private final SimpleContainer[] slotItems = new SimpleContainer[SLOT_COUNT];
    private final SimpleContainer[] slotInventories = {
        new SimpleContainer(CHEST_INV_SIZE), new SimpleContainer(CHEST_INV_SIZE),
        new SimpleContainer(CHEST_INV_SIZE), new SimpleContainer(CHEST_INV_SIZE)
    };
    private final net.minecraft.world.item.Item[] lastSlotItems = new net.minecraft.world.item.Item[SLOT_COUNT];
    private final SimpleContainer builtinCargo = new SimpleContainer(BUILTIN_CARGO_SLOTS);
    private final SimpleContainer droneBay = new SimpleContainer(8);
    private boolean agsBeltFilling;
    private double weaponCooldown;
    private double weaponCooldown2;
    private UUID remotePilotId;
    private float remoteThrottle;
    private float remoteSteer;
    private int remoteInputTimeout;
    private boolean remoteCameraOnCraft;
    private final CraftChunkLoader remoteChunkLoader = new CraftChunkLoader();
    private final RemoteChunkStream remoteStream = new RemoteChunkStream();
    private int resyncTicks;
    private java.util.UUID resyncPilotId;
    private int mineCooldown;
    private double rocketCooldown;
    private long projectilePickImmuneUntil = Long.MIN_VALUE;

    private PilotReturn mountReturn;
    private java.util.UUID dummyId;
    private boolean dummyPilotWasInvulnerable;
    private float simulationSpeed;
    private boolean clientDriving;
    private boolean dismountPending;
    // Local-driver visual state kept off the synced entity data; the server
    // computes the broadcast values from vehicle movement packets instead.
    private float localSpeed, localSteer, localWheelSpinL, localWheelSpinR, localBodyPitch, localBodyRoll;
    private boolean serverTrackValid;
    private double serverTrackX, serverTrackZ;
    private float serverTrackYaw;

    // Autonomous firmware state (server authoritative, mode synced for UI).
    private UUID companionOwnerId;
    private LivingEntity autoTarget;
    private BlockPos anchor;
    private int targetScanCooldown;
    private float patrolPhase;
    private int aiStuckTicks;
    private double aiLastX, aiLastZ;
    private int aiReverseTicks;
    private int farmCooldown;
    private int siteCooldown;
    private int scanCooldown;
    private boolean recalled;
    private static final double GUARD_RADIUS = 20.0;
    private static final int MARK_DURATION = 45;

    // Client-only controller override, set from ClientEventHandler before the rover ticks.
    private static boolean clientExternalActive;
    private static float clientExternalThrottle;
    private static float clientExternalSteer;

    public static void setClientExternalInput(boolean active, float throttle, float steer) {
        clientExternalActive = active;
        clientExternalThrottle = throttle;
        clientExternalSteer = steer;
    }

    public RoverEntity(EntityType<?> type, Level level) {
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

    private int clientLerpSteps;
    private double clientLerpX, clientLerpY, clientLerpZ;
    private float clientLerpYRot, clientLerpXRot;

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        this.clientLerpX = x;
        this.clientLerpY = y;
        this.clientLerpZ = z;
        this.clientLerpYRot = yRot;
        this.clientLerpXRot = xRot;
        this.clientLerpSteps = steps;
    }

    @Override public double lerpTargetX() { return clientLerpSteps > 0 ? clientLerpX : getX(); }
    @Override public double lerpTargetY() { return clientLerpSteps > 0 ? clientLerpY : getY(); }
    @Override public double lerpTargetZ() { return clientLerpSteps > 0 ? clientLerpZ : getZ(); }
    @Override public float lerpTargetXRot() { return clientLerpSteps > 0 ? clientLerpXRot : getXRot(); }
    @Override public float lerpTargetYRot() { return clientLerpSteps > 0 ? clientLerpYRot : getYRot(); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && clientLerpSteps > 0) {
            lerpPositionAndRotationStep(clientLerpSteps, clientLerpX, clientLerpY, clientLerpZ, clientLerpYRot, clientLerpXRot);
            clientLerpSteps--;
        }
        if (weaponCooldown > 0) weaponCooldown -= 1.0;
        if (weaponCooldown < -1.0) weaponCooldown = -1.0;
        if (weaponCooldown2 > 0) weaponCooldown2 -= 1.0;
        if (weaponCooldown2 < -1.0) weaponCooldown2 = -1.0;
        if (!level().isClientSide()) {
            int reload = entityData.get(DATA_WEAPON_RELOAD);
            if (reload > 0) entityData.set(DATA_WEAPON_RELOAD, reload - 1);
        }
        if (mineCooldown > 0) mineCooldown--;
        if (rocketCooldown > 0) rocketCooldown -= 1.0;
        if (isNoGravity()) setNoGravity(false);
        if (level().isClientSide()) clientTick();
        else serverTick();
    }

    /** Client-side: freeze local prediction at the exact pose sent with the dismount request. */
    public void beginClientDismount() {
        dismountPending = true;
        clientDriving = false;
        simulationSpeed = 0f;
        localSpeed = 0f;
        localSteer = 0f;
    }

    private void clientTick() {
        Entity cp = getControllingPassenger();
        if (dismountPending) {
            if (!(cp instanceof Player p) || !p.isLocalPlayer()) dismountPending = false;
            else return;
        }
        if (!(cp instanceof Player p) || !p.isLocalPlayer()) {
            clientDriving = false;
            return;
        }
        if (!clientDriving) {
            simulationSpeed = entityData.get(DATA_SPEED);
            localSpeed = simulationSpeed;
            localSteer = entityData.get(DATA_STEER);
            localWheelSpinL = entityData.get(DATA_WHEEL_SPIN);
            localWheelSpinR = entityData.get(DATA_WHEEL_SPIN_R);
            localBodyPitch = entityData.get(DATA_BODY_PITCH);
            localBodyRoll = entityData.get(DATA_BODY_ROLL);
            clientDriving = true;
        }
        float throttle = Mth.clamp(p.zza, -1f, 1f);
        float steer = Mth.clamp(-p.xxa, -1f, 1f);
        if (clientExternalActive) {
            throttle = Mth.clamp(clientExternalThrottle, -1f, 1f);
            steer = Mth.clamp(clientExternalSteer, -1f, 1f);
        }
        drive(throttle, steer, false);
    }

    private void serverTick() {
        if (tickCount % 20 == 0 && hasModuleType(org.restor.droneage.component.ModuleType.EW_JAMMER)) {
            org.restor.droneage.combat.ElectronicWarfare.jam(level(), this);
        }
        tickChunkResync();
        if (remotePilotId != null) {
            ServerPlayer rp = resolveRemotePilot();
            if (rp != null) {
                if (remoteInputTimeout > 0) remoteInputTimeout--;
                float t = remoteInputTimeout > 0 ? remoteThrottle : 0f;
                float st = remoteInputTimeout > 0 ? remoteSteer : 0f;
                entityData.set(DATA_CAM_YAW, Mth.clamp(Mth.wrapDegrees(rp.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW));
                entityData.set(DATA_CAM_PITCH, Mth.clamp(rp.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN));
                drive(t, st, false);
                if (level() instanceof ServerLevel sl) {
                    remoteChunkLoader.update(sl, chunkPosition());
                    if (remoteCameraOnCraft) streamCameraChunks(sl, rp);
                }
                syncParkedOrDrivenVisuals();
                if (level().getGameTime() % 20 == 0) {
                    Vec3 dm = getDeltaMovement();
                    LOG.info("[FPV-REMOTE] rover tick pos=({},{},{}) ground={} onGround={} sim={} speed={} t={} st={} timeout={} delta=({},{},{})",
                        String.format("%.2f", getX()), String.format("%.2f", getY()), String.format("%.2f", getZ()),
                        supportedOnGround(), onGround(), simulationSpeed, getSpeed(), t, st, remoteInputTimeout,
                        String.format("%.3f", dm.x), String.format("%.3f", dm.y), String.format("%.3f", dm.z));
                }
            } else {
                if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
                drive(0f, 0f, true);
            }
            return;
        }
        if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
        Entity cp = getControllingPassenger();
        if (cp != null) {
            if (cp instanceof Player p) {
                entityData.set(DATA_CAM_YAW, Mth.clamp(Mth.wrapDegrees(p.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW));
                entityData.set(DATA_CAM_PITCH, Mth.clamp(p.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN));
            }
            if (!isBoat() && supportedOnGround()) setOnGround(true);
            syncParkedOrDrivenVisuals();
            return;
        }
        entityData.set(DATA_CAM_YAW, 0f);
        entityData.set(DATA_CAM_PITCH, 0f);
        DroneMode mode = getAutoMode();
        org.restor.droneage.component.FirmwareType fw = firmware();
        if (mode.isAutonomous() && fw != null) {
            ServerPlayer owner = resolveCompanionOwner();
            if (autonomousTick(owner, fw)) {
                syncParkedOrDrivenVisuals();
                return;
            }
        } else if (mode.isAutonomous()) {
            entityData.set(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
        }
        serverTrackValid = false;
        settleParked();
    }

    public boolean hasRemotePilot() { return remotePilotId != null; }
    public boolean isRemotePilot(ServerPlayer player) { return remotePilotId != null && remotePilotId.equals(player.getUUID()); }
    public void beginRemoteControl(ServerPlayer player) {
        LOG.info("[FPV-REMOTE] rover beginRemoteControl player={} existing={}", player.getScoreboardName(), remotePilotId);
        if (level().isClientSide || remotePilotId != null) return;
        claimOwner(player);
        remotePilotId = player.getUUID();
        remoteThrottle = 0f; remoteSteer = 0f; remoteInputTimeout = 0;
        remoteCameraOnCraft = false;
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
            new org.restor.droneage.network.LineOfSightPacket(getId()));
    }
    public void endRemoteControl() {
        LOG.info("[FPV-REMOTE] rover endRemoteControl pilot={}", remotePilotId);
        if (remotePilotId == null) return;
        if (level() instanceof ServerLevel sl) remoteChunkLoader.release(sl);
        ServerPlayer p = level().getServer() != null ? level().getServer().getPlayerList().getPlayer(remotePilotId) : null;
        remotePilotId = null; remoteThrottle = 0f; remoteSteer = 0f; remoteInputTimeout = 0;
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
                LOG.info("[FPV-REMOTE] rover camera exit home={} now=({},{},{})",
                    home == null ? "null" : home.pos().toString(),
                    String.format("%.2f", p.getX()), String.format("%.2f", p.getY()), String.format("%.2f", p.getZ()));
                org.restor.droneage.entity.PilotSessions.close(p);
            }
        }
        if (p != null) net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p,
            new org.restor.droneage.network.LineOfSightPacket(-1));
    }
    public void toggleRemoteCamera(ServerPlayer player) {
        LOG.info("[FPV-REMOTE] rover toggleRemoteCamera player={} onCraft={} goggles={} eye={} pose={} h={}",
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
            LOG.info("[FPV-REMOTE] rover camera off home={} now=({},{},{})",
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
        ServerPlayer p = level().getServer() != null ? level().getServer().getPlayerList().getPlayer(remotePilotId) : null;
        if (p == null || p.isRemoved() || p.level() != level()) { endRemoteControl(); return null; }
        var tx = org.restor.droneage.item.RcLink.activeTransmitter(p);
        if (!org.restor.droneage.item.RcLink.hasTransmitter(p) || distanceTo(p) > org.restor.droneage.item.RcLink.range(tx)) { endRemoteControl(); return null; }
        return p;
    }

    private void settleParked() {
        simulationSpeed = 0f;
        if (isBoat() && !Double.isNaN(boatWaterY())) {
            double target = boatWaterY();
            double vy = Mth.clamp((target - getY()) * 0.25, -0.15, 0.15);
            move(MoverType.SELF, new Vec3(0.0, vy, 0.0));
            setDeltaMovement(Vec3.ZERO);
            setOnGround(false);
        } else if (!supportedOnGround()) {
            double vy = getDeltaMovement().y - GRAVITY * 0.05 / 20.0;
            Vec3 before = position();
            move(MoverType.SELF, new Vec3(0.0, vy, 0.0));
            double movedY = position().y - before.y;
            setDeltaMovement(0.0, movedY > 0.0 ? 0.0 : movedY, 0.0);
        } else {
            setOnGround(true);
            setDeltaMovement(Vec3.ZERO);
        }
        entityData.set(DATA_SPEED, 0f);
        entityData.set(DATA_STEER, 0f);
        entityData.set(DATA_BODY_PITCH, 0f);
        entityData.set(DATA_BODY_ROLL, 0f);
    }

    private void syncParkedOrDrivenVisuals() {
        if (!serverTrackValid) {
            serverTrackX = getX();
            serverTrackZ = getZ();
            serverTrackYaw = getYRot();
            serverTrackValid = true;
            return;
        }
        double dx = getX() - serverTrackX;
        double dz = getZ() - serverTrackZ;
        float yawDelta = Mth.wrapDegrees(getYRot() - serverTrackYaw);
        serverTrackX = getX();
        serverTrackZ = getZ();
        serverTrackYaw = getYRot();

        if (Math.abs(dx) < 1.0E-4 && Math.abs(dz) < 1.0E-4) {
            dx = 0.0;
            dz = 0.0;
        }
        if (Math.abs(yawDelta) < 0.02f) yawDelta = 0f;
        double yawRad = Math.toRadians(getYRot());
        double forwardDist = dx * (-Math.sin(yawRad)) + dz * Math.cos(yawRad);
        if (Math.abs(forwardDist) < 1.0E-4) forwardDist = 0.0;
        float speed = remotePilotId != null ? simulationSpeed : (float) (forwardDist / 0.05f);
        if (Math.abs(speed) < 0.03f) speed = 0f;
        if (remotePilotId == null) simulationSpeed = speed;
        float steer = Mth.clamp(yawDelta / (turnRate() * 0.05f) * (speed < -0.05f ? -1f : 1f), -1f, 1f);
        float turnDist = (float) Math.toRadians(yawDelta) * trackHalf();
        float spinL = entityData.get(DATA_WHEEL_SPIN)
            + (float) Math.toDegrees((forwardDist + turnDist) / WHEEL_RADIUS_M);
        float spinR = entityData.get(DATA_WHEEL_SPIN_R)
            + (float) Math.toDegrees((forwardDist - turnDist) / WHEEL_RADIUS_M);
        float roll = -steer * Mth.clamp(Math.abs(speed) / 4f, 0f, 1f) * 5f;
        entityData.set(DATA_SPEED, speed);
        entityData.set(DATA_STEER, steer);
        entityData.set(DATA_WHEEL_SPIN, Mth.wrapDegrees(spinL));
        entityData.set(DATA_WHEEL_SPIN_R, Mth.wrapDegrees(spinR));
        entityData.set(DATA_BODY_PITCH, 0f);
        entityData.set(DATA_BODY_ROLL, roll);
    }

    private void drive(float throttle, float steer, boolean brake) {
        float dt = 0.05f;
        boolean boatWater = isBoat() && !Double.isNaN(boatWaterY());
        boolean grounded = boatWater || supportedOnGround();
        float speed = simulationSpeed;
        float accel = 0f;
        if (grounded) {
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
        } else {
            // Airborne: no traction, no steering, no throttle response.
            steer = 0f;
            if (!brake) speed *= 0.999f;
        }
        // Parking brake works even if the server has not settled onGround yet.
        // Braking must clamp at zero instead of overshooting and flipping sign each tick.
        float brakeStep = BRAKE * dt;
        boolean hardStop = false;
        if (brake) {
            if (Math.abs(speed) <= brakeStep) {
                speed = 0f;
                accel = 0f;
                hardStop = true;
            } else {
                accel -= Math.signum(speed) * BRAKE;
            }
        }
        if (!hardStop) speed = Mth.clamp(speed + accel * dt, -maxReverseSpeed(), maxForwardSpeed());
        if (Math.abs(speed) < 0.03f && (Math.abs(throttle) <= 0.05f || brake)) speed = 0f;
        if (brake && Math.abs(speed) < 0.05f) speed = 0f;

        float speedFactor = Mth.clamp((Math.abs(speed) + 0.5f) / 2.2f, 0.35f, 1f);
        float yawRate = 0f;
        if (grounded && Math.abs(steer) > 0.05f) {
            // Like a real vehicle, steering flips when backing up: S+D swings the rear right.
            yawRate = steer * turnRate() * (speed < -0.05f ? -1f : 1f);
            setYRot(Mth.wrapDegrees(getYRot() + yawRate * dt));
        }
        float turnSpeed = (float) Math.toRadians(yawRate) * trackHalf();
        float leftTrack = speed + turnSpeed;
        float rightTrack = speed - turnSpeed;
        simulationSpeed = speed;

        double yawRad = Math.toRadians(getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double step = speed * dt;
        double dx = fx * step, dz = fz * step;
        Vec3 before = position();
        double vy = getDeltaMovement().y;
        if (boatWater) {
            vy = Mth.clamp((boatWaterY() - getY()) * 0.25, -0.15, 0.15);
        } else if (grounded && vy <= 0) vy = 0;
        else vy -= GRAVITY * dt / 20.0;
        move(MoverType.SELF, new Vec3(dx, vy, dz));
        Vec3 moved = position().subtract(before);
        boolean steppedUp = false;
        if (!isBoat() && grounded && horizontalCollision) {
            // Deterministic step-up: try the lowest free step first so slabs and full
            // blocks both climb cleanly, and send the same final target to the server.
            double remX = before.x + dx - getX();
            double remZ = before.z + dz - getZ();
            for (double h : new double[]{0.5, 1.0}) {
                if (level().noCollision(this, getBoundingBox().move(0.0, h, 0.0))
                    && level().noCollision(this, getBoundingBox().move(remX, h, remZ))) {
                    setPos(getX() + remX, getY() + h, getZ() + remZ);
                    moved = position().subtract(before);
                    steppedUp = true;
                    horizontalCollision = false;
                    break;
                }
            }
        }
        if (horizontalCollision && !steppedUp) speed *= 0.35f;
        // Entity.move clears onGround when moving purely horizontally; restore it
        // from the support probe so the next tick keeps traction and steering.
        boolean stillGrounded = boatWater || supportedOnGround();
        if (stillGrounded && !isBoat()) setOnGround(true);
        if (!isBoat() && grounded && !stillGrounded && !steppedUp && vy <= 0.0) {
            // Snap down small ledges/slabs so the rover does not float and lose steering.
            if (!level().noCollision(this, getBoundingBox().move(0.0, -1.1, 0.0))) {
                double yBefore = getY();
                move(MoverType.SELF, new Vec3(0.0, -1.1, 0.0));
                double snap = getY() - yBefore;
                if (snap < 0.0) {
                    moved = moved.add(0.0, snap, 0.0);
                    stillGrounded = supportedOnGround();
                    if (stillGrounded) setOnGround(true);
                }
            }
        }
        // A block step-up lifts the hitbox in one tick; never carry that lift as
        // upward velocity or the next tick would launch the rover into the sky.
        double storedVy = moved.y;
        if (storedVy > 0.0 || stillGrounded) storedVy = 0.0;
        setDeltaMovement(new Vec3(moved.x, storedVy, moved.z));

        float spinL = localWheelSpinL + (float) Math.toDegrees(leftTrack * dt / WHEEL_RADIUS_M);
        float spinR = localWheelSpinR + (float) Math.toDegrees(rightTrack * dt / WHEEL_RADIUS_M);
        float pitch = localBodyPitch;
        float roll = localBodyRoll;
        float targetPitch = Math.abs(speed) < 0.1f ? 0f : Mth.clamp(accel * 0.25f, -3.5f, 3.5f);
        float targetRoll = -steer * speedFactor * 5.0f;
        pitch += (targetPitch - pitch) * 0.18f;
        roll += (targetRoll - roll) * 0.18f;

        localSpeed = speed;
        localSteer = steer;
        localWheelSpinL = Mth.wrapDegrees(spinL);
        localWheelSpinR = Mth.wrapDegrees(spinR);
        localBodyPitch = pitch;
        localBodyRoll = roll;
    }

    private boolean supportedOnGround() {
        if (onGround()) return true;
        return !level().noCollision(this, getBoundingBox().move(0.0, -0.08, 0.0));
    }

    public float maxForwardSpeed() { return MAX_FORWARD; }
    public float maxReverseSpeed() { return MAX_REVERSE; }
    public float acceleration() { return ACCEL; }
    public float turnRate() { return TANK_TURN_RATE; }
    public float trackHalf() { return TRACK_HALF; }
    public float modelScale() { return CAMERA_SCALE; }
    public boolean isTracked() { return false; }
    public boolean isBoat() { return false; }

    private double boatWaterY() {
        net.minecraft.core.BlockPos p = blockPosition();
        if (level().getFluidState(p).is(net.minecraft.tags.FluidTags.WATER)) return p.getY() + 0.82;
        if (level().getFluidState(p.below()).is(net.minecraft.tags.FluidTags.WATER)) return p.getY() - 0.18;
        return Double.NaN;
    }
    public ItemStack dropItemStack() {
        return new ItemStack(org.restor.droneage.item.ModItems.ROVER_4X4.get());
    }

    public float getSpeed() { return clientDriving ? localSpeed : entityData.get(DATA_SPEED); }
    public float getCamYaw() { return entityData.get(DATA_CAM_YAW); }
    public float getCamPitch() { return entityData.get(DATA_CAM_PITCH); }
    public float getSteer() { return clientDriving ? localSteer : entityData.get(DATA_STEER); }
    public float getBodyPitch() { return clientDriving ? localBodyPitch : entityData.get(DATA_BODY_PITCH); }
    public float getBodyRoll() { return clientDriving ? localBodyRoll : entityData.get(DATA_BODY_ROLL); }
    public float getWheelSpinDegrees(float partialTick) { return getLeftWheelSpinDegrees(partialTick); }
    public float getLeftWheelSpinDegrees(float partialTick) {
        float base = clientDriving ? localWheelSpinL : entityData.get(DATA_WHEEL_SPIN);
        float turn = (float) Math.toRadians(getSteer() * turnRate()) * trackHalf()
            * (getSpeed() < -0.05f ? -1f : 1f);
        float trackSpeed = getSpeed() + turn;
        if (Math.abs(trackSpeed) < 0.03f) return base;
        return base + trackSpeed * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
    }
    public float getRightWheelSpinDegrees(float partialTick) {
        float base = clientDriving ? localWheelSpinR : entityData.get(DATA_WHEEL_SPIN_R);
        float turn = (float) Math.toRadians(getSteer() * turnRate()) * trackHalf()
            * (getSpeed() < -0.05f ? -1f : 1f);
        float trackSpeed = getSpeed() - turn;
        if (Math.abs(trackSpeed) < 0.03f) return base;
        return base + trackSpeed * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
    }

    // ------------------------------------------------------------------ pilot session

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack heldAtUse = player.getItemInHand(hand);
        if (handleTransmitterUse(player, heldAtUse)) {
            return net.minecraft.world.InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (isMobileChest() && isInstalledModule(heldAtUse)) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) installCourierModule(sp, heldAtUse);
            return net.minecraft.world.InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        if (isMobileChest()) {
            org.restor.droneage.entity.CarriedCargoEntity carriedChest = org.restor.droneage.entity.CargoCarry.findCarried(player);
            if (carriedChest != null) {
                if (!level().isClientSide && player instanceof ServerPlayer sp) {
                    org.restor.droneage.entity.CargoCarry.putIntoRover(this, carriedChest, sp);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (player.isSecondaryUseActive()) {
                if (!level().isClientSide() && player instanceof ServerPlayer sp) openCargoMenu(sp);
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide() && player instanceof ServerPlayer sp) claimOwner(sp);
            if (!level().isClientSide() && !hasPassenger(player)) {
                if (player instanceof ServerPlayer sp && !mountPilot(sp)) return InteractionResult.PASS;
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }
        if (heldAtUse.getItem() instanceof org.restor.droneage.item.RouteTabletItem tablet) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) tablet.assignToCraft(sp, this, heldAtUse);
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        org.restor.droneage.component.ModuleType heldModule = moduleType();
        if (org.restor.droneage.agriculture.FarmInteract.canSupply(heldAtUse, heldModule)) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) {
                org.restor.droneage.agriculture.FarmInteract.trySupply(sp, this, hand, heldAtUse, heldModule);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (org.restor.droneage.mining.MiningInteract.canUse(heldAtUse, heldModule)) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) {
                org.restor.droneage.mining.MiningInteract.tryUse(sp, this, hand, heldAtUse, heldModule);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (org.restor.droneage.warhead.WarheadLoading.isWarhead(heldAtUse)) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) {
                if (!hasWarheadModule()) sp.sendSystemMessage(Component.translatable("msg.droneage.warhead_no_module"));
                else org.restor.droneage.warhead.WarheadLoading.swap(sp, heldAtUse, getWarhead(), warheadCapacityKg(), this::setWarhead);
            }
            return InteractionResult.SUCCESS;
        }
        if (heldAtUse.is(org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get())) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) loadRockets(sp, heldAtUse);
            return InteractionResult.SUCCESS;
        }
        if (heldAtUse.is(org.restor.droneage.item.ModItems.MINE_AP.get())
            || heldAtUse.is(org.restor.droneage.item.ModItems.MINE_AT.get())) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) loadMines(sp, heldAtUse);
            return InteractionResult.SUCCESS;
        }
        org.restor.droneage.entity.CarriedCargoEntity carried = org.restor.droneage.entity.CargoCarry.findCarried(player);
        if (carried != null) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                org.restor.droneage.entity.CargoCarry.putIntoRover(this, carried, sp);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) openCargoMenu(sp);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            if (firmware() != null && getAutoMode().isAutonomous()) {
                cycleMode(sp);
                return InteractionResult.SUCCESS;
            }
            claimOwner(sp);
        }
        if (!level().isClientSide() && !hasPassenger(player)) {
            if (player instanceof ServerPlayer sp && !mountPilot(sp)) return InteractionResult.PASS;
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ autonomous firmware

    public org.restor.droneage.component.FirmwareType firmware() {
        for (int i = 0; i < 2; i++) {
            ItemStack stack = entityData.get(slotData(i));
            if (!stack.isEmpty() && stack.getItem() instanceof org.restor.droneage.component.FirmwareItem fi) {
                return fi.getFirmwareType();
            }
        }
        return null;
    }

    /** First installed module across the two rover module slots, or null. */
    public org.restor.droneage.component.ModuleType moduleType() {
        for (int i = 0; i < 2; i++) {
            ItemStack stack = entityData.get(slotData(i));
            if (!stack.isEmpty() && stack.getItem() instanceof org.restor.droneage.component.ModuleItem mi) {
                return mi.getModuleType();
            }
        }
        return null;
    }

    public boolean hasModuleType(org.restor.droneage.component.ModuleType type) {
        for (int i = 0; i < 2; i++) {
            ItemStack stack = entityData.get(slotData(i));
            if (!stack.isEmpty() && stack.getItem() instanceof org.restor.droneage.component.ModuleItem mi
                && mi.getModuleType() == type) return true;
        }
        return false;
    }

    public DroneMode getAutoMode() {
        return DroneMode.byOrdinal(entityData.get(DATA_AUTO_MODE));
    }

    public boolean isAutonomous() {
        return getAutoMode().isAutonomous();
    }

    public void claimOwner(Player player) {
        if (!level().isClientSide() && companionOwnerId == null && player != null) {
            companionOwnerId = player.getUUID();
        }
    }

    private ServerPlayer resolveCompanionOwner() {
        if (companionOwnerId == null || level().getServer() == null) return null;
        ServerPlayer p = level().getServer().getPlayerList().getPlayer(companionOwnerId);
        return p != null && !p.isRemoved() && p.level() == level() ? p : null;
    }

    public void setGuardAnchor(BlockPos pos) {
        anchor = pos;
    }

    public boolean isRecalled() {
        return recalled;
    }

    public void setRecalled(boolean value) {
        recalled = value;
        if (value) autoTarget = null;
    }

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
        if (mode == DroneMode.DELIVER) return deliveryTick(fw);
        if (mode == DroneMode.FARM) return farmTick(fw);
        if (mode == DroneMode.MINE || mode == DroneMode.LUMBER || mode == DroneMode.AQUATIC
            || mode == DroneMode.SCAN) return mineTick(owner, fw);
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
        drive(throttle, steer, brake);
        aiLastX = beforeX;
        aiLastZ = beforeZ;

        if (owner != null && engaging && hasCombatModule()) {
            aiWeaponTick(owner, autoTarget);
        }
        return true;
    }

    private boolean farmTick(org.restor.droneage.component.FirmwareType fw) {
        org.restor.droneage.component.ModuleType module = moduleType();
        if (fw != org.restor.droneage.component.FirmwareType.FARMER
            || !org.restor.droneage.agriculture.FieldOperations.isAgriModule(module)) {
            drive(0f, 0f, true);
            return true;
        }
        org.restor.droneage.agriculture.FieldRegistry.Field field =
            org.restor.droneage.ai.WorkClaims.nearestField(level(), blockPosition(), 96.0, getUUID());
        if (field == null) {
            drive(0f, 0f, true);
            return true;
        }
        double dx = field.pos().getX() + 0.5 - getX();
        double dz = field.pos().getZ() + 0.5 - getZ();
        double flat = Math.hypot(dx, dz);
        float throttle = 0f;
        float steer = 0f;
        boolean brake = false;
        if (flat > 2.2) {
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float yawErr = Mth.wrapDegrees(desiredYaw - getYRot());
            steer = Mth.clamp(yawErr / 35f, -1f, 1f);
            throttle = Math.abs(yawErr) > 75f ? 0.18f : Mth.clamp((float) (flat / 6.0), 0.25f, 0.75f);
            if (flat < 3.5) throttle = 0.2f;
        } else {
            brake = true;
            if (farmCooldown > 0) farmCooldown--;
            else {
                farmCooldown = 10;
                org.restor.droneage.ai.WorkClaims.claimField(level(), field.pos(), getUUID());
                org.restor.droneage.agriculture.FieldOperations.work(level(), field.pos(), field.radius(),
                    module, org.restor.droneage.agriculture.FarmSupply.of(this), 8);
            }
        }
        drive(throttle, steer, brake);
        return true;
    }

    private boolean mineTick(ServerPlayer owner, org.restor.droneage.component.FirmwareType fw) {
        DroneMode mode = getAutoMode();
        org.restor.droneage.component.ModuleType module = moduleType();
        if (fw != org.restor.droneage.component.FirmwareType.MINER
            || !org.restor.droneage.mining.MiningOperations.compatible(mode, module)) {
            drive(0f, 0f, true);
            return true;
        }
        org.restor.droneage.mining.QuarryRegistry.Site site =
            org.restor.droneage.ai.WorkClaims.nearestSite(level(), blockPosition(), 96.0, getUUID());
        if (site == null) {
            drive(0f, 0f, true);
            return true;
        }
        double dx = site.pos().getX() + 0.5 - getX();
        double dz = site.pos().getZ() + 0.5 - getZ();
        double flat = Math.hypot(dx, dz);
        float throttle = 0f;
        float steer = 0f;
        boolean brake = false;
        if (flat > 2.2) {
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float yawErr = Mth.wrapDegrees(desiredYaw - getYRot());
            steer = Mth.clamp(yawErr / 35f, -1f, 1f);
            throttle = Math.abs(yawErr) > 75f ? 0.18f : Mth.clamp((float) (flat / 6.0), 0.25f, 0.75f);
            if (flat < 3.5) throttle = 0.2f;
        } else {
            brake = true;
            if (mode == DroneMode.SCAN) {
                if (scanCooldown > 0) scanCooldown--;
                else {
                    scanCooldown = 60;
                    java.util.Map<String, Integer> counts = org.restor.droneage.mining.OreScanner.scan(
                        level(), site.pos(), site.radius(), site.depth());
                    if (owner != null) {
                        if (counts.isEmpty()) {
                            owner.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                                "msg.droneage.ore_scanner.none"), false);
                        } else {
                            StringBuilder body = new StringBuilder();
                            int total = 0;
                            for (java.util.Map.Entry<String, Integer> e : counts.entrySet()) {
                                total += e.getValue();
                                if (body.length() > 0) body.append(", ");
                                body.append(e.getKey()).append(" x").append(e.getValue());
                            }
                            owner.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                                "msg.droneage.ore_scanner.result", total, body), false);
                        }
                    }
                }
            } else if (siteCooldown > 0) siteCooldown--;
            else {
                siteCooldown = 10;
                org.restor.droneage.ai.WorkClaims.claimSite(level(), site.pos(), getUUID());
                org.restor.droneage.mining.MiningOperations.work(level(), site.pos(), site.radius(), site.depth(),
                    mode, module, org.restor.droneage.mining.MineSupply.of(this), 8);
            }
        }
        drive(throttle, steer, brake);
        return true;
    }

    private boolean deliveryTick(org.restor.droneage.component.FirmwareType fw) {
        if (fw != org.restor.droneage.component.FirmwareType.COURIER || !hasCargoModule()) {
            drive(0f, 0f, true);
            return true;
        }
        if (!org.restor.droneage.delivery.CourierOrder.hasOrder(this)
            || !org.restor.droneage.delivery.CourierOrder.sameDimension(this)) {
            drive(0f, 0f, true);
            return true;
        }
        net.minecraft.core.BlockPos targetPos = org.restor.droneage.delivery.CourierOrder.currentTarget(this);
        net.minecraft.world.Container target = level().getBlockEntity(targetPos)
            instanceof net.minecraft.world.Container c ? c : null;
        double dx = targetPos.getX() + 0.5 - getX();
        double dz = targetPos.getZ() + 0.5 - getZ();
        double flat = Math.hypot(dx, dz);
        float throttle = 0f;
        float steer = 0f;
        boolean brake = false;
        if (flat > 2.2) {
            float desiredYaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float yawErr = Mth.wrapDegrees(desiredYaw - getYRot());
            steer = Mth.clamp(yawErr / 35f, -1f, 1f);
            throttle = Math.abs(yawErr) > 75f ? 0.18f : Mth.clamp((float) (flat / 6.0), 0.25f, 0.75f);
            if (flat < 3.5) throttle = 0.2f;
        } else {
            brake = true;
            if (target != null && Math.abs(getY() - targetPos.getY()) <= 3.0) {
                net.minecraft.world.Container cargo0 = slotInventory(SLOT_CARGO_0);
                net.minecraft.world.Container cargo1 = slotInventory(SLOT_CARGO_1);
                int leg = org.restor.droneage.delivery.CourierOrder.leg(this);
                if (leg == org.restor.droneage.delivery.CourierOrder.LEG_PICKUP) {
                    int moved = org.restor.droneage.delivery.DeliveryLogic.transfer(target, cargo0, 9);
                    moved += org.restor.droneage.delivery.DeliveryLogic.transfer(target, cargo1, 9);
                    if (moved > 0 || org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo0)
                        || org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo1)) {
                        org.restor.droneage.delivery.CourierOrder.setLeg(
                            this, org.restor.droneage.delivery.CourierOrder.LEG_DROPOFF);
                    }
                } else {
                    org.restor.droneage.delivery.DeliveryLogic.transfer(cargo0, target, 9);
                    org.restor.droneage.delivery.DeliveryLogic.transfer(cargo1, target, 9);
                    if (!org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo0)
                        && !org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo1)) {
                        org.restor.droneage.delivery.CourierOrder.setLeg(
                            this, org.restor.droneage.delivery.CourierOrder.LEG_PICKUP);
                    }
                }
            }
        }
        double beforeX = getX();
        double beforeZ = getZ();
        drive(throttle, steer, brake);
        aiLastX = beforeX;
        aiLastZ = beforeZ;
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
            if (d < bestSqr) {
                bestSqr = d;
                best = m;
            }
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

    // ------------------------------------------------------------------ cargo bay / chest

    public static boolean isCargoModule(ItemStack stack) {
        return stack.is(org.restor.droneage.component.ModComponents.MODULE_STORAGE.get());
    }
    public static boolean isCombatModule(ItemStack stack) {
        return stack.is(org.restor.droneage.item.ModItems.MODULE_COMBAT.get())
            || stack.is(org.restor.droneage.item.ModItems.MODULE_DUAL_GUN.get())
            || stack.is(org.restor.droneage.item.ModItems.MODULE_GRENADE_LAUNCHER.get())
            || stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR.get())
            || stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR_82.get());
    }
    public static boolean isDroneLauncherModule(ItemStack stack) {
        return stack.is(org.restor.droneage.item.ModItems.MODULE_DRONE_LAUNCHER.get());
    }
    public static boolean isMineModule(ItemStack stack) {
        return stack.is(org.restor.droneage.item.ModItems.MODULE_MINE_LAYER.get());
    }
    public static boolean isRocketModule(ItemStack stack) {
        return stack.is(org.restor.droneage.component.ModComponents.MODULE_ROCKET_POD.get());
    }
    public static boolean isWarheadModule(ItemStack stack) {
        return stack.is(org.restor.droneage.component.ModComponents.MODULE_WARHEAD.get());
    }
    public static boolean isValidModule(ItemStack stack) {
        if (stack.getItem() instanceof org.restor.droneage.component.ModuleItem mi
            && org.restor.droneage.component.SharedModules.fitsGroundPlatform(mi.getModuleType())) return true;
        return isCargoModule(stack) || isCombatModule(stack) || isMineModule(stack)
            || isDroneLauncherModule(stack) || isRocketModule(stack) || isWarheadModule(stack)
            || stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR_82.get())
            || stack.getItem() instanceof org.restor.droneage.component.FirmwareItem;
    }
    /** A real payload/utility module (firmware chips don't replace the cargo hold). */
    public static boolean isInstalledModule(ItemStack stack) {
        return !stack.isEmpty() && isValidModule(stack)
            && !(stack.getItem() instanceof org.restor.droneage.component.FirmwareItem);
    }

    /** Chests, barrels, shulker boxes and modded backpack/bag items with storage. */
    public static boolean isOpenable(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof BlockItem bi) {
            var block = bi.getBlock();
            if (block instanceof ChestBlock
                || block instanceof net.minecraft.world.level.block.EnderChestBlock
                || block instanceof net.minecraft.world.level.block.BarrelBlock
                || block instanceof net.minecraft.world.level.block.ShulkerBoxBlock) return true;
        }
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM
            .getKey(stack.getItem()).getPath();
        return path.contains("chest") || path.contains("barrel") || path.contains("shulker")
            || path.contains("backpack") || path.contains("bag") || path.contains("crate");
    }

    public static boolean isValidChest(ItemStack stack) { return isOpenable(stack); }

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

    public SimpleContainer slotItemContainer(int index) { return slotItems[index]; }
    public SimpleContainer slotInventory(int index) { return slotInventories[index]; }
    public SimpleContainer builtinCargo() { return builtinCargo; }
    @Override public boolean isMobileChest() {
        if (isTracked() || isBoat()) return false;
        for (int i = 0; i < 2; i++) {
            if (isInstalledModule(getSlotItem(i))) return false;
        }
        return moduleType() == null
            && !entityData.get(DATA_HAS_MODULE) && !entityData.get(DATA_HAS_COMBAT)
            && !entityData.get(DATA_HAS_MINE);
    }
    private void dropBuiltinCargoForModule() {
        if (!builtinCargo.isEmpty()) {
            Containers.dropContents(level(), blockPosition(), builtinCargo);
            builtinCargo.clearContent();
        }
    }
    public boolean acceptsModule(ItemStack stack) {
        if (stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR.get())) return isTracked();
        if (stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR_82.get())) return !isBoat();
        return true;
    }
    private void installCourierModule(ServerPlayer player, ItemStack held) {
        if (level().isClientSide() || !isInstalledModule(held)) return;
        if (!acceptsModule(held)) {
            player.displayClientMessage(Component.translatable("msg.droneage.mortar_120_tracked_only"), true);
            return;
        }
        dropBuiltinCargoForModule();
        ItemStack one = held.copy();
        one.setCount(1);
        slotItems[SLOT_MODULE].setItem(0, one);
        if (!player.getAbilities().instabuild) {
            held.shrink(1);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }
        player.displayClientMessage(Component.translatable("msg.droneage.rover_module_installed",
            one.getHoverName()), true);
        level().playSound(null, getX(), getY(), getZ(),
            net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.2f);
    }
    private boolean handleTransmitterUse(Player player, ItemStack held) {
        if (!org.restor.droneage.item.RcLink.isTransmitter(held)) return false;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            boolean boundHere = getUUID().equals(org.restor.droneage.item.RcLink.boundId(held));
            if (player.isSecondaryUseActive() || !boundHere) {
                org.restor.droneage.item.RcLink.toggleBinding(sp, held, this);
            } else if (isRemotePilot(sp)) {
                endRemoteControl();
                sp.displayClientMessage(Component.translatable("msg.droneage.tx_link_closed"), true);
            } else if (hasRemotePilot()) {
                sp.displayClientMessage(Component.translatable("msg.droneage.tx_busy"), true);
            } else {
                beginRemoteControl(sp);
                sp.displayClientMessage(Component.translatable("msg.droneage.tx_link_los"), true);
            }
        }
        return true;
    }
    public boolean hasCargoModule() { return entityData.get(DATA_HAS_MODULE); }
    public boolean hasCombatModule() { return entityData.get(DATA_HAS_COMBAT); }
    public boolean hasMineModule() { return entityData.get(DATA_HAS_MINE); }
    public boolean hasAnyModule() { return hasCargoModule() || hasCombatModule() || hasMineModule()
        || hasRocketModule() || hasWarheadModule() || hasDroneLauncherModule(); }
    public boolean isSlotUnlocked(int index) {
        if (index == SLOT_MODULE || index == SLOT_MODULE_AUX) return true;
        if (index == SLOT_CARGO_0 || index == SLOT_CARGO_1) return hasCargoModule();
        if (index == SLOT_WEAPON_2) return hasDualGunModule();
        return index == SLOT_WEAPON || (index >= SLOT_AMMO && index <= SLOT_AMMO_END) ? hasCombatModule() : false;
    }
    public ItemStack getSlotItem(int index) {
        if (index < 0 || index >= SLOT_COUNT) return ItemStack.EMPTY;
        return entityData.get(slotData(index)).copy();
    }
    public boolean hasOpenableInSlot(int index) {
        return index >= 0 && index < CONTAINER_SLOTS && isSlotUnlocked(index)
            && isOpenable(slotItems[index].getItem(0));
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
            boolean nowCargo = isCargoModule(m0) || isCargoModule(m1);
            boolean nowCombat = isCombatModule(m0) || isCombatModule(m1);
            boolean nowMine = isMineModule(m0) || isMineModule(m1);
            if (nowCargo != entityData.get(DATA_HAS_MODULE)) {
                entityData.set(DATA_HAS_MODULE, nowCargo);
                if (!nowCargo) {
                    dropSlot(SLOT_CARGO_0);
                    dropSlot(SLOT_CARGO_1);
                }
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
        if (!slotItems[index].isEmpty()) {
            Containers.dropContents(level(), blockPosition(), slotItems[index]);
        }
        if (index < CONTAINER_SLOTS && !slotInventories[index].isEmpty()) {
            Containers.dropContents(level(), blockPosition(), slotInventories[index]);
            slotInventories[index].clearContent();
        }
        slotItems[index].clearContent();
        if (index <= SLOT_AMMO_END || index == SLOT_WEAPON_2) entityData.set(slotData(index), ItemStack.EMPTY);
        lastSlotItems[index] = net.minecraft.world.item.Items.AIR;
    }

    public void useBoundTransmitter(ServerPlayer player) {
        if (level().isClientSide()) return;
        ItemStack tx = slotItems[0].getItem(0);
        if (!org.restor.droneage.item.RcLink.isTransmitter(tx)) return;
        Entity target = org.restor.droneage.item.RcLink.resolve((net.minecraft.server.level.ServerLevel) level(), tx);
        if (target == null || target.isRemoved()) {
            player.displayClientMessage(Component.translatable("msg.droneage.tx_unbound"), true);
            return;
        }
        if (target.distanceTo(player) > org.restor.droneage.item.RcLink.range(tx)) {
            player.displayClientMessage(Component.translatable("msg.droneage.tx_out_of_range"), true);
            return;
        }
        boolean fpv = org.restor.droneage.item.RcLink.hasGoggles(player);
        if (target instanceof DroneEntity drone) {
            if (drone.isFollowing()) {
                drone.cycleMode(player);
            } else if (drone.hasAnyPilot()) {
                player.displayClientMessage(Component.translatable("msg.droneage.tx_busy"), true);
            } else {
                drone.beginRemoteControl(player, fpv);
                player.displayClientMessage(Component.translatable(
                    fpv ? "msg.droneage.tx_link_fpv" : "msg.droneage.tx_link_los"), true);
            }
        } else if (target instanceof PlaneEntity plane) {
            if (plane.hasAnyPilot()) {
                player.displayClientMessage(Component.translatable("msg.droneage.tx_busy"), true);
            } else if (plane.mountPilot(player)) {
                player.displayClientMessage(Component.translatable("msg.droneage.tx_link_fpv"), true);
            }
        }
    }

    /** F key while driving: fire the combat module, otherwise try the docked transmitter. */
    public void onRoverUseKey(ServerPlayer player, boolean freshClick) {
        onRoverUseKey(player, freshClick, null);
    }

    public void onRoverUseKey(ServerPlayer player, boolean freshClick, Vec3 muzzleLocal) {
        onRoverUseKey(player, freshClick, muzzleLocal, false);
    }

    public void onRoverUseKey(ServerPlayer player, boolean freshClick, Vec3 muzzleLocal, boolean secondary) {
        if (hasCombatModule()) {
            fireCombatWeapon(player, freshClick, muzzleLocal, secondary);
            return;
        }
        if (!secondary) useBoundTransmitter(player);
    }

    /** Phase 7 laser designation: fires one mortar shell at an absolute point for the operator. */
    public boolean fireMortarAtTarget(Vec3 target, ServerPlayer operator) {
        if (weaponCooldown > 0 || !hasMortarModule() || !(level() instanceof ServerLevel sl) || operator == null) {
            return false;
        }
        double dx = target.x - getX();
        double dz = target.z - getZ();
        double range = org.restor.droneage.combat.ArtilleryMath.horizontalRange(dx, dz);
        if (!org.restor.droneage.combat.ArtilleryMath.inRange(range)) return false;
        boolean heavy = hasHeavyMortarModule();
        net.minecraft.world.item.Item ammo = heavy
            ? org.restor.droneage.item.ModItems.MORTAR_SHELL_120.get()
            : org.restor.droneage.item.ModItems.MORTAR_SHELL.get();
        if (!consumeModuleAmmo(operator, ammo)) {
            weaponCooldown = 10;
            return false;
        }
        float yaw = org.restor.droneage.combat.ArtilleryMath.bearingDegrees(dx, dz);
        Vec3 hdir = new Vec3(dx, 0.0, dz).normalize();
        float elev = RoverUnit.mortarAimingElevation(false, getMortarRange(), 0f);
        float poseYaw = heavy ? yaw : getYRot();
        Vec3[] pose = RoverUnit.mortarLaunchPose(getX(), getY(), getZ(), getYRot(), getBbHeight(),
            modelScale(), isBoat(), isTracked(), getBodyPitch(), getBodyRoll(), hasDualGunModule(), poseYaw, elev);
        Vec3 origin = pose[0];
        org.restor.droneage.entity.WeaponShellEntity shell = new org.restor.droneage.entity.WeaponShellEntity(
            sl, origin.x, origin.y, origin.z, operator,
            org.restor.droneage.combat.ModGunItem.Kind.MORTAR, heavy ? 38.0f : 18.0f, heavy ? 5.0f : 3.0f);
        shell.setDeltaMovement(RoverUnit.solveMortarVelocity(hdir, range, origin.y, getY() + 0.05));
        level().addFreshEntity(shell);
        sl.playSound(null, origin.x, origin.y, origin.z, org.restor.droneage.sound.ModSounds.DART.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.15f, 0.55f);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, origin.x, origin.y, origin.z,
            8, 0.08, 0.08, 0.08, 0.02);
        sl.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, origin.x, origin.y, origin.z,
            6, 0.12, 0.12, 0.12, 0.02);
        int reloadTicks = heavy ? MORTAR_RELOAD_TICKS : 35;
        weaponCooldown = reloadTicks;
        entityData.set(DATA_WEAPON_RELOAD, reloadTicks);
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
            boolean heavy = hasHeavyMortarModule();
            net.minecraft.world.item.Item ammo = heavy
                ? org.restor.droneage.item.ModItems.MORTAR_SHELL_120.get()
                : org.restor.droneage.item.ModItems.MORTAR_SHELL.get();
            if (!consumeModuleAmmo(player, ammo)) {
                weaponCooldown = 10;
                return false;
            }
            // Arc mode: range controls elevation (3..15 chunks). Cannon mode: direct fire along aim pitch.
            // The 82 mm drum mortar is fixed in yaw (hull forward) and can only tilt in elevation.
            boolean cannon = hasMortarCannonMode();
            double mortarYaw = Math.toRadians(heavy ? player.getYRot() : getYRot());
            Vec3 hdir = new Vec3(-Math.sin(mortarYaw), 0.0, Math.cos(mortarYaw));
            double range = getMortarRange();
            float elevDeg = RoverUnit.mortarAimingElevation(cannon, getMortarRange(), player.getXRot());
            float poseYaw = heavy ? player.getYRot() : getYRot();
            Vec3[] pose = RoverUnit.mortarLaunchPose(getX(), getY(), getZ(), getYRot(), getBbHeight(),
                modelScale(), isBoat(), isTracked(), getBodyPitch(), getBodyRoll(), hasDualGunModule(),
                poseYaw, elevDeg);
            origin = pose[0];
            shell = new org.restor.droneage.entity.WeaponShellEntity(
                sl, origin.x, origin.y, origin.z, player,
                org.restor.droneage.combat.ModGunItem.Kind.MORTAR, heavy ? 38.0f : 18.0f, heavy ? 5.0f : 3.0f);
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
        int mortarReload = hasHeavyMortarModule() ? MORTAR_RELOAD_TICKS : 35;
        weaponCooldown = mortar ? mortarReload : 4.0;
        if (mortar) entityData.set(DATA_WEAPON_RELOAD, mortarReload);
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
        net.minecraft.server.level.ServerLevel sl = (net.minecraft.server.level.ServerLevel) level();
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
        return player.getVehicle() == this;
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
    @Override public float warheadCapacityKg() { return isTracked() || isBoat() ? 64.0f : 32.0f; }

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

    @Override
    public void fireRocket(ServerPlayer player) {
        if (level().isClientSide() || !hasRocketModule() || rocketCooldown > 0) return;
        boolean infinite = org.restor.droneage.rules.ServerRule.INFINITE_AMMO.on();
        if (!infinite && getRocketAmmo() <= 0) {
            player.sendSystemMessage(Component.translatable("msg.droneage.rocket_empty"));
            return;
        }
        if (!infinite) setRocketAmmo(getRocketAmmo() - 1);
        float rawPodYaw = Mth.wrapDegrees(Math.round(Mth.wrapDegrees(player.getYRot() - getYRot()) / 5f) * 5f);
        // Wheeled rover MLRS: only two tubes and a +/-5 degree horizontal traverse arc.
        float traverseLimit = isTracked() || isBoat() ? 180f : 5f;
        float podYaw = Mth.clamp(rawPodYaw, -traverseLimit, traverseLimit);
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

    /** AI gunner: aim straight at a world point; the owner is still the credit/ammo holder. */
    private boolean fireCombatToward(ServerPlayer player, Vec3 point) {
        if (level().isClientSide() || weaponCooldown > 0 || !hasCombatModule()) return false;
        ItemStack weapon = activeWeaponStack();
        if (weapon.isEmpty() && !hasGrenadeLauncherModule() && !hasMortarModule()) return false;
        Vec3 dir = point.subtract(weaponPivotWorld());
        if (dir.lengthSqr() < 1.0e-4) return false;
        dir = dir.normalize();
        return dischargeCombatWeapon(player, dir, null, 0f, 0f, false);
    }

    private boolean dischargeCombatWeapon(ServerPlayer player, Vec3 dir) {
        return dischargeCombatWeapon(player, dir, null, 0f, 0f, false);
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
        double newCooldown = (secondary ? weaponCooldown2 : weaponCooldown);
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
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            spawnShotEffects(player, slotItems[weaponSlot].getItem(0), muzzle, dir, sl);
        }
        return true;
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
            getY() + getBbHeight() * 0.5 + oy,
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
            // Local +X of the dual-gun module maps to (-cos yaw, 0, -sin yaw) in world space.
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

    /** Push the projectile spawn point clear of the rover's collision box so it cannot hit the vehicle. */
    private Vec3 safeProjectileOrigin(Vec3 muzzle, Vec3 dir) {
        net.minecraft.world.phys.AABB box = getBoundingBox().inflate(0.12);
        Vec3 p = muzzle;
        for (int i = 0; i < 40; i++) {
            boolean inside = p.x >= box.minX && p.x <= box.maxX
                && p.y >= box.minY && p.y <= box.maxY
                && p.z >= box.minZ && p.z <= box.maxZ;
            if (!inside) return p;
            p = p.add(dir.scale(0.08));
        }
        return p;
    }

    private static boolean isPointBlankWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.vicmatskiv.pointblank.item.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    public static boolean isPointBlankWeaponPublic(ItemStack stack) {
        return isPointBlankWeapon(stack);
    }

    private static boolean isModWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return isPointBlankWeapon(stack) || isTaCzWeapon(stack) || isSuperbWeapon(stack);
    }

    public static boolean isModWeaponPublic(ItemStack stack) {
        return isModWeapon(stack);
    }

    private static boolean isTaCzWeapon(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().getClass().getName().startsWith("com.tacz.guns.");
    }

    private static boolean isSuperbWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Class<?> c = stack.getItem().getClass();
        while (c != null) {
            if (c.getName().equals("com.atsuishio.superbwarfare.item.gun.GunItem")) return true;
            c = c.getSuperclass();
        }
        return false;
    }

    private void spawnShotEffects(ServerPlayer player, ItemStack weapon, Vec3 muzzle, Vec3 dir,
                                  net.minecraft.server.level.ServerLevel sl) {
        if (!isModWeapon(weapon)) return;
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
        if (isPointBlankWeapon(weapon)) {
            ShellCasingEntity.eject(sl, muzzle, dir, getDeltaMovement(), getYRot());
        }
    }


    public void openCargoMenu(ServerPlayer player) {
        if (!level().isClientSide()) player.openMenu(this, buf -> buf.writeInt(getId()));
    }

    public void openChestMenu(ServerPlayer player, int index) {
        if (level().isClientSide() || index < 0 || index >= CONTAINER_SLOTS) return;
        if (!hasOpenableInSlot(index)) return;
        player.openMenu(new net.minecraft.world.SimpleMenuProvider(
            (id, inv, p) -> new net.minecraft.world.inventory.ChestMenu(
                net.minecraft.world.inventory.MenuType.GENERIC_9x3, id, inv, slotInventories[index], 3),
            Component.translatable("container.droneage.rover_cargo.chest_n", index + 1)));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable(isMobileChest() ? "container.droneage.rover_chest" : "container.droneage.rover_cargo");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new org.restor.droneage.menu.RoverCargoMenu(id, inv, this);
    }

    private void dropCargo() {
        if (level().isClientSide()) return;
        for (int i = 0; i < SLOT_COUNT; i++) dropSlot(i);
        if (!builtinCargo.isEmpty()) {
            Containers.dropContents(level(), blockPosition(), builtinCargo);
            builtinCargo.clearContent();
        }
        entityData.set(DATA_HAS_MODULE, false);
        entityData.set(DATA_HAS_COMBAT, false);
        entityData.set(DATA_HAS_MINE, false);
        dropExcessMines();
        dropExcessDrones();
        dropExcessAgs();
        entityData.set(DATA_AUTO_MODE, DroneMode.OFF.ordinal());
        autoTarget = null;
    }

    private boolean mountPilot(ServerPlayer player) {
        if (level().isClientSide() || hasAnyPilot()) return false;
        PilotReturn boardPos = PilotReturn.capture(player, this);
        if (!player.startRiding(this)) return false;
        mountReturn = boardPos;
        PilotSessions.open(player, this, boardPos);
        player.setInvisible(true);
        PilotSessions.syncFlagsToSelf(player);
        spawnDummy(player, boardPos.pos());
        return true;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (!level().isClientSide() && passenger instanceof ServerPlayer sp) {
            // Freeze the rover exactly where the pilot got out; no coasting on the
            // server after the client stops sending vehicle movement packets.
            simulationSpeed = 0f;
            serverTrackValid = false;
            setDeltaMovement(Vec3.ZERO);
            entityData.set(DATA_SPEED, 0f);
            entityData.set(DATA_STEER, 0f);
            entityData.set(DATA_BODY_PITCH, 0f);
            entityData.set(DATA_BODY_ROLL, 0f);
            PilotReturn home = pilotHome(sp);
            PilotSessions.close(sp);
            sp.setInvisible(false);
            PilotSessions.syncFlagsToSelf(sp);
            discardDummy();
            if (home != null) home.send(sp);
        }
    }

    private PilotReturn pilotHome(ServerPlayer pilot) {
        if (mountReturn != null) return mountReturn;
        if (dummyId != null && level() instanceof net.minecraft.server.level.ServerLevel sl
            && sl.getEntity(dummyId) instanceof OperatorDummyEntity dummy) {
            return PilotReturn.at(dummy);
        }
        return PilotSessions.home(pilot);
    }

    private void spawnDummy(ServerPlayer player, Vec3 at) {
        if (!(level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        discardDummy();
        OperatorDummyEntity dummy = ModEntities.OPERATOR_DUMMY.get().create(sl);
        if (dummy == null) return;
        dummy.setPos(at.x, at.y, at.z);
        dummy.setYRot(player.getYRot());
        dummy.bindTo(this, player.getUUID());
        dummy.setRadio(defaultRadio(player));
        dummy.setHeadGear(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD));
        sl.addFreshEntity(dummy);
        dummyId = dummy.getUUID();
    }

    private static net.minecraft.world.item.ItemStack defaultRadio(ServerPlayer player) {
        net.minecraft.world.item.ItemStack held = org.restor.droneage.item.RcLink.heldTransmitter(player);
        return held.isEmpty()
            ? new net.minecraft.world.item.ItemStack(org.restor.droneage.item.ModItems.RC_TRANSMITTER.get())
            : held;
    }

    private void discardDummy() {
        if (dummyId != null && level() instanceof net.minecraft.server.level.ServerLevel sl
            && sl.getEntity(dummyId) instanceof OperatorDummyEntity dummy) {
            dummy.discard();
        }
        dummyId = null;
    }

    // ------------------------------------------------------------------ riding / camera

    @Override
    public LivingEntity getControllingPassenger() {
        Entity e = getFirstPassenger();
        return e instanceof LivingEntity le ? le : null;
    }

    @Override
    protected boolean canRide(Entity entity) {
        return entity instanceof Player;
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        net.minecraft.world.entity.EntityDimensions d = super.getDimensions(pose);
        return d.withEyeHeight(d.height() * 0.5f + (9.15f / 16.0f) * modelScale());
    }

    public Vec3 chaseCameraPosition(float partialTick) {
        double cx = Mth.lerp(partialTick, xOld, getX());
        double cy = Mth.lerp(partialTick, yOld, getY());
        double cz = Mth.lerp(partialTick, zOld, getZ());
        float yaw = Mth.rotLerp(partialTick, yRotO, getYRot());
        double yawRad = Math.toRadians(yaw);
        double back = 4.2;
        return new Vec3(cx + Math.sin(yawRad) * back, cy + 2.2, cz - Math.cos(yawRad) * back);
    }

    public Vec3 chaseTargetPosition(float partialTick) {
        return new Vec3(Mth.lerp(partialTick, xOld, getX()),
            Mth.lerp(partialTick, yOld, getY()) + 0.55,
            Mth.lerp(partialTick, zOld, getZ()));
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction moveFunction) {
        if (!hasPassenger(passenger)) return;
        if (level().isClientSide() && org.restor.droneage.assembly.CameraViewState.get()
                == org.restor.droneage.assembly.CameraViewState.View.CHASE) {
            Vec3 eye = chaseCameraPosition(1f);
            moveFunction.accept(passenger, eye.x, eye.y - passenger.getEyeHeight(), eye.z);
            return;
        }
        double yawRad = Math.toRadians(getYRot());
        double x, z, eyeY;
        if (isMobileChest()) {
            double s = modelScale() / 16.0;
            double ox = (8.0 - 8.0) * s;
            double oz = (13.25 - 8.0) * s;
            x = getX() + ox * Math.cos(yawRad) - oz * Math.sin(yawRad);
            z = getZ() + ox * Math.sin(yawRad) + oz * Math.cos(yawRad);
            eyeY = getY() + getBbHeight() * 0.5
                + modelScale() * (0.13 + (7.4 - 8.0) / 16.0);
        } else {
            double ox = (CAMERA_MODEL_X - 8.0) / 16.0 * modelScale();
            double oz = (CAMERA_MODEL_Z - 8.0) / 16.0 * modelScale();
            x = getX() - ox * Math.cos(yawRad) + oz * Math.sin(yawRad);
            z = getZ() - ox * Math.sin(yawRad) - oz * Math.cos(yawRad);
            eyeY = getY() + getBbHeight() * 0.5
                + (CAMERA_MODEL_Y - 8.0) / 16.0 * modelScale();
        }
        moveFunction.accept(passenger, x, eyeY - passenger.getEyeHeight(), z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return mountReturn != null ? mountReturn.pos() : position().add(0, 0.4, 0);
    }

    @Override
    public float maxUpStep() {
        return 1.05f;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            if (!getPassengers().isEmpty()) ejectPassengers();
            discardDummy();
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
        if (remotePilotId != null) {
            if (System.currentTimeMillis() - lastPushLog > 1000L) {
                lastPushLog = System.currentTimeMillis();
                LOG.info("[FPV-REMOTE] rover player push ignored while remote dx={} dz={}", dx, dz);
            }
            return;
        }
        move(MoverType.SELF, new Vec3(dx, 0.0, dz));
    }
    private static long lastPushLog;

    @Override
    public boolean isAutonomousCraft() { return getAutoMode().isAutonomous(); }

    @Override
    public java.util.UUID getDroneOwnerId() { return companionOwnerId; }

    @Override
    public void claimDroneOwner(Player player) { claimOwner(player); }

    @Override
    public boolean hasAnyPilot() { return getControllingPassenger() != null || remotePilotId != null; }

    @Override
    public boolean isActiveDummy(java.util.UUID dummy) {
        return dummyId != null && dummyId.equals(dummy);
    }

    // ------------------------------------------------------------------ persistence / damage

    @Override
    protected void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        if (tag.contains("MortarCannonMode")) setMortarCannonMode(tag.getBoolean("MortarCannonMode"));
        entityData.set(DATA_SPEED, 0f);
        simulationSpeed = 0f;
        mountReturn = PilotReturn.load(tag, "Return", level());
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotItems[i].fromTag(tag.getList("Slot" + i, net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
            if (i < CONTAINER_SLOTS) {
                slotInventories[i].fromTag(tag.getList("SlotInv" + i, net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
            }
            lastSlotItems[i] = slotItems[i].getItem(0).getItem();
            if (i <= SLOT_AMMO_END || i == SLOT_WEAPON_2) entityData.set(slotData(i), slotItems[i].getItem(0).copy());
        }
        builtinCargo.fromTag(tag.getList("BuiltinCargo", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        droneBay.fromTag(tag.getList("DroneBay", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        ItemStack m0 = slotItems[SLOT_MODULE].getItem(0);
        ItemStack m1 = slotItems[SLOT_MODULE_AUX].getItem(0);
        entityData.set(DATA_HAS_MODULE, isCargoModule(m0) || isCargoModule(m1));
        entityData.set(DATA_HAS_COMBAT, isCombatModule(m0) || isCombatModule(m1));
        entityData.set(DATA_HAS_MINE, isMineModule(m0) || isMineModule(m1));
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
        tag.putFloat("RoverSpeed", 0f);
        if (mountReturn != null) mountReturn.save(tag, "Return");
        for (int i = 0; i < SLOT_COUNT; i++) {
            tag.put("Slot" + i, slotItems[i].createTag(registryAccess()));
            if (i < CONTAINER_SLOTS) {
                tag.put("SlotInv" + i, slotInventories[i].createTag(registryAccess()));
            }
        }
        tag.put("BuiltinCargo", builtinCargo.createTag(registryAccess()));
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
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (source.getEntity() instanceof Player && hasPassenger(source.getEntity())) return false;
        if (level().isClientSide()) return true;
        boolean explosion = source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (!explosion) {
            net.minecraft.world.item.ItemStack drop = dropItemStack();
            if (source.getEntity() instanceof Player p) {
                if (!p.getInventory().add(drop)) p.drop(drop, false);
            } else spawnAtLocation(drop);
        }
        dropCargo();
        discard();
        return true;
    }
}
