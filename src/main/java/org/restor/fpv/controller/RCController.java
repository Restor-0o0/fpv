package org.restor.fpv.controller;

import com.mojang.logging.LogUtils;
import org.lwjgl.sdl.SDLGamepad;
import org.lwjgl.sdl.SDLJoystick;
import org.restor.fpv.Config;
import org.slf4j.Logger;

import java.nio.IntBuffer;
import java.util.Locale;

public class RCController {
    public static final int AXIS_THROTTLE = 0;
    public static final int AXIS_ROLL = 1;
    public static final int AXIS_PITCH = 2;
    public static final int AXIS_YAW = 3;
    public static final int BTN_ARM = 0;
    public static final int BTN_MODE = 1;

    public enum DeviceKind {
        NONE,
        TRANSMITTER,
        GAMEPAD
    }

    private static int currentJoystick = -1;
    private static long joystickHandle;
    private static long gamepadHandle;
    private static boolean deviceIsGamepad;
    private static String controllerName = "";
    private static boolean connected = false;
    private static boolean isRCTransmitter = false;
    private static DeviceKind deviceKind = DeviceKind.NONE;
    private static int lastButtonState = 0;

    private static final int[] axisMap = new int[]{-1, -1, -1, -1};
    private static float[] axisCenter;
    private static int armButton = -1;
    private static int modeButton = -1;
    private static float[] lastRawAxes;
    private static float[] lastProcessedAxes;
    private static int armAxisStateIndex = -1;
    private static boolean armSwitchOn;
    private static boolean armAxisFormatKnown;
    private static boolean armAxisBipolar;
    private static int logCounter;
    private static final float[] gamepadAxes = new float[6];
    private static final boolean[] gamepadButtons = new boolean[15];
    private static boolean gamepadArmLatch;
    private static boolean prevGamepadArm;

    private static final Logger LOGGER = LogUtils.getLogger();

    private static void syncSdl() {
        try {
            SDLJoystick.SDL_UpdateJoysticks();
            SDLGamepad.SDL_UpdateGamepads();
        } catch (Throwable ignored) {}
    }

    private static float normalizeAxis(short value) {
        return Math.max(-1f, Math.min(1f, value / 32767f));
    }

    private static void closeDevice() {
        try {
            if (gamepadHandle != 0L) {
                SDLGamepad.SDL_CloseGamepad(gamepadHandle);
            }
        } catch (Throwable ignored) {}
        try {
            if (joystickHandle != 0L) {
                SDLJoystick.SDL_CloseJoystick(joystickHandle);
            }
        } catch (Throwable ignored) {}
        gamepadHandle = 0L;
        joystickHandle = 0L;
        deviceIsGamepad = false;
    }

    private static float[] readJoystickAxes(long handle) {
        if (handle == 0L || !SDLJoystick.SDL_JoystickConnected(handle)) return null;
        int count = SDLJoystick.SDL_GetNumJoystickAxes(handle);
        if (count <= 0) return null;
        float[] out = new float[count];
        for (int i = 0; i < count; i++) {
            out[i] = normalizeAxis(SDLJoystick.SDL_GetJoystickAxis(handle, i));
        }
        return out;
    }

    private static boolean[] readJoystickButtons(long handle) {
        if (handle == 0L || !SDLJoystick.SDL_JoystickConnected(handle)) return null;
        int count = SDLJoystick.SDL_GetNumJoystickButtons(handle);
        if (count <= 0) return null;
        boolean[] out = new boolean[count];
        for (int i = 0; i < count; i++) {
            out[i] = SDLJoystick.SDL_GetJoystickButton(handle, i);
        }
        return out;
    }

    private static float[] joystickAxes(int jid) {
        if (jid < 0) return null;
        if (jid == currentJoystick && joystickHandle != 0L) {
            return readJoystickAxes(joystickHandle);
        }
        long handle = 0L;
        try {
            handle = SDLJoystick.SDL_OpenJoystick(jid);
            return readJoystickAxes(handle);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (handle != 0L) {
                try { SDLJoystick.SDL_CloseJoystick(handle); } catch (Throwable ignored) {}
            }
        }
    }

    private static boolean[] joystickButtons(int jid) {
        if (jid < 0) return null;
        if (jid == currentJoystick && joystickHandle != 0L) {
            return readJoystickButtons(joystickHandle);
        }
        long handle = 0L;
        try {
            handle = SDLJoystick.SDL_OpenJoystick(jid);
            return readJoystickButtons(handle);
        } catch (Throwable ignored) {
            return null;
        } finally {
            if (handle != 0L) {
                try { SDLJoystick.SDL_CloseJoystick(handle); } catch (Throwable ignored) {}
            }
        }
    }

    private static boolean isCurrentGamepad() {
        return currentJoystick >= 0 && deviceIsGamepad && gamepadHandle != 0L;
    }

    private static int sdlButtonIndex(int glfwButton) {
        return switch (glfwButton) {
            case 12 -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_RIGHT;
            case 13 -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_DOWN;
            case 14 -> SDLGamepad.SDL_GAMEPAD_BUTTON_DPAD_LEFT;
            default -> glfwButton;
        };
    }

    public static float[] readJoystickAxes(int joystick) {
        syncSdl();
        return joystickAxes(joystick);
    }

    public static void scan() {
        try {
            syncSdl();
            int bestJid = -1;
            String bestName = null;
            DeviceKind bestKind = DeviceKind.NONE;
            int bestScore = -1;

            IntBuffer ids = SDLJoystick.SDL_GetJoysticks();
            if (ids != null) {
                while (ids.hasRemaining()) {
                    int jid = ids.get();
                    String name = SDLJoystick.SDL_GetJoystickNameForID(jid);
                    if (name == null) name = "Unknown";
                    int axisCount = 0;
                    long probe = 0L;
                    try {
                        probe = SDLJoystick.SDL_OpenJoystick(jid);
                        if (probe != 0L) axisCount = SDLJoystick.SDL_GetNumJoystickAxes(probe);
                    } catch (Throwable ignored) {
                    } finally {
                        if (probe != 0L) {
                            try { SDLJoystick.SDL_CloseJoystick(probe); } catch (Throwable ignored) {}
                        }
                    }
                    if (axisCount < 4) continue;

                    DeviceKind kind = classify(jid, name);
                    int override = Config.CONTROLLER_PROFILE.get();
                    if (override == 1 && kind != DeviceKind.TRANSMITTER) continue;
                    if (override == 2 && kind != DeviceKind.GAMEPAD) continue;

                    int score = scoreDevice(kind, name);
                    if (score > bestScore) {
                        bestScore = score;
                        bestJid = jid;
                        bestName = name;
                        bestKind = kind;
                    }
                }
            }

            if (bestJid >= 0) {
                setupController(bestJid, bestName, bestKind);
                return;
            }

            if (connected) {
                LOGGER.info("Controller disconnected: \"{}\"", controllerName);
            }
            connected = false;
            isRCTransmitter = false;
            deviceKind = DeviceKind.NONE;
            currentJoystick = -1;
            controllerName = "";
            axisCenter = null;
            lastRawAxes = null;
            lastProcessedAxes = null;
            gamepadArmLatch = false;
            prevGamepadArm = false;
            resetArmAxisState();
            closeDevice();
        } catch (Throwable t) {
            LOGGER.debug("Controller scan skipped: {}", t.toString());
        }
    }

    private static DeviceKind classify(int jid, String name) {
        int override = Config.CONTROLLER_PROFILE.get();
        if (override == 1) return DeviceKind.TRANSMITTER;
        if (override == 2) return DeviceKind.GAMEPAD;

        String lower = name.toLowerCase(Locale.ROOT);
        if (looksLikeTransmitter(lower)) return DeviceKind.TRANSMITTER;
        boolean sdlGamepad = false;
        try {
            sdlGamepad = SDLGamepad.SDL_IsGamepad(jid);
        } catch (Throwable ignored) {}
        if (looksLikeGamepad(lower) || sdlGamepad) return DeviceKind.GAMEPAD;
        // Generic 4+ axis joystick: EdgeTX/OpenTX transmitters named "<board> Joystick"
        // and virtual test devices such as vJoy use this path.
        return DeviceKind.TRANSMITTER;
    }

    private static boolean looksLikeTransmitter(String lower) {
        return lower.contains("radiomaster") || lower.contains("boxer") || lower.contains("tx16")
            || lower.contains("tx12") || lower.contains("zorro") || lower.contains("pocket")
            || lower.contains("mt12") || lower.contains("jumper") || lower.contains("t-lite")
            || lower.contains("t pro") || lower.contains("t-pro") || lower.contains("t15")
            || lower.contains("frsky") || lower.contains("taranis") || lower.contains("horus")
            || lower.contains("flysky") || lower.contains("paladin") || lower.contains("nv14")
            || lower.contains("el18") || lower.contains("betafpv") || lower.contains("literadio")
            || lower.contains("edgetx") || lower.contains("opentx") || lower.contains("elrs")
            || lower.contains("transmitter") || lower.contains("radio") || lower.contains("joystick")
            || lower.contains("ethos");
    }

    private static boolean looksLikeGamepad(String lower) {
        return lower.contains("xbox") || lower.contains("xinput") || lower.contains("dualsense")
            || lower.contains("dualshock") || lower.contains("playstation") || lower.contains("ps4")
            || lower.contains("ps5") || lower.contains("nintendo") || lower.contains("switch")
            || lower.contains("gamepad") || lower.contains("8bitdo") || lower.contains("logitech")
            || lower.contains("game controller");
    }

    private static int scoreDevice(DeviceKind kind, String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (kind == DeviceKind.TRANSMITTER) {
            if (looksLikeTransmitter(lower)) return 30;
            return 10;
        }
        if (kind == DeviceKind.GAMEPAD) {
            if (looksLikeGamepad(lower)) return 25;
            return 20;
        }
        return 0;
    }

    private static void setupController(int jid, String name, DeviceKind kind) {
        if (jid == currentJoystick && connected && deviceKind == kind && joystickHandle != 0L) return;
        closeDevice();
        long openedJoystick = 0L;
        long openedGamepad = 0L;
        try {
            openedJoystick = SDLJoystick.SDL_OpenJoystick(jid);
            if (openedJoystick == 0L) return;
            if (kind == DeviceKind.GAMEPAD && SDLGamepad.SDL_IsGamepad(jid)) {
                openedGamepad = SDLGamepad.SDL_OpenGamepad(jid);
            }
        } catch (Throwable t) {
            if (openedJoystick != 0L) {
                try { SDLJoystick.SDL_CloseJoystick(openedJoystick); } catch (Throwable ignored) {}
            }
            LOGGER.debug("Controller open failed: {}", t.toString());
            return;
        }
        joystickHandle = openedJoystick;
        gamepadHandle = openedGamepad;
        deviceIsGamepad = openedGamepad != 0L;
        currentJoystick = jid;
        controllerName = name;
        connected = true;
        deviceKind = kind;
        isRCTransmitter = kind == DeviceKind.TRANSMITTER;
        gamepadArmLatch = false;
        prevGamepadArm = false;
        resetArmAxisState();
        LOGGER.info("Connected to controller: \"{}\" (joystick #{}, profile={})", name, jid, kind);

        if (isRCTransmitter) {
            applyConfiguredAxisMap();
        }
        axisCenter = null;

        int btnCount = SDLJoystick.SDL_GetNumJoystickButtons(joystickHandle);
        if (btnCount >= 2) {
            armButton = 0;
            modeButton = 1;
        } else if (btnCount >= 1) {
            armButton = 0;
            modeButton = -1;
        } else {
            armButton = -1;
            modeButton = -1;
        }
    }

    public static float[] readAxes() {
        if (!connected || currentJoystick < 0) return null;
        if (isRCTransmitter) return readTransmitterAxes();
        return readGamepadAxes();
    }

    private static float[] readTransmitterAxes() {
        if (applyConfiguredAxisMap()) axisCenter = null;

        syncSdl();
        float[] raw = joystickAxes(currentJoystick);
        if (raw == null || raw.length < 4) {
            connected = false;
            deviceKind = DeviceKind.NONE;
            return null;
        }

        float[] values = new float[4];
        lastRawAxes = raw;

        // RC transmitter: throttle rests at bottom (-1 raw), top (+1 raw).
        // Map linearly: bottom -> 0, top -> 1.
        int thrIdx = axisMap[AXIS_THROTTLE];
        float rawThr = thrIdx >= 0 && thrIdx < raw.length ? raw[thrIdx] : -1f;
        if (Config.RC_INVERT_THROTTLE.get()) rawThr = -rawThr;
        float thr01 = thrIdx >= 0 ? Math.max(0f, Math.min(1f, (rawThr + 1f) / 2f)) : 0f;
        values[AXIS_THROTTLE] = applyThrottleMid(thr01, Config.RC_THROTTLE_MID.get().floatValue());

        // Calibrate centers for stick axes (pitch/roll/yaw) on first read.
        if (axisCenter == null) {
            axisCenter = new float[4];
            for (int i = 0; i < 4; i++) {
                if (i == AXIS_THROTTLE) { axisCenter[i] = 0; continue; }
                int idx = axisMap[i];
                axisCenter[i] = idx >= 0 && idx < raw.length ? raw[idx] : 0;
            }
            LOGGER.info("RC TX centers: roll={} pitch={} yaw={} (throttle not centered)",
                String.format("%.3f", axisCenter[AXIS_ROLL]),
                String.format("%.3f", axisCenter[AXIS_PITCH]),
                String.format("%.3f", axisCenter[AXIS_YAW]));
        }

        // Stick axes: center-normalized to [-1, 1].
        for (int i = 0; i < 4; i++) {
            if (i == AXIS_THROTTLE) continue;
            if (axisMap[i] < 0 || axisMap[i] == axisMap[AXIS_THROTTLE]) {
                values[i] = 0f;
                continue;
            }
            float rawVal = axisMap[i] >= 0 && axisMap[i] < raw.length ? raw[axisMap[i]] : 0;
            rawVal = applyInvert(i, rawVal);
            float center = axisCenter[i];
            float centered = rawVal - center;
            float scale = 1f - Math.abs(center);
            if (scale < 0.01f) scale = 0.01f;
            values[i] = shapeAxis(Math.max(-1f, Math.min(1f, centered / scale)));
        }

        lastProcessedAxes = values.clone();
        return values;
    }

    private static float[] readGamepadAxes() {
        syncSdl();
        float lx, ly, rx, ry;
        if (isCurrentGamepad() && readGamepadState()) {
            lx = gamepadAxes[0];
            ly = gamepadAxes[1];
            rx = gamepadAxes[2];
            ry = gamepadAxes[3];
        } else {
            float[] raw = joystickAxes(currentJoystick);
            if (raw == null || raw.length < 4) {
                connected = false;
                deviceKind = DeviceKind.NONE;
                return null;
            }
            lastRawAxes = raw;
            lx = raw[0];
            ly = raw[1];
            rx = raw[2];
            ry = raw[3];
        }

        float[] values = new float[4];
        float thr = applyThrottleMid(Math.max(0f, Math.min(1f, (1f - ly) / 2f)),
            Config.RC_THROTTLE_MID.get().floatValue());
        values[AXIS_THROTTLE] = thr;
        values[AXIS_ROLL] = shapeAxis(rx);
        values[AXIS_PITCH] = shapeAxis(-ry);
        values[AXIS_YAW] = shapeAxis(-lx);
        lastProcessedAxes = values.clone();
        return values;
    }

    private static boolean readGamepadState() {
        if (gamepadHandle == 0L) return false;
        try {
            if (!SDLGamepad.SDL_GamepadConnected(gamepadHandle)) return false;
            syncSdl();
            for (int i = 0; i < gamepadAxes.length; i++) {
                gamepadAxes[i] = normalizeAxis(SDLGamepad.SDL_GetGamepadAxis(gamepadHandle, i));
            }
            for (int i = 0; i < gamepadButtons.length; i++) {
                gamepadButtons[i] = SDLGamepad.SDL_GetGamepadButton(gamepadHandle, sdlButtonIndex(i));
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static float[] getLastProcessedAxes() {
        return lastProcessedAxes;
    }

    private static boolean applyConfiguredAxisMap() {
        int throttle = Config.RC_AXIS_THROTTLE.get();
        int yaw = Config.RC_AXIS_YAW.get();
        int pitch = Config.RC_AXIS_PITCH.get();
        int roll = Config.RC_AXIS_ROLL.get();

        if (throttle == 1 && yaw == 0 && pitch == 3 && roll == 2) {
            throttle = 2;
            yaw = 3;
            pitch = 1;
            roll = 0;
            Config.RC_AXIS_THROTTLE.set(throttle);
            Config.RC_AXIS_YAW.set(yaw);
            Config.RC_AXIS_PITCH.set(pitch);
            Config.RC_AXIS_ROLL.set(roll);
            Config.save();
            LOGGER.info("Migrated old RC axis defaults to AETR order: roll=0 pitch=1 throttle=2 yaw=3");
        }

        boolean changed = axisMap[AXIS_THROTTLE] != throttle || axisMap[AXIS_YAW] != yaw
            || axisMap[AXIS_PITCH] != pitch || axisMap[AXIS_ROLL] != roll;
        axisMap[AXIS_THROTTLE] = throttle;
        axisMap[AXIS_YAW] = yaw;
        axisMap[AXIS_PITCH] = pitch;
        axisMap[AXIS_ROLL] = roll;
        return changed;
    }

    private static float applyInvert(int axis, float value) {
        boolean invert = switch (axis) {
            case AXIS_THROTTLE -> Config.RC_INVERT_THROTTLE.get();
            case AXIS_YAW -> Config.RC_INVERT_YAW.get();
            case AXIS_PITCH -> Config.RC_INVERT_PITCH.get();
            case AXIS_ROLL -> Config.RC_INVERT_ROLL.get();
            default -> false;
        };
        return invert ? -value : value;
    }

    // Two-segment throttle curve: at 50% stick the output is `mid`.
    // 0..0.5 stick -> 0..mid output; 0.5..1 stick -> mid..1 output.
    // mid=0.5 is linear; mid=0.4 gives more precision at idle, raises hover stick position.
    static float applyThrottleMid(float t, float mid) {
        if (t <= 0.5f) return t * mid * 2f;
        return mid + (t - 0.5f) * (1f - mid) * 2f;
    }

    private static float shapeAxis(float value) {
        float deadband = Config.RC_DEADBAND.get().floatValue();
        if (Math.abs(value) < deadband) return 0f;
        float sign = Math.signum(value);
        float normalized = (Math.abs(value) - deadband) / (1f - deadband);
        float expo = Config.RC_EXPO.get().floatValue();
        float shaped = normalized * (1f - expo) + normalized * normalized * normalized * expo;
        return sign * Math.max(0f, Math.min(1f, shaped));
    }

    public static float[] readRawAxes() {
        return lastRawAxes;
    }

    /** Raw vehicle controls: [0] = throttle (-1..1, forward positive), [1] = steering (-1..1, right positive). */
    public static float[] readVehicleInputs() {
        float[] axes = readAxes();
        if (axes == null) return null;
        float throttle = Math.max(-1f, Math.min(1f, axes[AXIS_PITCH]));
        float steer = Math.max(-1f, Math.min(1f, -axes[AXIS_YAW]));
        return new float[]{ throttle, steer };
    }

    public static boolean[] readButtons() {
        if (!connected || currentJoystick < 0) return null;
        syncSdl();
        if (!isRCTransmitter && isCurrentGamepad() && readGamepadState()) {
            boolean a = gamepadButtons[0];
            if (a && !prevGamepadArm) gamepadArmLatch = !gamepadArmLatch;
            prevGamepadArm = a;
            boolean[] state = new boolean[2];
            state[0] = gamepadArmLatch;
            state[1] = gamepadButtons[1];
            return state;
        }

        boolean[] buttons = joystickButtons(currentJoystick);
        if (buttons == null || buttons.length == 0) return null;

        boolean[] state = new boolean[2];
        int btnCount = buttons.length;

        if (armButton >= 0 && armButton < btnCount) {
            state[0] = buttons[armButton];
        }
        if (modeButton >= 0 && modeButton < btnCount) {
            state[1] = buttons[modeButton];
        }
        return state;
    }

    public static boolean isGamepadButtonDown(int button) {
        if (!connected || currentJoystick < 0 || isRCTransmitter) return false;
        syncSdl();
        if (isCurrentGamepad() && readGamepadState()) {
            return button >= 0 && button < gamepadButtons.length && gamepadButtons[button];
        }
        boolean[] b = joystickButtons(currentJoystick);
        return b != null && button >= 0 && button < b.length && b[button];
    }

    public static float getGamepadAxis(int axis) {
        if (!connected || currentJoystick < 0 || isRCTransmitter) return 0f;
        syncSdl();
        if (isCurrentGamepad() && readGamepadState()) {
            return axis >= 0 && axis < gamepadAxes.length ? gamepadAxes[axis] : 0f;
        }
        float[] a = joystickAxes(currentJoystick);
        return a != null && axis >= 0 && axis < a.length ? a[axis] : 0f;
    }

    // RC transmitters expose their arm switch as an AUX axis (rest ~-1, flipped ~+1),
    // not a button. Read the configured arm axis; when unset (-1), auto-detect
    // the first non-gimbal axis the user flips high and persist it.
    public static boolean isArmSwitchOn() {
        if (!connected || !isRCTransmitter) return false;
        float[] raw = lastRawAxes;
        if (raw == null) return false;
        boolean invert = Config.RC_INVERT_ARM.get();
        int cfg = Config.RC_AXIS_ARM.get();
        if (cfg >= 0 && cfg < raw.length) {
            if (armAxisStateIndex != cfg) {
                resetArmAxisState();
                armAxisStateIndex = cfg;
            }
            float rawValue = raw[cfg];
            if (!armAxisFormatKnown) {
                armAxisBipolar = rawValue < -0.2f;
                armAxisFormatKnown = true;
            } else if (rawValue < -0.2f) {
                // Most transmitter switches report -1/+1. Some HID profiles report 0/1.
                armAxisBipolar = true;
            }

            float value = invert ? -rawValue : rawValue;
            if (armAxisBipolar) {
                if (value >= 0.35f) armSwitchOn = true;
                else if (value <= -0.35f) armSwitchOn = false;
            } else {
                if (value >= 0.75f) armSwitchOn = true;
                else if (value <= 0.25f) armSwitchOn = false;
            }
            return armSwitchOn;
        }
        if (cfg < 0) {
            resetArmAxisState();
            for (int i = 0; i < raw.length; i++) {
                if (i == axisMap[AXIS_THROTTLE] || i == axisMap[AXIS_ROLL]
                    || i == axisMap[AXIS_PITCH] || i == axisMap[AXIS_YAW]) continue;
                float v = invert ? -raw[i] : raw[i];
                if (v > 0.5f) {
                    Config.RC_AXIS_ARM.set(i);
                    Config.save();
                    armAxisStateIndex = i;
                    armSwitchOn = true;
                    armAxisFormatKnown = true;
                    armAxisBipolar = raw[i] < -0.2f;
                    LOGGER.info("[RC-ARM] auto-detected arm switch on AUX axis {}", i);
                    return true;
                }
            }
        }
        return false;
    }

    private static void resetArmAxisState() {
        armAxisStateIndex = -1;
        armSwitchOn = false;
        armAxisFormatKnown = false;
        armAxisBipolar = false;
    }

    public static String getControllerName() {
        return controllerName;
    }

    public static boolean isConnected() {
        return connected;
    }

    public static boolean isRCTransmitter() {
        return isRCTransmitter;
    }

    public static boolean isGamepad() {
        return connected && !isRCTransmitter;
    }

    public static DeviceKind getDeviceKind() {
        return deviceKind;
    }

    public static int getCurrentJoystick() {
        return currentJoystick;
    }

    /** Snapshot of every raw button for the controller diagnostic screen. */
    public static boolean[] getRawButtonStates() {
        if (!connected || currentJoystick < 0) return new boolean[0];
        syncSdl();
        if (!isRCTransmitter && isCurrentGamepad() && readGamepadState()) {
            return gamepadButtons.clone();
        }
        boolean[] b = joystickButtons(currentJoystick);
        return b == null ? new boolean[0] : b;
    }

    /** Raw joystick axes refreshed for diagnostics without changing mapping state. */
    public static float[] readRawAxesSnapshot() {
        if (!connected || currentJoystick < 0) return new float[0];
        syncSdl();
        if (!isRCTransmitter && isCurrentGamepad() && readGamepadState()) {
            return gamepadAxes.clone();
        }
        float[] a = joystickAxes(currentJoystick);
        return a == null ? new float[0] : a;
    }
}
