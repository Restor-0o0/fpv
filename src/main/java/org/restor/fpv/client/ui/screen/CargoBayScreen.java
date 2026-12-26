package org.restor.fpv.client.ui.screen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.restor.fpv.entity.CargoPlaneEntity;
import org.restor.fpv.menu.CargoBayMenu;

public class CargoBayScreen extends AbstractContainerScreen<CargoBayMenu> {
    public CargoBayScreen(CargoBayMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 186);
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 7;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 89;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int x = leftPos;
        int y = topPos;
        GuiPanels.panel(g, x, y, imageWidth, imageHeight);
        GuiPanels.inset(g, x + 40, y + 22, 92, 56, 0xFF2A2A33);
        GuiPanels.inset(g, x + 6, y + 98, imageWidth - 12, 78, 0xFF2A2A33);
        for (int i = 0; i < CargoPlaneEntity.BAY_SLOTS; i++) {
            var slot = menu.slots.get(i);
            GuiPanels.slot(g, x + slot.x, y + slot.y);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        super.extractLabels(g, mouseX, mouseY);
        g.text(font, Component.translatable("screen.fpv.cargo_bay.mass",
            String.format("%.1f", menu.cargoMass())), 8, 20, GuiPanels.LABEL, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        extractTooltip(g, mouseX, mouseY);
    }
}
