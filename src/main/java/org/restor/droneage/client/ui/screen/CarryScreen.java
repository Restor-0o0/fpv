package org.restor.droneage.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.restor.droneage.menu.CarryMenu;

/** Carry inventory screen for robot dog / humanoid. */
public class CarryScreen extends AbstractContainerScreen<CarryMenu> {
    public CarryScreen(CarryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        int rows = (menu.containerSlots() + 3) / 4;
        this.imageWidth = 176;
        this.imageHeight = 24 + rows * 18 + 10 + 84 + 6;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 24 + ((menu.containerSlots() + 3) / 4) * 18 + 2;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        GuiPanels.panel(g, x, y, imageWidth, imageHeight);
        GuiPanels.inset(g, x + 6, y + 18, imageWidth - 12, 24, 0xFF2A2A33);
        for (var slot : menu.slots) {
            GuiPanels.slot(g, x + slot.x, y + slot.y);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, titleLabelX, titleLabelY, GuiPanels.TEXT, false);
        g.drawString(font, Component.translatable("screen.droneage.carry.hint"),
            8, 20, GuiPanels.LABEL, false);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, GuiPanels.LABEL, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
