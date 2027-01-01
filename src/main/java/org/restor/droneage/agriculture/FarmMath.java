package org.restor.droneage.agriculture;

/** Pure geometry helpers shared by field markers, workers and tests. */
public final class FarmMath {
    public static final int MIN_RADIUS = 4;
    public static final int MAX_RADIUS = 24;
    public static final int[] RADIUS_STEPS = {4, 8, 12, 16, 24};

    private FarmMath() {}

    public static int clampRadius(int radius) {
        return Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, radius));
    }

    public static int nextRadius(int radius) {
        for (int step : RADIUS_STEPS) if (step > radius) return step;
        return RADIUS_STEPS[0];
    }

    public static boolean inRadius(int dx, int dz, int radius) {
        int r = clampRadius(radius);
        return dx * dx + dz * dz <= r * r;
    }

    public static int sideLength(int radius) {
        int r = clampRadius(radius);
        return 2 * r + 1;
    }
}
