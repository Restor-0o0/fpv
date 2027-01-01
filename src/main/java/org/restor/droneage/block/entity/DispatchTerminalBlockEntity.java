package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.restor.droneage.beacon.NavBeaconRegistry;
import org.restor.droneage.entity.DroneBoatEntity;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.PlaneEntity;
import org.restor.droneage.entity.RoverEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Dispatcher terminal block entity. Once every two seconds it snapshots the nearby fleet
 * (drones, planes, rovers and boats within 64 blocks) plus loaded navigation beacons and syncs
 * the compact roster to clients so the terminal screen can display it.
 */
public class DispatchTerminalBlockEntity extends BlockEntity {
    public static final double SCAN_RADIUS = 64.0;
    public static final int SCAN_PERIOD = 40;
    public static final int MAX_BEACONS = 16;

    public record FleetEntry(UUID id, String name, String kind, float charge, String status,
                             boolean held, double x, double y, double z) {}

    public record BeaconEntry(String label, boolean active, int x, int y, int z) {}

    private List<FleetEntry> fleet = new ArrayList<>();
    private List<BeaconEntry> beacons = new ArrayList<>();

    public DispatchTerminalBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISPATCH_TERMINAL.get(), pos, state);
    }

    public List<FleetEntry> getFleet() {
        return List.copyOf(fleet);
    }

    public List<BeaconEntry> getBeacons() {
        return List.copyOf(beacons);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DispatchTerminalBlockEntity be) {
        if (Math.floorMod(level.getGameTime() + pos.asLong(), SCAN_PERIOD) != 0) return;
        be.scan();
    }

    public void scan() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        List<FleetEntry> found = new ArrayList<>();
        AABB box = new AABB(worldPosition).inflate(SCAN_RADIUS, 32.0, SCAN_RADIUS);
        for (Entity e : serverLevel.getEntitiesOfClass(Entity.class, box, Entity::isAlive)) {
            String kind;
            float charge;
            String status;
            boolean held = false;
            if (e instanceof DroneEntity d) {
                kind = "drone";
                charge = clamp01(d.batteryCharge());
                status = d.getAutoMode().name();
                held = d.isRecalled();
            } else if (e instanceof PlaneEntity) {
                kind = "plane";
                charge = -1f;
                status = "AIRFRAME";
            } else if (e instanceof RoverEntity r) {
                kind = "rover";
                charge = -1f;
                status = r.getAutoMode().name();
                held = r.isRecalled();
            } else if (e instanceof DroneBoatEntity b) {
                kind = "boat";
                charge = -1f;
                status = b.getAutoMode().name();
                held = b.isRecalled();
            } else {
                continue;
            }
            if (e.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5)
                > SCAN_RADIUS * SCAN_RADIUS) continue;
            String name = NavBeaconRegistry.sanitize(e.getDisplayName().getString());
            if (name.isEmpty()) name = kind;
            found.add(new FleetEntry(e.getUUID(), name, kind, charge, status, held,
                e.getX(), e.getY(), e.getZ()));
        }
        found.sort(Comparator.comparing(FleetEntry::kind).thenComparing(FleetEntry::name)
            .thenComparing(FleetEntry::id));

        List<BeaconEntry> beaconList = new ArrayList<>();
        for (NavBeaconRegistry.Beacon b : NavBeaconRegistry.near(serverLevel, worldPosition, SCAN_RADIUS)) {
            if (beaconList.size() >= MAX_BEACONS) break;
            beaconList.add(new BeaconEntry(b.label(), b.active(), b.pos().getX(), b.pos().getY(), b.pos().getZ()));
        }

        if (!found.equals(fleet) || !beaconList.equals(beacons)) {
            fleet = found;
            beacons = beaconList;
            setChanged();
            serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** Applies HOLD (true) / RESUME (false) to one craft in range, then refreshes the roster. */
    public boolean applyCommand(ServerPlayer player, UUID id, boolean hold) {
        if (!(level instanceof ServerLevel serverLevel) || id == null) return false;
        Entity entity = serverLevel.getEntity(id);
        if (entity == null || !entity.isAlive()) return false;
        if (entity.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
            worldPosition.getZ() + 0.5) > SCAN_RADIUS * SCAN_RADIUS) return false;
        boolean applied = false;
        if (entity instanceof DroneEntity d) {
            d.setRecalled(hold);
            applied = true;
        } else if (entity instanceof RoverEntity r) {
            r.setRecalled(hold);
            applied = true;
        } else if (entity instanceof DroneBoatEntity b) {
            b.setRecalled(hold);
            applied = true;
        }
        if (applied) scan();
        return applied;
    }

    private static float clamp01(float v) {
        return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fleet = readFleet(tag.getList("Fleet", Tag.TAG_COMPOUND));
        beacons = readBeacons(tag.getList("Beacons", Tag.TAG_COMPOUND));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag fleetTag = new ListTag();
        for (FleetEntry e : fleet) {
            CompoundTag c = new CompoundTag();
            c.putUUID("Id", e.id());
            c.putString("Name", e.name());
            c.putString("Kind", e.kind());
            c.putFloat("Charge", e.charge());
            c.putString("Status", e.status());
            c.putBoolean("Held", e.held());
            c.putDouble("X", e.x());
            c.putDouble("Y", e.y());
            c.putDouble("Z", e.z());
            fleetTag.add(c);
        }
        tag.put("Fleet", fleetTag);
        ListTag beaconTag = new ListTag();
        for (BeaconEntry b : beacons) {
            CompoundTag c = new CompoundTag();
            c.putString("Label", b.label());
            c.putBoolean("Active", b.active());
            c.putInt("X", b.x());
            c.putInt("Y", b.y());
            c.putInt("Z", b.z());
            beaconTag.add(c);
        }
        tag.put("Beacons", beaconTag);
    }

    private static List<FleetEntry> readFleet(ListTag list) {
        List<FleetEntry> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (!c.hasUUID("Id")) continue;
            out.add(new FleetEntry(c.getUUID("Id"), c.getString("Name"), c.getString("Kind"),
                c.getFloat("Charge"), c.getString("Status"), c.getBoolean("Held"),
                c.getDouble("X"), c.getDouble("Y"), c.getDouble("Z")));
        }
        return out;
    }

    private static List<BeaconEntry> readBeacons(ListTag list) {
        List<BeaconEntry> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            out.add(new BeaconEntry(c.getString("Label"), c.getBoolean("Active"),
                c.getInt("X"), c.getInt("Y"), c.getInt("Z")));
        }
        return out;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
