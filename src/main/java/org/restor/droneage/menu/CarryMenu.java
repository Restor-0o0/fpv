package org.restor.droneage.menu;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Four-slot carry UI used by the robot dog and humanoid (hands/cargo share the rack). */
public class CarryMenu extends AbstractContainerMenu {
    public static final int MAX_SLOTS = 4;
    private final Container container;
    private final int slotCount;

    public CarryMenu(int id, Inventory inv, FriendlyByteBuf buf) {
        this(id, inv, new SimpleContainer(Math.max(1, Math.min(MAX_SLOTS, buf.readVarInt()))));
    }

    public CarryMenu(int id, Inventory inv, Container container) {
        super(ModMenus.CARRY.get(), id);
        this.container = container;
        this.slotCount = Math.max(1, Math.min(MAX_SLOTS, container.getContainerSize()));
        int rows = (slotCount + 3) / 4;
        int startX = 52 + ((4 - Math.min(4, slotCount)) * 18) / 2;
        for (int i = 0; i < slotCount; i++) {
            addSlot(new Slot(container, i, startX + (i % 4) * 18, 24 + (i / 4) * 18));
        }
        int invY = 24 + rows * 18 + 10;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, 9 + row * 9 + col, 8 + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inv, col, 8 + col * 18, invY + 58));
        }
    }

    public int containerSlots() {
        return slotCount;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return result;
        ItemStack stack = slot.getItem();
        result = stack.copy();
        if (index < slotCount) {
            if (!moveItemStackTo(stack, slotCount, slotCount + 36, true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, slotCount, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
