package org.restor.droneage.client.ui.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.restor.droneage.Config;
import org.restor.droneage.controller.RCController;

public class ControllerTestScreen extends Screen {
    private final Screen parent;

    public ControllerTestScreen(Screen parent) {
        super(Component.translatable("screen.droneage.controller_test.title"));
        this.parent = parent;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("screen.droneage.controller_test." + key, args);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int w = Math.min(420, width - 32);
        int h = Math.min(292, height - 32);
        int x = (width - w) / 2;
        int y = (height - h) / 2;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF14141A);
        g.fill(x, y, x + w, y + h, 0xFF24242D);
        g.renderOutline(x, y, w, h, 0xFF3C3C46);

        int tx = x + 10;
        int ty = y + 8;
        g.drawString(font, title, tx, ty, 0xFFFFB733, false);
        ty += 14;

        boolean connected = RCController.isConnected();
        g.drawString(font, Component.literal(tr("device").getString() + ": " + (connected
            ? RCController.getControllerName()
            : Component.translatable("settings.droneage.controller_none").getString())), tx, ty, 0xFFE6E6E6, false);
        ty += 10;
        String kind = switch (RCController.getDeviceKind()) {
            case TRANSMITTER -> "TRANSMITTER";
            case GAMEPAD -> "GAMEPAD";
            case NONE -> "NONE";
        };
        String override = switch (Config.CONTROLLER_PROFILE.get()) {
            case 1 -> "FORCE_TRANSMITTER";
            case 2 -> "FORCE_GAMEPAD";
            default -> "AUTO";
        };
        g.drawString(font, Component.literal(tr("detected").getString() + ": " + kind + "   "
            + tr("profile").getString() + ": " + override), tx, ty, 0xFF9EA4B4, false);
        ty += 14;

        if (!connected) {
            g.drawString(font, tr("no_controller"), tx, ty + 8, 0xFF9EA4B4, false);
            g.drawString(font, tr("hint"), tx, y + h - 16, 0xFF6E7484, false);
            return;
        }

        float[] raw = RCController.readRawAxesSnapshot();
        g.drawString(font, tr("raw_axes", raw.length), tx, ty, 0xFF9EA4B4, false);
        ty += 10;
        int cols = 2;
        int colW = (w - 28) / cols;
        for (int i = 0; i < raw.length && i < 16; i++) {
            int cx = tx + (i % cols) * colW;
            int cy = ty + (i / cols) * 12;
            float v = Math.max(-1f, Math.min(1f, raw[i]));
            String label = String.format("AX%02d %+.3f", i, v);
            g.drawString(font, label, cx, cy, 0xFFE6E6E6, false);
            int bx = cx + 74;
            int bw = Math.max(24, colW - 82);
            int mid = bx + bw / 2;
            g.fill(bx, cy + 3, bx + bw, cy + 5, 0xFF1D1D24);
            int end = mid + Math.round(v * (bw / 2f));
            g.fill(Math.min(mid, end), cy + 3, Math.max(mid, end) + 1, cy + 5, 0xFFFFB733);
        }
        int axisRows = (Math.min(raw.length, 16) + cols - 1) / cols;
        ty += axisRows * 12 + 4;

        boolean[] buttons = RCController.getRawButtonStates();
        g.drawString(font, tr("buttons", buttons.length), tx, ty, 0xFF9EA4B4, false);
        ty += 10;
        int bx = tx;
        int by = ty;
        for (int i = 0; i < buttons.length && i < 32; i++) {
            if (bx + 18 > x + w - 8) {
                bx = tx;
                by += 12;
            }
            g.fill(bx, by, bx + 16, by + 10, buttons[i] ? 0xFFFFB733 : 0xFF1D1D24);
            g.drawString(font, String.valueOf(i), bx + 3, by + 1, buttons[i] ? 0xFF14141A : 0xFF6E7484, false);
            bx += 19;
        }
        ty = by + 16;

        float[] mapped = RCController.getLastProcessedAxes();
        if (mapped != null && mapped.length >= 4) {
            g.drawString(font, tr("mapped", String.format(
                "T %.2f  R %.2f  P %.2f  Y %.2f", mapped[0], mapped[1], mapped[2], mapped[3])),
                tx, ty, 0xFF5FD37A, false);
        }
        g.drawString(font, tr("hint"), tx, y + h - 16, 0xFF6E7484, false);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            if (this.minecraft != null) this.minecraft.setScreen(parent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
