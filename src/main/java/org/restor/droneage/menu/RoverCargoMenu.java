package org.restor.droneage.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.entity.RoverEntity;
import org.restor.droneage.entity.RoverUnit;

public class RoverCargoMenu extends AbstractContainerMenu {
    public static final int MODULE_SLOT = 0;
    public static final int MODULE_SLOT_AUX = 1;
    public static final int CARGO_SLOT_0 = 2;
    public static final int CARGO_SLOT_1 = 3;
    public static final int WEAPON_SLOT = 4;
    public static final int WEAPON_SLOT_2 = RoverEntity.SLOT_WEAPON_2;
    public static final int AMMO_SLOT = 5;
    public static final int AMMO_SLOT_COUNT = RoverUnit.AMMO_SLOT_COUNT;
    public static final int AMMO_SLOT_END = AMMO_SLOT + AMMO_SLOT_COUNT;
    public static final int ROCKET_SLOT = RoverEntity.SLOT_COUNT;
    public static final int BUILTIN_START = ROCKET_SLOT + 1;
    public static final int BUILTIN_COUNT = 12;
    public static final int BUILTIN_SLOT_END = BUILTIN_START + BUILTIN_COUNT;
    public static final int INV_START = BUILTIN_SLOT_END;
    public static final int CHEST_SLOTS = RoverEntity.CHEST_INV_SIZE;
    public static final int CHEST_INV_START = CHEST_SLOTS;
    private static final int ROCKET_SLOT_X = 164;
    private static final int ROCKET_SLOT_Y = 126;

    private final RoverUnit rover;
    private final Container[] items;
    private final SimpleContainer rocketLoader = new SimpleContainer(1);
    private final Player menuPlayer;
    private final boolean showBuiltinCargo;
    private final int invStart;
    private boolean loadingRockets;

    public RoverCargoMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, inv.player.level().getEntity(buf.readInt()) instanceof RoverUnit r ? r : null);
    }

    public RoverCargoMenu(int id, Inventory inv, RoverUnit rover) {
        super(ModMenus.ROVER_CARGO.get(), id);
        this.rover = rover;
        this.menuPlayer = inv.player;
        boolean wheeledRover = rover != null && !rover.isTracked() && !rover.isBoat();
        this.showBuiltinCargo = rover != null && !wheeledRover && !rover.isMobileChest();
        this.invStart = ROCKET_SLOT + 1 + (showBuiltinCargo ? BUILTIN_COUNT : 0);
        this.items = new Container[RoverEntity.SLOT_COUNT];
        for (int i = 0; i < RoverEntity.SLOT_COUNT; i++) {
            this.items[i] = rover != null ? rover.slotItemContainer(i) : new SimpleContainer(1);
        }

        if (isMobileChest()) {
            SimpleContainer chest = rover != null ? rover.builtinCargo() : null;
            if (chest != null) {
                for (int row = 0; row < 3; row++) {
                    for (int col = 0; col < 9; col++) {
                        addSlot(new Slot(chest, col + row * 9, 17 + col * 18, 30 + row * 18));
                    }
                }
            }
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(inv, col + row * 9 + 9, 17 + col * 18, 106 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col, 17 + col * 18, 166));
            }
            return;
        }

        addSlot(new Slot(items[0], 0, 24, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return canInstallModule(stack); }
            @Override public boolean isActive() { return true; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(items[1], 0, 56, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return canInstallModule(stack); }
            @Override public boolean isActive() { return true; }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new Slot(items[2], 0, 112, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule() && RoverEntity.isOpenable(stack); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            @Override public boolean isActive() { return hasModule(); }
            @Override public int getMaxStackSize() { return 1; }
            private boolean hasModule() { return rover != null && rover.hasCargoModule(); }
        });
        addSlot(new Slot(items[3], 0, 158, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule() && RoverEntity.isOpenable(stack); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            @Override public boolean isActive() { return hasModule(); }
            @Override public int getMaxStackSize() { return 1; }
            private boolean hasModule() { return rover != null && rover.hasCargoModule(); }
        });
        addSlot(new Slot(items[4], 0, 112, 78) {
            @Override public boolean mayPlace(ItemStack stack) { return gunModule() && isValidWeapon(stack); }
            @Override public boolean mayPickup(Player player) { return gunModule(); }
            @Override public boolean isActive() { return gunModule(); }
            @Override public int getMaxStackSize() { return 1; }
            private boolean gunModule() { return rover != null && rover.hasCombatModule() && !isMortarOnly(); }
        });
        for (int k = 0; k < AMMO_SLOT_COUNT; k++) {
            final int idx = AMMO_SLOT + k;
            int col = k % 6;
            addSlot(new Slot(items[idx], 0, 44 + col * 18, 126) {
                @Override public boolean mayPlace(ItemStack stack) { return hasModule() && isValidAmmo(stack); }
                @Override public boolean mayPickup(Player player) { return hasModule(); }
                @Override public boolean isActive() { return hasModule(); }
                private boolean hasModule() { return rover != null && rover.hasCombatModule(); }
            });
        }
        addSlot(new Slot(items[RoverEntity.SLOT_WEAPON_2], 0, 152, 78) {
            @Override public boolean mayPlace(ItemStack stack) { return hasDualGun() && isValidWeapon(stack); }
            @Override public boolean mayPickup(Player player) { return hasDualGun(); }
            @Override public boolean isActive() { return hasDualGun(); }
            @Override public int getMaxStackSize() { return 1; }
            private boolean hasDualGun() { return rover != null && rover.hasDualGunModule(); }
        });
        // Dedicated rocket pod loading slot: rockets placed here are fed straight into the pod.
        // Shared ordnance loader slot: rockets feed the rocket pod, mines feed the mine layer.
        addSlot(new Slot(rocketLoader, 0, ROCKET_SLOT_X, ROCKET_SLOT_Y) {
            @Override public boolean mayPlace(ItemStack stack) { return isLoadableOrdnance(stack); }
            @Override public boolean mayPickup(Player player) { return hasOrdnanceModule(); }
            @Override public boolean isActive() { return hasOrdnanceModule(); }
            @Override public int getMaxStackSize() { return 16; }
        });

        // Legacy built-in 12-slot hold only for tracked/boat hulls; a wheeled rover's
        // cargo hold disappears as soon as a module is installed.
        SimpleContainer builtin = showBuiltinCargo && rover != null ? rover.builtinCargo() : null;
        if (builtin != null) {
            for (int k = 0; k < BUILTIN_COUNT; k++) {
                addSlot(new Slot(builtin, k, 12 + k * 18, 165));
            }
        }
        int invY = showBuiltinCargo ? 204 : 164;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 17 + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 17 + col * 18, invY + 54));
        }
    }

    public static boolean isValidModuleItem(ItemStack stack) {
        return RoverEntity.isValidModule(stack) || org.restor.droneage.item.RcLink.isTransmitter(stack);
    }
    private boolean canInstallModule(ItemStack stack) {
        if (!isValidModuleItem(stack)) return false;
        if (stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR.get()) && rover != null && !rover.isTracked()) return false;
        if (stack.is(org.restor.droneage.item.ModItems.MODULE_MORTAR_82.get()) && rover != null && rover.isBoat()) return false;
        return true;
    }

    public static boolean isValidWeapon(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof org.restor.droneage.combat.ModGunItem) return true;
        if (RoverEntity.isModWeaponPublic(stack)) return true;
        if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) return true;
        String cls = stack.getItem().getClass().getName().toLowerCase(java.util.Locale.ROOT);
        String reg = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(java.util.Locale.ROOT);
        for (String token : new String[]{"gun", "firearm", "launcher", "carbine", "rifle", "pistol",
            "shotgun", "sniper", "revolver", "submachine", "smg", "machinegun", "cannon"}) {
            if (cls.contains(token) || reg.contains(token)) return true;
        }
        return false;
    }

    public static boolean isValidAmmo(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof ArrowItem) return true;
        String cls = stack.getItem().getClass().getName().toLowerCase(java.util.Locale.ROOT);
        String reg = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().toLowerCase(java.util.Locale.ROOT);
        for (String token : new String[]{"ammo", "bullet", "shell", "cartridge", "rocket", "grenade",
            "magazine", "missile", "dart", "charge"}) {
            if (cls.contains(token) || reg.contains(token)) return true;
        }
        return false;
    }

    public RoverUnit rover() { return rover; }
    public boolean isMobileChest() { return rover != null && rover.isMobileChest(); }
    public boolean hasDirectGunModule() {
        if (rover == null) return false;
        for (int i = 0; i < 2; i++) {
            ItemStack s = rover.getSlotItem(i);
            if (s.is(org.restor.droneage.item.ModItems.MODULE_COMBAT.get())
                || s.is(org.restor.droneage.item.ModItems.MODULE_DUAL_GUN.get())
                || s.is(org.restor.droneage.item.ModItems.MODULE_GRENADE_LAUNCHER.get())) return true;
        }
        return false;
    }
    public boolean isMortarOnly() {
        return rover != null && rover.hasMortarModule() && !hasDirectGunModule();
    }
    public boolean showsBuiltinCargo() { return showBuiltinCargo; }
    public int invStart() { return invStart; }
    public boolean isFor(RoverEntity e) { return rover == e; }
    public boolean hasModule() { return rover != null && rover.hasCargoModule(); }
    public boolean hasCombatModule() { return rover != null && rover.hasCombatModule(); }
    public boolean hasGrenadeLauncherModule() { return rover != null && rover.hasGrenadeLauncherModule(); }
    public boolean hasMortarModule() { return rover != null && rover.hasMortarModule(); }
    public boolean hasMineModule() { return rover != null && rover.hasMineModule(); }
    public boolean hasDualGunModule() { return rover != null && rover.hasDualGunModule(); }
    public boolean hasRocketModule() { return rover != null && rover.hasRocketModule(); }
    public int rocketAmmo() { return rover != null ? rover.getRocketAmmo() : 0; }
    public int rocketCapacity() { return rover != null ? rover.rocketCapacity() : 0; }
    public int mineApAmmo() { return rover != null ? rover.getMineApAmmo() : 0; }
    public int mineAtAmmo() { return rover != null ? rover.getMineAtAmmo() : 0; }
    public int mineAmmo() { return rover != null ? rover.mineAmmo() : 0; }
    public int mineCapacity() { return rover != null ? rover.mineCapacity() : 0; }
    public boolean hasDroneLauncherModule() { return rover != null && rover.hasDroneLauncherModule(); }
    public int droneAmmo() { return rover != null ? rover.getDroneLauncherAmmo() : 0; }
    public int droneCapacity() { return rover != null ? rover.droneCapacity() : 0; }
    public boolean hasAnyModule() { return hasModule() || hasCombatModule() || hasMineModule()
        || hasRocketModule() || hasDroneLauncherModule(); }

    private boolean hasOrdnanceModule() { return rover != null && (rover.hasRocketModule()
        || rover.hasMineModule() || rover.hasDroneLauncherModule()); }
    private static boolean isMineItem(ItemStack stack) {
        return !stack.isEmpty() && (stack.is(org.restor.droneage.item.ModItems.MINE_AP.get())
            || stack.is(org.restor.droneage.item.ModItems.MINE_AT.get()));
    }
    private boolean isLoadableOrdnance(ItemStack stack) {
        if (rover == null || stack == null || stack.isEmpty()) return false;
        if (rover.hasRocketModule() && stack.is(org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get())) return true;
        if (rover.hasMineModule() && isMineItem(stack)) return true;
        return rover.hasDroneLauncherModule() && stack.getItem() instanceof org.restor.droneage.item.DroneItem;
    }

    @Override
    public void slotsChanged(Container c) {
        super.slotsChanged(c);
        if (loadingRockets || c != rocketLoader || rover == null) return;
        if (!(menuPlayer instanceof ServerPlayer sp)) return;
        loadingRockets = true;
        try {
            ItemStack stack = rocketLoader.getItem(0);
            boolean loaded = false;
            if (!stack.isEmpty() && stack.is(org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get())
                && rover.hasRocketModule() && rover.getRocketAmmo() < rover.rocketCapacity()) {
                rover.loadRockets(sp, stack);
                loaded = true;
            } else if (isMineItem(stack) && rover.hasMineModule()
                && rover.mineAmmo() < rover.mineCapacity()) {
                rover.loadMines(sp, stack);
                loaded = true;
            } else if (stack.getItem() instanceof org.restor.droneage.item.DroneItem
                && rover.hasDroneLauncherModule()
                && rover.getDroneLauncherAmmo() < rover.droneCapacity()) {
                for (int guard = 0; guard < 8 && !stack.isEmpty()
                        && rover.getDroneLauncherAmmo() < rover.droneCapacity(); guard++) {
                    int before = rover.getDroneLauncherAmmo();
                    rover.loadDroneLauncher(sp, stack);
                    if (rover.getDroneLauncherAmmo() == before) break;
                }
                loaded = true;
            }
            if (loaded) {
                if (stack.isEmpty()) rocketLoader.setItem(0, ItemStack.EMPTY);
                else rocketLoader.setItem(0, stack);
                broadcastChanges();
            }
        } finally {
            loadingRockets = false;
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        ItemStack left = rocketLoader.getItem(0);
        if (!left.isEmpty()) {
            rocketLoader.setItem(0, ItemStack.EMPTY);
            if (!player.level().isClientSide()) org.restor.droneage.util.CraftPickup.giveTo(player, left);
        }
    }
    public boolean hasFirmware() { return rover != null && rover.firmware() != null; }
    public boolean isAutonomous() { return rover != null && rover.isAutonomous(); }
    public net.minecraft.network.chat.Component modeName() {
        return rover == null ? net.minecraft.network.chat.Component.empty()
            : net.minecraft.network.chat.Component.translatable(rover.getAutoMode().translationKey());
    }

    public boolean isSlotUnlocked(int index) {
        if (rover == null || index < 0 || index >= RoverEntity.SLOT_COUNT) return false;
        return rover.isSlotUnlocked(index);
    }

    public boolean canOpen(int index) {
        if (index < 0 || index >= RoverEntity.CONTAINER_SLOTS || !isSlotUnlocked(index) || index >= slots.size()) return false;
        Slot slot = slots.get(index);
        return slot.hasItem() && RoverEntity.isOpenable(slot.getItem());
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 200 && rover != null && player instanceof ServerPlayer sp) {
            rover.cycleMode(sp);
            return true;
        }
        if (id >= 100 && id < 100 + RoverEntity.CONTAINER_SLOTS) {
            int index = id - 100;
            if (rover != null && player instanceof ServerPlayer sp && canOpen(index)) {
                rover.openChestMenu(sp, index);
                return true;
            }
        }
        if (id >= 300 && id < 300 + RoverEntity.CONTAINER_SLOTS) {
            int index = id - 300;
            if (rover != null && player instanceof ServerPlayer sp && canOpen(index)) {
                org.restor.droneage.entity.CargoCarry.takeFromRover(rover, index, sp);
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        if (isMobileChest()) {
            if (index < CHEST_SLOTS) {
                if (!moveItemStackTo(stack, CHEST_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            } else {
                if (!moveItemStackTo(stack, 0, CHEST_SLOTS, false)) return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
            else slot.setChanged();
            if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
            slot.onTake(player, stack);
            return copy;
        }
        if (index < invStart) {
            if (!moveItemStackTo(stack, invStart, slots.size(), true)) return ItemStack.EMPTY;
        } else if (isValidModuleItem(stack)) {
            if (!moveItemStackTo(stack, MODULE_SLOT, MODULE_SLOT_AUX + 1, false)) return ItemStack.EMPTY;
        } else if (hasModule() && RoverEntity.isOpenable(stack)) {
            if (!moveItemStackTo(stack, CARGO_SLOT_0, CARGO_SLOT_1 + 1, false)) return ItemStack.EMPTY;
        } else if (hasCombatModule() && isValidWeapon(stack)) {
            if (!moveItemStackTo(stack, WEAPON_SLOT, WEAPON_SLOT + 1, false)) {
                if (!hasDualGunModule() || !moveItemStackTo(stack, WEAPON_SLOT_2, WEAPON_SLOT_2 + 1, false)) {
                    return ItemStack.EMPTY;
                }
            }
        } else if (hasRocketModule() && stack.is(org.restor.droneage.item.ModItems.ASSAULT_ROCKET.get())) {
            if (!moveItemStackTo(stack, ROCKET_SLOT, ROCKET_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (hasMineModule() && isMineItem(stack)) {
            if (!moveItemStackTo(stack, ROCKET_SLOT, ROCKET_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (hasDroneLauncherModule() && stack.getItem() instanceof org.restor.droneage.item.DroneItem) {
            if (!moveItemStackTo(stack, ROCKET_SLOT, ROCKET_SLOT + 1, false)) return ItemStack.EMPTY;
        } else if (hasCombatModule() && isValidAmmo(stack)) {
            if (!moveItemStackTo(stack, AMMO_SLOT, AMMO_SLOT_END, false)) return ItemStack.EMPTY;
        } else if (showBuiltinCargo && rover != null && rover.builtinCargo() != null) {
            if (!moveItemStackTo(stack, BUILTIN_START, BUILTIN_SLOT_END, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return rover != null && rover instanceof net.minecraft.world.entity.Entity e && e.isAlive()
            && player.distanceToSqr(e) <= 100.0;
    }
}
