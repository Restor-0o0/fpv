package org.restor.droneage.client;

import net.neoforged.fml.common.EventBusSubscriber;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;
import org.restor.droneage.DroneAge;

@EventBusSubscriber(modid = DroneAge.MODID, value = Dist.CLIENT)
public class ModKeyBindings {
    public static final KeyMapping CYCLE_MODE = new KeyMapping(
        "key.droneage.cycle_mode",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_R,
        "key.categories.droneage"
    );

    public static final KeyMapping SWAP_CAMERA = new KeyMapping(
        "key.droneage.swap_camera",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_K,
        "key.categories.droneage"
    );

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
        "key.droneage.open_settings",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_O,
        "key.categories.droneage"
    );

    public static final KeyMapping CAMERA_UP = new KeyMapping(
        "key.droneage.camera_up",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_PAGE_UP,
        "key.categories.droneage"
    );

    public static final KeyMapping CAMERA_DOWN = new KeyMapping(
        "key.droneage.camera_down",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_PAGE_DOWN,
        "key.categories.droneage"
    );

    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
        "key.droneage.toggle_hud",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_H,
        "key.categories.droneage"
    );

    public static final KeyMapping ARM_SWITCH = new KeyMapping(
        "key.droneage.arm_switch",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_Z,
        "key.categories.droneage"
    );

    // Swaps the mouse between flying and aiming the belly camera, on planes and heavy drones.
    public static final KeyMapping MOUSE_MODE = new KeyMapping(
        "key.droneage.mouse_mode",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_C,
        "key.categories.droneage"
    );

    // Recenters the belly-camera gimbal (yaw/pitch back to 0) on a plane or a heavy drone.
    public static final KeyMapping PLANE_RESET_CAM = new KeyMapping(
        "key.droneage.plane_reset_cam",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        "key.categories.droneage"
    );

    // Plane-only: toggle orbit autopilot — circle the locked/crosshair point.
    public static final KeyMapping PLANE_ORBIT = new KeyMapping(
        "key.droneage.plane_orbit",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_G,
        "key.categories.droneage"
    );

    // Scout plane only: call in a kamikaze wing strike onto the locked/crosshair point.
    public static final KeyMapping PLANE_CALL_STRIKE = new KeyMapping(
        "key.droneage.plane_call_strike",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_B,
        "key.categories.droneage"
    );

    // Heavy-lift drones only: WASD moves the airframe, so yaw moves onto its own pair of
    // keys. Both are swallowed while flying one, or Q would drop the held item and E open
    // the inventory.
    public static final KeyMapping DRONE_YAW_LEFT = new KeyMapping(
        "key.droneage.drone_yaw_left",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_Q,
        "key.categories.droneage"
    );

    public static final KeyMapping DRONE_YAW_RIGHT = new KeyMapping(
        "key.droneage.drone_yaw_right",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_E,
        "key.categories.droneage"
    );

    // Drone-only: drop one loaded payload charge (FPV_IDEAS §4 FIRE_PAYLOAD).
    public static final KeyMapping FIRE_PAYLOAD = new KeyMapping(
        "key.droneage.fire_payload",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_X,
        "key.categories.droneage"
    );

    // Drone-only: fire the installed weapon module (rocket pod rails or dart gun).
    public static final KeyMapping FIRE_WEAPON = new KeyMapping(
        "key.droneage.fire_weapon",
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_F,
        "key.categories.droneage"
    );

    public static final KeyMapping SAVE_REPLAY = new KeyMapping(
        "key.droneage.save_replay", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F6, "key.categories.droneage");
    public static final KeyMapping PLAY_REPLAY = new KeyMapping(
        "key.droneage.play_replay", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.droneage");
    public static final KeyMapping REPLAY_PAUSE = new KeyMapping(
        "key.droneage.replay_pause", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F8, "key.categories.droneage");
    public static final KeyMapping REPLAY_SPEED = new KeyMapping(
        "key.droneage.replay_speed", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F9, "key.categories.droneage");
    public static final KeyMapping REPLAY_BACK = new KeyMapping(
        "key.droneage.replay_back", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_BRACKET, "key.categories.droneage");
    public static final KeyMapping REPLAY_FORWARD = new KeyMapping(
        "key.droneage.replay_forward", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_BRACKET, "key.categories.droneage");
    // Dev stub: opens the model stand for inspecting every item/part/build in 3D.
    public static final KeyMapping OPEN_MODEL_VIEWER = new KeyMapping(
        "key.droneage.open_model_viewer", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F10, "key.categories.droneage");

    // Cycles mounted recording camera views: FPV, side arms / wings, chase.
    public static final KeyMapping CYCLE_CAMERA = new KeyMapping(
        "key.droneage.cycle_camera", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.droneage");

    public static final KeyMapping RELOAD_WEAPON = new KeyMapping(
        "key.droneage.reload_weapon", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.droneage");

    public static final KeyMapping DROP_MINE = new KeyMapping(
        "key.droneage.drop_mine", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.droneage");

    public static final KeyMapping DEPLOY_DRONE = new KeyMapping(
        "key.droneage.deploy_drone", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, "key.categories.droneage");

    public static final KeyMapping DETONATE_WARHEAD = new KeyMapping(
        "key.droneage.detonate_warhead", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, "key.categories.droneage");

    // Rover/boat mortar module: switch between high-angle arc mode and direct-fire cannon mode.
    public static final KeyMapping MORTAR_MODE = new KeyMapping(
        "key.droneage.mortar_mode", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, "key.categories.droneage");

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(CYCLE_MODE);
        event.register(SWAP_CAMERA);
        event.register(OPEN_SETTINGS);
        event.register(CAMERA_UP);
        event.register(CAMERA_DOWN);
        event.register(TOGGLE_HUD);
        event.register(ARM_SWITCH);
        event.register(MOUSE_MODE);
        event.register(PLANE_RESET_CAM);
        event.register(PLANE_ORBIT);
        event.register(PLANE_CALL_STRIKE);
        event.register(DRONE_YAW_LEFT);
        event.register(DRONE_YAW_RIGHT);
        event.register(FIRE_PAYLOAD);
        event.register(FIRE_WEAPON);
        event.register(SAVE_REPLAY);
        event.register(PLAY_REPLAY);
        event.register(REPLAY_PAUSE);
        event.register(REPLAY_SPEED);
        event.register(REPLAY_BACK);
        event.register(REPLAY_FORWARD);
        event.register(OPEN_MODEL_VIEWER);
        event.register(CYCLE_CAMERA);
        event.register(RELOAD_WEAPON);
        event.register(DROP_MINE);
        event.register(DEPLOY_DRONE);
        event.register(DETONATE_WARHEAD);
        event.register(MORTAR_MODE);
    }
}
