package org.restor.droneage.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.restor.droneage.block.entity.DispatchTerminalBlockEntity;
import org.restor.droneage.network.DispatchCommandPacket;

import java.util.List;
import java.util.Locale;

/** Dispatcher terminal: fleet roster, charge/status, hold/resume buttons and beacons. */
public class DispatchTerminalScreen extends Screen {
    private static final int PANEL_W = 286;
    private static final int ROW_H = 20;
    private static final int MAX_ROWS = 8;

    private final BlockPos pos;
    private List<DispatchTerminalBlockEntity.FleetEntry> fleet = List.of();
    private List<DispatchTerminalBlockEntity.BeaconEntry> beacons = List.of();
    private int left;
    private int top;
    private int panelH;

    public DispatchTerminalScreen(BlockPos pos) {
        super(Component.translatable("screen.droneage.dispatch_terminal"));
        this.pos = pos;
    }

    private DispatchTerminalBlockEntity terminal() {
        if (minecraft != null && minecraft.level != null
            && minecraft.level.getBlockEntity(pos) instanceof DispatchTerminalBlockEntity be) return be;
        return null;
    }

    @Override
    protected void init() {
        DispatchTerminalBlockEntity be = terminal();
        fleet = be == null ? List.of() : be.getFleet();
        beacons = be == null ? List.of() : be.getBeacons();
        int fleetRows = Math.min(MAX_ROWS, Math.max(1, fleet.size()));
        int beaconRows = Math.min(4, beacons.size());
        panelH = 44 + fleetRows * ROW_H + 10 + (beaconRows > 0 ? 18 + beaconRows * 11 : 0) + 34;
        left = (width - PANEL_W) / 2;
        top = Math.max(4, (height - panelH) / 2);

        int y = top + 40;
        int shown = Math.min(MAX_ROWS, fleet.size());
        for (int i = 0; i < shown; i++) {
            DispatchTerminalBlockEntity.FleetEntry entry = fleet.get(i);
            boolean hold = !entry.held();
            addRenderableWidget(Button.builder(
                Component.translatable(hold ? "screen.droneage.dispatch.hold" : "screen.droneage.dispatch.resume"),
                b -> command(entry, hold))
                .bounds(left + PANEL_W - 74, y - 2, 62, 18).build());
            y += ROW_H;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
            .bounds(left + (PANEL_W - 110) / 2, top + panelH - 28, 110, 20).build());
    }

    private void command(DispatchTerminalBlockEntity.FleetEntry entry, boolean hold) {
        PacketDistributor.sendToServer(new DispatchCommandPacket(pos,
            entry.id(), hold ? DispatchCommandPacket.HOLD : DispatchCommandPacket.RESUME));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        GuiPanels.panel(g, left, top, PANEL_W, panelH);
        g.drawString(font, title, left + 12, top + 10, GuiPanels.TEXT, false);
        int listY = top + 32;
        GuiPanels.inset(g, left + 8, top + 28, PANEL_W - 16, Math.min(MAX_ROWS, Math.max(1, fleet.size())) * ROW_H + 8,
            0xFF1B1B22);

        int y = top + 40;
        int shown = Math.min(MAX_ROWS, fleet.size());
        if (fleet.isEmpty()) {
            g.drawString(font, Component.translatable("screen.droneage.dispatch.empty"),
                left + 14, y, GuiPanels.LABEL, false);
        }
        for (int i = 0; i < shown; i++) {
            DispatchTerminalBlockEntity.FleetEntry e = fleet.get(i);
            String charge = e.charge() >= 0f ? Math.round(e.charge() * 100f) + "%" : "n/a";
            String status = e.status() + (e.held() ? " [HOLD]" : "");
            String line = e.name() + "  " + e.kind().toUpperCase(Locale.ROOT) + "  " + charge + "  " + status;
            if (font.width(line) > PANEL_W - 100) line = font.plainSubstrByWidth(line, PANEL_W - 100);
            g.drawString(font, line, left + 14, y + 4,
                e.held() ? GuiPanels.ACCENT : GuiPanels.TEXT, false);
            y += ROW_H;
        }
        if (fleet.size() > MAX_ROWS) {
            g.drawString(font, Component.literal("+" + (fleet.size() - MAX_ROWS)),
                left + PANEL_W - 96, listY + 2, GuiPanels.LABEL, false);
        }

        int by = top + 36 + Math.min(MAX_ROWS, Math.max(1, fleet.size())) * ROW_H + 8;
        if (!beacons.isEmpty()) {
            g.drawString(font, Component.translatable("screen.droneage.dispatch.beacons"),
                left + 12, by, GuiPanels.LABEL, false);
            by += 13;
            int lines = Math.min(4, beacons.size());
            for (int i = 0; i < lines; i++) {
                DispatchTerminalBlockEntity.BeaconEntry b = beacons.get(i);
                String line = (b.active() ? "\u25CF " : "\u25CB ") + b.label()
                    + "  " + b.x() + " " + b.y() + " " + b.z();
                g.drawString(font, font.plainSubstrByWidth(line, PANEL_W - 24), left + 14, by, GuiPanels.TEXT, false);
                by += 11;
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
    }
}
