package org.restor.droneage.robot;

/** Shared tuning for the robot dog and humanoid units plus headless-tested predicates. */
public final class RobotRules {
    public static final int CARRY_SLOTS = 4;
    public static final float BATTERY_SWAP_THRESHOLD = 0.25f;
    public static final float BATTERY_SWAP_MIN_CHARGE = 0.80f;
    public static final double FOLLOW_STOP = 2.8;
    public static final double FOLLOW_TELEPORT = 32.0;
    public static final double DOG_PICKUP_RADIUS = 2.5;
    public static final double SERVICE_REACH = 4.0;
    public static final double STATION_SCAN_RADIUS = 12.0;
    public static final float HUMAN_REPAIR_AMOUNT = 25f;

    private RobotRules() {}

    public static boolean canSwapBattery(float droneCharge, float packCharge) {
        if (!Float.isFinite(droneCharge) || !Float.isFinite(packCharge)) return false;
        return droneCharge < BATTERY_SWAP_THRESHOLD && packCharge >= BATTERY_SWAP_MIN_CHARGE;
    }

    public static boolean inReach(double dx, double dy, double dz, double reach) {
        if (reach <= 0 || !Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) return false;
        return dx * dx + dy * dy + dz * dz <= reach * reach;
    }

    public static boolean withinFollowStop(double distanceSqr) {
        return distanceSqr <= FOLLOW_STOP * FOLLOW_STOP;
    }

    public static boolean exceedsTeleport(double distanceSqr) {
        return distanceSqr > FOLLOW_TELEPORT * FOLLOW_TELEPORT;
    }

    public static String handLabel(int slot) {
        return slot == 0 ? "msg.droneage.humanoid.hand_right"
            : slot == 1 ? "msg.droneage.humanoid.hand_left"
            : "msg.droneage.humanoid.cargo";
    }
}
