package org.restor.droneage.mining;

/** Pure drilling / quarry limits. Tier 1 = stone, 2 = iron, 3 = diamond. */
public final class MineMath {
    public static final int MIN_TIER = 1;
    public static final int MAX_TIER = 3;
    public static final int[] DEPTH_STEPS = {2, 4, 6, 8};

    private MineMath() {}

    public static float maxHardness(int tier) {
        return switch (Math.max(MIN_TIER, Math.min(MAX_TIER, tier))) {
            case 1 -> 1.5f;
            case 2 -> 3.5f;
            default -> 6.0f;
        };
    }

    public static boolean canDrill(int tier, float hardness) {
        return hardness >= 0f && hardness <= maxHardness(tier);
    }

    public static int clampTier(int tier) {
        return Math.max(MIN_TIER, Math.min(MAX_TIER, tier));
    }

    public static int clampDepth(int depth) {
        return Math.max(2, Math.min(8, depth));
    }

    public static int nextDepth(int depth) {
        for (int step : DEPTH_STEPS) if (step > depth) return step;
        return DEPTH_STEPS[0];
    }

    public static String tierTranslationKey(int tier) {
        return "msg.droneage.mining.tier." + clampTier(tier);
    }
}
