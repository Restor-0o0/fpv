package org.restor.fpv.entity;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.restor.fpv.Fpv;

/** Piloting a rover must not let the hidden player break or use world blocks from the camera. */
@EventBusSubscriber(modid = Fpv.MODID)
public final class PilotInteractionGuard {
    private PilotInteractionGuard() {}

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getEntity() != null && event.getEntity().getVehicle() instanceof RoverEntity) {
            event.setCanceled(true);
        }
    }
}
