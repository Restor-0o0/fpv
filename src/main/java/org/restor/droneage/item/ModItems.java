package org.restor.droneage.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.ModEntities;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, DroneAge.MODID);

    public static final DeferredHolder<Item, Item> CINEWHOOP = ITEMS.register("cinewhoop",
        () -> new DroneItem(ModEntities.CINEWHOOP, false));

    public static final DeferredHolder<Item, Item> RACING_DRONE = ITEMS.register("racing_drone",
        () -> new DroneItem(ModEntities.RACING, false));

    public static final DeferredHolder<Item, Item> TINY_WHOOP = ITEMS.register("tiny_whoop",
        () -> new DroneItem(ModEntities.TINY_WHOOP, false));

    public static final DeferredHolder<Item, Item> REMOTE_RACING_DRONE = ITEMS.register("remote_racing_drone",
        () -> new DroneItem(ModEntities.REMOTE_RACING, false));

    public static final DeferredHolder<Item, Item> KAMIKAZE_DRONE = ITEMS.register("kamikaze_drone",
        () -> new DroneItem(ModEntities.KAMIKAZE, false));

    public static final DeferredHolder<Item, Item> MODULAR_DRONE = ITEMS.register("modular_drone",
        org.restor.droneage.assembly.ModularDroneItem::new);

    // Payload module (FPV_IDEAS §4): sneak-right-click a drone with these to load its payload
    // slot; the pilot drops one with the FIRE_PAYLOAD key. Each loaded charge adds mass.
    public static final DeferredHolder<Item, Item> DROP_CHARGE = ITEMS.register("drop_charge",
        DropChargeItem::new);

    // Ammunition for the rocket pod module: sneak-right-click a drone to load its rails.
    public static final DeferredHolder<Item, Item> MINI_ROCKET = ITEMS.register("mini_rocket",
        MiniRocketItem::new);

        public static final DeferredHolder<Item, Item> MODULE_DUAL_GUN = ITEMS.register("module_dual_gun",
        () -> new Item(new Item.Properties().stacksTo(1)));

    // Heavy rockets for rover/boat rocket pods.
    public static final DeferredHolder<Item, Item> ASSAULT_ROCKET = ITEMS.register("assault_rocket",
        () -> new AssaultRocketItem());

    public static final DeferredHolder<Item, Item> MODULAR_PLANE = ITEMS.register("modular_plane",
        () -> new org.restor.droneage.assembly.ModularPlaneItem());

    public static final DeferredHolder<Item, Item> DRONE_CARD = ITEMS.register("drone_card",
        org.restor.droneage.assembly.DroneCardItem::new);

    public static final DeferredHolder<Item, Item> ROVER_CHASSIS = ITEMS.register("rover_chassis",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_WHEEL = ITEMS.register("rover_wheel",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_CAMERA = ITEMS.register("rover_camera",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MAST = ITEMS.register("rover_mast",
        () -> new Item(new Item.Properties()));
    // Hidden prop item: only exists so the rover renderer can draw the cargo basket model.
    public static final DeferredHolder<Item, Item> ROVER_CARGO_BASKET = ITEMS.register("rover_cargo_basket",
        () -> new Item(new Item.Properties()));
    // Hidden prop item: rocket pod stand model rendered under the launcher on rovers/boats.
    public static final DeferredHolder<Item, Item> ROVER_ROCKET_MOUNT = ITEMS.register("rover_rocket_mount",
        () -> new Item(new Item.Properties()));
    // Hidden prop items: 4-tube launcher pack for wheeled rover/boat, and hydraulic ram helper.
    public static final DeferredHolder<Item, Item> ROVER_ROCKET_POD_4 = ITEMS.register("rover_rocket_pod_4",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_ROCKET_RAM = ITEMS.register("rover_rocket_ram",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MINE_LAYER_RACK = ITEMS.register("rover_mine_layer_rack",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MODULE_COMBAT = ITEMS.register("module_combat",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MODULE_GRENADE_LAUNCHER = ITEMS.register("module_grenade_launcher",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MODULE_MORTAR = ITEMS.register("module_mortar",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MODULE_MORTAR_82 = ITEMS.register("module_mortar_82",
        () -> new Item(new Item.Properties().stacksTo(1)));
    // Hidden prop items: animated mortar muzzle-loading gripper and rigid arm link.
    public static final DeferredHolder<Item, Item> MORTAR_LOADER_ARM = ITEMS.register("mortar_loader_arm",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_ARM_LINK = ITEMS.register("mortar_arm_link",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_TUBE = ITEMS.register("mortar_tube",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_CARRIAGE = ITEMS.register("mortar_carriage",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_FEED_POCKET = ITEMS.register("mortar_feed_pocket",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_DRUM = ITEMS.register("mortar_drum",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_RAMMER = ITEMS.register("mortar_rammer",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_BELT_LINK = ITEMS.register("mortar_belt_link",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_BREECH_BLOCK = ITEMS.register("mortar_breech_block",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_FEED_SHUTTER = ITEMS.register("mortar_feed_shutter",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_RAMMER_STAGE = ITEMS.register("mortar_rammer_stage",
        () -> new Item(new Item.Properties()));
    // Hidden prop items: projectile models used by WeaponShellRenderer.
    public static final DeferredHolder<Item, Item> PROJECTILE_AGS = ITEMS.register("projectile_ags",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> PROJECTILE_SAM = ITEMS.register("projectile_sam",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> PROJECTILE_BULLET = ITEMS.register("projectile_bullet",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MODULE_DRONE_LAUNCHER = ITEMS.register("module_drone_launcher",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> AMMO_AGS = ITEMS.register("ammo_ags",
        () -> new Item(new Item.Properties().stacksTo(64)));
    public static final DeferredHolder<Item, Item> MORTAR_SHELL = ITEMS.register("mortar_shell",
        () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> MORTAR_SHELL_120 = ITEMS.register("mortar_shell_120",
        () -> new Item(new Item.Properties().stacksTo(8)));
    public static final DeferredHolder<Item, Item> MODULE_MINE_LAYER = ITEMS.register("module_mine_layer",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MINE_AP = ITEMS.register("mine_ap",
        () -> new MineItem(false));
    public static final DeferredHolder<Item, Item> MINE_AT = ITEMS.register("mine_at",
        () -> new MineItem(true));
    public static final DeferredHolder<Item, Item> ROVER_4X4 = ITEMS.register("rover_4x4",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER));
    public static final DeferredHolder<Item, Item> ROVER_TRACKED = ITEMS.register("rover_tracked",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER_TRACKED));
    public static final DeferredHolder<Item, Item> DRONE_BOAT = ITEMS.register("drone_boat",
        () -> new DroneBoatItem(new Item.Properties(), ModEntities.DRONE_BOAT));

    public static final DeferredHolder<Item, Item> PLANE = ITEMS.register("plane",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE));

    public static final DeferredHolder<Item, Item> PLANE_SCOUT = ITEMS.register("plane_scout",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_SCOUT));

    public static final DeferredHolder<Item, Item> PLANE_KAMIKAZE = ITEMS.register("plane_kamikaze",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_KAMIKAZE));

    public static final DeferredHolder<Item, Item> PLANE_DELTA = ITEMS.register("plane_delta",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_DELTA));

    public static final DeferredHolder<Item, Item> PLANE_GLIDER = ITEMS.register("plane_glider",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_GLIDER));

    public static final DeferredHolder<Item, Item> PLANE_CARGO = ITEMS.register("plane_cargo",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_CARGO));

    public static final DeferredHolder<Item, Item> PLANE_CARRIER = ITEMS.register("plane_carrier",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_CARRIER));

    public static final DeferredHolder<Item, Item> PLANE_LOITER = ITEMS.register("plane_loiter",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_LOITER));


    public static final DeferredHolder<Item, Item> PLANE_LONGRANGE = ITEMS.register("plane_longrange",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_LONGRANGE));

    public static final DeferredHolder<Item, Item> PLANE_INTERCEPTOR = ITEMS.register("plane_interceptor",
        () -> new PlaneItem(org.restor.droneage.entity.ModEntities.PLANE_INTERCEPTOR));

    // Warheads (BC): loaded into strike drones and carrier planes; each family trades
    // blast power against the mass the airframe has to haul.
    public static final java.util.Map<org.restor.droneage.warhead.WarheadType, DeferredHolder<Item, Item>> WARHEADS =
        new java.util.EnumMap<>(org.restor.droneage.warhead.WarheadType.class);
    static {
        for (org.restor.droneage.warhead.WarheadType type : org.restor.droneage.warhead.WarheadType.values()) {
            if (!type.loadable()) continue;
            WARHEADS.put(type, ITEMS.register(type.itemName(),
                () -> new org.restor.droneage.warhead.WarheadItem(type)));
        }
    }

    // Radio gear: an aircraft only flies while its bound transmitter is in hand, and the
    // FPV feed only reaches the pilot's eyes through the goggles.
    public static final DeferredHolder<Item, Item> RC_TRANSMITTER = ITEMS.register("rc_transmitter",
        () -> new RcTransmitterItem(false));

    public static final DeferredHolder<Item, Item> RC_TRANSMITTER_LR = ITEMS.register("rc_transmitter_lr",
        () -> new RcTransmitterItem(true));

    public static final DeferredHolder<Item, Item> FPV_GOGGLES = ITEMS.register("fpv_goggles",
        FpvGogglesItem::new);

    // Phase 2 logistics
    public static final DeferredHolder<Item, Item> ROUTE_TABLET = ITEMS.register("route_tablet",
        RouteTabletItem::new);

    public static final DeferredHolder<Item, Item> ROVER_COURIER = ITEMS.register("rover_courier",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER));

    // Phase 3 agriculture
    public static final DeferredHolder<Item, Item> ROVER_FARMER = ITEMS.register("rover_farmer",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER, rover -> {
            rover.slotItemContainer(org.restor.droneage.entity.RoverEntity.SLOT_MODULE)
                .setItem(0, new ItemStack(org.restor.droneage.component.ModComponents.MODULE_SPRAYER.get()));
            rover.slotItemContainer(org.restor.droneage.entity.RoverEntity.SLOT_MODULE_AUX)
                .setItem(0, new ItemStack(org.restor.droneage.component.ModComponents.FIRMWARE_FARMER.get()));
        }));

    // Phase 4 mining
    public static final DeferredHolder<Item, Item> ORE_SCANNER = ITEMS.register("ore_scanner",
        OreScannerItem::new);

    public static final DeferredHolder<Item, Item> ROVER_MINER = ITEMS.register("rover_miner",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER, rover -> {
            rover.slotItemContainer(org.restor.droneage.entity.RoverEntity.SLOT_MODULE)
                .setItem(0, new ItemStack(org.restor.droneage.component.ModComponents.MODULE_DRILL.get()));
            rover.slotItemContainer(org.restor.droneage.entity.RoverEntity.SLOT_MODULE_AUX)
                .setItem(0, new ItemStack(org.restor.droneage.component.ModComponents.FIRMWARE_MINER.get()));
        }));

    // Phase 5 robots
    public static final DeferredHolder<Item, Item> ROBOT_DOG = ITEMS.register("robot_dog",
        () -> new RobotSpawnItem<>(new Item.Properties(), ModEntities.ROBOT_DOG));

    public static final DeferredHolder<Item, Item> HUMANOID = ITEMS.register("humanoid",
        () -> new RobotSpawnItem<>(new Item.Properties(), ModEntities.HUMANOID));

    // Hidden prop items: animated Blockbench parts for the quadruped robot renderer.
    public static final DeferredHolder<Item, Item> ROBOT_DOG_BODY = ITEMS.register("robot_dog_body",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROBOT_DOG_LEG_UPPER = ITEMS.register("robot_dog_leg_upper",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROBOT_DOG_LEG_LOWER = ITEMS.register("robot_dog_leg_lower",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_LID = ITEMS.register("rover_lid",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_COURIER_WHEEL = ITEMS.register("rover_courier_wheel",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_COURIER_BODY = ITEMS.register("rover_courier_body",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_COMBAT = ITEMS.register("rover_mod_combat",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_DUAL_GUN = ITEMS.register("rover_mod_dual_gun",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_GRENADE_LAUNCHER = ITEMS.register("rover_mod_grenade_launcher",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_MORTAR = ITEMS.register("rover_mod_mortar",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_MORTAR_HEAD = ITEMS.register("rover_mod_mortar_head",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_MINE_LAYER = ITEMS.register("rover_mod_mine_layer",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_DRONE_LAUNCHER = ITEMS.register("rover_mod_drone_launcher",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_ROCKET_POD = ITEMS.register("rover_mod_rocket_pod",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_ROCKET_HEAD = ITEMS.register("rover_mod_rocket_pod_head",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_WARHEAD = ITEMS.register("rover_mod_warhead",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_PAYLOAD_BAY = ITEMS.register("rover_mod_payload_bay",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_TARGETING = ITEMS.register("rover_mod_targeting",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_MOD_STORAGE = ITEMS.register("rover_mod_storage",
        () -> new Item(new Item.Properties()));

    // Phase 7 targeting
    public static final DeferredHolder<Item, Item> LASER_DESIGNATOR = ITEMS.register("laser_designator",
        LaserDesignatorItem::new);

}
