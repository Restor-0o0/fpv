package org.restor.droneage.mining;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.TreeMap;

/** Counts ore-like blocks in a small volume around a point. */
public final class OreScanner {
    private OreScanner() {}

    public static Map<String, Integer> scan(Level level, BlockPos center, int radius, int depth) {
        Map<String, Integer> counts = new TreeMap<>();
        if (level == null || center == null) return counts;
        int r = Math.max(1, Math.min(16, radius));
        int d = Math.max(1, Math.min(16, depth));
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -d; dy <= 2; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                    if (isOre(path)) counts.merge(path, 1, Integer::sum);
                }
            }
        }
        return counts;
    }

    public static boolean isOre(String path) {
        return path.contains("_ore") || path.equals("ancient_debris");
    }
}
