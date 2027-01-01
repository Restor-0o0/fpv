package org.restor.droneage.ai;

/** Common role states shared by every autonomous craft/robot brain. */
public enum DroneState {
    IDLE,
    DOCK_CHARGE,
    TRAVEL,
    SCAN,
    WORK,
    HAUL,
    RETURN_BASE,
    LOW_BATTERY,
    LOST_LINK,
    STUCK_RECOVERY,
    EMERGENCY_LAND;

    public String translationKey() {
        return "msg.droneage.state." + name().toLowerCase();
    }
}
