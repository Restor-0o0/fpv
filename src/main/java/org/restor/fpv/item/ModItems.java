package org.restor.fpv.item;

import net.minecraft.world.item.Item;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import org.restor.fpv.Fpv;
import org.restor.fpv.entity.ModEntities;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, Fpv.MODID);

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
        org.restor.fpv.assembly.ModularDroneItem::new);

    // Payload module (FPV_IDEAS §4): sneak-right-click a drone with these to load its payload
    // slot; the pilot drops one with the FIRE_PAYLOAD key. Each loaded charge adds mass.
    public static final DeferredHolder<Item, Item> DROP_CHARGE = ITEMS.register("drop_charge",
        DropChargeItem::new);

    // Ammunition for the rocket pod module: sneak-right-click a drone to load its rails.
    public static final DeferredHolder<Item, Item> MINI_ROCKET = ITEMS.register("mini_rocket",
        MiniRocketItem::new);

    // Built-in handheld/mounted weapons and their belt-fed ammunition.
    public static final DeferredHolder<Item, Item> AMMO_762 = ITEMS.register("ammo_762", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> AMMO_127 = ITEMS.register("ammo_127", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> AMMO_50BMG = ITEMS.register("ammo_50bmg", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> AMMO_AGS = ITEMS.register("ammo_ags", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> SAM_MISSILE = ITEMS.register("sam_missile", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> MORTAR_SHELL = ITEMS.register("mortar_shell", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<Item, Item> PKT = ITEMS.register("pkt",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.MG,
            () -> ModItems.AMMO_762.get(), 3, 6.0f, 0.0f, 5.4f, 0.55f, false, 0.85f));
    public static final DeferredHolder<Item, Item> KORD = ITEMS.register("kord",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.MG,
            () -> ModItems.AMMO_127.get(), 6, 11.0f, 0.0f, 5.6f, 0.60f, false, 0.70f));
    public static final DeferredHolder<Item, Item> UTYOS = ITEMS.register("utyos",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.MG,
            () -> ModItems.AMMO_127.get(), 8, 14.0f, 0.0f, 5.5f, 0.70f, false, 0.60f));
    public static final DeferredHolder<Item, Item> BROWNING_M2 = ITEMS.register("browning_m2",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.MG,
            () -> ModItems.AMMO_50BMG.get(), 7, 12.5f, 0.0f, 5.8f, 0.65f, false, 0.65f));
    public static final DeferredHolder<Item, Item> AGS_17 = ITEMS.register("ags_17",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.AGS,
            () -> ModItems.AMMO_AGS.get(), 14, 8.0f, 2.0f, 2.1f, 0.50f, false, 0.50f));
    public static final DeferredHolder<Item, Item> SAM_LAUNCHER = ITEMS.register("sam_launcher",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.SAM,
            () -> ModItems.SAM_MISSILE.get(), 30, 18.0f, 2.2f, 2.4f, 0.20f, true, 0.45f));
    public static final DeferredHolder<Item, Item> MORTAR = ITEMS.register("mortar",
        () -> new org.restor.fpv.combat.ModGunItem(new Item.Properties(), org.restor.fpv.combat.ModGunItem.Kind.MORTAR,
            () -> ModItems.MORTAR_SHELL.get(), 42, 14.0f, 3.2f, 1.7f, 0.40f, true, 0.35f));

    public static final DeferredHolder<Item, Item> MODULE_DUAL_GUN = ITEMS.register("module_dual_gun",
        () -> new Item(new Item.Properties().stacksTo(1)));

    // Heavy rockets for rover/boat rocket pods.
    public static final DeferredHolder<Item, Item> ASSAULT_ROCKET = ITEMS.register("assault_rocket",
        () -> new AssaultRocketItem());

    public static final DeferredHolder<Item, Item> MODULAR_PLANE = ITEMS.register("modular_plane",
        () -> new org.restor.fpv.assembly.ModularPlaneItem());

    public static final DeferredHolder<Item, Item> DRONE_CARD = ITEMS.register("drone_card",
        org.restor.fpv.assembly.DroneCardItem::new);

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
    public static final DeferredHolder<Item, Item> MODULE_COMBAT = ITEMS.register("module_combat",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MODULE_MINE_LAYER = ITEMS.register("module_mine_layer",
        () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> MINE_AP = ITEMS.register("mine_ap",
        () -> new MineItem(false));
    public static final DeferredHolder<Item, Item> MINE_AT = ITEMS.register("mine_at",
        () -> new MineItem(true));
    public static final DeferredHolder<Item, Item> ROVER_WEAPON_MOUNT = ITEMS.register("rover_weapon_mount",
        () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ROVER_4X4 = ITEMS.register("rover_4x4",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER));
    public static final DeferredHolder<Item, Item> ROVER_TRACKED = ITEMS.register("rover_tracked",
        () -> new RoverItem(new Item.Properties(), ModEntities.ROVER_TRACKED));
    public static final DeferredHolder<Item, Item> DRONE_BOAT = ITEMS.register("drone_boat",
        () -> new DroneBoatItem(new Item.Properties(), ModEntities.DRONE_BOAT));

    public static final DeferredHolder<Item, Item> PLANE = ITEMS.register("plane",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE));

    public static final DeferredHolder<Item, Item> PLANE_SCOUT = ITEMS.register("plane_scout",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_SCOUT));

    public static final DeferredHolder<Item, Item> PLANE_KAMIKAZE = ITEMS.register("plane_kamikaze",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_KAMIKAZE));

    public static final DeferredHolder<Item, Item> PLANE_DELTA = ITEMS.register("plane_delta",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_DELTA));

    public static final DeferredHolder<Item, Item> PLANE_GLIDER = ITEMS.register("plane_glider",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_GLIDER));

    public static final DeferredHolder<Item, Item> PLANE_CARGO = ITEMS.register("plane_cargo",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_CARGO));

    public static final DeferredHolder<Item, Item> PLANE_CARRIER = ITEMS.register("plane_carrier",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_CARRIER));

    public static final DeferredHolder<Item, Item> PLANE_LOITER = ITEMS.register("plane_loiter",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_LOITER));

    public static final DeferredHolder<Item, Item> LOITER_MUNITION = ITEMS.register("loiter_munition",
        () -> new LoiterMunitionItem(new Item.Properties().stacksTo(8)));

    public static final DeferredHolder<Item, Item> PLANE_LONGRANGE = ITEMS.register("plane_longrange",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_LONGRANGE));

    public static final DeferredHolder<Item, Item> PLANE_INTERCEPTOR = ITEMS.register("plane_interceptor",
        () -> new PlaneItem(org.restor.fpv.entity.ModEntities.PLANE_INTERCEPTOR));

    // Warheads (BC): loaded into strike drones and carrier planes; each family trades
    // blast power against the mass the airframe has to haul.
    public static final java.util.Map<org.restor.fpv.warhead.WarheadType, DeferredHolder<Item, Item>> WARHEADS =
        new java.util.EnumMap<>(org.restor.fpv.warhead.WarheadType.class);
    static {
        for (org.restor.fpv.warhead.WarheadType type : org.restor.fpv.warhead.WarheadType.values()) {
            if (!type.loadable()) continue;
            WARHEADS.put(type, ITEMS.register(type.itemName(),
                () -> new org.restor.fpv.warhead.WarheadItem(type)));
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

}
