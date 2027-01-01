package org.restor.droneage.client.ui.hud;

import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import org.restor.droneage.client.LineOfSightSession;
import org.restor.droneage.client.PilotView;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.PlaneEntity;
import org.restor.droneage.entity.RoverEntity;

public final class FpvHud {
    private static boolean visible = true;

    private FpvHud() {}

    public static void toggle() {
        visible = !visible;
    }

    public static void hideVanillaOverlays(RenderGuiLayerEvent.Pre event) {
        boolean roverLos = LineOfSightSession.boat() != null || LineOfSightSession.rover() != null;
        if (!PilotView.isFpvActive() && !roverLos) return;

        String id = event.getName().getPath();
        if (id.equals("tab_list") || id.equals("chat")
            || id.equals("debug_overlay") || id.equals("subtitle_overlay")) {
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
        org.restor.droneage.entity.RoverUnit losRover = LineOfSightSession.boat();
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
        org.restor.droneage.entity.RoverUnit rover = PilotView.currentRoverUnit();
        if (rover != null) {
            RoverOsd.render(graphics, width, height, rover, partialTick);
        }
    }
}
