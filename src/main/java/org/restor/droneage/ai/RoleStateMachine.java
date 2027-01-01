package org.restor.droneage.ai;

/** Deterministic priority ordering for the common role states, kept pure for tests. */
public final class RoleStateMachine {
    private RoleStateMachine() {}

    public static DroneState decide(DroneState intended, float battery, boolean hasCargo,
                                    boolean targetAvailable, boolean stuck, boolean linkOk) {
        if (battery <= AiTuning.EMERGENCY_BATTERY) return DroneState.EMERGENCY_LAND;
        if (!linkOk) return DroneState.LOST_LINK;
        if (battery <= AiTuning.LOW_BATTERY) return DroneState.RETURN_BASE;
        if (stuck) return DroneState.STUCK_RECOVERY;
        if (!targetAvailable) return DroneState.IDLE;
        if (intended == null) return hasCargo ? DroneState.HAUL : DroneState.IDLE;
        return intended;
    }
}
