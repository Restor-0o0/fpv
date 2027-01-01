package org.restor.droneage.combat;

/** Pure mortar aiming helpers used by the laser designator and its tests. */
public final class ArtilleryMath {
    public static final double MIN_RANGE = 8.0;
    public static final double MAX_RANGE = 400.0;

    private ArtilleryMath() {}

    public static double horizontalRange(double dx, double dz) {
        return Math.hypot(dx, dz);
    }

    public static float bearingDegrees(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static boolean inRange(double range) {
        return Double.isFinite(range) && range >= MIN_RANGE && range <= MAX_RANGE;
    }

    public static double targetingRadius(double range) {
        return Math.max(0, range);
    }
}
