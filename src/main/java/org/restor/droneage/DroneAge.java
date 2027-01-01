package org.restor.droneage;

import net.neoforged.fml.common.EventBusSubscriber;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.server.level.ServerPlayer;
import org.restor.droneage.block.ModBlocks;
import org.restor.droneage.block.entity.ModBlockEntities;
import org.restor.droneage.component.ModComponents;
import org.restor.droneage.entity.ModEntities;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.item.ModItems;
import org.restor.droneage.menu.ModMenus;
import org.restor.droneage.network.ModNetworking;
import org.slf4j.Logger;

@Mod(DroneAge.MODID)
public class DroneAge {
    public static final String MODID = "droneage";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FPV_TAB = CREATIVE_TABS.register("droneage_tab",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.droneage"))
            .icon(() -> new ItemStack(ModItems.ROVER_4X4.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.RC_TRANSMITTER.get());
                output.accept(ModItems.RC_TRANSMITTER_LR.get());
                output.accept(ModItems.FPV_GOGGLES.get());
                for (var preset : org.restor.droneage.assembly.DronePresets.all()) output.accept(preset);
                for (var card : org.restor.droneage.assembly.DronePresets.cards()) output.accept(card);
                output.accept(ModItems.ROVER_4X4.get());
                output.accept(ModItems.ROVER_TRACKED.get());
                output.accept(ModItems.DRONE_BOAT.get());
                output.accept(ModItems.ROVER_COURIER.get());
                output.accept(ModItems.ROVER_FARMER.get());
                output.accept(ModItems.ROVER_MINER.get());
                output.accept(ModItems.ORE_SCANNER.get());
                output.accept(ModItems.ROBOT_DOG.get());
                output.accept(ModItems.HUMANOID.get());
                output.accept(ModItems.LASER_DESIGNATOR.get());
                output.accept(ModItems.ROUTE_TABLET.get());
                output.accept(ModItems.ROVER_CHASSIS.get());
                output.accept(ModItems.ROVER_WHEEL.get());
                output.accept(ModItems.ROVER_CAMERA.get());
                output.accept(ModItems.ROVER_MAST.get());
                output.accept(ModItems.ROVER_CARGO_BASKET.get());
                output.accept(ModItems.DELIVERY_DRONE.get());
                output.accept(ModItems.AGRI_DRONE.get());
                output.accept(ModItems.VTOL_DRONE.get());
                output.accept(ModItems.SURVEILLANCE_DRONE.get());
                output.accept(ModItems.CARGO_LIFTER_DRONE.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FPV_COMPONENTS_TAB = CREATIVE_TABS.register("droneage_components",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.droneage.components"))
            .icon(() -> new ItemStack(ModComponents.FRAME_5INCH.get()))
            .displayItems((params, output) -> {
                output.accept(ModComponents.FRAME_5INCH.get());
                output.accept(ModComponents.FRAME_7INCH.get());
                output.accept(ModComponents.FRAME_TINY_WHOOP.get());
                output.accept(ModComponents.FRAME_WHOOP_75.get());
                output.accept(ModComponents.FRAME_CINEWHOOP.get());
                output.accept(ModComponents.FRAME_TOOTHPICK.get());
                output.accept(ModComponents.FRAME_HEXA_6INCH.get());
                output.accept(ModComponents.FRAME_OCTO_8INCH.get());
                output.accept(ModComponents.FRAME_INTERCEPTOR.get());
                output.accept(ModComponents.PLANE_FRAME_TRAINER.get());
                output.accept(ModComponents.PLANE_FRAME_DELTA.get());
                output.accept(ModComponents.PLANE_FRAME_GLIDER.get());
                output.accept(ModComponents.PLANE_FRAME_STRIKE.get());
                output.accept(ModComponents.PLANE_FRAME_CARGO.get());
                output.accept(ModComponents.PLANE_FRAME_WING.get());
                output.accept(ModComponents.PLANE_FRAME_SCOUT.get());
                output.accept(ModComponents.PLANE_FRAME_KAMIKAZE.get());
                output.accept(ModComponents.PLANE_FRAME_CARRIER.get());
                output.accept(ModComponents.PLANE_FRAME_LOITER.get());
                output.accept(ModComponents.MOTOR_2207_2450.get());
                output.accept(ModComponents.MOTOR_2306_1700.get());
                output.accept(ModComponents.MOTOR_1103_8000.get());
                output.accept(ModComponents.MOTOR_1404_4500.get());
                output.accept(ModComponents.MOTOR_2806_1300.get());
                output.accept(ModComponents.MOTOR_3115_900.get());
                output.accept(ModComponents.MOTOR_2814_1100.get());
                output.accept(ModComponents.MOTOR_3548_900.get());
                output.accept(ModComponents.MOTOR_4250_650.get());
                output.accept(ModComponents.BATTERY_1S_300.get());
                output.accept(ModComponents.BATTERY_4S_1300.get());
                output.accept(ModComponents.BATTERY_6S_1100.get());
                output.accept(ModComponents.BATTERY_4S_650.get());
                output.accept(ModComponents.BATTERY_6S_5000.get());
                output.accept(ModComponents.BATTERY_4S_2200.get());
                output.accept(ModComponents.BATTERY_6S_3000.get());
                output.accept(ModComponents.FIRMWARE_COURIER.get());
                output.accept(ModComponents.FIRMWARE_FARMER.get());
                output.accept(ModComponents.FIRMWARE_MINER.get());
                output.accept(ModComponents.PROP_5X4X3.get());
                output.accept(ModComponents.PROP_5X4X2.get());
                output.accept(ModComponents.PROP_3X2X3.get());
                output.accept(ModComponents.PROP_65MM.get());
                output.accept(ModComponents.PROP_2INCH.get());
                output.accept(ModComponents.PROP_8X6.get());
                output.accept(ModComponents.PROP_10X5.get());
                output.accept(ModComponents.PROP_12X6.get());
                output.accept(ModComponents.VTX_25MW.get());
                output.accept(ModComponents.VTX_200MW.get());
                output.accept(ModComponents.VTX_800MW.get());
                output.accept(ModComponents.CAMERA_STANDARD.get());
                output.accept(ModComponents.CAMERA_WIDE.get());
                output.accept(ModComponents.FC_F411.get());
                output.accept(ModComponents.FC_H7.get());
                output.accept(ModComponents.FIRMWARE_COMPANION.get());
                output.accept(ModComponents.FIRMWARE_SCOUT.get());
                output.accept(ModComponents.FIRMWARE_GUARDIAN.get());
                output.accept(ModComponents.FIRMWARE_TRADER.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FPV_MODULES_TAB = CREATIVE_TABS.register("droneage_modules",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.droneage.modules"))
            .icon(() -> new ItemStack(ModItems.MODULE_COMBAT.get()))
            .displayItems((params, output) -> {
                // Rover / boat modules
                output.accept(ModItems.MODULE_COMBAT.get());
                output.accept(ModItems.MODULE_DUAL_GUN.get());
                output.accept(ModItems.MODULE_GRENADE_LAUNCHER.get());
                output.accept(ModItems.MODULE_MORTAR.get());
                output.accept(ModItems.MODULE_MINE_LAYER.get());
                output.accept(ModItems.MODULE_DRONE_LAUNCHER.get());
                output.accept(ModComponents.MODULE_ROCKET_POD.get());
                // Drone modules
                output.accept(ModComponents.MODULE_PAYLOAD_BAY.get());
                output.accept(ModComponents.MODULE_WARHEAD.get());
                output.accept(ModComponents.MODULE_DART_GUN.get());
                output.accept(ModComponents.MODULE_STORAGE.get());
                output.accept(ModComponents.MODULE_TARGETING.get());
                // Shared modules (Phase 1)
                output.accept(ModComponents.MODULE_SIGNAL_RELAY.get());
                output.accept(ModComponents.MODULE_EW_JAMMER.get());
                output.accept(ModComponents.MODULE_LIQUID_TANK.get());
                output.accept(ModComponents.MODULE_DRILL.get());
                output.accept(ModComponents.MODULE_MANIPULATOR.get());
                output.accept(ModComponents.MODULE_SPRAYER.get());
                output.accept(ModComponents.MODULE_SEEDER.get());
                output.accept(ModComponents.MODULE_HARVESTER.get());
                output.accept(ModComponents.MODULE_WEEDER.get());
                output.accept(ModComponents.MODULE_LUMBERJACK.get());
                output.accept(ModComponents.MODULE_AQUATIC_COLLECTOR.get());
                output.accept(ModComponents.MODULE_ORE_SCANNER.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FPV_WEAPONS_TAB = CREATIVE_TABS.register("droneage_weapons",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.droneage.weapons"))
            .icon(() -> new ItemStack(ModItems.MODULE_COMBAT.get()))
            .displayItems((params, output) -> {
                output.accept(ModItems.MINE_AP.get());
                output.accept(ModItems.MINE_AT.get());
                output.accept(ModItems.AMMO_AGS.get());
                output.accept(ModItems.MORTAR_SHELL.get());
                output.accept(ModItems.DROP_CHARGE.get());
                output.accept(ModItems.MINI_ROCKET.get());
                output.accept(ModItems.ASSAULT_ROCKET.get());
                for (var holder : ModItems.WARHEADS.values()) output.accept(holder.get());
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FPV_STATIONS_TAB = CREATIVE_TABS.register("droneage_stations",
        () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.droneage.stations"))
            .icon(() -> new ItemStack(ModBlocks.ASSEMBLY_STATION.get()))
            .displayItems((params, output) -> {
                output.accept(ModBlocks.ASSEMBLY_STATION.get());
                output.accept(ModBlocks.RACE_START.get());
                output.accept(ModBlocks.RACE_FINISH.get());
                output.accept(ModBlocks.RACE_GATE.get());
                output.accept(ModBlocks.DRONE_DETECTOR.get());
                output.accept(ModBlocks.CONTROL_STATION.get());
                output.accept(ModBlocks.CHARGING_STATION.get());
                output.accept(ModBlocks.DRONE_DOCK.get());
                output.accept(ModBlocks.DISPATCH_TERMINAL.get());
                output.accept(ModBlocks.NAV_BEACON.get());
                output.accept(ModBlocks.SOLAR_PANEL.get());
                output.accept(ModBlocks.PARCEL_LOCKER.get());
                output.accept(ModBlocks.FIELD_MARKER.get());
                output.accept(ModBlocks.QUARRY_MARKER.get());
                output.accept(ModBlocks.DRONE_JAMMER.get());
                output.accept(ModBlocks.LAUNCH_BOX.get());
            })
            .build());
    public DroneAge(IEventBus modEventBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        container.registerConfig(ModConfig.Type.COMMON, org.restor.droneage.rules.ExplosivesConfig.SPEC, "droneage-explosives.toml");
        container.registerConfig(ModConfig.Type.SERVER, TrackGenerationConfig.SPEC, "droneage-track-generation.toml");

        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModComponents.COMPONENTS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModBlockEntities.TYPES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        org.restor.droneage.sound.ModSounds.SOUNDS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(ModNetworking::register);
        modEventBus.addListener((net.neoforged.fml.event.config.ModConfigEvent.Loading e) -> LogQuieter.apply());

        NeoForge.EVENT_BUS.register(this);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LogQuieter.apply();
        LOGGER.info("DroneAge mod initialized!");
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("DroneAge server starting!");
    }

    // The pilot's real (invisible) body follows the drone via riding or the server-side
    // camera-follow teleport, so it physically overlaps ground items along the flight path.
    @SubscribeEvent
    public void onItemPickup(ItemEntityPickupEvent.Pre event) {
        if (event.getPlayer().getVehicle() instanceof DroneEntity
            || event.getPlayer().getVehicle() instanceof org.restor.droneage.entity.PlaneEntity
            || (event.getPlayer() instanceof ServerPlayer sp && sp.getCamera() instanceof DroneEntity)) {
            event.setCanPickup(TriState.FALSE);
        }
    }

    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("DroneAge client setup!");
            try { org.restor.droneage.client.RoverNativeEffects.registerClientGuards(); } catch (Throwable ignored) {}
            event.enqueueWork(org.restor.droneage.client.ModItemProperties::register);
        }
    }
}
