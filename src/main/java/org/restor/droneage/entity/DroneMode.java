package org.restor.droneage.entity;

/** Autonomous behaviour a firmware-equipped drone is currently flying. */
public enum DroneMode {
    OFF,
    FOLLOW,
    PATROL,
    GUARD_PLAYER,
    GUARD_AREA,
    // Phase 2: shuttle cargo between a pickup and a drop-off container.
    DELIVER,
    // Phase 3: work the nearest marked field with an agricultural module.
    FARM,
    // Phase 4: work the nearest quarry marker with a mining/forestry/aquatic/scanner module.
    MINE,
    LUMBER,
    AQUATIC,
    SCAN;

    public String translationKey() {
        return "msg.droneage.mode." + name().toLowerCase();
    }

    public boolean isAutonomous() { return this != OFF; }

    /** Ownerless task modes: the craft works a fixed marker/route without needing its owner online. */
    public boolean isWorkMode() {
        return this == DELIVER || this == FARM || this == MINE || this == LUMBER
            || this == AQUATIC || this == SCAN;
    }

    /** Modes that hold a fixed spot instead of trailing the owner. */
    public boolean isAnchored() { return this == PATROL || this == GUARD_AREA; }

    public boolean engagesHostiles() { return this == GUARD_PLAYER || this == GUARD_AREA; }

    public static DroneMode byOrdinal(int i) {
        DroneMode[] v = values();
        return i >= 0 && i < v.length ? v[i] : OFF;
    }
}
