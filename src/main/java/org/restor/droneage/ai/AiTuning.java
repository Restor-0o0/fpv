package org.restor.droneage.ai;

/** Central thresholds for the Phase 6 AI layer. */
public final class AiTuning {
    public static final float LOW_BATTERY = 0.20f;
    public static final float EMERGENCY_BATTERY = 0.03f;
    public static final float CHARGED_AGAIN = 0.60f;
    public static final int CHARGER_SCAN_RADIUS = 16;
    public static final int CHARGER_SCAN_PERIOD = 40;
    public static final int WORK_CLAIM_TTL = 200;
    public static final double SWARM_MIN_DISTANCE = 2.0;
    public static final double SWARM_STRENGTH = 0.35;

    private AiTuning() {}
}
