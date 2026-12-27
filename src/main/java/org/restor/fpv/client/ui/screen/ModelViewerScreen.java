package org.restor.fpv.client.ui.screen;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.restor.fpv.Fpv;
import org.restor.fpv.assembly.DroneAssembly;
import org.restor.fpv.assembly.DronePresets;
import org.restor.fpv.client.render.AssemblyPreviewRenderer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Dev stub: an in-game stand for inspecting every item model in the mod, plus the
 * ready-made builds with all their fitted parts. Drag to orbit, wheel to zoom,
 * R resets the camera, Space toggles auto-rotation and Tab switches Items/Builds.
 */
public class ModelViewerScreen extends Screen {
    private static final int MARGIN = 10;
    private static final int ROW_H = 28;
    private static final int TAB_H = 18;

    private record Entry(String label, String id, ItemStack stack, DroneAssembly assembly) {}
    private record Rect(int x, int y, int w, int h) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private final List<Entry> itemEntries = new ArrayList<>();
    private final List<Entry> buildEntries = new ArrayList<>();

    private boolean buildMode;
    private int selected;
    private int scroll;
    private float yaw = 45f;
    private float pitch = 30f;
    private float zoom = 1f;
    private boolean autoRotate;
    private boolean dragging;
    private double dragX;
    private double dragY;
    private long lastNanos;

    public ModelViewerScreen() {
        super(Component.translatable("screen.fpv.model_viewer.title"));

        for (Item item : BuiltInRegistries.ITEM) {
            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (!Fpv.MODID.equals(key.getNamespace())) continue;
            ItemStack stack = new ItemStack(item);
            itemEntries.add(new Entry(stack.getHoverName().getString(), key.getPath(), stack, null));
        }
        itemEntries.sort(Comparator.comparing(Entry::id));

        for (ItemStack stack : DronePresets.all()) {
            DroneAssembly assembly = assemblyOf(stack);
            if (assembly == null) continue;
            buildEntries.add(new Entry(stack.getHoverName().getString(), "", stack, assembly));
        }
    }

    private static DroneAssembly assemblyOf(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        if (!tag.contains("Assembly")) return null;
        return DroneAssembly.load(tag.getCompoundOrEmpty("Assembly"));
    }

    // ------------------------------------------------------------------ layout

    private List<Entry> entries() {
        return buildMode ? buildEntries : itemEntries;
    }

    private Rect listRect() {
        return new Rect(MARGIN, MARGIN, Math.max(180, Math.min(260, width / 3)), height - MARGIN * 2);
    }

    private Rect previewRect() {
        Rect list = listRect();
        int x = list.x() + list.w() + 8;
        return new Rect(x, MARGIN, Math.max(120, width - x - MARGIN), height - MARGIN * 2);
    }

    private Rect tabRect(boolean builds) {
        Rect list = listRect();
        int w = (list.w() - 10) / 2;
        int x = list.x() + 4 + (builds ? w + 2 : 0);
        return new Rect(x, list.y() + 5, w, TAB_H);
    }

    private Rect autoRect() {
        Rect p = previewRect();
        return new Rect(p.x() + 10, p.y() + p.h() - 26, 92, 18);
    }

    private Rect resetRect() {
        Rect a = autoRect();
        return new Rect(a.x() + a.w() + 4, a.y(), 62, 18);
    }

    private Rect listInset() {
        Rect list = listRect();
        int top = list.y() + 5 + TAB_H + 5;
        return new Rect(list.x() + 4, top, list.w() - 8,
            Math.max(ROW_H, list.h() - (top - list.y()) - 6));
    }

    private int cols() {
        return listRect().w() >= 200 ? 2 : 1;
    }

    private int visibleRows() {
        return Math.max(1, listInset().h() / ROW_H);
    }

    private int perPage() {
        return cols() * visibleRows();
    }

    private int maxScroll() {
        return Math.max(0, entries().size() - perPage());
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);
        Rect list = listRect();
        Rect preview = previewRect();
        GuiPanels.panel(g, list.x(), list.y(), list.w(), list.h());
        GuiPanels.panel(g, preview.x(), preview.y(), preview.w(), preview.h());
        Rect inset = listInset();
        GuiPanels.inset(g, inset.x(), inset.y(), inset.w(), inset.h(), 0xFF14141B);
        GuiPanels.inset(g, preview.x() + 6, preview.y() + 6, preview.w() - 12, preview.h() - 12, 0xFF10151E);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        long now = System.nanoTime();
        if (lastNanos != 0L && autoRotate) {
            float dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
            yaw = normalizeAngle(yaw + dt * 35f);
        }
        lastNanos = now;

        super.extractRenderState(g, mouseX, mouseY, partialTick);

        clampSelection();
        drawTabs(g, mouseX, mouseY);
        drawList(g, mouseX, mouseY);
        drawPreview(g, mouseX, mouseY);
    }

    private void drawTabs(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        drawTab(g, tabRect(false), Component.translatable("screen.fpv.model_viewer.items"),
            !buildMode, mouseX, mouseY);
        drawTab(g, tabRect(true), Component.translatable("screen.fpv.model_viewer.builds"),
            buildMode, mouseX, mouseY);
    }

    private void drawTab(GuiGraphicsExtractor g, Rect r, Component label, boolean active,
                         int mouseX, int mouseY) {
        boolean hovered = r.contains(mouseX, mouseY);
        int fill = active ? 0xFF2B4A63 : hovered ? 0xFF262B38 : 0xFF1A1D26;
        int edge = active ? 0xFF7FC7F0 : hovered ? 0xFF4D5A70 : 0xFF2F3546;
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), edge);
        g.fill(r.x() + 1, r.y() + 1, r.x() + r.w() - 1, r.y() + r.h() - 1, fill);
        int color = active ? 0xFFEAF6FF : 0xFF9EA2B0;
        g.centeredText(font, label, r.x() + r.w() / 2, r.y() + 5, color);
    }

    private void drawList(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        List<Entry> list = entries();
        if (list.isEmpty()) {
            Rect inset = listInset();
            g.centeredText(font, Component.translatable("screen.fpv.model_viewer.empty"),
                inset.x() + inset.w() / 2, inset.y() + 12, GuiPanels.LABEL);
            return;
        }
        scroll = clamp(scroll, 0, maxScroll());
        Rect inset = listInset();
        int cols = cols();
        int rowW = (inset.w() - 4) / cols;
        int per = perPage();
        g.enableScissor(inset.x() + 1, inset.y() + 1, inset.x() + inset.w() - 1, inset.y() + inset.h() - 1);

        for (int i = 0; i < per; i++) {
            int idx = scroll + i;
            if (idx >= list.size()) break;
            int col = i % cols;
            int row = i / cols;
            int x = inset.x() + 2 + col * rowW;
            int y = inset.y() + 2 + row * ROW_H;
            boolean hovered = mouseX >= x && mouseX < x + rowW && mouseY >= y && mouseY < y + ROW_H;
            boolean sel = idx == selected;
            if (sel) g.fill(x, y, x + rowW - 2, y + ROW_H - 2, 0xFF243D52);
            else if (hovered) g.fill(x, y, x + rowW - 2, y + ROW_H - 2, 0xFF1E222D);
            if (sel) g.fill(x, y, x + 2, y + ROW_H - 2, GuiPanels.ACCENT);
            Entry e = list.get(idx);
            g.fakeItem(e.stack(), x + 5, y + 5);
            String label = fitText(e.label(), rowW - 30);
            g.text(font, label, x + 24, y + 10, sel ? 0xFFFFFFFF : 0xFFD9DCE4, false);
        }
        g.disableScissor();

        if (list.size() > per) {
            int trackH = inset.h() - 4;
            int thumbH = Math.max(14, trackH * per / list.size());
            int thumbY = inset.y() + 2 + (trackH - thumbH) * scroll / Math.max(1, maxScroll());
            int tx = inset.x() + inset.w() - 4;
            g.fill(tx, inset.y() + 2, tx + 2, inset.y() + inset.h() - 2, 0xFF242A36);
            g.fill(tx, thumbY, tx + 2, thumbY + thumbH, 0xFF7FA6C9);
        }
    }

    private void drawPreview(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        Rect preview = previewRect();
        List<Entry> list = entries();
        if (list.isEmpty()) return;
        Entry entry = list.get(selected);

        String title = fitText(entry.label(), preview.w() - 24);
        g.text(font, title, preview.x() + 12, preview.y() + 10, GuiPanels.TEXT, false);
        if (!entry.id().isEmpty()) {
            g.text(font, entry.id(), preview.x() + 12, preview.y() + 21, GuiPanels.LABEL, false);
        }

        int cx = preview.x() + preview.w() / 2;
        int cy = preview.y() + preview.h() / 2 - 2;
        int base = Math.max(48, Math.min(preview.w() - 32, preview.h() - 86));
        int size = Math.max(24, Math.round(base * zoom));
        g.enableScissor(preview.x() + 4, preview.y() + 4,
            preview.x() + preview.w() - 4, preview.y() + preview.h() - 4);
        if (entry.assembly() != null) {
            AssemblyPreviewRenderer.render(g, entry.assembly(), cx, cy, size, yaw, pitch);
        } else {
            AssemblyPreviewRenderer.renderSingle(g, entry.stack(), cx, cy, size, yaw, pitch);
        }
        g.disableScissor();

        drawSmallButton(g, autoRect(), Component.translatable(autoRotate
            ? "screen.fpv.model_viewer.auto_on" : "screen.fpv.model_viewer.auto_off"),
            autoRotate, mouseX, mouseY);
        drawSmallButton(g, resetRect(), Component.translatable("screen.fpv.model_viewer.reset"),
            false, mouseX, mouseY);

        Component hint = Component.translatable("screen.fpv.model_viewer.hint");
        g.centeredText(font, hint, preview.x() + preview.w() / 2,
            preview.y() + preview.h() - 17, GuiPanels.LABEL);
    }

    private void drawSmallButton(GuiGraphicsExtractor g, Rect r, Component label, boolean active,
                                 int mouseX, int mouseY) {
        boolean hovered = r.contains(mouseX, mouseY);
        int fill = active ? 0xFF2B4A63 : hovered ? 0xFF2A3040 : 0xFF1A1D26;
        int edge = active ? 0xFF7FC7F0 : 0xFF3C4354;
        g.fill(r.x(), r.y(), r.x() + r.w(), r.y() + r.h(), edge);
        g.fill(r.x() + 1, r.y() + 1, r.x() + r.w() - 1, r.y() + r.h() - 1, fill);
        g.centeredText(font, label, r.x() + r.w() / 2, r.y() + 5,
            active ? 0xFFEAF6FF : 0xFFC8CCD6);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();

        if (tabRect(false).contains(mx, my)) {
            setMode(false);
            return true;
        }
        if (tabRect(true).contains(mx, my)) {
            setMode(true);
            return true;
        }
        if (button == 0 && autoRect().contains(mx, my)) {
            autoRotate = !autoRotate;
            return true;
        }
        if (button == 0 && resetRect().contains(mx, my)) {
            resetView();
            return true;
        }
        if (previewRect().contains(mx, my)) {
            if (button == 0) {
                dragging = true;
                dragX = mx;
                dragY = my;
                return true;
            }
            if (button == 1) {
                resetView();
                return true;
            }
        }
        if (button == 0) {
            int idx = entryAt(mx, my);
            if (idx >= 0) {
                selected = idx;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private int entryAt(double mx, double my) {
        Rect inset = listInset();
        if (!inset.contains(mx, my)) return -1;
        int cols = cols();
        int rowW = (inset.w() - 4) / cols;
        int col = (int) ((mx - (inset.x() + 2)) / rowW);
        int row = (int) ((my - (inset.y() + 2)) / ROW_H);
        if (col < 0 || col >= cols || row < 0) return -1;
        int idx = scroll + row * cols + col;
        return idx >= 0 && idx < entries().size() ? idx : -1;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragDX, double dragDY) {
        if (dragging && event.button() == 0) {
            float dx = (float) (event.x() - dragX);
            float dy = (float) (event.y() - dragY);
            yaw = normalizeAngle(yaw + dx * 1.1f);
            pitch = clamp(pitch + dy * 0.8f, -89f, 89f);
            dragX = event.x();
            dragY = event.y();
            return true;
        }
        return super.mouseDragged(event, dragDX, dragDY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (previewRect().contains(mx, my)) {
            zoom = clamp(zoom * (float) Math.pow(1.12, scrollY), 0.35f, 4.0f);
            return true;
        }
        if (listRect().contains(mx, my)) {
            scroll = clamp(scroll - (int) Math.signum(scrollY) * cols(), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int key = event.key();
        if (key == InputConstants.KEY_TAB) {
            setMode(!buildMode);
            return true;
        }
        if (key == InputConstants.KEY_SPACE) {
            autoRotate = !autoRotate;
            return true;
        }
        if (key == InputConstants.KEY_R) {
            resetView();
            return true;
        }
        if (key == InputConstants.KEY_LEFT) { selectRelative(-1); return true; }
        if (key == InputConstants.KEY_RIGHT) { selectRelative(1); return true; }
        if (key == InputConstants.KEY_UP) { selectRelative(-cols()); return true; }
        if (key == InputConstants.KEY_DOWN) { selectRelative(cols()); return true; }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ helpers

    private void setMode(boolean builds) {
        if (buildMode == builds) return;
        buildMode = builds;
        selected = 0;
        scroll = 0;
    }

    private void selectRelative(int delta) {
        List<Entry> list = entries();
        if (list.isEmpty()) return;
        selected = Math.floorMod(selected + delta, list.size());
        ensureVisible();
    }

    private void ensureVisible() {
        int per = perPage();
        if (selected < scroll) scroll = selected;
        if (selected >= scroll + per) scroll = selected - per + 1;
        scroll = clamp(scroll, 0, maxScroll());
    }

    private void clampSelection() {
        List<Entry> list = entries();
        if (selected >= list.size()) selected = Math.max(0, list.size() - 1);
        scroll = clamp(scroll, 0, maxScroll());
    }

    private void resetView() {
        yaw = 45f;
        pitch = 30f;
        zoom = 1f;
    }

    private String fitText(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String ellipsis = "...";
        int room = Math.max(8, maxWidth - font.width(ellipsis));
        return font.plainSubstrByWidth(text, room) + ellipsis;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float normalizeAngle(float a) {
        a %= 360f;
        if (a < 0f) a += 360f;
        return a;
    }
}
