package org.restor.fpv.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.restor.fpv.entity.RoverEntity;
import org.restor.fpv.menu.RoverCargoMenu;

public class RoverCargoScreen extends AbstractContainerScreen<RoverCargoMenu> {
    private static final int ARROW_W = 11;
    private static final int ARROW_H = 16;

    public RoverCargoScreen(RoverCargoMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 188;
    }

    @Override
    protected void init() {
        super.init();
        this.titleLabelX = 8;
        this.titleLabelY = 7;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 93;
    }

    private int arrowX(int index) { return leftPos + menu.slots.get(index).x + 18; }
    private int arrowY(int index) { return topPos + menu.slots.get(index).y; }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        GuiPanels.panel(g, x, y, imageWidth, imageHeight);
        GuiPanels.inset(g, x + 4, y + 18, imageWidth - 8, 22, 0xFF24242D);
        GuiPanels.inset(g, x + 4, y + 44, imageWidth - 8, 22, 0xFF24242D);
        GuiPanels.inset(g, x + 4, y + 100, imageWidth - 8, 84, 0xFF2A2A33);
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (i < RoverEntity.SLOT_COUNT) {
                boolean unlocked = menu.isSlotUnlocked(i);
                boolean open = menu.canOpen(i);
                int border = !unlocked ? 0xFF3A3A45 : open ? GuiPanels.ACCENT
                    : (i == RoverCargoMenu.MODULE_SLOT && menu.hasAnyModule()) ? GuiPanels.SLOT_RESULT
                    : GuiPanels.SLOT_BORDER;
                GuiPanels.slot(g, x + slot.x, y + slot.y, border);
                if (i < RoverEntity.CONTAINER_SLOTS) {
                    int ax = arrowX(i);
                    int ay = arrowY(i);
                    boolean show = unlocked && open;
                    GuiPanels.inset(g, ax, ay, ARROW_W, ARROW_H, show ? 0xFF2E4A2E : 0xFF1D1D24);
                    g.renderOutline(ax, ay, ARROW_W, ARROW_H,
                        show ? (isHovering(ax, ay, mouseX, mouseY) ? GuiPanels.ACCENT : GuiPanels.SLOT_RESULT) : 0xFF3C3C46);
                }
            } else {
                GuiPanels.slot(g, x + slot.x, y + slot.y);
            }
        }
    }

    private boolean isHovering(int bx, int by, int mouseX, int mouseY) {
        return mouseX >= bx && mouseX < bx + ARROW_W && mouseY >= by && mouseY < by + ARROW_H;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        super.renderLabels(g, mouseX, mouseY);
        for (int i = 0; i < RoverEntity.CONTAINER_SLOTS; i++) {
            if (!menu.canOpen(i)) continue;
            g.drawString(font, ">", arrowX(i) - leftPos + 4, arrowY(i) - topPos + 4, GuiPanels.SLOT_RESULT, false);
        }
        String line1Key = menu.hasCombatModule() ? "screen.fpv.rover_cargo.combat_hint"
            : menu.hasModule() ? "screen.fpv.rover_cargo.module_hint" : "screen.fpv.rover_cargo.no_module";
        String line2Key = menu.hasCombatModule() ? "screen.fpv.rover_cargo.fire_hint"
            : "screen.fpv.rover_cargo.open_hint";
        g.drawString(font, Component.translatable(line1Key), 8, 72, GuiPanels.LABEL, false);
        g.drawString(font, Component.translatable(line2Key), 8, 82, 0xFF7A7F8C, false);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mouseX = event.x();
            double mouseY = event.y();
            for (int i = 0; i < RoverEntity.CONTAINER_SLOTS; i++) {
                if (!menu.canOpen(i)) continue;
                if (isHovering(arrowX(i), arrowY(i), (int) mouseX, (int) mouseY)) {
                    if (this.minecraft != null && this.minecraft.gameMode != null) {
                        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 100 + i);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }
}
