package org.restor.fpv.entity;

import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 4x4 ground rover. Client-authoritative while the local player drives it (vanilla
 * ServerboundMoveVehiclePacket keeps the server in sync); the server brakes and
 * settles the rover when it is parked.
 */
public class RoverEntity extends Entity implements Pilotable, MenuProvider {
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

    private static final float GRAVITY = 9.81f;
    public static final float MAX_FORWARD = 8f;
    private static final float MAX_REVERSE = 3.5f;
    private static final float ACCEL = 4.5f;
    private static final float BRAKE = 12f;
    private static final float DRAG = 3.5f;
    private static final float WHEEL_RADIUS_M = 0.216f;
    private static final float TANK_TURN_RATE = 85f;
    public static final float MAX_AIM_YAW = 45f;
    public static final float MAX_AIM_UP = 70f;
    public static final float MAX_AIM_DOWN = 30f;
    private static final float TRACK_HALF = 0.6f;

    // Camera sits on the tall front-right mast, looking forward over the hood.
    private static final float CAMERA_MODEL_X = 12.3f;
    private static final float CAMERA_MODEL_Y = 17.15f;
    private static final float CAMERA_MODEL_Z = 13.3f;
    private static final float CAMERA_SCALE = 1.65f;
    // Weapon mount pivot in the same chassis model space as the camera mast.
    private static final float WEAPON_PIVOT_X = 5.4f;
    private static final float WEAPON_PIVOT_Y = 11.55f;
    private static final float WEAPON_PIVOT_Z = 10.15f;

    // Slot 0 is the module slot: it holds the cargo module, or a single openable
    // container (chest/barrel/backpack) while no module is installed. The cargo module
    // unlocks slots 1 and 2, which take any item; openable items get a 27-slot inventory.
    public static final int SLOT_MODULE = 0;
    public static final int SLOT_CARGO_0 = 1;
    public static final int SLOT_CARGO_1 = 2;
    public static final int SLOT_WEAPON = 3;
    public static final int SLOT_AMMO = 4;
    public static final int SLOT_COUNT = 5;
    public static final int CONTAINER_SLOTS = 3;
    public static final int CHEST_INV_SIZE = 27;
    private final SimpleContainer[] slotItems = {
        new SimpleContainer(1), new SimpleContainer(1), new SimpleContainer(1),
        new SimpleContainer(1), new SimpleContainer(1)
    };
    private final SimpleContainer[] slotInventories = {
        new SimpleContainer(CHEST_INV_SIZE), new SimpleContainer(CHEST_INV_SIZE), new SimpleContainer(CHEST_INV_SIZE)
    };
    private final net.minecraft.world.item.Item[] lastSlotItems = {
        net.minecraft.world.item.Items.AIR, net.minecraft.world.item.Items.AIR, net.minecraft.world.item.Items.AIR,
        net.minecraft.world.item.Items.AIR, net.minecraft.world.item.Items.AIR
    };
    private double weaponCooldown;
    private long projectilePickImmuneUntil = Long.MIN_VALUE;

    private PilotReturn mountReturn;
    private java.util.UUID dummyId;
    private float simulationSpeed;
    private boolean clientDriving;
    private boolean dismountPending;
    // Local-driver visual state kept off the synced entity data; the server
    // computes the broadcast values from vehicle movement packets instead.
    private float localSpeed, localSteer, localWheelSpinL, localWheelSpinR, localBodyPitch, localBodyRoll;
    private boolean serverTrackValid;
    private double serverTrackX, serverTrackZ;
    private float serverTrackYaw;

    public RoverEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
        for (int i = 0; i < SLOT_COUNT; i++) {
            final int idx = i;
            slotItems[i].addListener(c -> onSlotChanged(idx));
        }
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
        builder.define(DATA_SLOT_ITEM_0, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_1, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_2, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_3, ItemStack.EMPTY);
        builder.define(DATA_SLOT_ITEM_4, ItemStack.EMPTY);
    }

    @Override
    public void tick() {
        super.tick();
        if (weaponCooldown > 0) weaponCooldown -= 1.0;
        if (weaponCooldown < -1.0) weaponCooldown = -1.0;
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
        drive(throttle, steer, false);
    }

    private void serverTick() {
        Entity cp = getControllingPassenger();
        if (cp != null) {
            if (cp instanceof Player p) {
                entityData.set(DATA_CAM_YAW, Mth.clamp(Mth.wrapDegrees(p.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW));
                entityData.set(DATA_CAM_PITCH, Mth.clamp(p.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN));
            }
            if (supportedOnGround()) setOnGround(true);
            syncParkedOrDrivenVisuals();
            return;
        }
        entityData.set(DATA_CAM_YAW, 0f);
        entityData.set(DATA_CAM_PITCH, 0f);
        serverTrackValid = false;
        settleParked();
    }

    private void settleParked() {
        simulationSpeed = 0f;
        if (!supportedOnGround()) {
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
        float speed = (float) (forwardDist / 0.05f);
        if (Math.abs(speed) < 0.03f) speed = 0f;
        simulationSpeed = speed;
        float steer = Mth.clamp(yawDelta / (TANK_TURN_RATE * 0.05f) * (speed < -0.05f ? -1f : 1f), -1f, 1f);
        float turnDist = (float) Math.toRadians(yawDelta) * TRACK_HALF;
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
        boolean grounded = supportedOnGround();
        float speed = simulationSpeed;
        float accel = 0f;
        if (grounded) {
            if (throttle > 0.05f) {
                if (speed < 0f) accel += BRAKE * throttle;
                else if (speed < MAX_FORWARD) accel += ACCEL * throttle;
            } else if (throttle < -0.05f) {
                float reverse = -throttle;
                if (speed > 0.15f) accel -= BRAKE * reverse;
                else if (speed > -MAX_REVERSE) accel -= ACCEL * 0.7f * reverse;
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
        if (!hardStop) speed = Mth.clamp(speed + accel * dt, -MAX_REVERSE, MAX_FORWARD);
        if (Math.abs(speed) < 0.03f && (Math.abs(throttle) <= 0.05f || brake)) speed = 0f;
        if (brake && Math.abs(speed) < 0.05f) speed = 0f;

        float speedFactor = Mth.clamp((Math.abs(speed) + 0.5f) / 2.2f, 0.35f, 1f);
        float yawRate = 0f;
        if (grounded && Math.abs(steer) > 0.05f) {
            // Like a real vehicle, steering flips when backing up: S+D swings the rear right.
            yawRate = steer * TANK_TURN_RATE * (speed < -0.05f ? -1f : 1f);
            setYRot(Mth.wrapDegrees(getYRot() + yawRate * dt));
        }
        float turnSpeed = (float) Math.toRadians(yawRate) * TRACK_HALF;
        float leftTrack = speed + turnSpeed;
        float rightTrack = speed - turnSpeed;
        simulationSpeed = speed;

        double yawRad = Math.toRadians(getYRot());
        double fx = -Math.sin(yawRad), fz = Math.cos(yawRad);
        double step = speed * dt;
        double dx = fx * step, dz = fz * step;
        Vec3 before = position();
        double vy = getDeltaMovement().y;
        if (grounded && vy <= 0) vy = 0;
        else vy -= GRAVITY * dt / 20.0;
        move(MoverType.SELF, new Vec3(dx, vy, dz));
        Vec3 moved = position().subtract(before);
        boolean steppedUp = false;
        if (grounded && horizontalCollision) {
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
        boolean stillGrounded = supportedOnGround();
        if (stillGrounded) setOnGround(true);
        if (grounded && !stillGrounded && !steppedUp && vy <= 0.0) {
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

    public float getSpeed() { return clientDriving ? localSpeed : entityData.get(DATA_SPEED); }
    public float getCamYaw() { return entityData.get(DATA_CAM_YAW); }
    public float getCamPitch() { return entityData.get(DATA_CAM_PITCH); }
    public float getSteer() { return clientDriving ? localSteer : entityData.get(DATA_STEER); }
    public float getBodyPitch() { return clientDriving ? localBodyPitch : entityData.get(DATA_BODY_PITCH); }
    public float getBodyRoll() { return clientDriving ? localBodyRoll : entityData.get(DATA_BODY_ROLL); }
    public float getWheelSpinDegrees(float partialTick) { return getLeftWheelSpinDegrees(partialTick); }
    public float getLeftWheelSpinDegrees(float partialTick) {
        float base = clientDriving ? localWheelSpinL : entityData.get(DATA_WHEEL_SPIN);
        float turn = (float) Math.toRadians(getSteer() * TANK_TURN_RATE) * TRACK_HALF
            * (getSpeed() < -0.05f ? -1f : 1f);
        float trackSpeed = getSpeed() + turn;
        if (Math.abs(trackSpeed) < 0.03f) return base;
        return base + trackSpeed * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
    }
    public float getRightWheelSpinDegrees(float partialTick) {
        float base = clientDriving ? localWheelSpinR : entityData.get(DATA_WHEEL_SPIN_R);
        float turn = (float) Math.toRadians(getSteer() * TANK_TURN_RATE) * TRACK_HALF
            * (getSpeed() < -0.05f ? -1f : 1f);
        float trackSpeed = getSpeed() - turn;
        if (Math.abs(trackSpeed) < 0.03f) return base;
        return base + trackSpeed * partialTick * 0.05f * 57.29578f / WHEEL_RADIUS_M;
    }

    // ------------------------------------------------------------------ pilot session

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide() && player instanceof ServerPlayer sp) openCargoMenu(sp);
            return InteractionResult.SUCCESS;
        }
        if (!level().isClientSide() && !hasPassenger(player)) {
            if (player instanceof ServerPlayer sp && !mountPilot(sp)) return InteractionResult.PASS;
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    // ------------------------------------------------------------------ cargo bay / chest

    public static boolean isCargoModule(ItemStack stack) {
        return stack.is(org.restor.fpv.component.ModComponents.MODULE_STORAGE.get());
    }
    public static boolean isCombatModule(ItemStack stack) {
        return stack.is(org.restor.fpv.item.ModItems.MODULE_COMBAT.get());
    }
    public static boolean isValidModule(ItemStack stack) {
        return isCargoModule(stack) || isCombatModule(stack);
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
            case SLOT_CARGO_0 -> DATA_SLOT_ITEM_1;
            case SLOT_CARGO_1 -> DATA_SLOT_ITEM_2;
            case SLOT_WEAPON -> DATA_SLOT_ITEM_3;
            case SLOT_AMMO -> DATA_SLOT_ITEM_4;
            default -> DATA_SLOT_ITEM_0;
        };
    }

    public SimpleContainer slotItemContainer(int index) { return slotItems[index]; }
    public SimpleContainer slotInventory(int index) { return slotInventories[index]; }
    public boolean hasCargoModule() { return entityData.get(DATA_HAS_MODULE); }
    public boolean hasCombatModule() { return entityData.get(DATA_HAS_COMBAT); }
    public boolean hasAnyModule() { return hasCargoModule() || hasCombatModule(); }
    public boolean isSlotUnlocked(int index) {
        if (index == SLOT_MODULE) return true;
        if (index == SLOT_CARGO_0 || index == SLOT_CARGO_1) return hasCargoModule();
        return index == SLOT_WEAPON || index == SLOT_AMMO ? hasCombatModule() : false;
    }
    public ItemStack getSlotItem(int index) { return entityData.get(slotData(index)).copy(); }
    public boolean hasOpenableInSlot(int index) {
        return index >= 0 && index < CONTAINER_SLOTS && isSlotUnlocked(index)
            && isOpenable(slotItems[index].getItem(0));
    }

    private void onSlotChanged(int index) {
        if (level().isClientSide()) return;
        ItemStack now = slotItems[index].getItem(0);
        entityData.set(slotData(index), now.copy());
        net.minecraft.world.item.Item nowItem = now.getItem();
        if (lastSlotItems[index] != nowItem) {
            if (index < CONTAINER_SLOTS && !slotInventories[index].isEmpty()) {
                Containers.dropContents(level(), blockPosition(), slotInventories[index]);
                slotInventories[index].clearContent();
            }
            lastSlotItems[index] = nowItem;
        }
        if (index == SLOT_MODULE) {
            boolean nowCargo = isCargoModule(now);
            boolean nowCombat = isCombatModule(now);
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
                    dropSlot(SLOT_AMMO);
                }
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
        entityData.set(slotData(index), ItemStack.EMPTY);
        lastSlotItems[index] = net.minecraft.world.item.Items.AIR;
    }

    public void useBoundTransmitter(ServerPlayer player) {
        if (level().isClientSide()) return;
        ItemStack tx = slotItems[0].getItem(0);
        if (!org.restor.fpv.item.RcLink.isTransmitter(tx)) return;
        Entity target = org.restor.fpv.item.RcLink.resolve((net.minecraft.server.level.ServerLevel) level(), tx);
        if (target == null || target.isRemoved()) {
            player.displayClientMessage(Component.translatable("msg.fpv.tx_unbound"), true);
            return;
        }
        if (target.distanceTo(player) > org.restor.fpv.item.RcLink.range(tx)) {
            player.displayClientMessage(Component.translatable("msg.fpv.tx_out_of_range"), true);
            return;
        }
        boolean fpv = org.restor.fpv.item.RcLink.hasGoggles(player);
        if (target instanceof DroneEntity drone) {
            if (drone.isFollowing()) {
                drone.cycleMode(player);
            } else if (drone.hasAnyPilot()) {
                player.displayClientMessage(Component.translatable("msg.fpv.tx_busy"), true);
            } else {
                drone.beginRemoteControl(player, fpv);
                player.displayClientMessage(Component.translatable(
                    fpv ? "msg.fpv.tx_link_fpv" : "msg.fpv.tx_link_los"), true);
            }
        } else if (target instanceof PlaneEntity plane) {
            if (plane.hasAnyPilot()) {
                player.displayClientMessage(Component.translatable("msg.fpv.tx_busy"), true);
            } else if (plane.mountPilot(player)) {
                player.displayClientMessage(Component.translatable("msg.fpv.tx_link_fpv"), true);
            }
        }
    }

    /** F key while driving: fire the combat module, otherwise try the docked transmitter. */
    public void onRoverUseKey(ServerPlayer player, boolean freshClick) {
        if (hasCombatModule()) {
            fireCombatWeapon(player, freshClick);
            return;
        }
        useBoundTransmitter(player);
    }

    public void reloadCombatWeapon(ServerPlayer player) {
        if (level().isClientSide() || weaponCooldown > 0 || !hasCombatModule()) return;
        ItemStack weapon = slotItems[SLOT_WEAPON].getItem(0);
        ItemStack ammo = slotItems[SLOT_AMMO].getItem(0);
        if (weapon.isEmpty()) return;
        org.restor.fpv.combat.WeaponSupport.ReloadResult result =
            org.restor.fpv.combat.WeaponSupport.reload((net.minecraft.server.level.ServerLevel) level(),
                player, weapon, ammo);
        if (!result.reloaded()) return;
        weaponCooldown = Math.max(1, result.cooldownTicks());
        if (result.updatedWeapon() != null) {
            slotItems[SLOT_WEAPON].setItem(0, result.updatedWeapon().isEmpty()
                ? ItemStack.EMPTY : result.updatedWeapon().copy());
        }
        if (result.ammoConsumed() > 0 && !ammo.isEmpty() && !player.getAbilities().instabuild) {
            ItemStack rest = ammo.copy();
            rest.shrink(Math.min(rest.getCount(), result.ammoConsumed()));
            slotItems[SLOT_AMMO].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
        }
    }

    public void fireCombatWeapon(ServerPlayer player, boolean freshClick) {
        if (level().isClientSide() || weaponCooldown > 0 || !hasCombatModule()) return;
        ItemStack weapon = slotItems[SLOT_WEAPON].getItem(0);
        ItemStack ammo = slotItems[SLOT_AMMO].getItem(0);
        if (weapon.isEmpty()) return;
        if (!freshClick && org.restor.fpv.combat.WeaponSupport.requiresFreshClick(weapon)) return;
        float aimYaw = Mth.clamp(Mth.wrapDegrees(player.getYRot() - getYRot()), -MAX_AIM_YAW, MAX_AIM_YAW);
        float aimPitch = Mth.clamp(player.getXRot(), -MAX_AIM_UP, MAX_AIM_DOWN);
        double yawRad = Math.toRadians(getYRot() + aimYaw);
        double pitchRad = Math.toRadians(aimPitch);
        Vec3 dir = new Vec3(-Math.sin(yawRad) * Math.cos(pitchRad),
            -Math.sin(pitchRad), Math.cos(yawRad) * Math.cos(pitchRad)).normalize();
        Vec3 muzzle = weaponMuzzle(dir);
        projectilePickImmuneUntil = level().getGameTime() + 4;
        Vec3 origin = muzzle;
        org.restor.fpv.combat.WeaponSupport.FireResult result =
            org.restor.fpv.combat.WeaponSupport.fire((net.minecraft.server.level.ServerLevel) level(),
                player, weapon, ammo, origin, dir);
        if (!result.fired()) return;
        double base = Math.max(0.0, result.cooldownTicks());
        weaponCooldown = Math.max(-1.0, Math.min(0.0, weaponCooldown)) + base;
        if (result.updatedWeapon() != null) {
            slotItems[SLOT_WEAPON].setItem(0, result.updatedWeapon().isEmpty()
                ? ItemStack.EMPTY : result.updatedWeapon().copy());
        }
        if (result.consumeAmmo() && !ammo.isEmpty() && !player.getAbilities().instabuild) {
            ItemStack rest = ammo.copy();
            rest.shrink(1);
            slotItems[SLOT_AMMO].setItem(0, rest.isEmpty() ? ItemStack.EMPTY : rest);
        }
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            spawnShotEffects(player, slotItems[SLOT_WEAPON].getItem(0), muzzle, dir, sl);
        }
    }

    private Vec3 weaponPivotWorld() {
        double yawRad = Math.toRadians(getYRot());
        double ox = (WEAPON_PIVOT_X - 8.0) / 16.0 * CAMERA_SCALE;
        double oy = (WEAPON_PIVOT_Y - 8.0) / 16.0 * CAMERA_SCALE;
        double oz = (WEAPON_PIVOT_Z - 8.0) / 16.0 * CAMERA_SCALE;
        return new Vec3(getX() - ox * Math.cos(yawRad) + oz * Math.sin(yawRad),
            getY() + getBbHeight() * 0.5 + oy,
            getZ() - ox * Math.sin(yawRad) - oz * Math.cos(yawRad));
    }

    private Vec3 weaponMuzzle(Vec3 dir) {
        return weaponPivotWorld().add(dir.scale(0.65));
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

    private static boolean isModWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        return isPointBlankWeapon(stack) || isTaCzWeapon(stack) || isSuperbWeapon(stack);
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
            new org.restor.fpv.network.RoverShotEffectPacket(weapon.copy(),
                muzzle.x, muzzle.y, muzzle.z, dir.x, dir.y, dir.z,
                target.x, target.y, target.z, hitBlock, hitDir, 1.0f));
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
            Component.translatable("container.fpv.rover_cargo.chest_n", index + 1)));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.fpv.rover_cargo");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new org.restor.fpv.menu.RoverCargoMenu(id, inv, this);
    }

    private void dropCargo() {
        if (level().isClientSide()) return;
        for (int i = 0; i < SLOT_COUNT; i++) dropSlot(i);
        entityData.set(DATA_HAS_MODULE, false);
        entityData.set(DATA_HAS_COMBAT, false);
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
        OperatorDummyEntity dummy = ModEntities.OPERATOR_DUMMY.get().create(sl, net.minecraft.world.entity.EntitySpawnReason.EVENT);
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
        net.minecraft.world.item.ItemStack held = org.restor.fpv.item.RcLink.heldTransmitter(player);
        return held.isEmpty()
            ? new net.minecraft.world.item.ItemStack(org.restor.fpv.item.ModItems.RC_TRANSMITTER.get())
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
        if (level().isClientSide() && org.restor.fpv.assembly.CameraViewState.get()
                == org.restor.fpv.assembly.CameraViewState.View.CHASE) {
            Vec3 eye = chaseCameraPosition(1f);
            moveFunction.accept(passenger, eye.x, eye.y - passenger.getEyeHeight(), eye.z);
            return;
        }
        double yawRad = Math.toRadians(getYRot());
        double ox = (CAMERA_MODEL_X - 8.0) / 16.0 * CAMERA_SCALE;
        double oz = (CAMERA_MODEL_Z - 8.0) / 16.0 * CAMERA_SCALE;
        double x = getX() - ox * Math.cos(yawRad) + oz * Math.sin(yawRad);
        double z = getZ() - ox * Math.sin(yawRad) - oz * Math.cos(yawRad);
        double eyeY = getY() + getBbHeight() * 0.5
            + (CAMERA_MODEL_Y - 8.0) / 16.0 * CAMERA_SCALE;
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
    public boolean isPushable() { return false; }

    @Override
    public boolean hasAnyPilot() { return getControllingPassenger() != null; }

    @Override
    public boolean isActiveDummy(java.util.UUID dummy) {
        return dummyId != null && dummyId.equals(dummy);
    }

    // ------------------------------------------------------------------ persistence / damage

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        entityData.set(DATA_SPEED, 0f);
        simulationSpeed = 0f;
        mountReturn = input.read("Return", PilotReturn.CODEC).orElse(null);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotItems[i].fromItemList(input.listOrEmpty("Slot" + i, ItemStack.OPTIONAL_CODEC));
            if (i < CONTAINER_SLOTS) {
                slotInventories[i].fromItemList(input.listOrEmpty("SlotInv" + i, ItemStack.OPTIONAL_CODEC));
            }
            lastSlotItems[i] = slotItems[i].getItem(0).getItem();
            entityData.set(slotData(i), slotItems[i].getItem(0).copy());
        }
        entityData.set(DATA_HAS_MODULE, isCargoModule(slotItems[0].getItem(0)));
        entityData.set(DATA_HAS_COMBAT, isCombatModule(slotItems[0].getItem(0)));
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        output.putFloat("RoverSpeed", 0f);
        output.storeNullable("Return", PilotReturn.CODEC, mountReturn);
        for (int i = 0; i < SLOT_COUNT; i++) {
            slotItems[i].storeAsItemList(output.list("Slot" + i, ItemStack.OPTIONAL_CODEC));
            if (i < CONTAINER_SLOTS) {
                slotInventories[i].storeAsItemList(output.list("SlotInv" + i, ItemStack.OPTIONAL_CODEC));
            }
        }
    }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (isInvulnerableToBase(source)) return false;
        if (source.getEntity() instanceof Player && hasPassenger(source.getEntity())) return false;
        boolean explosion = source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
        if (!explosion) {
            net.minecraft.world.item.ItemStack drop =
                new net.minecraft.world.item.ItemStack(org.restor.fpv.item.ModItems.ROVER_4X4.get());
            if (source.getEntity() instanceof Player p) {
                if (!p.getInventory().add(drop)) p.drop(drop, false);
            } else spawnAtLocation(level, drop);
        }
        dropCargo();
        discard();
        return true;
    }
}
