package org.restor.droneage.automation;

/** Pure deployment/scheduler limits used by the server config and tests. */
public final class FleetLimits {
    public static final int DEFAULT_MAX_ROBOTS = 8;
    public static final int HARD_MAX_ROBOTS = 64;
    public static final int HARD_MAX_WORKERS = 32;

    private FleetLimits() {}

    public static boolean canDeployRobot(int existingOwned, int limit) {
        int cap = Math.max(1, Math.min(HARD_MAX_ROBOTS, limit));
        return existingOwned >= 0 && existingOwned < cap;
    }

    public static int clampLimit(int limit, int hardMax) {
        return Math.max(1, Math.min(Math.max(1, hardMax), limit));
    }
}
