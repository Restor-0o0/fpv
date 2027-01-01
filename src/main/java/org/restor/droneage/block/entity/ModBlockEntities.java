package org.restor.droneage.block.entity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.restor.droneage.DroneAge;
import org.restor.droneage.block.ModBlocks;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DroneAge.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ControlStationBlockEntity>> CONTROL_STATION = TYPES.register("control_station",
        () -> BlockEntityType.Builder.of(ControlStationBlockEntity::new, ModBlocks.CONTROL_STATION.get()).build(null));


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<org.restor.droneage.assembly.AssemblyStationBlockEntity>> ASSEMBLY_STATION = TYPES.register("assembly_station",
        () -> BlockEntityType.Builder.of(org.restor.droneage.assembly.AssemblyStationBlockEntity::new, ModBlocks.ASSEMBLY_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RaceStartBlockEntity>> RACE_START = TYPES.register("race_start",
        () -> BlockEntityType.Builder.of(RaceStartBlockEntity::new, ModBlocks.RACE_START.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RaceGateBlockEntity>> RACE_GATE = TYPES.register("race_gate",
        () -> BlockEntityType.Builder.of(RaceGateBlockEntity::new, ModBlocks.RACE_GATE.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChargingStationBlockEntity>> CHARGING_STATION = TYPES.register("charging_station",
        () -> BlockEntityType.Builder.of(ChargingStationBlockEntity::new, ModBlocks.CHARGING_STATION.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LaunchBoxBlockEntity>> LAUNCH_BOX = TYPES.register("launch_box",
        () -> BlockEntityType.Builder.of(LaunchBoxBlockEntity::new, ModBlocks.LAUNCH_BOX.get()).build(null));


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DroneDetectorBlockEntity>> DRONE_DETECTOR = TYPES.register("drone_detector",
        () -> BlockEntityType.Builder.of(DroneDetectorBlockEntity::new, ModBlocks.DRONE_DETECTOR.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PartsPileBlockEntity>> PARTS_PILE = TYPES.register("parts_pile",
        () -> BlockEntityType.Builder.of(PartsPileBlockEntity::new, ModBlocks.PARTS_PILE.get()).build(null));


    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DroneJammerBlockEntity>> DRONE_JAMMER = TYPES.register("drone_jammer",
        () -> BlockEntityType.Builder.of(DroneJammerBlockEntity::new, ModBlocks.DRONE_JAMMER.get()).build(null));

    // Phase 1 infrastructure
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DroneDockBlockEntity>> DRONE_DOCK = TYPES.register("drone_dock",
        () -> BlockEntityType.Builder.of(DroneDockBlockEntity::new, ModBlocks.DRONE_DOCK.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DispatchTerminalBlockEntity>> DISPATCH_TERMINAL = TYPES.register("dispatch_terminal",
        () -> BlockEntityType.Builder.of(DispatchTerminalBlockEntity::new, ModBlocks.DISPATCH_TERMINAL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NavBeaconBlockEntity>> NAV_BEACON = TYPES.register("nav_beacon",
        () -> BlockEntityType.Builder.of(NavBeaconBlockEntity::new, ModBlocks.NAV_BEACON.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SolarPanelBlockEntity>> SOLAR_PANEL = TYPES.register("solar_panel",
        () -> BlockEntityType.Builder.of(SolarPanelBlockEntity::new, ModBlocks.SOLAR_PANEL.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ParcelLockerBlockEntity>> PARCEL_LOCKER = TYPES.register("parcel_locker",
        () -> BlockEntityType.Builder.of(ParcelLockerBlockEntity::new, ModBlocks.PARCEL_LOCKER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FieldMarkerBlockEntity>> FIELD_MARKER = TYPES.register("field_marker",
        () -> BlockEntityType.Builder.of(FieldMarkerBlockEntity::new, ModBlocks.FIELD_MARKER.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QuarryMarkerBlockEntity>> QUARRY_MARKER = TYPES.register("quarry_marker",
        () -> BlockEntityType.Builder.of(QuarryMarkerBlockEntity::new, ModBlocks.QUARRY_MARKER.get()).build(null));
}
