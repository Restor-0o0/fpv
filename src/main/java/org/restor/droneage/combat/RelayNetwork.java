package org.restor.droneage.combat;

/** Pure relay-chain range maths. A relay module already gives 1.6x on the carrying craft. */
public final class RelayNetwork {
    public static final double RELAY_LINK_BONUS = 0.15;
    public static final int MAX_RELAYS = 4;

    private RelayNetwork() {}

    public static double chainMultiplier(int relayCount) {
        int n = Math.max(0, Math.min(MAX_RELAYS, relayCount));
        return 1.0 + RELAY_LINK_BONUS * n;
    }

    public static double effectiveRange(double baseRange, int relayCount) {
        if (!Double.isFinite(baseRange) || baseRange <= 0) return 0;
        return baseRange * chainMultiplier(relayCount);
    }
}
