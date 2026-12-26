package org.restor.fpv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import org.restor.fpv.Fpv;
import org.restor.fpv.entity.DroneEntity;

/** Flying by eye: the pilot keeps their own body and camera, so the sticks live on the
 *  same keys as the FPV view and the player must not walk off while using them. */
@Mod.EventBusSubscriber(modid = Fpv.MODID, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class LineOfSightSession {
    private static int entityId = -1;

    private LineOfSightSession() {}

    public static void set(int id) { entityId = id; }

    public static void clear() { entityId = -1; }

    public static boolean active() { return entityId >= 0; }

    public static DroneEntity drone() {
        if (entityId < 0) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity e = mc.level.getEntity(entityId);
        if (!(e instanceof DroneEntity d) || d.isRemoved()) {
            if (!(e instanceof org.restor.fpv.entity.DroneBoatEntity b) || b.isRemoved()) {
                if (!(e instanceof org.restor.fpv.entity.RoverEntity r) || r.isRemoved()) entityId = -1;
            }
            return null;
        }
        return d;
    }

    public static org.restor.fpv.entity.RoverEntity rover() {
        if (entityId < 0) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof org.restor.fpv.entity.RoverEntity r && !r.isRemoved()) return r;
        return null;
    }

    public static org.restor.fpv.entity.DroneBoatEntity boat() {
        if (entityId < 0) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof org.restor.fpv.entity.DroneBoatEntity b && !b.isRemoved()) return b;
        if (!(e instanceof DroneEntity d) || d.isRemoved()) {
            if (!(e instanceof org.restor.fpv.entity.RoverEntity r) || r.isRemoved()) entityId = -1;
        }
        return null;
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (!active() || event.getEntity() != Minecraft.getInstance().player) return;
        var input = event.getInput();
        input.forwardImpulse = 0f;
        input.leftImpulse = 0f;
        input.up = false;
        input.down = false;
        input.left = false;
        input.right = false;
        input.jumping = false;
    }
}
