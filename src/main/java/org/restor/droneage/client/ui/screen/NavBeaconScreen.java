package org.restor.droneage.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.restor.droneage.block.entity.NavBeaconBlockEntity;
import org.restor.droneage.network.NavBeaconConfigPacket;

/** Navigation beacon naming and enable/disable screen. */
public class NavBeaconScreen extends Screen {
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 132;

    private final BlockPos pos;
    private EditBox labelBox;
    private boolean active = true;
    private Button toggle;
    private int left;
    private int top;

    public NavBeaconScreen(BlockPos pos) {
        super(Component.translatable("screen.droneage.nav_beacon"));
        this.pos = pos;
    }

    private NavBeaconBlockEntity beacon() {
        if (minecraft != null && minecraft.level != null
            && minecraft.level.getBlockEntity(pos) instanceof NavBeaconBlockEntity be) return be;
        return null;
    }

    @Override
    protected void init() {
        NavBeaconBlockEntity be = beacon();
        if (be != null) {
            active = be.isActive();
        }
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;

        labelBox = new EditBox(font, left + 12, top + 44, PANEL_W - 24, 20,
            Component.translatable("screen.droneage.nav_beacon.label"));
        labelBox.setMaxLength(NavBeaconBlockEntity.MAX_LABEL);
        labelBox.setValue(be != null ? be.getLabel() : "WAYPOINT");
        labelBox.setHint(Component.translatable("screen.droneage.nav_beacon.hint"));
        addRenderableWidget(labelBox);

        toggle = addRenderableWidget(Button.builder(toggleText(), b -> {
            active = !active;
            b.setMessage(toggleText());
            send();
        }).bounds(left + 12, top + 74, PANEL_W - 24, 20).build());

        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> {
            send();
            onClose();
        }).bounds(left + (PANEL_W - 110) / 2, top + PANEL_H - 28, 110, 20).build());
    }

    private Component toggleText() {
        return Component.translatable(active ? "screen.droneage.nav_beacon.active" : "screen.droneage.nav_beacon.inactive");
    }

    private void send() {
        PacketDistributor.sendToServer(new NavBeaconConfigPacket(pos, labelBox.getValue(), active));
        NavBeaconBlockEntity be = beacon();
        if (be != null) {
            be.setLabel(labelBox.getValue());
            be.setActive(active);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        GuiPanels.panel(g, left, top, PANEL_W, PANEL_H);
        g.drawString(font, title, left + 12, top + 12, GuiPanels.TEXT, false);
        g.drawString(font, Component.translatable("screen.droneage.nav_beacon.label"),
            left + 12, top + 32, GuiPanels.LABEL, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }
}
