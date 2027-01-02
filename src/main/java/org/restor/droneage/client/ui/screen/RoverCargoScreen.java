package org.restor.droneage.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.restor.droneage.component.ModComponents;
import org.restor.droneage.entity.RoverEntity;
import org.restor.droneage.item.ModItems;
import org.restor.droneage.menu.RoverCargoMenu;

public class RoverCargoScreen extends AbstractContainerScreen<RoverCargoMenu> {
    private static final int ARROW_W = 11;
    private static final int ARROW_H = 16;

    public RoverCargoScreen(RoverCargoMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        if (menu.isMobileChest()) {
            this.imageWidth = 196;
            this.imageHeight = 196;
        } else {
            this.imageWidth = 232;
            this.imageHeight = menu.showsBuiltinCargo() ? 282 : 244;
        }
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 7;
        this.inventoryLabelX = 13;
        this.inventoryLabelY = menu.isMobileChest() ? 92 : (menu.showsBuiltinCargo() ? 192 : 152);
    }

    private int arrowX(int index) { return leftPos + menu.slots.get(index).x + 18; }
    private int arrowY(int index) { return topPos + menu.slots.get(index).y; }

    private Component aiLabel() {
        if (!menu.hasFirmware()) return Component.translatable("screen.droneage.rover_cargo.no_firmware");
        return Component.translatable("screen.droneage.rover_cargo.ai_mode", menu.modeName());
    }

    private int aiLabelWidth() { return this.font.width(aiLabel()); }
    private int aiLabelX() { return leftPos + 12; }
    private int aiLabelY() { return topPos + 92; }

    private boolean isHovering(int bx, int by, int w, int h, int mouseX, int mouseY) {
        return mouseX >= bx && mouseX < bx + w && mouseY >= by && mouseY < by + h;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        if (menu.isMobileChest()) {
            GuiPanels.panel(g, x, y, imageWidth, imageHeight);
            GuiPanels.inset(g, x + 6, y + 20, imageWidth - 12, 68, 0xFF24242D);
            GuiPanels.inset(g, x + 4, y + 102, imageWidth - 8, 88, 0xFF2A2A33);
            for (int i = 0; i < menu.slots.size(); i++) {
                var slot = menu.slots.get(i);
                GuiPanels.slot(g, x + slot.x, y + slot.y, i < RoverCargoMenu.CHEST_SLOTS ? GuiPanels.ACCENT : GuiPanels.SLOT_BORDER);
            }
            return;
        }
        GuiPanels.panel(g, x, y, imageWidth, imageHeight);
        GuiPanels.inset(g, x + 6, y + 16, 86, 86, 0xFF24242D);
        if (menu.hasModule()) GuiPanels.inset(g, x + 96, y + 16, 94, 38, 0xFF24242D);
        if (menu.hasCombatModule() && !menu.isMortarOnly()) GuiPanels.inset(g, x + 96, y + 58, 94, 44, 0xFF24242D);
        GuiPanels.inset(g, x + 6, y + 112, 184, 36, 0xFF24242D);
        if (menu.showsBuiltinCargo()) GuiPanels.inset(g, x + 6, y + 150, imageWidth - 12, 38, 0xFF24242D);
        GuiPanels.inset(g, x + 4, y + (menu.showsBuiltinCargo() ? 190 : 150), imageWidth - 8, 88, 0xFF2A2A33);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (i < RoverEntity.SLOT_COUNT) {
                if (!slot.isActive()) continue;
                boolean open = menu.canOpen(i);
                int border = open ? GuiPanels.ACCENT
                    : ((i == RoverCargoMenu.MODULE_SLOT || i == RoverCargoMenu.MODULE_SLOT_AUX) && menu.hasAnyModule())
                    ? GuiPanels.SLOT_RESULT : GuiPanels.SLOT_BORDER;
                GuiPanels.slot(g, x + slot.x, y + slot.y, border);
                if (i == RoverCargoMenu.CARGO_SLOT_0 || i == RoverCargoMenu.CARGO_SLOT_1) {
                    int ax = arrowX(i), ay = arrowY(i);
                    boolean show = open;
                    GuiPanels.inset(g, ax, ay, ARROW_W, ARROW_H, show ? 0xFF2E4A2E : 0xFF1D1D24);
                    g.renderOutline(ax, ay, ARROW_W, ARROW_H,
                        show ? (isHovering(ax, ay, ARROW_W, ARROW_H, mouseX, mouseY) ? GuiPanels.ACCENT : GuiPanels.SLOT_RESULT) : 0xFF3C3C46);
                }
            } else if (i == RoverCargoMenu.ROCKET_SLOT) {
                if (menu.hasRocketModule() || menu.hasMineModule() || menu.hasDroneLauncherModule())
                    GuiPanels.slot(g, x + slot.x, y + slot.y, GuiPanels.ACCENT);
            } else if (menu.showsBuiltinCargo() && i >= RoverCargoMenu.BUILTIN_START && i < RoverCargoMenu.BUILTIN_SLOT_END) {
                GuiPanels.slot(g, x + slot.x, y + slot.y, GuiPanels.ACCENT);
            } else {
                GuiPanels.slot(g, x + slot.x, y + slot.y);
            }
        }
    }

    private void ghostIcon(GuiGraphics g, int slotIndex, ItemStack icon) {
        if (slotIndex >= menu.slots.size()) return;
        var slot = menu.slots.get(slotIndex);
        if (!slot.isActive() || !slot.getItem().isEmpty()) return;
        g.renderFakeItem(icon, leftPos + slot.x, topPos + slot.y);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        if (menu.isMobileChest()) return;
        for (int i = 0; i < RoverEntity.CONTAINER_SLOTS; i++) {
            if (!menu.canOpen(i)) continue;
            g.drawString(font, ">", arrowX(i) - leftPos + 4, arrowY(i) - topPos + 4, GuiPanels.SLOT_RESULT, false);
        }
        g.drawString(font, Component.translatable("screen.droneage.rover_cargo.label_core"), 12, 20, GuiPanels.LABEL, false);
        if (menu.showsBuiltinCargo())
            g.drawString(font, Component.translatable("screen.droneage.rover_cargo.label_builtin"), 12, 154, GuiPanels.LABEL, false);
        if (menu.hasModule()) g.drawString(font, Component.translatable("screen.droneage.rover_cargo.label_cargo"), 100, 20, GuiPanels.LABEL, false);
        if (menu.hasCombatModule() && !menu.isMortarOnly()) g.drawString(font, Component.translatable("screen.droneage.rover_cargo.label_combat"), 100, 62, GuiPanels.LABEL, false);
        if (menu.hasCombatModule()) g.drawString(font, Component.translatable("screen.droneage.rover_cargo.label_ammo"), 10, 116, GuiPanels.LABEL, false);
        boolean rocketStatus = menu.hasRocketModule();
        boolean mineStatus = menu.hasMineModule();
        boolean droneStatus = menu.hasDroneLauncherModule();
        int statusCount = (rocketStatus ? 1 : 0) + (mineStatus ? 1 : 0) + (droneStatus ? 1 : 0);
        int statusX = statusCount > 1 ? 92 : 150;
        if (rocketStatus) {
            g.drawString(font, Component.translatable("screen.droneage.rover_cargo.rocket_status",
                menu.rocketAmmo(), menu.rocketCapacity()), statusX, 116, GuiPanels.SLOT_RESULT, false);
            statusX = 142;
        }
        if (mineStatus) {
            g.drawString(font, Component.translatable("screen.droneage.rover_cargo.mine_status",
                menu.mineAmmo(), menu.mineCapacity()), statusX, 116, GuiPanels.SLOT_RESULT, false);
            statusX = 142;
        }
        if (droneStatus) {
            g.drawString(font, Component.translatable("screen.droneage.rover_cargo.drone_status",
                menu.droneAmmo(), menu.droneCapacity()), statusX, 116, GuiPanels.SLOT_RESULT, false);
        }
        var ai = aiLabel();
        g.drawString(font, ai, 12, 92, menu.hasFirmware() ? GuiPanels.SLOT_RESULT : GuiPanels.LABEL, false);
        String hint = menu.hasModule() ? "screen.droneage.rover_cargo.cargo_slots_hint" : "screen.droneage.rover_cargo.module_hint";
        g.drawString(font, Component.translatable(hint), 12, 102, 0xFF7A7F8C, false);
        ghostIcon(g, RoverCargoMenu.MODULE_SLOT, new ItemStack(ModComponents.MODULE_STORAGE.get()));
        ghostIcon(g, RoverCargoMenu.MODULE_SLOT_AUX, new ItemStack(ModItems.RC_TRANSMITTER.get()));
        ghostIcon(g, RoverCargoMenu.CARGO_SLOT_0, new ItemStack(Items.CHEST));
        ghostIcon(g, RoverCargoMenu.CARGO_SLOT_1, new ItemStack(Items.CHEST));
        ghostIcon(g, RoverCargoMenu.WEAPON_SLOT, new ItemStack(Items.BOW));
        if (menu.hasMortarModule()) ghostIcon(g, RoverCargoMenu.AMMO_SLOT, new ItemStack(ModItems.MORTAR_SHELL.get()));
        else if (menu.hasGrenadeLauncherModule()) ghostIcon(g, RoverCargoMenu.AMMO_SLOT, new ItemStack(ModItems.AMMO_AGS.get()));
        else ghostIcon(g, RoverCargoMenu.AMMO_SLOT, new ItemStack(Items.ARROW));
        if (menu.hasDualGunModule()) ghostIcon(g, RoverCargoMenu.WEAPON_SLOT_2, new ItemStack(Items.BOW));
        if (menu.hasRocketModule()) ghostIcon(g, RoverCargoMenu.ROCKET_SLOT, new ItemStack(ModItems.ASSAULT_ROCKET.get()));
        else if (menu.hasMineModule()) ghostIcon(g, RoverCargoMenu.ROCKET_SLOT, new ItemStack(ModItems.MINE_AT.get()));
        else if (menu.hasDroneLauncherModule()) ghostIcon(g, RoverCargoMenu.ROCKET_SLOT, new ItemStack(ModItems.CINEWHOOP.get()));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (menu.isMobileChest()) return super.mouseClicked(mouseX, mouseY, button);
        if (button == 0 || button == 1) {
            if (button == 0 && menu.hasFirmware()
                && isHovering(aiLabelX(), aiLabelY() - 2, aiLabelWidth() + 6, 14, (int) mouseX, (int) mouseY)) {
                if (this.minecraft != null && this.minecraft.gameMode != null) {
                    this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 200);
                }
                return true;
            }
            for (int i = 0; i < RoverEntity.CONTAINER_SLOTS; i++) {
                if (!menu.canOpen(i)) continue;
                if (isHovering(arrowX(i), arrowY(i), ARROW_W, ARROW_H, (int) mouseX, (int) mouseY)) {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        boolean take = button == 1 || net.minecraft.client.gui.screens.Screen.hasShiftDown();
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId,
                            take ? 300 + i : 100 + i);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
