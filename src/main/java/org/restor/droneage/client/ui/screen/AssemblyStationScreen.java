package org.restor.droneage.client.ui.screen;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;
import org.restor.droneage.assembly.AssemblySlotRules;
import org.restor.droneage.assembly.AssemblyStationMenu;
import org.restor.droneage.assembly.DroneAssembly;
import org.restor.droneage.assembly.FrameSpec;
import org.restor.droneage.assembly.FrameSpecs;
import org.restor.droneage.assembly.MountPoint;
import org.restor.droneage.client.render.AssemblyPreviewRenderer;
import org.restor.droneage.component.ComponentStats;
import org.restor.droneage.component.ComponentType;
import org.restor.droneage.component.ModComponents;
import org.restor.droneage.component.RadioChannel;
import org.restor.droneage.item.ModItems;
import org.restor.droneage.network.AssemblySlotPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The assembly station as a small workshop bench: a 3D build pad sits in the middle,
 * the frame slot lives on the pad, and once an airframe is installed the component
 * slots appear around it with wires pointing at where each part attaches.
 */
public class AssemblyStationScreen extends AbstractContainerScreen<AssemblyStationMenu> {
    private static final int W = 420;
    private static final int H = 236;

    private static final int PREVIEW_X = 6;
    private static final int PREVIEW_Y = 6;
    private static final int PREVIEW_W = 264;
    private static final int PREVIEW_H = 146;
    private static final int PREVIEW_CX = PREVIEW_X + PREVIEW_W / 2;
    private static final int PREVIEW_CY = PREVIEW_Y + PREVIEW_H / 2;
    private static final int PAD_CY = 80;
    private static final int MODEL_CX = 138;
    private static final int MODEL_CY = 70;
    private static final int MODEL_SIZE = 128;
    private static final int FRAME_CY = 126;

    private static final int DIAG_X = 276;
    private static final int DIAG_Y = 6;
    private static final int DIAG_W = 138;
    private static final int DIAG_H = 146;

    private static final int INV_X = 6;
    private static final int INV_Y = 156;
    private static final int INV_W = 166;
    private static final int INV_H = 78;
    private static final int UTIL_X = 176;
    private static final int UTIL_Y = 156;
    private static final int UTIL_W = 238;
    private static final int UTIL_H = 78;

    private Button repairButton;
    private Button channelButton;
    private Button inspectButton;

    // Preview orientation, changed by dragging the pad.
    private float previewYaw = 45f;
    private float previewPitch = 45f;
    private boolean draggingPreview;
    private double dragMouseX;
    private double dragMouseY;

    // Creative-mode per-slot dropdown.
    private static final int DD_WIDTH = 174;
    private static final int DD_ROW_H = 17;
    private static final int DD_VISIBLE_ROWS = 7;
    private int dropdownSlot = -1;
    private int dropdownScroll;

    // Single-part inspection mode.
    private boolean inspectMode;
    private int inspectSlot = -1;

    public AssemblyStationScreen(AssemblyStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = W;
        imageHeight = H;
        // Custom headers are drawn in the new layout.
        titleLabelX = -1000;
        titleLabelY = -1000;
        inventoryLabelX = -1000;
        inventoryLabelY = -1000;
    }

    @Override
    protected void init() {
        super.init();
        repairButton = addRenderableWidget(Button.builder(
            Component.translatable("screen.droneage.assembly.repair"),
            button -> {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AssemblyStationMenu.BUTTON_REPAIR);
                }
            }).bounds(leftPos + 298, topPos + 194, 110, 20).build());
        repairButton.active = menu.canRepair();
        channelButton = addRenderableWidget(Button.builder(channelLabel(),
            button -> {
                if (minecraft != null && minecraft.gameMode != null) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AssemblyStationMenu.BUTTON_CHANNEL);
                }
            }).bounds(leftPos + 180, topPos + 194, 110, 20).build());
        channelButton.active = menu.hasRadio();
        inspectButton = addRenderableWidget(Button.builder(inspectLabel(), button -> toggleInspect())
            .bounds(leftPos + 180, topPos + 216, 228, 16).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        repairButton.active = menu.canRepair();
        channelButton.active = menu.hasRadio();
        channelButton.setMessage(channelLabel());
        if (inspectButton != null) inspectButton.setMessage(inspectLabel());
        if (dropdownSlot >= 0 && (!isCreative() || !isShown(dropdownSlot))) dropdownSlot = -1;
        if (inspectSlot >= 0
            && (!isShown(inspectSlot) || menu.slots.get(inspectSlot).getItem().isEmpty())) {
            inspectSlot = -1;
        }
    }

    private Component inspectLabel() {
        return Component.translatable(inspectMode
            ? "screen.droneage.assembly.inspect_back" : "screen.droneage.assembly.inspect");
    }

    private void toggleInspect() {
        inspectMode = !inspectMode;
        inspectSlot = -1;
        if (inspectButton != null) inspectButton.setMessage(inspectLabel());
    }

    // Slot positions are fixed in AssemblyStationMenu; inactive slots disappear via
    // Slot.isActive(), so the pad can hide every satellite until a frame is installed.
    private boolean isShown(int index) {
        return menu.slots.get(index).isActive();
    }

    // ------------------------------------------------------------------ drawing

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int ox = leftPos;
        int oy = topPos;

        // Window shell.
        g.fill(ox, oy, ox + W, oy + H, 0xFF11131A);
        g.fill(ox + 1, oy + 1, ox + W - 1, oy + H - 1, 0xFF3C3E4B);
        g.fill(ox + 2, oy + 2, ox + W - 2, oy + H - 2, 0xFF1B1E27);

        panel(g, ox + PREVIEW_X, oy + PREVIEW_Y, PREVIEW_W, PREVIEW_H, 0xFF0E1B28, 0xFF2B4A63);
        panel(g, ox + DIAG_X, oy + DIAG_Y, DIAG_W, DIAG_H, 0xFF181B24, 0xFF303546);
        panel(g, ox + INV_X, oy + INV_Y, INV_W, INV_H, 0xFF151821, 0xFF2A2E3C);
        panel(g, ox + UTIL_X, oy + UTIL_Y, UTIL_W, UTIL_H, 0xFF151821, 0xFF2A2E3C);

        DroneAssembly a = menu.buildAssembly();
        FrameSpec spec = a.frameSpec();
        boolean hasFrame = spec != null;
        ItemStack inspected = inspectSlot >= 0 && inspectSlot < menu.slots.size()
            ? menu.slots.get(inspectSlot).getItem() : ItemStack.EMPTY;
        boolean inspecting = !inspected.isEmpty();

        int highlightSlot = dropdownSlot >= 0 ? dropdownSlot : componentSlotAt(mouseX, mouseY);
        drawWorkbench2D(g, ox, oy);
        if (hasFrame && !inspecting) drawWires(g, ox, oy, a, spec, highlightSlot);
        g.flush();

        g.enableScissor(ox + PREVIEW_X + 3, oy + PREVIEW_Y + 3,
            ox + PREVIEW_X + PREVIEW_W - 3, oy + PREVIEW_Y + PREVIEW_H - 3);
        if (inspecting) {
            AssemblyPreviewRenderer.renderSingle(g, inspected, ox + MODEL_CX, oy + MODEL_CY, MODEL_SIZE,
                previewYaw, previewPitch);
        } else if (hasFrame) {
            AssemblyPreviewRenderer.render(g, a, ox + MODEL_CX, oy + MODEL_CY, MODEL_SIZE,
                previewYaw, previewPitch);
        }
        g.flush();
        g.disableScissor();

        // Station slot frames and ghost placeholders.
        for (int i = 0; i < AssemblyStationMenu.SLOT_COUNT; i++) {
            if (!isShown(i)) continue;
            var slot = menu.slots.get(i);
            int sx = ox + slot.x - 1;
            int sy = oy + slot.y - 1;
            int accent = accentFor(i);
            if (slot.hasItem() && installedInOtherSlot(i, slot.getItem().getItem())) {
                accent = 0xFF8FE3FF;
            }
            if (i == highlightSlot) {
                // Hovered cell gets a bright outline; its wire is the one that lights up.
                g.fill(sx - 1, sy - 1, sx + 19, sy + 19, 0xFFEAF6FF);
            }
            drawSlot(g, sx, sy, accent, slot.hasItem());
            if (!slot.hasItem()) drawGhost(g, ghostFor(i), sx + 1, sy + 1);
        }

        // Player inventory slots.
        for (int i = AssemblyStationMenu.SLOT_COUNT; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            drawSlot(g, ox + slot.x - 1, oy + slot.y - 1, 0xFF8B8B99, slot.hasItem());
        }
    }

    private static void panel(GuiGraphics g, int x, int y, int w, int h, int fill, int edge) {
        g.fill(x, y, x + w, y + h, 0xFF0B0D12);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, edge);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, fill);
    }

    private static void fillRoundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        g.fill(x + r, y, x + w - r, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);
    }

    /** Flat 2D workbench top: wooden frame, metal corners and a clean cutting mat. */
    private static void drawWorkbench2D(GuiGraphics g, int ox, int oy) {
        int tx = ox + 30;
        int ty = oy + 28;
        int tw = 216;
        int th = 102;

        // Drop shadow and wooden body.
        fillRoundRect(g, tx + 3, ty + 4, tw, th, 4, 0x55000000);
        fillRoundRect(g, tx, ty, tw, th, 4, 0xFF170F0A);
        fillRoundRect(g, tx + 1, ty + 1, tw - 2, th - 2, 4, 0xFF4A3322);
        g.fill(tx + 5, ty + 2, tx + tw - 5, ty + 4, 0xFF6B4B33);
        g.fill(tx + 5, ty + th - 4, tx + tw - 5, ty + th - 2, 0xFF2D1F14);
        g.fill(tx + 2, ty + 5, tx + 4, ty + th - 5, 0xFF5B3F2B);
        g.fill(tx + tw - 4, ty + 5, tx + tw - 2, ty + th - 5, 0xFF302115);

        // Steel corner plates with bolts.
        drawCornerPlate(g, tx + 2, ty + 2);
        drawCornerPlate(g, tx + tw - 11, ty + 2);
        drawCornerPlate(g, tx + 2, ty + th - 11);
        drawCornerPlate(g, tx + tw - 11, ty + th - 11);

        // Recessed clean cutting mat.
        int mx = ox + 42;
        int my = oy + 36;
        int mw = 192;
        int mh = 84;
        g.fill(tx + 10, ty + 7, tx + tw - 10, ty + th - 7, 0xFF281C13);
        g.fill(mx - 2, my - 2, mx + mw + 2, my + mh + 2, 0xFF2B4D63);
        g.fill(mx, my, mx + mw, my + mh, 0xFF0B1A24);
        g.fill(mx + 3, my + 3, mx + mw - 3, my + 4, 0xFF173448);
        g.fill(mx + 3, my + mh - 4, mx + mw - 3, my + mh - 3, 0xFF07121A);
    }

    private static void drawCornerPlate(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 9, y + 9, 0xFF23282E);
        g.fill(x + 1, y + 1, x + 8, y + 8, 0xFF78848E);
        g.fill(x + 3, y + 3, x + 6, y + 6, 0xFF3A4249);
        g.fill(x + 4, y + 4, x + 5, y + 5, 0xFFC6D0D7);
    }

    private static void drawSmoothLine(GuiGraphics g, float x1, float y1, float x2, float y2,
                                       float width, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        float nx = -dy / len * width * 0.5f;
        float ny = dx / len * width * 0.5f;
        float a = ((color >>> 24) & 0xFF) / 255f;
        float r = ((color >> 16) & 0xFF) / 255f;
        float gr = ((color >> 8) & 0xFF) / 255f;
        float b = (color & 0xFF) / 255f;
        Matrix4f mat = g.pose().last().pose();
        VertexConsumer vc = g.bufferSource().getBuffer(RenderType.gui());
        vc.addVertex(mat, x1 - nx, y1 - ny, 0f).setColor(r, gr, b, a);
        vc.addVertex(mat, x1 + nx, y1 + ny, 0f).setColor(r, gr, b, a);
        vc.addVertex(mat, x2 + nx, y2 + ny, 0f).setColor(r, gr, b, a);
        vc.addVertex(mat, x2 - nx, y2 - ny, 0f).setColor(r, gr, b, a);
    }

    private static void drawDashedSmoothLine(GuiGraphics g, float x1, float y1, float x2, float y2,
                                             float width, int color, float dash, float gap) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 0.01f) return;
        float period = Math.max(0.5f, dash + gap);
        for (float d = 0f; d < len; d += period) {
            float e = Math.min(len, d + dash);
            float ax = x1 + dx * d / len, ay = y1 + dy * d / len;
            float bx = x1 + dx * e / len, by = y1 + dy * e / len;
            drawSmoothLine(g, ax, ay, bx, by, width, color);
        }
    }

    private static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private void drawWires(GuiGraphics g, int ox, int oy, DroneAssembly a, FrameSpec spec, int highlightSlot) {
        int cx = ox + MODEL_CX;
        int cy = oy + MODEL_CY;

        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_BATTERY,
            ComponentType.BATTERY, 0, 0xFFFFD24A, cx, cy, highlightSlot);
        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_CAMERA,
            ComponentType.CAMERA, 0, 0xFF55D6E8, cx, cy, highlightSlot);
        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_MODULE,
            ComponentType.MODULE, 0, 0xFFFF9F43, cx, cy, highlightSlot);
        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_FC,
            ComponentType.FLIGHT_CONTROLLER, 0, 0xFFC7A0FF, cx, cy, highlightSlot);
        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_VTX,
            ComponentType.VTX, 0, 0xFF8FC2FF, cx, cy, highlightSlot);
        drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_FIRMWARE,
            ComponentType.FIRMWARE, 0, 0xFF7BE08A, cx, cy, highlightSlot);

        for (int i = 0; i < spec.motorCount(); i++) {
            drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_MOTOR_FIRST + i,
                ComponentType.MOTOR, i, 0xFFB7C4D8, cx, cy, highlightSlot);
            drawWire(g, ox, oy, a, spec, AssemblyStationMenu.SLOT_PROP_FIRST + i,
                ComponentType.PROPELLER, i, 0xFFE8EEF7, cx, cy, highlightSlot);
        }
    }

    private void drawWire(GuiGraphics g, int ox, int oy, DroneAssembly a, FrameSpec spec,
                          int slotIndex, ComponentType type, int motorIndex,
                          int color, int modelCx, int modelCy, int highlightSlot) {
        if (!isShown(slotIndex)) return;
        var slot = menu.slots.get(slotIndex);
        float sx = ox + slot.x + 8;
        float sy = oy + slot.y + 8;
        MountPoint mount = AssemblyPreviewRenderer.attachmentPoint(a, spec, type, motorIndex);
        float[] end = AssemblyPreviewRenderer.project(a, mount, modelCx, modelCy, MODEL_SIZE,
            previewYaw, previewPitch);
        float ex = end[0], ey = end[1];
        boolean filled = slot.hasItem();
        boolean highlight = slotIndex == highlightSlot;
        // Pull the start of the ray off the slot centre so it leaves from the slot edge.
        float dx = ex - sx, dy = ey - sy;
        float len = Math.max(1f, (float) Math.sqrt(dx * dx + dy * dy));
        float startX = sx + dx / len * 8f;
        float startY = sy + dy / len * 8f;

        if (highlight) {
            drawSmoothLine(g, startX, startY, ex, ey, 4.2f, withAlpha(color, 0x38));
            if (filled) {
                drawSmoothLine(g, startX, startY, ex, ey, 1.7f, withAlpha(color, 0xF0));
            } else {
                drawDashedSmoothLine(g, startX, startY, ex, ey, 1.35f, withAlpha(color, 0xE8), 5f, 4f);
            }
        } else if (filled) {
            // Installed parts keep a quiet solid line; only the hovered cell is emphasised.
            drawSmoothLine(g, startX, startY, ex, ey, 1.05f, withAlpha(color, 0x66));
        } else {
            drawDashedSmoothLine(g, startX, startY, ex, ey, 0.85f, withAlpha(color, 0x48), 5f, 4f);
        }

        // Attachment node.
        if (highlight) {
            g.fill(Math.round(ex) - 2, Math.round(ey) - 2, Math.round(ex) + 3, Math.round(ey) + 3,
                withAlpha(color, 0x66));
            g.fill(Math.round(ex) - 1, Math.round(ey) - 1, Math.round(ex) + 2, Math.round(ey) + 2, color);
        } else {
            int node = filled ? withAlpha(dim(color), 0xB0) : withAlpha(dim(color), 0x70);
            g.fill(Math.round(ex) - 1, Math.round(ey) - 1, Math.round(ex) + 2, Math.round(ey) + 2, node);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int text = 0xFFE8EAF0;
        int muted = 0xFF8D92A0;
        int green = 0xFF7BE08A;

        // Preview header & hint.
        DroneAssembly a = menu.buildAssembly();
        ItemStack inspected = inspectSlot >= 0 && inspectSlot < menu.slots.size()
            ? menu.slots.get(inspectSlot).getItem() : ItemStack.EMPTY;
        String header;
        if (!inspected.isEmpty()) {
            header = fitText(Component.translatable("screen.droneage.assembly.inspect_header",
                inspected.getHoverName()).getString(), 116);
        } else if (inspectMode) {
            header = fitText(Component.translatable("screen.droneage.assembly.inspect").getString(), 116);
        } else {
            header = fitText(Component.translatable("screen.droneage.assembly.platform").getString(), 116);
        }
        g.drawString(font, header, MODEL_CX - font.width(header) / 2, 11, 0xFF7FA6C9, false);
        if (inspected.isEmpty() && inspectMode) {
            Component hint = Component.translatable("screen.droneage.assembly.inspect_pick");
            g.drawString(font, hint, MODEL_CX - font.width(hint) / 2, 78, muted, false);
        } else if (inspected.isEmpty() && a.frameSpec() == null) {
            Component hint = Component.translatable("screen.droneage.assembly.place_frame");
            g.drawString(font, hint, MODEL_CX - font.width(hint) / 2, 78, muted, false);
        }
        Component dragHint = Component.translatable("screen.droneage.assembly.drag_hint");
        g.drawString(font, dragHint, 264 - font.width(dragHint), 141, 0xFF6E7A90, false);

        // Diagnostics panel.
        g.drawString(font, Component.translatable("screen.droneage.assembly.diagnostics"),
            DIAG_X + 6, 11, 0xFFE8EAF0, false);
        var issues = menu.issues();
        int lineY = 24;
        if (issues.isEmpty()) {
            g.drawString(font, Component.translatable("assembly.validation.ready"),
                DIAG_X + 6, lineY, green, false);
        } else {
            int lines = 0;
            for (var issue : issues) {
                int color = issue.isError() ? 0xFFFF7777 : 0xFFFFC45C;
                for (var line : font.split(Component.translatable(issue.localizationKey()), 126)) {
                    if (lines++ >= 4) break;
                    g.drawString(font, line, DIAG_X + 6, lineY, color, false);
                    lineY += 10;
                }
                if (lines >= 4) break;
            }
        }

        g.drawString(font, metric("screen.droneage.assembly.mass", menu.massKg(), "kg", 3),
            DIAG_X + 6, 68, 0xFFB8B8C4, false);
        g.drawString(font, metric("screen.droneage.assembly.thrust", menu.thrustN(), "N", 2),
            DIAG_X + 6, 80, 0xFFB8B8C4, false);
        g.drawString(font, metric("screen.droneage.assembly.twr", menu.twr(), "", 2),
            DIAG_X + 6, 92, 0xFFB8B8C4, false);
        g.drawString(font, metric("screen.droneage.assembly.hover", menu.hoverThrottle() * 100f, "%", 0),
            DIAG_X + 6, 104, 0xFFB8B8C4, false);
        int conditionColor = menu.conditionPercent() < 50 ? 0xFFFF7777
            : menu.conditionPercent() < 100 ? 0xFFFFC45C : 0xFF66CC66;
        g.drawString(font, Component.translatable("screen.droneage.assembly.condition", menu.conditionPercent()),
            DIAG_X + 6, 116, conditionColor, false);

        ComponentType repairType = menu.repairTargetType();
        Component repairStatus;
        if (repairType == null) {
            repairStatus = Component.translatable("screen.droneage.assembly.no_repair");
        } else {
            Component target = repairTargetName(repairType, menu.repairTargetIndex());
            repairStatus = Component.translatable("screen.droneage.assembly.repair_cost", target,
                menu.repairMaterial().getDescription());
        }
        int repairY = 129;
        for (var line : font.split(repairStatus, 126)) {
            if (repairY > 143) break;
            g.drawString(font, line, DIAG_X + 6, repairY, 0xFFAFC8D8, false);
            repairY += 10;
        }

        // Utility captions (left-aligned with their slot so short/long words cannot collide).
        g.drawString(font, Component.translatable("screen.droneage.assembly.card_short"), 180, 158, muted, false);
        g.drawString(font, Component.translatable("screen.droneage.assembly.result_short"), 232, 158, muted, false);
        if (isShown(AssemblyStationMenu.SLOT_BAY_FIRST)) {
            g.drawString(font, Component.translatable("screen.droneage.assembly.bay_short"), 264, 158, muted, false);
        }
        g.drawString(font, Component.translatable("screen.droneage.assembly.repair_short"), 374, 158, muted, false);
        if (isShown(AssemblyStationMenu.SLOT_ROCKET_LOADER)) {
            g.drawString(font, Component.translatable("screen.droneage.assembly.rocket_status",
                menu.loadedRockets(), org.restor.droneage.entity.DroneEntity.MAX_ROCKETS),
                32, 127, 0xFFFF9F43, false);
        }
    }

    private Component repairTargetName(ComponentType type, int index) {
        return switch (type) {
            case MOTOR, PROPELLER -> Component.translatable(
                "screen.droneage.assembly.part." + type.name().toLowerCase(Locale.ROOT), index + 1);
            default -> Component.translatable(
                "screen.droneage.assembly.part." + type.name().toLowerCase(Locale.ROOT));
        };
    }

    private Component channelLabel() {
        return menu.hasRadio()
            ? Component.translatable("screen.droneage.assembly.channel", RadioChannel.name(menu.channel()))
            : Component.translatable("screen.droneage.assembly.channel_none");
    }

    private Component metric(String key, float value, String unit, int decimals) {
        return Component.translatable(key, String.format(Locale.ROOT, "%." + decimals + "f%s", value, unit));
    }

    private static int accentFor(int slotIndex) {
        if (slotIndex >= AssemblyStationMenu.SLOT_MOTOR_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_PROP_FIRST) {
            return 0xFF7ED6E8;
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_PROP_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_MODULE) {
            return 0xFFB7C4D8;
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_BAY_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_BAY_FIRST + DroneAssembly.BAY_SIZE) {
            return 0xFFCC6666;
        }
        return switch (slotIndex) {
            case AssemblyStationMenu.SLOT_FRAME -> 0xFF5FD7FF;
            case AssemblyStationMenu.SLOT_BATTERY -> 0xFFFFD24A;
            case AssemblyStationMenu.SLOT_CAMERA -> 0xFF55D6E8;
            case AssemblyStationMenu.SLOT_MODULE -> 0xFFFF9F43;
            case AssemblyStationMenu.SLOT_FIRMWARE -> 0xFF7BE08A;
            case AssemblyStationMenu.SLOT_VTX -> 0xFF8FC2FF;
            case AssemblyStationMenu.SLOT_FC -> 0xFFC7A0FF;
            case AssemblyStationMenu.SLOT_ROCKET_LOADER -> 0xFFFF7A45;
            case AssemblyStationMenu.SLOT_REPAIR_MATERIAL -> 0xFF5FA8D3;
            case AssemblyStationMenu.SLOT_RESULT -> 0xFF66CC66;
            case AssemblyStationMenu.SLOT_CARD_IN, AssemblyStationMenu.SLOT_CARD_OUT -> 0xFFD9A05B;
            default -> 0xFF8B8B99;
        };
    }

    private void drawSlot(GuiGraphics g, int x, int y, int accent, boolean filled) {
        g.fill(x, y, x + 18, y + 18, filled ? accent : dim(accent));
        g.fill(x + 1, y + 1, x + 17, y + 17, filled ? 0xFF55555F : 0xFF101015);
        if (filled) {
            g.fill(x + 1, y + 1, x + 17, y + 2, 0xFF6E6E7A);
            g.fill(x + 1, y + 16, x + 17, y + 17, 0xFF3A3A44);
        }
    }

    private static int dim(int argb) {
        int r = (argb >> 16 & 0xFF) * 2 / 5;
        int gr = (argb >> 8 & 0xFF) * 2 / 5;
        int b = (argb & 0xFF) * 2 / 5;
        return 0xFF000000 | r << 16 | gr << 8 | b;
    }

    // A darkened stand-in of the part that belongs here, so an empty bench still reads
    // as a wiring diagram. The repair square shows whatever the current build actually needs.
    private ItemStack ghostFor(int slotIndex) {
        if (slotIndex >= AssemblyStationMenu.SLOT_MOTOR_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_PROP_FIRST) {
            return new ItemStack(ModComponents.MOTOR_2207_2450.get());
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_PROP_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_MODULE) {
            return new ItemStack(ModComponents.PROP_5X4X3.get());
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_BAY_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_BAY_FIRST + DroneAssembly.BAY_SIZE) {
            return new ItemStack(ModItems.DRONE_CARD.get());
        }
        return switch (slotIndex) {
            case AssemblyStationMenu.SLOT_FRAME -> new ItemStack(ModComponents.FRAME_5INCH.get());
            case AssemblyStationMenu.SLOT_BATTERY -> new ItemStack(ModComponents.BATTERY_4S_1300.get());
            case AssemblyStationMenu.SLOT_CAMERA -> new ItemStack(ModComponents.CAMERA_STANDARD.get());
            case AssemblyStationMenu.SLOT_MODULE -> new ItemStack(ModComponents.MODULE_PAYLOAD_BAY.get());
            case AssemblyStationMenu.SLOT_FIRMWARE -> new ItemStack(ModComponents.FIRMWARE_COMPANION.get());
            case AssemblyStationMenu.SLOT_VTX -> new ItemStack(ModComponents.VTX_200MW.get());
            case AssemblyStationMenu.SLOT_FC -> new ItemStack(ModComponents.FC_F411.get());
            case AssemblyStationMenu.SLOT_ROCKET_LOADER -> new ItemStack(ModItems.MINI_ROCKET.get());
            case AssemblyStationMenu.SLOT_REPAIR_MATERIAL -> {
                Item material = menu.repairMaterial();
                yield new ItemStack(material != null ? material : Items.IRON_INGOT);
            }
            case AssemblyStationMenu.SLOT_RESULT -> new ItemStack(ModItems.MODULAR_DRONE.get());
            case AssemblyStationMenu.SLOT_CARD_IN, AssemblyStationMenu.SLOT_CARD_OUT ->
                new ItemStack(ModItems.DRONE_CARD.get());
            default -> ItemStack.EMPTY;
        };
    }

    private void drawGhost(GuiGraphics g, ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        g.setColor(0.26f, 0.26f, 0.30f, 1.0f);
        g.renderFakeItem(stack, x, y);
        g.setColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    /** True when the same motor/prop is already fitted in another cell of this drone. */
    private boolean installedInOtherSlot(int slotIndex, Item item) {
        if (item == null) return false;
        int from = -1;
        if (slotIndex >= AssemblyStationMenu.SLOT_MOTOR_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_MOTOR_FIRST + DroneAssembly.MAX_MOTORS) {
            from = AssemblyStationMenu.SLOT_MOTOR_FIRST;
        } else if (slotIndex >= AssemblyStationMenu.SLOT_PROP_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_PROP_FIRST + DroneAssembly.MAX_MOTORS) {
            from = AssemblyStationMenu.SLOT_PROP_FIRST;
        }
        if (from < 0) return false;
        for (int i = from; i < from + DroneAssembly.MAX_MOTORS; i++) {
            if (i == slotIndex || !isShown(i)) continue;
            ItemStack stack = menu.slots.get(i).getItem();
            if (!stack.isEmpty() && stack.getItem() == item) return true;
        }
        return false;
    }

    private Component slotName(int slotIndex) {
        if (slotIndex >= AssemblyStationMenu.SLOT_MOTOR_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_PROP_FIRST) {
            return Component.translatable("screen.droneage.assembly.part.motor",
                slotIndex - AssemblyStationMenu.SLOT_MOTOR_FIRST + 1);
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_PROP_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_MODULE) {
            return Component.translatable("screen.droneage.assembly.part.propeller",
                slotIndex - AssemblyStationMenu.SLOT_PROP_FIRST + 1);
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_BAY_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_BAY_FIRST + DroneAssembly.BAY_SIZE) {
            return Component.translatable("screen.droneage.assembly.part.bay",
                slotIndex - AssemblyStationMenu.SLOT_BAY_FIRST + 1);
        }
        return switch (slotIndex) {
            case AssemblyStationMenu.SLOT_FRAME -> Component.translatable("screen.droneage.assembly.part.frame");
            case AssemblyStationMenu.SLOT_BATTERY -> Component.translatable("screen.droneage.assembly.part.battery");
            case AssemblyStationMenu.SLOT_CAMERA -> Component.translatable("screen.droneage.assembly.part.camera");
            case AssemblyStationMenu.SLOT_MODULE -> Component.translatable("screen.droneage.assembly.hint.module");
            case AssemblyStationMenu.SLOT_FIRMWARE -> Component.translatable("screen.droneage.assembly.hint.firmware");
            case AssemblyStationMenu.SLOT_VTX -> Component.translatable("screen.droneage.assembly.hint.video_transmitter");
            case AssemblyStationMenu.SLOT_FC -> Component.translatable("screen.droneage.assembly.hint.controller");
            case AssemblyStationMenu.SLOT_ROCKET_LOADER ->
                Component.translatable("screen.droneage.assembly.hint.rockets");
            case AssemblyStationMenu.SLOT_REPAIR_MATERIAL ->
                Component.translatable("screen.droneage.assembly.hint.repair");
            case AssemblyStationMenu.SLOT_CARD_IN, AssemblyStationMenu.SLOT_CARD_OUT ->
                Component.translatable("screen.droneage.assembly.hint.card");
            case AssemblyStationMenu.SLOT_RESULT -> Component.translatable("screen.droneage.assembly.part.result");
            default -> null;
        };
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dropdownSlot >= 0) {
            clickDropdown(mouseX, mouseY);
            return true;
        }
        if (inspectMode) {
            int si = componentSlotAt(mouseX, mouseY);
            if (si >= 0) {
                if (menu.slots.get(si).hasItem()) inspectSlot = si;
                return true;
            }
        }
        if (isCreative()) {
            int creativeSlot = componentSlotAt(mouseX, mouseY);
            if (creativeSlot >= 0) {
                if (button == 0) openDropdown(creativeSlot);
                else if (button == 1) sendCreativeSlot(creativeSlot, null);
                return true;
            }
        }
        if (button == 0 && insidePreview(mouseX, mouseY) && !overAnyVisibleSlot(mouseX, mouseY)) {
            draggingPreview = true;
            dragMouseX = mouseX;
            dragMouseY = mouseY;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingPreview && button == 0) {
            float dx = (float) (mouseX - dragMouseX);
            float dy = (float) (mouseY - dragMouseY);
            previewYaw = normalizeAngle(previewYaw + dx * 1.1f);
            previewPitch = normalizeAngle(previewPitch + dy * 0.8f);
            dragMouseX = mouseX;
            dragMouseY = mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingPreview = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private boolean insidePreview(double mx, double my) {
        return mx >= leftPos + PREVIEW_X && mx < leftPos + PREVIEW_X + PREVIEW_W
            && my >= topPos + PREVIEW_Y && my < topPos + PREVIEW_Y + PREVIEW_H;
    }

    private boolean overAnyVisibleSlot(double mx, double my) {
        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (!slot.isActive() || slot.x < -500) continue;
            int sx = leftPos + slot.x;
            int sy = topPos + slot.y;
            if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) return true;
        }
        return false;
    }

    private static float normalizeAngle(float a) {
        a %= 360f;
        if (a < 0f) a += 360f;
        return a;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        if (isCreative()) {
            for (int i = AssemblyStationMenu.SLOT_FRAME; i <= AssemblyStationMenu.SLOT_FC; i++) {
                if (!AssemblySlotRules.isComponentSlot(i) || !isShown(i)) continue;
                var slot = menu.slots.get(i);
                drawDropdownMark(g, leftPos + slot.x + 11, topPos + slot.y + 11, accentFor(i));
            }
        }
        if (dropdownSlot >= 0) {
            drawDropdown(g, mouseX, mouseY);
        } else {
            if (hoveredSlot != null && !hoveredSlot.hasItem()
                && hoveredSlot.index < AssemblyStationMenu.SLOT_COUNT) {
                Component name = slotName(hoveredSlot.index);
                if (name != null) {
                    ItemStack ghost = ghostFor(hoveredSlot.index);
                    g.renderComponentTooltip(font, ghost.isEmpty() ? List.of(name) : List.of(name,
                        Component.translatable("screen.droneage.assembly.slot_example", ghost.getHoverName())
                            .withStyle(net.minecraft.ChatFormatting.DARK_GRAY)), mouseX, mouseY);
                }
            }
            renderTooltip(g, mouseX, mouseY);
        }
    }

    // ------------------------------------------------------------------ creative dropdowns

    private boolean isCreative() {
        return minecraft != null && minecraft.player != null && minecraft.player.isCreative();
    }

    private int componentSlotAt(double mx, double my) {
        for (int i = AssemblyStationMenu.SLOT_FRAME; i <= AssemblyStationMenu.SLOT_FC; i++) {
            if (!AssemblySlotRules.isComponentSlot(i) || !isShown(i)) continue;
            var slot = menu.slots.get(i);
            int sx = leftPos + slot.x;
            int sy = topPos + slot.y;
            if (mx >= sx && mx < sx + 16 && my >= sy && my < sy + 16) return i;
        }
        return -1;
    }

    private List<ComponentStats> dropdownOptions() {
        if (dropdownSlot < 0 || !isCreative()) return List.of();
        return AssemblySlotRules.options(menu.buildAssembly(), dropdownSlot);
    }

    private ItemStack stackFor(ComponentStats stats) {
        var supplier = ModComponents.itemFor(stats);
        if (supplier == null) return ItemStack.EMPTY;
        Item item = supplier.get();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private void openDropdown(int slotIndex) {
        dropdownSlot = slotIndex;
        dropdownScroll = 0;
    }

    private void sendCreativeSlot(int slotIndex, Item item) {
        int id = item == null ? -1 : BuiltInRegistries.ITEM.getId(item);
        PacketDistributor.sendToServer(new AssemblySlotPacket(menu.containerId, slotIndex, id));
    }

    private record DropdownBox(int x, int y, int height, int visibleRows, int totalRows) {}

    private DropdownBox dropdownBox(int optionCount) {
        int contentRows = Math.max(1, optionCount);
        int totalRows = 1 + contentRows; // row 0 = clear
        int visibleRows = Math.min(DD_VISIBLE_ROWS, totalRows);
        int height = 4 + visibleRows * DD_ROW_H;
        var slot = menu.slots.get(dropdownSlot);
        int sx = leftPos + slot.x;
        int sy = topPos + slot.y;
        int x = sx + 20;
        if (x + DD_WIDTH > leftPos + W - 4) x = sx - DD_WIDTH - 4;
        x = Math.max(leftPos + 4, Math.min(leftPos + W - DD_WIDTH - 4, x));
        int y = Math.max(topPos + 4, Math.min(topPos + H - height - 4, sy));
        return new DropdownBox(x, y, height, visibleRows, totalRows);
    }

    private void drawDropdownMark(GuiGraphics g, int x, int y, int color) {
        g.fill(x, y, x + 5, y + 5, 0xE0101015);
        g.fill(x + 1, y + 1, x + 4, y + 2, color);
        g.fill(x + 2, y + 2, x + 3, y + 3, color);
        g.fill(x + 2, y + 3, x + 3, y + 4, color);
    }

    private void drawDropdown(GuiGraphics g, int mouseX, int mouseY) {
        List<ComponentStats> opts = dropdownOptions();
        DropdownBox box = dropdownBox(opts.size());
        int x = box.x(), y = box.y(), w = DD_WIDTH, h = box.height();

        // Flush the benched items/labels first and lift the popup above them.
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x70000000);
        g.fill(x, y, x + w, y + h, 0xFF0B0D12);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF4D6A8A);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF151A24);

        int hoverRow = -1;
        if (mouseX >= x + 2 && mouseX < x + w - 2
            && mouseY >= y + 2 && mouseY < y + 2 + box.visibleRows() * DD_ROW_H) {
            hoverRow = (mouseY - (y + 2)) / DD_ROW_H;
        }
        ItemStack current = menu.slots.get(dropdownSlot).getItem();
        int textX = x + 22;
        int rightPad = box.totalRows() > box.visibleRows() ? 7 : 0;

        for (int r = 0; r < box.visibleRows(); r++) {
            int totalIndex = dropdownScroll + r;
            if (totalIndex >= box.totalRows()) break;
            int rowY = y + 2 + r * DD_ROW_H;
            boolean hovered = r == hoverRow;
            if (totalIndex == 0) {
                if (hovered) g.fill(x + 2, rowY, x + w - 2 - rightPad, rowY + DD_ROW_H - 1, 0x33FF7777);
                g.renderFakeItem(new ItemStack(Items.BARRIER), x + 3, rowY + 1);
                g.drawString(font, Component.translatable("screen.droneage.assembly.creative.clear"),
                    textX, rowY + 4, 0xFFFF8C8C, false);
                continue;
            }
            if (opts.isEmpty()) {
                if (hovered) g.fill(x + 2, rowY, x + w - 2 - rightPad, rowY + DD_ROW_H - 1, 0x18FFFFFF);
                String none = Component.translatable("screen.droneage.assembly.creative.none").getString();
                g.drawString(font, fitText(none, w - 12), x + 6, rowY + 4, 0xFF8D92A0, false);
                continue;
            }
            int idx = totalIndex - 1;
            if (idx >= opts.size()) break;
            ComponentStats stats = opts.get(idx);
            ItemStack stack = stackFor(stats);
            if (stack.isEmpty()) continue;
            boolean selected = !current.isEmpty() && current.getItem() == stack.getItem();
            boolean usedElsewhere = installedInOtherSlot(dropdownSlot, stack.getItem());
            if (hovered) g.fill(x + 2, rowY, x + w - 2 - rightPad, rowY + DD_ROW_H - 1, 0x33FFB733);
            else if (selected) g.fill(x + 2, rowY, x + w - 2 - rightPad, rowY + DD_ROW_H - 1, 0x227BE08A);
            else if (usedElsewhere) g.fill(x + 2, rowY, x + w - 2 - rightPad, rowY + DD_ROW_H - 1, 0x208FE3FF);
            g.renderFakeItem(stack, x + 3, rowY + 1);
            int dotRoom = usedElsewhere ? 8 : 0;
            String label = fitText(stack.getHoverName().getString(), w - 22 - rightPad - 6 - dotRoom);
            int labelColor = selected ? 0xFF7BE08A : usedElsewhere ? 0xFF9FE7FF : 0xFFE8EAF0;
            g.drawString(font, label, textX, rowY + 4, labelColor, false);
            if (usedElsewhere) {
                int dx = x + w - 8 - rightPad;
                g.fill(dx, rowY + 6, dx + 4, rowY + 10, 0xFF8FE3FF);
                g.fill(dx + 1, rowY + 7, dx + 3, rowY + 9, 0xFF1B3A4A);
            }
        }

        // Scrollbar when the list does not fit.
        if (rightPad > 0) {
            int trackX = x + w - 5;
            int trackY = y + 3;
            int trackH = h - 6;
            g.fill(trackX, trackY, trackX + 2, trackY + trackH, 0xFF242A36);
            int maxScroll = Math.max(1, box.totalRows() - box.visibleRows());
            int thumbH = Math.max(12, trackH * box.visibleRows() / box.totalRows());
            int thumbY = trackY + (trackH - thumbH) * dropdownScroll / maxScroll;
            g.fill(trackX, thumbY, trackX + 2, thumbY + thumbH, 0xFF7FA6C9);
        }
        g.flush();
        g.pose().popPose();
    }

    private String fitText(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        int room = Math.max(8, maxWidth - font.width(ellipsis));
        return font.plainSubstrByWidth(text, room) + ellipsis;
    }

    private void clickDropdown(double mouseX, double mouseY) {
        List<ComponentStats> opts = dropdownOptions();
        DropdownBox box = dropdownBox(opts.size());
        if (mouseX >= box.x() && mouseX < box.x() + DD_WIDTH
            && mouseY >= box.y() + 2 && mouseY < box.y() + 2 + box.visibleRows() * DD_ROW_H) {
            int row = (int) ((mouseY - (box.y() + 2)) / DD_ROW_H);
            int totalIndex = dropdownScroll + row;
            if (totalIndex == 0) {
                sendCreativeSlot(dropdownSlot, null);
            } else if (!opts.isEmpty()) {
                int idx = totalIndex - 1;
                if (idx >= 0 && idx < opts.size()) {
                    ItemStack stack = stackFor(opts.get(idx));
                    if (!stack.isEmpty()) sendCreativeSlot(dropdownSlot, stack.getItem());
                }
            }
        }
        dropdownSlot = -1;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dropdownSlot >= 0) {
            List<ComponentStats> opts = dropdownOptions();
            DropdownBox box = dropdownBox(opts.size());
            int maxScroll = Math.max(0, box.totalRows() - box.visibleRows());
            dropdownScroll += scrollY > 0 ? -1 : 1;
            dropdownScroll = Math.max(0, Math.min(maxScroll, dropdownScroll));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && dropdownSlot >= 0) {
            dropdownSlot = -1;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && (inspectMode || inspectSlot >= 0)) {
            inspectMode = false;
            inspectSlot = -1;
            if (inspectButton != null) inspectButton.setMessage(inspectLabel());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
