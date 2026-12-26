package org.restor.fpv.client.ui.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import org.restor.fpv.client.LineOfSightSession;
import org.restor.fpv.client.PilotView;
import org.restor.fpv.entity.DroneEntity;
import org.restor.fpv.entity.PlaneEntity;
import org.restor.fpv.entity.RoverEntity;

public final class FpvHud {
    private static boolean visible = true;

    private FpvHud() {}

    public static void toggle() {
        visible = !visible;
    }

    public static void hideVanillaOverlays(RenderGuiOverlayEvent.Pre event) {
        boolean roverLos = LineOfSightSession.boat() != null || LineOfSightSession.rover() != null;
        if (!PilotView.isFpvActive() && !roverLos) return;
        if (event.getOverlay() == null) return;

        String id = event.getOverlay().id().toString();
        if (id.contains("player_list") || id.contains("chat_panel")
            || id.contains("debug_overlay") || id.contains("subtitles")) {
            return;
        }
        event.setCanceled(true);
    }

    public static void render(GuiGraphics graphics, float partialTick) {
        if (!visible) return;
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        DroneEntity los = LineOfSightSession.drone();
        if (los != null) {
            DroneOsd.render(graphics, width, height, los, partialTick);
            return;
        }
        org.restor.fpv.entity.RoverUnit losRover = LineOfSightSession.boat();
        if (losRover == null) losRover = LineOfSightSession.rover();
        if (losRover != null) {
            RoverOsd.render(graphics, width, height, losRover, partialTick);
            return;
        }
        if (!PilotView.isFpvActive()) return;
        DroneEntity drone = PilotView.currentDrone();
        if (drone != null) {
            DroneOsd.render(graphics, width, height, drone, partialTick);
            return;
        }
        PlaneEntity plane = PilotView.currentPlane();
        if (plane != null) {
            PlaneOsd.render(graphics, width, height, plane, partialTick);
            return;
        }
        org.restor.fpv.entity.RoverUnit rover = PilotView.currentRoverUnit();
        if (rover != null) {
            RoverOsd.render(graphics, width, height, rover, partialTick);
        }
    }
}
