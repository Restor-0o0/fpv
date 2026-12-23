package org.restor.fpv.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.entity.RoverEntity;

public class RoverCargoMenu extends AbstractContainerMenu {
    public static final int MODULE_SLOT = 0;
    public static final int CARGO_SLOT_0 = 1;
    public static final int CARGO_SLOT_1 = 2;
    public static final int WEAPON_SLOT = 3;
    public static final int AMMO_SLOT = 4;
    public static final int INV_START = 5;

    private final RoverEntity rover;
    private final Container[] items;

    public RoverCargoMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, inv.player.level().getEntity(buf.readInt()) instanceof RoverEntity r ? r : null);
    }

    public RoverCargoMenu(int id, Inventory inv, RoverEntity rover) {
        super(ModMenus.ROVER_CARGO.get(), id);
        this.rover = rover;
        this.items = new Container[5];
        for (int i = 0; i < 5; i++) {
            this.items[i] = rover != null ? rover.slotItemContainer(i) : new SimpleContainer(1);
        }

        addSlot(new Slot(items[0], 0, 43, 22) {
            @Override public boolean mayPlace(ItemStack stack) {
                if (RoverEntity.isValidModule(stack)) return true;
                if (hasModule()) return false;
                return RoverEntity.isOpenable(stack) || org.restor.fpv.item.RcLink.isTransmitter(stack);
            }
            @Override public int getMaxStackSize() { return 1; }
            private boolean hasModule() { return rover != null && rover.hasAnyModule(); }
        });
        addSlot(new Slot(items[1], 0, 73, 22) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule(); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            private boolean hasModule() { return rover != null && rover.hasCargoModule(); }
        });
        addSlot(new Slot(items[2], 0, 103, 22) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule(); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            private boolean hasModule() { return rover != null && rover.hasCargoModule(); }
        });
        addSlot(new Slot(items[3], 0, 73, 48) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule(); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            @Override public int getMaxStackSize() { return 1; }
            private boolean hasModule() { return rover != null && rover.hasCombatModule(); }
        });
        addSlot(new Slot(items[4], 0, 103, 48) {
            @Override public boolean mayPlace(ItemStack stack) { return hasModule(); }
            @Override public boolean mayPickup(Player player) { return hasModule(); }
            private boolean hasModule() { return rover != null && rover.hasCombatModule(); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, 162));
        }
    }

    public boolean hasModule() { return rover != null && rover.hasCargoModule(); }
    public boolean hasCombatModule() { return rover != null && rover.hasCombatModule(); }
    public boolean hasAnyModule() { return hasModule() || hasCombatModule(); }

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
        if (id >= 100 && id < 100 + RoverEntity.CONTAINER_SLOTS) {
            int index = id - 100;
            if (rover != null && player instanceof ServerPlayer sp && canOpen(index)) {
                rover.openChestMenu(sp, index);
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
        if (index < INV_START) {
            if (!moveItemStackTo(stack, INV_START, slots.size(), true)) return ItemStack.EMPTY;
        } else if (RoverEntity.isValidModule(stack) && slots.get(MODULE_SLOT).getItem().isEmpty()
                && moveItemStackTo(stack, MODULE_SLOT, MODULE_SLOT + 1, false)) {
        } else if (!hasAnyModule() && (RoverEntity.isOpenable(stack) || org.restor.fpv.item.RcLink.isTransmitter(stack))
                && slots.get(MODULE_SLOT).getItem().isEmpty()
                && moveItemStackTo(stack, MODULE_SLOT, MODULE_SLOT + 1, false)) {
        } else if (hasModule() && moveItemStackTo(stack, CARGO_SLOT_0, CARGO_SLOT_1 + 1, false)) {
        } else if (hasCombatModule() && moveItemStackTo(stack, WEAPON_SLOT, AMMO_SLOT + 1, false)) {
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
        return rover != null && rover.isAlive() && player.distanceToSqr(rover) <= 100.0;
    }
}
