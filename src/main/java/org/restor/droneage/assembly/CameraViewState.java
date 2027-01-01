package org.restor.droneage.assembly;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Client-side recording camera presets. Only the local client changes this; the static
 * default stays FPV on a dedicated server.
 */
public final class CameraViewState {
    public enum View {
        FPV("fpv", false),
        SIDE_RIGHT("side_right", false),
        SIDE_LEFT("side_left", false),
        WING_LEFT("wing_left", true),
        WING_RIGHT("wing_right", true),
        CHASE("chase", false);

        public final String key;
        public final boolean planeOnly;

        View(String key, boolean planeOnly) {
            this.key = key;
            this.planeOnly = planeOnly;
        }
    }

    private static View current = View.FPV;

    private CameraViewState() {}

    public static View get() {
        return current;
    }

    public static boolean isExternal() {
        return current != View.FPV;
    }

    public static void reset() {
        current = View.FPV;
    }

    public static View cycleRover() {
        current = current == View.CHASE ? View.FPV : View.CHASE;
        return current;
    }

    public static View cycle(boolean plane) {
        View[] order = plane
            ? new View[]{View.FPV, View.WING_LEFT, View.WING_RIGHT, View.CHASE}
            : new View[]{View.FPV, View.SIDE_RIGHT, View.SIDE_LEFT, View.CHASE};
        int idx = 0;
        for (int i = 0; i < order.length; i++) if (order[i] == current) { idx = i; break; }
        current = order[(idx + 1) % order.length];
        return current;
    }

    /**
     * Local camera offset in model/world block units: +X right, +Y up, +Z forward.
     * span is the aircraft's visual span in blocks and height its hitbox height.
     */
    public static double[] localOffset(View view, boolean plane, double span, double height) {
        return switch (view) {
            case SIDE_RIGHT -> new double[]{span * 0.30, height * 0.04, 0.0};
            case SIDE_LEFT -> new double[]{-span * 0.30, height * 0.04, 0.0};
            case WING_LEFT -> new double[]{-span * 0.32, -span * 0.055, span * 0.02};
            case WING_RIGHT -> new double[]{span * 0.32, -span * 0.055, span * 0.02};
            case CHASE -> new double[]{0.0, span * 0.42, -span * 1.35};
            default -> new double[]{0.0, 0.0, 0.0};
        };
    }

    public static double[] rotateOffset(double[] off, float yawDeg, float pitchDeg, float rollDeg) {
        Quaternionf q = new Quaternionf()
            .rotateY((float) Math.toRadians(-yawDeg))
            .rotateX((float) Math.toRadians(pitchDeg))
            .rotateZ((float) Math.toRadians(rollDeg));
        Vector3f v = q.transform(new Vector3f((float) off[0], (float) off[1], (float) off[2]));
        return new double[]{v.x, v.y, v.z};
    }
}
