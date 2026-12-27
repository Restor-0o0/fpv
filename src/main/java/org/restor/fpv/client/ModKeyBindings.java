package org.restor.fpv.client;

import net.neoforged.fml.common.EventBusSubscriber;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.bus.api.SubscribeEvent;
import org.restor.fpv.Fpv;

@EventBusSubscriber(modid = Fpv.MODID, value = Dist.CLIENT)
public class ModKeyBindings {
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
        net.minecraft.resources.Identifier.fromNamespaceAndPath(Fpv.MODID, "main"));

    public static final KeyMapping CYCLE_MODE = new KeyMapping(
        "key.fpv.cycle_mode",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_R,
        CATEGORY
    );

    public static final KeyMapping SWAP_CAMERA = new KeyMapping(
        "key.fpv.swap_camera",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_K,
        CATEGORY
    );

    public static final KeyMapping OPEN_SETTINGS = new KeyMapping(
        "key.fpv.open_settings",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_O,
        CATEGORY
    );

    public static final KeyMapping CAMERA_UP = new KeyMapping(
        "key.fpv.camera_up",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_PAGEUP,
        CATEGORY
    );

    public static final KeyMapping CAMERA_DOWN = new KeyMapping(
        "key.fpv.camera_down",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_PAGEDOWN,
        CATEGORY
    );

    public static final KeyMapping TOGGLE_HUD = new KeyMapping(
        "key.fpv.toggle_hud",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_H,
        CATEGORY
    );

    public static final KeyMapping ARM_SWITCH = new KeyMapping(
        "key.fpv.arm_switch",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_Z,
        CATEGORY
    );

    // Swaps the mouse between flying and aiming the belly camera, on planes and heavy drones.
    public static final KeyMapping MOUSE_MODE = new KeyMapping(
        "key.fpv.mouse_mode",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_C,
        CATEGORY
    );

    // Recenters the belly-camera gimbal (yaw/pitch back to 0) on a plane or a heavy drone.
    public static final KeyMapping PLANE_RESET_CAM = new KeyMapping(
        "key.fpv.plane_reset_cam",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_V,
        CATEGORY
    );

    // Plane-only: toggle orbit autopilot — circle the locked/crosshair point.
    public static final KeyMapping PLANE_ORBIT = new KeyMapping(
        "key.fpv.plane_orbit",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_G,
        CATEGORY
    );

    // Scout plane only: call in a kamikaze wing strike onto the locked/crosshair point.
    public static final KeyMapping PLANE_CALL_STRIKE = new KeyMapping(
        "key.fpv.plane_call_strike",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_B,
        CATEGORY
    );

    // Heavy-lift drones only: WASD moves the airframe, so yaw moves onto its own pair of
    // keys. Both are swallowed while flying one, or Q would drop the held item and E open
    // the inventory.
    public static final KeyMapping DRONE_YAW_LEFT = new KeyMapping(
        "key.fpv.drone_yaw_left",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_Q,
        CATEGORY
    );

    public static final KeyMapping DRONE_YAW_RIGHT = new KeyMapping(
        "key.fpv.drone_yaw_right",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_E,
        CATEGORY
    );

    // Drone-only: drop one loaded payload charge (FPV_IDEAS §4 FIRE_PAYLOAD).
    public static final KeyMapping FIRE_PAYLOAD = new KeyMapping(
        "key.fpv.fire_payload",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_X,
        CATEGORY
    );

    // Drone-only: fire the installed weapon module (rocket pod rails or dart gun).
    public static final KeyMapping FIRE_WEAPON = new KeyMapping(
        "key.fpv.fire_weapon",
        InputConstants.Type.KEYBOARD,
        InputConstants.KEY_F,
        CATEGORY
    );

    public static final KeyMapping SAVE_REPLAY = new KeyMapping(
        "key.fpv.save_replay", InputConstants.Type.KEYBOARD, InputConstants.KEY_F6, CATEGORY);
    public static final KeyMapping PLAY_REPLAY = new KeyMapping(
        "key.fpv.play_replay", InputConstants.Type.KEYBOARD, InputConstants.KEY_F7, CATEGORY);
    public static final KeyMapping REPLAY_PAUSE = new KeyMapping(
        "key.fpv.replay_pause", InputConstants.Type.KEYBOARD, InputConstants.KEY_F8, CATEGORY);
    public static final KeyMapping REPLAY_SPEED = new KeyMapping(
        "key.fpv.replay_speed", InputConstants.Type.KEYBOARD, InputConstants.KEY_F9, CATEGORY);
    public static final KeyMapping REPLAY_BACK = new KeyMapping(
        "key.fpv.replay_back", InputConstants.Type.KEYBOARD, InputConstants.KEY_LBRACKET, CATEGORY);
    public static final KeyMapping REPLAY_FORWARD = new KeyMapping(
        "key.fpv.replay_forward", InputConstants.Type.KEYBOARD, InputConstants.KEY_RBRACKET, CATEGORY);
    // Dev stub: opens the model stand for inspecting every item/part/build in 3D.
    public static final KeyMapping OPEN_MODEL_VIEWER = new KeyMapping(
        "key.fpv.open_model_viewer", InputConstants.Type.KEYBOARD, InputConstants.KEY_F10, CATEGORY);

    // Cycles mounted recording camera views: FPV, side arms / wings, chase.
    public static final KeyMapping CYCLE_CAMERA = new KeyMapping(
        "key.fpv.cycle_camera", InputConstants.Type.KEYBOARD, InputConstants.KEY_N, CATEGORY);

    public static final KeyMapping RELOAD_WEAPON = new KeyMapping(
        "key.fpv.reload_weapon", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY);

    public static final KeyMapping DROP_MINE = new KeyMapping(
        "key.fpv.drop_mine", InputConstants.Type.KEYBOARD, InputConstants.KEY_G, CATEGORY);

    public static final KeyMapping DEPLOY_DRONE = new KeyMapping(
        "key.fpv.deploy_drone", InputConstants.Type.KEYBOARD, InputConstants.KEY_X, CATEGORY);

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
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
    }
}
