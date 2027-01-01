package org.restor.droneage.assembly;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.component.ComponentItem;
import org.restor.droneage.data.Battery;
import org.restor.droneage.data.DroneData;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.flight.FlightController;
import org.restor.droneage.item.ModItems;

/**
 * The player-built drone: carries a DroneAssembly (frame, motors, props, camera,
 * battery), derives all flight characteristics from it, and applies constant
 * pitch/roll/yaw trim when the props are mismatched. The assembly is synced to the
 * client (renderer composes the part models at the frame's mount points).
 */
public class ModularDroneEntity extends DroneEntity {
    private static final EntityDataAccessor<CompoundTag> DATA_ASSEMBLY =
        SynchedEntityData.defineId(ModularDroneEntity.class, EntityDataSerializers.COMPOUND_TAG);

    private DroneAssembly assembly = new DroneAssembly();
    private boolean flightReady;
    private float trimRoll, trimPitch, trimYaw; // °/s at full throttle
    private boolean clientAssemblyInitialized;
    // Scraping a wall damages parts several ticks in a row; re-serialising and
    // re-syncing the whole assembly NBT on each of those was pure overhead.
    private int assemblyResyncDelay = -1;
    private int stressWearTimer;
    // Warhead module state (mirrors KamikazeDroneEntity's impact logic).
    private final org.restor.droneage.warhead.ContactFuze fuze = new org.restor.droneage.warhead.ContactFuze();
    private final org.restor.droneage.warhead.ProximityFuze proximityFuze = new org.restor.droneage.warhead.ProximityFuze();
    private org.restor.droneage.warhead.WarheadType warhead = org.restor.droneage.warhead.WarheadType.FRAG;
    private boolean exploded;
    // Dart gun (companion mode) fire cooldown.
    private int dartCooldown;
    // Trader firmware: rolled lazily, saved with the drone.
    private final DroneTrader trader = new DroneTrader(this);
    private int traderDepartureTimer = -1;
    private static final float DART_SHOT_POWER_FACTOR = 8.0f;
    // Cargo box contents (storage module). Kept even when the module is swapped out —
    // the items drop when the drone breaks.
    private final net.minecraft.world.SimpleContainer cargo = new net.minecraft.world.SimpleContainer(9);
    private int farmCooldown;
    private int mineCooldown;
    private int scanCooldown;
    private net.minecraft.core.BlockPos chargerTarget;
    private int chargerScanCooldown;

    public ModularDroneEntity(EntityType<? extends DroneEntity> type, Level level) {
        super(type, level, DroneData.CINEWHOOP);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASSEMBLY, new CompoundTag());
    }

    public DroneAssembly getAssembly() {
        return assembly;
    }

    /** Storage cargo container used by courier delivery. */
    public net.minecraft.world.SimpleContainer cargoContainer() {
        return cargo;
    }

    @Override
    public org.restor.droneage.component.ComponentStats getCameraStats() {
        if (assembly != null && !assembly.camera.isEmpty()
            && assembly.camera.getItem() instanceof ComponentItem ci) {
            return ci.getStats();
        }
        return org.restor.droneage.component.ComponentCatalog.CAMERA_STANDARD;
    }

    @Override
    public boolean isFlightReady() {
        return flightReady;
    }

    @Override
    protected float radioRangeMultiplier() {
        return super.radioRangeMultiplier() * assembly.vtxRangeMultiplier()
            * org.restor.droneage.component.SharedModules.radioRangeMultiplier(assembly.moduleType());
    }

    @Override
    public int radioChannel() {
        return assembly.channel;
    }

    public void setAssembly(DroneAssembly a) {
        this.assembly = a;
        entityData.set(DATA_ASSEMBLY, a.save());
        applyAssembly();
        refreshDimensions();
    }

    // The hitbox follows the frame, so a whoop build isn't boxed like a 5".
    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        FrameSpec spec = assembly == null ? null : assembly.frameSpec();
        if (spec == null) return super.getDimensions(pose);
        DroneVisual v = DroneVisual.of(spec);
        float s = (float) org.restor.droneage.Config.DEV_HITBOX_SCALE.get().doubleValue();
        float w = v.hitboxWidth() * s;
        float h = v.hitboxHeight() * s;
        if (spec.isTailsitter()) {
            w = v.hitboxWidth() * 0.72f * s;
            h = v.hitboxWidth() * 1.45f * s;
        }
        return withCameraEye(net.minecraft.world.entity.EntityDimensions.scalable(w, h));
    }

    // Derive flight characteristics from the installed components.
    private void applyAssembly() {
        flightReady = assembly != null && assembly.isComplete();
        updateWearEffects();
        this.flightController = controllerFor();
        this.battery = new Battery(droneData.batteryCapacity, 4.2f);
        applyEnduranceProfile();
        adjustCameraAngle(droneData.cameraAngle - getCameraAngle());
    }

    @Override
    public boolean isHeavyLift() {
        FrameSpec spec = assembly == null ? null : assembly.frameSpec();
        return spec != null && spec.isHeavyLift();
    }

    @Override
    public boolean isTailsitter() {
        FrameSpec spec = assembly == null ? null : assembly.frameSpec();
        return spec != null && spec.isTailsitter();
    }

    @Override
    protected float enduranceMinutes() {
        FrameSpec spec = assembly == null ? null : assembly.frameSpec();
        if (spec == null) return 10f;
        if (spec.isFixedWing()) return 120f;
        if (spec.isHeavyLift()) return spec.motorCount() >= 8 ? 110f : 75f;
        float size = assembly.frameSizeInches();
        return Math.max(4f, Math.min(20f, 5f + (size - 1.5f) * (10f / 5.5f)));
    }

    private FlightController controllerFor() {
        FlightController fc = new FlightController(droneData);
        fc.setMode(defaultFlightMode());
        return fc;
    }

    private void updateWearEffects() {
        this.droneData = assembly.buildDroneData();
        float[] trim = assembly.computeTrim();
        trimRoll = trim[0];
        trimPitch = trim[1];
        trimYaw = trim[2];
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // Client receives the assembly → rebuild derived stats + renderer data.
        if (DATA_ASSEMBLY.equals(key) && level().isClientSide) {
            assembly = DroneAssembly.load(entityData.get(DATA_ASSEMBLY));
            updateWearEffects();
            refreshDimensions();
            if (!clientAssemblyInitialized) {
                flightController = controllerFor();
                battery = new Battery(droneData.batteryCapacity, 4.2f);
                applyEnduranceProfile();
                clientAssemblyInitialized = true;
            }
        }
    }

    // Trim scales with throttle: no thrust = no imbalance moment.
    @Override protected float trimRollRate()  { return trimRoll * throttleInput; }
    @Override protected float trimPitchRate() { return trimPitch * throttleInput; }
    @Override protected float trimYawRate()   { return trimYaw * throttleInput; }

    public float getCameraGlitchSeverity() {
        return 1f - ComponentCondition.ratio(assembly.camera);
    }

    @Override
    protected void onMovementImpact(Vec3 velocityDelta) {
        if (level().isClientSide) return;
        fuze.reportImpact(velocityDelta.length());
        FrameSpec spec = assembly.frameSpec();
        if (spec == null || spec.motorCount() == 0) return;

        double dx = velocityDelta.x * 20.0;
        double dy = velocityDelta.y * 20.0;
        double dz = velocityDelta.z * 20.0;
        double yaw = Math.toRadians(getYRot());
        double localX = dx * Math.cos(yaw) - dz * Math.sin(yaw);
        double localZ = dx * Math.sin(yaw) + dz * Math.cos(yaw);
        float[] mountX = new float[spec.motorCount()];
        float[] mountZ = new float[spec.motorCount()];
        for (int i = 0; i < spec.motorCount(); i++) {
            mountX[i] = spec.motorMounts().get(i).x();
            mountZ[i] = spec.motorMounts().get(i).z();
        }

        DroneImpactDamage.Allocation damage = DroneImpactDamage.allocate(
            assembly.totalMassKg(), localX, dy, localZ, mountX, mountZ);
        if (!damage.hasDamage()) return;
        int i = damage.motorIndex();
        float wear = 1f / Math.max(0.2f, assembly.tuning().toughness());
        ComponentCondition.damage(assembly.props[i], scaled(damage.propDamage(), wear));
        ComponentCondition.damage(assembly.motors[i], scaled(damage.motorDamage(), wear));
        ComponentCondition.damage(assembly.frame, scaled(damage.frameDamage(), wear));
        updateWearEffects();
        assemblyResyncDelay = 10;
    }

    private static int scaled(int amount, float factor) {
        return amount <= 0 ? amount : Math.max(1, Math.round(amount * factor));
    }

    /** Thrust-limited like every drone, but never above what the airframe is rated to carry. */
    @Override
    public float warheadCapacityKg() {
        return Math.min(super.warheadCapacityKg(), assembly.tuning().liftCapacityKg());
    }

    // Parts running outside their spec (wrong prop for the motor, over-volted pack) survive,
    // but burn themselves out over a flight instead of being rejected at the bench.
    private void tickStressWear() {
        float stress = assembly.stressFactor();
        if (stress <= 1.01f || !flightController.isArmed() || throttleInput <= 0.05f) return;
        if (++stressWearTimer < 40) return;
        stressWearTimer = 0;
        int amount = Math.max(1, Math.round((stress - 1f) * 8f * throttleInput));
        FrameSpec spec = assembly.frameSpec();
        int n = spec != null ? spec.motorCount() : 0;
        for (int i = 0; i < n; i++) {
            if (assembly.slotEfficiency(i) >= 1f && stress < 1.3f) continue;
            ComponentCondition.damage(assembly.motors[i], amount);
            ComponentCondition.damage(assembly.props[i], amount);
        }
        updateWearEffects();
        assemblyResyncDelay = 20;
    }

    // ------------------------------------------------------------------
    //  Module effects (FPV_IDEAS §4)
    // ------------------------------------------------------------------

    private boolean hasWarhead() {
        return assembly.moduleType() == org.restor.droneage.component.ModuleType.WARHEAD;
    }

    public org.restor.droneage.warhead.WarheadType getWarhead() { return warhead; }

    public void setWarhead(org.restor.droneage.warhead.WarheadType type) {
        if (type != null) warhead = type;
    }

    // The warhead module is the mount; which head sits in it is chosen here, limited by
    // whatever lift the build has left over.
    @Override
    public net.minecraft.world.InteractionResult interact(Player player,
                                                          net.minecraft.world.InteractionHand hand) {
        if (org.restor.droneage.entity.CargoCarry.tryPickupCraft(player, hand, this)) return net.minecraft.world.InteractionResult.sidedSuccess(player.level().isClientSide);
        if (org.restor.droneage.item.RcLink.tryBindCraft(player, hand, this)) return net.minecraft.world.InteractionResult.sidedSuccess(player.level().isClientSide);
        ItemStack held = player.getItemInHand(hand);
        org.restor.droneage.component.ModuleType heldModule = assembly.moduleType();
        if (org.restor.droneage.agriculture.FarmInteract.canSupply(held, heldModule)) {
            if (!level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                org.restor.droneage.agriculture.FarmInteract.trySupply(sp, this, hand, held, heldModule);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (org.restor.droneage.mining.MiningInteract.canUse(held, heldModule)) {
            if (!level().isClientSide && player instanceof net.minecraft.server.level.ServerPlayer sp) {
                org.restor.droneage.mining.MiningInteract.tryUse(sp, this, hand, held, heldModule);
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (player.isSecondaryUseActive() && org.restor.droneage.warhead.WarheadLoading.isWarhead(held)) {
            if (!canPlayerAccess(player)) return net.minecraft.world.InteractionResult.FAIL;
            if (!level().isClientSide) {
                if (!hasWarhead()) {
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                        "msg.droneage.warhead_no_module"), true);
                } else {
                    org.restor.droneage.warhead.WarheadLoading.swap(player, held, warhead,
                        warheadCapacityKg(), this::setWarhead);
                }
            }
            return net.minecraft.world.InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.interact(player, hand);
    }

    // Drop charges only fit when a Payload Bay module is installed.
    @Override
    protected int payloadCapacity() {
        return hasPayloadBay() ? liftLimitedPayload() : 0;
    }

    @Override
    protected boolean hasPayloadBay() {
        return assembly.moduleType() == org.restor.droneage.component.ModuleType.PAYLOAD_BAY;
    }

    @Override
    public int rocketCapacity() {
        return assembly.moduleType() == org.restor.droneage.component.ModuleType.ROCKET_POD ? MAX_ROCKETS : 0;
    }

    @Override
    public boolean hasDartGun() {
        return assembly.moduleType() == org.restor.droneage.component.ModuleType.DART_GUN;
    }

    @Override
    public org.restor.droneage.component.FirmwareType firmware() {
        return assembly.firmwareType();
    }

    @Override
    protected boolean autonomousInteract(net.minecraft.world.entity.player.Player player) {
        org.restor.droneage.component.FirmwareType fw = firmware();
        if (fw == null || !fw.trades() || trader.getTradingPlayer() != null) return false;
        trader.setTradingPlayer(player);
        trader.openTradingScreen(player, getDisplayName(), 1);
        return true;
    }

    // Companion combat: a dart gun module engages hostile mobs near the owner. Arrows are
    // owned by the player so damage/aggro credit goes to them, not to a non-living drone.
    @Override
    protected void companionAttackTick(net.minecraft.server.level.ServerPlayer owner) {
        if (assembly.moduleType() != org.restor.droneage.component.ModuleType.DART_GUN) return;
        if (dartCooldown > 0) { dartCooldown--; return; }

        net.minecraft.world.entity.LivingEntity target = autoTarget();
        if (target != null && !hasLineOfSightTo(target)) target = null;
        if (target == null) {
            double best = Double.MAX_VALUE;
            for (net.minecraft.world.entity.monster.Monster m : level().getEntitiesOfClass(
                    net.minecraft.world.entity.monster.Monster.class,
                    getBoundingBox().inflate(12.0),
                    m -> m.isAlive() && !isCompanionAlly(owner, m) && hasLineOfSightTo(m))) {
                double d = distanceToSqr(m);
                if (d < best) { best = d; target = m; }
            }
        }
        if (target == null) return;
        if (!consumeCompanionWeaponEnergy(DART_SHOT_POWER_FACTOR)) return;

        dartCooldown = 18;
        net.minecraft.world.entity.projectile.Arrow dart = new net.minecraft.world.entity.projectile.Arrow(
            level(), getX(), getY() - 0.1, getZ(),
            new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.ARROW), null);
        dart.setOwner(owner);
        dart.setBaseDamage(2.0);
        dart.pickup = net.minecraft.world.entity.projectile.AbstractArrow.Pickup.DISALLOWED;
        Vec3 to = target.getEyePosition().subtract(dart.position());
        dart.shoot(to.x, to.y, to.z, 2.4f, 2.0f);
        level().addFreshEntity(dart);
        playSound(org.restor.droneage.sound.ModSounds.DART.get(), 0.7f, 1.7f);
        // Face the threat while engaging.
        setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
    }

    private boolean hasLineOfSightTo(net.minecraft.world.entity.LivingEntity target) {
        Vec3 from = position().add(0, getBbHeight() * 0.5, 0);
        Vec3 to = target.getEyePosition();
        return level().clip(new net.minecraft.world.level.ClipContext(from, to,
            net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, this)).getType()
            == net.minecraft.world.phys.HitResult.Type.MISS;
    }

    // Storage module: right-click while following opens the 9-slot cargo box.
    @Override
    protected boolean openStorage(net.minecraft.world.entity.player.Player player) {
        if (assembly.moduleType() != org.restor.droneage.component.ModuleType.STORAGE) return false;
        if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
sp.openMenu(new net.minecraft.world.SimpleMenuProvider(
                (id, inv, p) -> new net.minecraft.world.inventory.ChestMenu(
                    net.minecraft.world.inventory.MenuType.GENERIC_9x1, id, inv, cargo, 1),
                getName()));
        }
        return true;
    }

    // Cargo drops when the drone is destroyed (not on chunk unload).
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide && reason.shouldDestroy() && !cargo.isEmpty()) {
            net.minecraft.world.Containers.dropContents(level(), blockPosition(), cargo);
        }
        super.remove(reason);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;

        if (assemblyResyncDelay >= 0 && assemblyResyncDelay-- == 0) {
            entityData.set(DATA_ASSEMBLY, assembly.save());
        }
        tickStressWear();
        tickTraderDeparture();
        if (tickCount % 20 == 0 && assembly.moduleType() == org.restor.droneage.component.ModuleType.EW_JAMMER) {
            org.restor.droneage.combat.ElectronicWarfare.jam(level(), this);
        }
        if (!hasWarhead()) return;

        boolean powered = flightController.isArmed();
        if (warhead.proximity()
            && proximityFuze.tick(this, powered, org.restor.droneage.warhead.ProximityFuze.TRIGGER_RADIUS,
                this::isProximityTarget)) {
            explodeWarhead();
            return;
        }
        if (fuze.tick(this, powered)) explodeWarhead();
    }

    // Sold out, the courier packs up and leaves the way a wandering trader does: it climbs
    // clear for a few seconds, drops the card it was built from, then vanishes.
    private void tickTraderDeparture() {
        if (traderDepartureTimer < 0) {
            org.restor.droneage.component.FirmwareType fw = firmware();
            if (fw == null || !fw.trades() || !trader.isSoldOut()
                || trader.getTradingPlayer() != null || isVehicle()) return;
            traderDepartureTimer = 60;
            playSound(net.minecraft.sounds.SoundEvents.WANDERING_TRADER_DISAPPEARED, 1.0f, 1.0f);
            return;
        }
        setDeltaMovement(getDeltaMovement().add(0, 0.03, 0));
        if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
            sl.sendParticles(net.minecraft.core.particles.ParticleTypes.PORTAL,
                getX(), getY() + 0.3, getZ(), 4, 0.3, 0.3, 0.3, 0.05);
        }
        if (--traderDepartureTimer > 0) return;
        spawnAtLocation(getDropStack());
        discard();
    }

    // What an airburst head is allowed to go off next to: hostiles and other aircraft, never
    // the pilot, its own passengers or anything friendly to the owner.
    private boolean isProximityTarget(net.minecraft.world.entity.Entity e) {
        if (e == this || hasPassenger(e) || e.isSpectator()) return false;
        if (e instanceof net.minecraft.world.entity.player.Player p
            && (p.isCreative() || p == getRacePilot())) return false;
        if (!canHitCompanionTarget(e)) return false;
        return e instanceof net.minecraft.world.entity.LivingEntity
            || e instanceof org.restor.droneage.entity.DroneEntity
            || e instanceof org.restor.droneage.entity.PlaneEntity;
    }

    @Override
    protected void onEntityCollision() {
        if (hasWarhead() && flightController.isArmed() && fuze.isArmed()) {
            explodeWarhead();
        }
    }

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (isInvulnerableTo(source)) return false;
        if (!isAuthorizedPlayerDamage(source)) return false;
        // A warhead build is a flying bomb: explosions and fire set it off.
        if (hasWarhead() && !level().isClientSide
            && (source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                || source.is(net.minecraft.tags.DamageTypeTags.IS_FIRE))) {
            explodeWarhead();
            return true;
        }
        return super.hurt(source, amount);
    }

    private void explodeWarhead() {
        if (exploded) return;
        exploded = true;
        // Eject first: removePassenger teleports the pilot back to the boarding spot,
        // so they watch the hit from where they launched instead of dying in the blast.
        if (!getPassengers().isEmpty()) ejectPassengers();
        endRemoteControl();
        org.restor.droneage.entity.WarheadDetonation.detonate(level(), this, position(), warhead);
        discard();
    }

    @Override
    public void readFromItemTag(CompoundTag tag) {
        if (tag.contains("Assembly")) {
            setAssembly(DroneAssembly.load(tag.getCompound("Assembly")));
        }
        if (tag.contains("Warhead")) warhead = org.restor.droneage.warhead.WarheadType.byId(tag.getString("Warhead"));
        super.readFromItemTag(tag);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.contains("Assembly")) {
            setAssembly(DroneAssembly.load(tag.getCompound("Assembly")));
        }
        if (tag.contains("Warhead")) warhead = org.restor.droneage.warhead.WarheadType.byId(tag.getString("Warhead"));
        super.readAdditionalSaveData(tag);
        if (tag.contains("Cargo")) {
            cargo.fromTag(tag.getList("Cargo", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        }
        trader.load(tag);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Assembly", assembly.save());
        tag.putString("Warhead", warhead.id());
        tag.put("Cargo", cargo.createTag(registryAccess()));
        trader.save(tag);
    }

    /** Autonomous farmer: hover over the nearest field marker and work its plots in batches. */
    public void farmTick() {
        flightController.armed = true;
        throttleInput = 0.55f;
        spoolMotors(throttleInput, 0.05f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on()) battery.tick(throttleInput, 1.0f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on() && battery.isEmpty()) {
            idleFallback();
            return;
        }
        if (handleBatteryState(org.restor.droneage.ai.DroneState.WORK, false)) return;
        org.restor.droneage.component.ModuleType module = assembly.moduleType();
        if (!org.restor.droneage.agriculture.FieldOperations.isAgriModule(module)) {
            idleFallback();
            return;
        }
        org.restor.droneage.agriculture.FieldRegistry.Field field =
            org.restor.droneage.ai.WorkClaims.nearestField(level(), blockPosition(), 96.0, getUUID());
        if (field == null) {
            idleFallback();
            return;
        }
        Vec3 waypoint = Vec3.atCenterOf(field.pos()).add(0.0, 3.5, 0.0);
        Vec3 to = waypoint.subtract(position());
        double dist = to.length();
        double speed = 0.9;
        Vec3 targetVel = dist > 0.05 ? to.scale(Math.min(speed, dist * 0.22) / dist) : Vec3.ZERO;
        setDeltaMovement(getDeltaMovement().scale(0.62).add(targetVel.scale(0.38)));
        double dx = field.pos().getX() + 0.5 - getX();
        double dz = field.pos().getZ() + 0.5 - getZ();
        setYRot(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz))));
        setXRot(0);
        double flat = Math.hypot(dx, dz);
        if (flat <= 4.0) {
            if (farmCooldown > 0) {
                farmCooldown--;
            } else {
                farmCooldown = 10;
                org.restor.droneage.ai.WorkClaims.claimField(level(), field.pos(), getUUID());
                org.restor.droneage.agriculture.FieldOperations.work(level(), field.pos(), field.radius(),
                    module, org.restor.droneage.agriculture.FarmSupply.of(this), 8);
            }
        }
    }

    /** Autonomous miner/logger/collector/scanner: hover over the nearest quarry marker and work. */
    public void mineTick(net.minecraft.server.level.ServerPlayer owner) {
        flightController.armed = true;
        throttleInput = 0.55f;
        spoolMotors(throttleInput, 0.05f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on()) battery.tick(throttleInput, 1.0f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on() && battery.isEmpty()) {
            idleFallback();
            return;
        }
        org.restor.droneage.entity.DroneMode mode = getAutoMode();
        if (handleBatteryState(org.restor.droneage.ai.DroneState.WORK, false)) return;
        org.restor.droneage.component.ModuleType module = assembly.moduleType();
        if (!org.restor.droneage.mining.MiningOperations.compatible(mode, module)) {
            idleFallback();
            return;
        }
        org.restor.droneage.mining.QuarryRegistry.Site site =
            org.restor.droneage.ai.WorkClaims.nearestSite(level(), blockPosition(), 96.0, getUUID());
        if (site == null) {
            idleFallback();
            return;
        }
        Vec3 waypoint = Vec3.atCenterOf(site.pos()).add(0.0, 3.5, 0.0);
        Vec3 to = waypoint.subtract(position());
        double dist = to.length();
        double speed = 0.9;
        Vec3 targetVel = dist > 0.05 ? to.scale(Math.min(speed, dist * 0.22) / dist) : Vec3.ZERO;
        setDeltaMovement(getDeltaMovement().scale(0.62).add(targetVel.scale(0.38)));
        double dx = site.pos().getX() + 0.5 - getX();
        double dz = site.pos().getZ() + 0.5 - getZ();
        setYRot(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz))));
        setXRot(0);
        double flat = Math.hypot(dx, dz);
        if (flat > 4.0) return;
        if (mode == org.restor.droneage.entity.DroneMode.SCAN) {
            if (scanCooldown > 0) {
                scanCooldown--;
                return;
            }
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
        } else if (mineCooldown > 0) {
            mineCooldown--;
        } else {
            mineCooldown = 10;
            org.restor.droneage.ai.WorkClaims.claimSite(level(), site.pos(), getUUID());
            org.restor.droneage.mining.MiningOperations.work(level(), site.pos(), site.radius(), site.depth(),
                mode, module, org.restor.droneage.mining.MineSupply.of(this), 8);
        }
    }

    /** Phase 6 role state hook: returns true when the worker should yield this tick to battery logic. */
    private boolean handleBatteryState(org.restor.droneage.ai.DroneState intended, boolean hasCargo) {
        org.restor.droneage.ai.DroneState state = org.restor.droneage.ai.RoleStateMachine.decide(
            intended, org.restor.droneage.rules.ServerRule.BATTERY.on() ? battery.getPercentRemaining() : 1f,
            hasCargo, true, false, true);
        if (state == org.restor.droneage.ai.DroneState.EMERGENCY_LAND) {
            idleFallback();
            return true;
        }
        if (state == org.restor.droneage.ai.DroneState.RETURN_BASE) {
            return returnToBaseTick();
        }
        return false;
    }

    /** Flies to the nearest charging station or dock until its battery recovers above the work threshold. */
    private boolean returnToBaseTick() {
        if (battery.getPercentRemaining() >= org.restor.droneage.ai.AiTuning.CHARGED_AGAIN) {
            chargerTarget = null;
            return false;
        }
        if (chargerTarget == null || chargerScanCooldown-- <= 0) {
            chargerScanCooldown = org.restor.droneage.ai.AiTuning.CHARGER_SCAN_PERIOD;
            chargerTarget = findNearestCharger();
        }
        if (chargerTarget == null) return false;
        flightController.armed = true;
        throttleInput = 0.55f;
        spoolMotors(throttleInput, 0.05f);
        Vec3 waypoint = Vec3.atCenterOf(chargerTarget).add(0.0, 2.2, 0.0);
        Vec3 to = waypoint.subtract(position());
        double dist = to.length();
        Vec3 targetVel = dist > 0.05 ? to.scale(Math.min(0.9, dist * 0.22) / dist) : Vec3.ZERO;
        setDeltaMovement(getDeltaMovement().scale(0.62).add(targetVel.scale(0.38)));
        setYRot(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(
            Math.atan2(-(waypoint.x - getX()), waypoint.z - getZ()))));
        setXRot(0);
        return true;
    }

    private net.minecraft.core.BlockPos findNearestCharger() {
        net.minecraft.core.BlockPos origin = blockPosition();
        int r = org.restor.droneage.ai.AiTuning.CHARGER_SCAN_RADIUS;
        net.minecraft.core.BlockPos best = null;
        double bestD = Double.MAX_VALUE;
        for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(
            origin.offset(-r, -4, -r), origin.offset(r, 4, r))) {
            var block = level().getBlockState(pos).getBlock();
            if (block != org.restor.droneage.block.ModBlocks.CHARGING_STATION.get()
                && block != org.restor.droneage.block.ModBlocks.DRONE_DOCK.get()) continue;
            double d = pos.distSqr(origin);
            if (d < bestD) {
                bestD = d;
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Autonomous courier leg: fly to the assigned container, load, cross over and unload. */
    public void courierTick() {
        flightController.armed = true;
        throttleInput = 0.55f;
        spoolMotors(throttleInput, 0.05f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on()) battery.tick(throttleInput, 1.0f);
        if (org.restor.droneage.rules.ServerRule.BATTERY.on() && battery.isEmpty()) {
            idleFallback();
            return;
        }
        if (handleBatteryState(org.restor.droneage.ai.DroneState.HAUL,
            org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo))) return;
        if (!org.restor.droneage.delivery.CourierOrder.hasOrder(this)
            || !org.restor.droneage.delivery.CourierOrder.sameDimension(this)) {
            idleFallback();
            return;
        }
        net.minecraft.core.BlockPos targetPos = org.restor.droneage.delivery.CourierOrder.currentTarget(this);
        net.minecraft.world.Container target = level().getBlockEntity(targetPos)
            instanceof net.minecraft.world.Container c ? c : null;
        if (target == null) {
            // Chunk not loaded (or container removed): hover in place instead of crashing.
            setDeltaMovement(getDeltaMovement().scale(0.7).add(0.0, -0.002, 0.0));
            setXRot(0);
            return;
        }
        Vec3 waypoint = Vec3.atCenterOf(targetPos).add(0.0, 3.0, 0.0);
        Vec3 to = waypoint.subtract(position());
        double dist = to.length();
        double speed = 0.9;
        Vec3 targetVel = dist > 0.05 ? to.scale(Math.min(speed, dist * 0.22) / dist) : Vec3.ZERO;
        setDeltaMovement(getDeltaMovement().scale(0.62).add(targetVel.scale(0.38)));
        double dx = targetPos.getX() + 0.5 - getX();
        double dz = targetPos.getZ() + 0.5 - getZ();
        setYRot(net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz))));
        setXRot(0);

        double flat = Math.hypot(dx, dz);
        double dy = Math.abs(getY() - (targetPos.getY() + 1.0));
        if (flat <= 2.6 && dy <= 4.5) {
            int leg = org.restor.droneage.delivery.CourierOrder.leg(this);
            if (leg == org.restor.droneage.delivery.CourierOrder.LEG_PICKUP) {
                int moved = org.restor.droneage.delivery.DeliveryLogic.transfer(target, cargo, 9);
                if (moved > 0 || org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo)) {
                    org.restor.droneage.delivery.CourierOrder.setLeg(
                        this, org.restor.droneage.delivery.CourierOrder.LEG_DROPOFF);
                }
            } else {
                org.restor.droneage.delivery.DeliveryLogic.transfer(cargo, target, 9);
                if (!org.restor.droneage.delivery.DeliveryLogic.hasItems(cargo)) {
                    org.restor.droneage.delivery.CourierOrder.setLeg(
                        this, org.restor.droneage.delivery.CourierOrder.LEG_PICKUP);
                }
            }
        }
    }

    @Override
    protected net.minecraft.world.item.Item getDropItem() {
        return ModItems.MODULAR_DRONE.get();
    }

    @Override
    protected ItemStack getDropStack() {
        ItemStack stack = super.getDropStack();
        CustomData.update(DataComponents.CUSTOM_DATA, stack, t -> {
            t.put("Assembly", assembly.save());
            if (hasWarhead()) t.putString("Warhead", warhead.id());
        });
        return stack;
    }
}
