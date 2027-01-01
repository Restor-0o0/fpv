package org.restor.droneage.component;

/**
 * Cross-platform modules that can be mounted on more than one kind of craft. The individual
 * effects are consumed by the entity/role code; this class only keeps the shared numbers in
 * one place so every platform agrees on them.
 */
public final class SharedModules {
    public static final float RELAY_RANGE_MULTIPLIER = 1.6f;
    public static final float EW_RADIUS = 18.0f;
    public static final float EW_MAX_STRENGTH = 0.65f;
    public static final int LIQUID_TANK_CAPACITY = 4_000;
    public static final float DRILL_SPEED_MULTIPLIER = 1.0f;
    public static final float MANIPULATOR_REACH = 4.0f;

    private SharedModules() {}

    public static boolean isShared(ModuleType type) {
        if (type == null) return false;
        return switch (type) {
            case STORAGE, TARGETING, SIGNAL_RELAY, EW_JAMMER, LIQUID_TANK, DRILL, MANIPULATOR,
                 LUMBERJACK, AQUATIC_COLLECTOR, ORE_SCANNER -> true;
            default -> false;
        };
    }

    /** Whether this module belongs on a wheeled/tracked/boat platform. */
    public static boolean fitsGroundPlatform(ModuleType type) {
        if (type == null) return false;
        return switch (type) {
            case STORAGE, TARGETING, SIGNAL_RELAY, EW_JAMMER, LIQUID_TANK, DRILL, MANIPULATOR, PAYLOAD_BAY, WARHEAD,
                 SPRAYER, SEEDER, HARVESTER, WEEDER, LUMBERJACK, AQUATIC_COLLECTOR,
                 ORE_SCANNER -> true;
            default -> false;
        };
    }

    public static float radioRangeMultiplier(ModuleType type) {
        return type == ModuleType.SIGNAL_RELAY ? RELAY_RANGE_MULTIPLIER : 1.0f;
    }
}
