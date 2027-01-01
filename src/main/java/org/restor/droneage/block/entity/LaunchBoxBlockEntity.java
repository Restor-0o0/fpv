package org.restor.droneage.block.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.DroneMode;
import org.restor.droneage.entity.ModEntities;
import org.restor.droneage.entity.NpcDroneEntity;
import org.restor.droneage.item.BatteryCharge;
import org.restor.droneage.item.DroneItem;
import org.restor.droneage.item.RcLink;
import org.restor.droneage.menu.GuardStationMenu;

import java.util.UUID;

/**
 * Unified drone launch box.
 * A player-placed box is a drone hangar: it docks up to 4 drones, launches them on guard
 * patrol automatically and accepts a piloted loitering-munition session on sneak-use.
 * A naturally generated (ownerless) box is a hostile nest that deploys NPC drones.
 */
public class LaunchBoxBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOTS = 4;

    // Guard / docked drones
    private static final int DOCK_INTERVAL = 20;
    private static final double CHARGER_RADIUS = 6.0;
    private static final double DOCK_RADIUS_SQR = 12.0;
    private static final float LAUNCH_CHARGE = 0.85f;
    private static final float RECALL_CHARGE = 0.22f;
    private static final float CHARGE_RATE = DOCK_INTERVAL / 700f;

    // Hostile nest
    private static final double ACTIVATION_RANGE = 40.0;
    private static final double COUNT_RADIUS = 48.0;
    private static final int MAX_ALIVE = 4;
    private static final int MIN_DELAY = 160;
    private static final int MAX_DELAY = 280;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final UUID[] launched = new UUID[SLOTS];
    private UUID ownerId;
    private UUID nestId = UUID.randomUUID();
    private int dockTimer;
    private int nestCooldown = 60;

    // Piloted launch session
    private UUID pilotId;
    private UUID pilotedDroneId;
    private int waveCooldown;

    public LaunchBoxBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.LAUNCH_BOX.get(), pos, state);
    }

    public boolean hasOwner() { return ownerId != null; }

    public void setOwner(Player player) {
        ownerId = player.getUUID();
        setChanged();
    }

    public Component status(Level level) {
        int alive = level instanceof ServerLevel sl ? sl.getEntitiesOfClass(NpcDroneEntity.class,
            new AABB(worldPosition).inflate(COUNT_RADIUS),
            drone -> drone.isOwnedByNest(worldPosition, nestId)).size() : 0;
        boolean near = level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
            worldPosition.getZ() + 0.5, ACTIVATION_RANGE, false) != null;
        return Component.translatable(
            near ? "msg.droneage.nest_status" : "msg.droneage.nest_idle",
            alive, MAX_ALIVE, Math.max(0, nestCooldown) / 20);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchBoxBlockEntity be) {
        if (level instanceof ServerLevel sl) be.tick(sl);
    }

    private void tick(ServerLevel level) {
        if (ownerId == null) {
            hostileTick(level);
            return;
        }
        dockedTick(level);
        pilotedTick(level);
    }

    // ------------------------------------------------------------------ hostile nest

    private void hostileTick(ServerLevel level) {
        if (nestCooldown > 0) {
            nestCooldown--;
            return;
        }
        nestCooldown = MIN_DELAY + level.random.nextInt(MAX_DELAY - MIN_DELAY);
        if (level.getNearestPlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
            worldPosition.getZ() + 0.5, ACTIVATION_RANGE, false) == null) return;
        int alive = level.getEntitiesOfClass(NpcDroneEntity.class,
            new AABB(worldPosition).inflate(COUNT_RADIUS),
            drone -> drone.isOwnedByNest(worldPosition, nestId)).size();
        if (alive >= MAX_ALIVE) return;
        spawnHostileDrone(level);
    }

    private void spawnHostileDrone(ServerLevel level) {
        NpcDroneEntity drone = level.random.nextFloat() < 0.7f
            ? ModEntities.HOSTILE_DRONE.get().create(level)
            : ModEntities.PATROL_DRONE.get().create(level);
        if (drone == null) return;
        Vec3 launch = findHostileLaunchPoint(level, drone);
        if (launch == null) return;
        drone.setPos(launch.x, launch.y, launch.z);
        drone.setAnchor(worldPosition.above(2));
        drone.setOwnerNest(worldPosition, nestId);
        drone.finalizeSpawn(level, level.getCurrentDifficultyAt(worldPosition), MobSpawnType.SPAWNER, null);
        drone.setPersistenceRequired();
        level.addFreshEntity(drone);
        level.playSound(null, worldPosition, org.restor.droneage.sound.ModSounds.NEST_DEPLOY.get(), SoundSource.BLOCKS, 1.0f, 0.8f);
    }

    private Vec3 findHostileLaunchPoint(ServerLevel level, NpcDroneEntity drone) {
        Vec3 origin = Vec3.atCenterOf(worldPosition.above(2));
        for (int i = 0; i < 16; i++) {
            Vec3 candidate = origin.add(
                (level.random.nextDouble() * 2 - 1) * 3.0,
                level.random.nextDouble() * 2.5,
                (level.random.nextDouble() * 2 - 1) * 3.0);
            drone.setPos(candidate.x, candidate.y, candidate.z);
            if (level.noCollision(drone, drone.getBoundingBox())
                && level.clip(new net.minecraft.world.level.ClipContext(origin, candidate,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, drone)).getType()
                    == net.minecraft.world.phys.HitResult.Type.MISS) {
                return candidate;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ docked guard drones

    private void dockedTick(ServerLevel level) {
        if (++dockTimer < DOCK_INTERVAL) return;
        dockTimer = 0;
        ServerPlayer owner = ownerId == null ? null : level.getServer().getPlayerList().getPlayer(ownerId);
        boolean charger = hasCharger(level);
        for (int i = 0; i < SLOTS; i++) {
            Entity flying = launched[i] == null ? null : level.getEntity(launched[i]);
            if (flying instanceof DroneEntity drone && drone.isAlive()) {
                serviceFlight(i, drone);
                continue;
            }
            launched[i] = null;
            ItemStack stack = items.get(i);
            if (stack.isEmpty()) continue;
            if (BatteryCharge.get(stack) < LAUNCH_CHARGE) {
                if (charger && BatteryCharge.add(stack, CHARGE_RATE)) setChanged();
                continue;
            }
            if (owner != null && owner.level() == level) launchGuardDrone(level, i, stack, owner);
        }
    }

    private void serviceFlight(int slot, DroneEntity drone) {
        boolean low = drone.batteryCharge() < RECALL_CHARGE;
        drone.setRecalled(low);
        if (!low) return;
        Vec3 pad = Vec3.atCenterOf(worldPosition.above());
        if (drone.distanceToSqr(pad) > DOCK_RADIUS_SQR) return;
        items.set(slot, drone.toItemStack());
        launched[slot] = null;
        drone.discard();
        setChanged();
        if (level != null) {
            level.playSound(null, worldPosition, org.restor.droneage.sound.ModSounds.STATION_CHARGE.get(),
                SoundSource.BLOCKS, 0.4f, 1.2f);
        }
    }

    private void launchGuardDrone(ServerLevel level, int slot, ItemStack stack, ServerPlayer owner) {
        if (!(stack.getItem() instanceof DroneItem item)) return;
        Vec3 pad = Vec3.atCenterOf(worldPosition.above(2));
        DroneEntity drone = item.spawn(level, pad, owner.getYRot(), stack, owner);
        if (drone == null) return;
        drone.setAutoMode(DroneMode.PATROL, owner);
        drone.setGuardAnchor(worldPosition);
        drone.setRecalled(false);
        launched[slot] = drone.getUUID();
        items.set(slot, ItemStack.EMPTY);
        setChanged();
        level.playSound(null, worldPosition, org.restor.droneage.sound.ModSounds.NEST_DEPLOY.get(),
            SoundSource.BLOCKS, 0.7f, 1.4f);
    }

    private boolean hasCharger(Level level) {
        int r = (int) Math.ceil(CHARGER_RADIUS);
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-r, -2, -r), worldPosition.offset(r, 2, r))) {
            if (level.getBlockState(p).is(org.restor.droneage.block.ModBlocks.CHARGING_STATION.get())) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ piloted launch session

    public void startPilotedSession(ServerPlayer player) {
        if (ownerId == null) return;
        if (pilotId != null && !player.getUUID().equals(pilotId)) return;
        if (!RcLink.hasGoggles(player)) {
            player.sendSystemMessage(Component.translatable("msg.droneage.need_goggles"));
            return;
        }
        pilotId = player.getUUID();
        spawnPilotedDrone((ServerLevel) level, player);
    }

    private void pilotedTick(ServerLevel sl) {
        if (pilotId == null) return;
        if (waveCooldown > 0) waveCooldown--;
        ServerPlayer pilot = sl.getServer().getPlayerList().getPlayer(pilotId);
        if (pilot == null || pilot.isRemoved()) { resetPiloted(); return; }
        Entity e = pilotedDroneId != null ? sl.getEntity(pilotedDroneId) : null;
        if (e instanceof DroneEntity drone && drone.isAlive()) {
            if (!drone.hasPassenger(pilot)) resetPiloted();
            return;
        }
        if (waveCooldown > 0) return;
        if (pilot.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) > 36) {
            resetPiloted();
            return;
        }
        spawnPilotedDrone(sl, pilot);
    }

    private void spawnPilotedDrone(ServerLevel sl, ServerPlayer pilot) {
        int selfSlot = -1;
        for (int i = 0; i < SLOTS; i++) {
            if (DroneItem.isArmed(items.get(i))) { selfSlot = i; break; }
        }
        Container magazine = null;
        int magazineSlot = -1;
        if (selfSlot < 0) {
            for (Direction dir : Direction.values()) {
                Container c = HopperBlockEntity.getContainerAt(sl, worldPosition.relative(dir));
                if (c == null) continue;
                for (int i = 0; i < c.getContainerSize(); i++) {
                    if (DroneItem.isArmed(c.getItem(i))) { magazine = c; magazineSlot = i; break; }
                }
                if (magazine != null) break;
            }
        }
        if (selfSlot < 0 && magazine == null) {
            pilot.sendSystemMessage(Component.translatable("msg.droneage.station_empty"));
            resetPiloted();
            return;
        }
        ItemStack stack = selfSlot >= 0 ? items.get(selfSlot) : magazine.getItem(magazineSlot);
        DroneEntity drone = ((DroneItem) stack.getItem()).spawn(sl,
            new Vec3(worldPosition.getX() + 0.5, worldPosition.getY() + 1.35, worldPosition.getZ() + 0.5),
            pilot.getYRot(), stack, pilot);
        if (drone == null) { resetPiloted(); return; }
        if (!drone.beginRidingControl(pilot)) {
            drone.discard();
            resetPiloted();
            return;
        }
        if (selfSlot >= 0) {
            items.set(selfSlot, ItemStack.EMPTY);
        } else {
            magazine.removeItem(magazineSlot, 1);
            magazine.setChanged();
        }
        setChanged();
        pilotedDroneId = drone.getUUID();
        waveCooldown = 30;
    }

    private void resetPiloted() {
        pilotId = null;
        pilotedDroneId = null;
        waveCooldown = 0;
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void loadAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        nestCooldown = tag.contains("NestCooldown") ? tag.getInt("NestCooldown") : nestCooldown;
        if (tag.hasUUID("NestId")) nestId = tag.getUUID("NestId");
        for (int i = 0; i < SLOTS; i++) launched[i] = null;
        ListTag flying = tag.getList("Flying", Tag.TAG_COMPOUND);
        for (int i = 0; i < flying.size(); i++) {
            CompoundTag entry = flying.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot >= 0 && slot < SLOTS && entry.hasUUID("Id")) launched[slot] = entry.getUUID("Id");
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putInt("NestCooldown", nestCooldown);
        tag.putUUID("NestId", nestId);
        ListTag flying = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            if (launched[i] == null) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", i);
            entry.putUUID("Id", launched[i]);
            flying.add(entry);
        }
        tag.put("Flying", flying);
    }

    // ------------------------------------------------------------------ container / menu

    @Override public int getContainerSize() { return SLOTS; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { return ContainerHelper.removeItem(items, slot, amount); }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof DroneItem;
    }

    @Override public int getMaxStackSize() { return 1; }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
            && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5) <= 64;
    }

    @Override public void clearContent() { items.clear(); }

    @Override public Component getDisplayName() { return Component.translatable("block.droneage.launch_box"); }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GuardStationMenu(id, inv, this);
    }

    public void openFor(ServerPlayer player) {
        player.openMenu(this, buf -> buf.writeBlockPos(worldPosition));
    }
}
