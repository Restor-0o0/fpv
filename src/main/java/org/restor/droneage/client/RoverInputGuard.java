package org.restor.droneage.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.RoverEntity;

@EventBusSubscriber(modid = DroneAge.MODID, value = Dist.CLIENT)
public final class RoverInputGuard {
    private static boolean attackDown;
    private static boolean attackClick;
    private static boolean useDown;
    private static boolean useClick;

    private RoverInputGuard() {}

    /** Riding a rover or remotely steering a rover/boat: the mouse belongs to the vehicle. */
    private static boolean controlsVehicle(Minecraft mc) {
        if (mc.player == null) return false;
        if (mc.player.getVehicle() instanceof RoverEntity) return true;
        return LineOfSightSession.boat() != null || LineOfSightSession.rover() != null;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) return;
        if (!controlsVehicle(mc)) return;
        if (event.getButton() == 0) {
            if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                attackDown = true;
                attackClick = true;
            } else if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_RELEASE) {
                attackDown = false;
            }
        }
        if (event.getButton() == 1) {
            if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_PRESS) {
                useDown = true;
                useClick = true;
            } else if (event.getAction() == org.lwjgl.glfw.GLFW.GLFW_RELEASE) {
                useDown = false;
            }
        }
        // Swallow game mouse buttons while driving so installed gun mods do not fire the held item.
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (controlsVehicle(mc) && (event.isAttack() || event.isUseItem())) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
        if (mc.player != null && mc.player.getVehicle() == null
            && event.isAttack()
            && mc.player.getMainHandItem().getItem() instanceof org.restor.droneage.combat.ModGunItem) {
            // Built-in guns fire through their own LMB packet instead of vanilla attack/block breaking.
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }

    public static boolean isAttackDown() { return attackDown; }
    public static boolean isUseDown() { return useDown; }

    public static boolean consumeAttackClick() {
        boolean clicked = attackClick;
        attackClick = false;
        return clicked;
    }
    public static boolean consumeUseClick() {
        boolean clicked = useClick;
        useClick = false;
        return clicked;
    }

    /** Keeps vanilla/mod mouse key mappings released while the rover owns the mouse. */
    public static void tickMouse() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (mc.screen != null || !controlsVehicle(mc)) {
            attackDown = false;
            attackClick = false;
            useDown = false;
            useClick = false;
            return;
        }
        for (int button = 0; button < 8; button++) {
            KeyMapping.set(InputConstants.Type.MOUSE.getOrCreate(button), false);
        }
        try {
            if (!superbFireFieldResolved) {
                superbFireFieldResolved = true;
                Class<?> ceh = Class.forName("com.atsuishio.superbwarfare.event.ClientEventHandler");
                superbHoldingFire = ceh.getField("holdingFireKey");
                superbHoldFireVehicle = ceh.getField("holdFireVehicle");
            }
            if (superbHoldingFire != null) superbHoldingFire.setBoolean(null, false);
            if (superbHoldFireVehicle != null) superbHoldFireVehicle.setBoolean(null, false);
        } catch (Throwable ignored) {}
    }

    private static boolean superbFireFieldResolved;
    private static java.lang.reflect.Field superbHoldingFire;
    private static java.lang.reflect.Field superbHoldFireVehicle;
}
