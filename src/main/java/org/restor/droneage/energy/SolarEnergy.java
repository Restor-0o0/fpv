package org.restor.droneage.energy;

/** Day/sky/weather maths for solar panels, kept pure so the balance is easy to test. */
public final class SolarEnergy {
    public static final int PULSE_TICKS = 20;
    public static final int CLEAR_PULSE = 24;
    public static final int RAIN_PULSE = 6;

    private SolarEnergy() {}

    /** Energy generated per one-second pulse. Generates nothing at night or without sky access. */
    public static int generation(boolean day, boolean skyVisible, boolean raining) {
        if (!day || !skyVisible) return 0;
        return raining ? RAIN_PULSE : CLEAR_PULSE;
    }

    /** Charging stations and docks double their charge rate while they burn buffered energy. */
    public static float boostMultiplier(boolean powered) {
        return powered ? 2.0f : 1.0f;
    }
}
