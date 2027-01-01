package org.restor.droneage.block;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.restor.droneage.DroneAge;

import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, DroneAge.MODID);
    public static final DeferredRegister<Item> BLOCK_ITEMS = DeferredRegister.create(Registries.ITEM, DroneAge.MODID);

    public static final DeferredHolder<Block, Block> CONTROL_STATION = register("control_station",
        () -> new ControlStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));


    public static final DeferredHolder<Block, Block> ASSEMBLY_STATION = register("assembly_station",
        () -> new org.restor.droneage.assembly.AssemblyStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5f).sound(SoundType.WOOD).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredHolder<Block, Block> RACE_START = register("race_start",
        () -> new RaceStartBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredHolder<Block, Block> RACE_FINISH = register("race_finish",
        () -> new RaceFinishBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredHolder<Block, Block> RACE_GATE = register("race_gate",
        () -> new RaceGateBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredHolder<Block, Block> CHARGING_STATION = register("charging_station",
        () -> new ChargingStationBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(ChargingStationBlock.CHARGING) ? 7 : 0)));


    public static final DeferredHolder<Block, Block> DRONE_DETECTOR = register("drone_detector",
        () -> new DroneDetectorBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(DroneDetectorBlock.DETECTED) ? 8 : 0)));

    public static final DeferredHolder<Block, Block> DRONE_JAMMER = register("drone_jammer",
        () -> new DroneJammerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(3f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(DroneJammerBlock.POWERED) ? 5 : 0)));


    public static final DeferredHolder<Block, Block> LAUNCH_BOX = register("launch_box",
        () -> new LaunchBoxBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(4f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    // Phase 1 infrastructure
    public static final DeferredHolder<Block, Block> DRONE_DOCK = register("drone_dock",
        () -> new DroneDockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(DroneDockBlock.ACTIVE) ? 7 : 0)));

    public static final DeferredHolder<Block, Block> DISPATCH_TERMINAL = register("dispatch_terminal",
        () -> new DispatchTerminalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredHolder<Block, Block> NAV_BEACON = register("nav_beacon",
        () -> new NavBeaconBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(2.0f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(NavBeaconBlock.ACTIVE) ? 10 : 0)));

    public static final DeferredHolder<Block, Block> SOLAR_PANEL = register("solar_panel",
        () -> new SolarPanelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()
            .lightLevel(state -> state.getValue(SolarPanelBlock.LIT) ? 5 : 0)));

    // Phase 2 logistics
    public static final DeferredHolder<Block, Block> PARCEL_LOCKER = register("parcel_locker",
        () -> new ParcelLockerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(2.5f).sound(SoundType.METAL).requiresCorrectToolForDrops().noOcclusion()));

    // Phase 3 agriculture
    public static final DeferredHolder<Block, Block> FIELD_MARKER = register("field_marker",
        () -> new FieldMarkerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(1.5f).sound(SoundType.METAL).noOcclusion()));

    // Phase 4 mining
    public static final DeferredHolder<Block, Block> QUARRY_MARKER = register("quarry_marker",
        () -> new QuarryMarkerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(2.0f).sound(SoundType.METAL).noOcclusion()));

    // No block item: a pile only exists where a component was set down.
    public static final DeferredHolder<Block, PartsPileBlock> PARTS_PILE = BLOCKS.register("parts_pile",
        () -> new PartsPileBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(0.2f).sound(SoundType.METAL).noOcclusion().dynamicShape().instabreak()));

    private static <T extends Block> DeferredHolder<Block, T> register(String name, Supplier<T> block) {
        var obj = BLOCKS.register(name, block);
        BLOCK_ITEMS.register(name, () -> new BlockItem(obj.get(), new Item.Properties()));
        return obj;
    }
}
