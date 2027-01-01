package org.restor.droneage.mining;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.restor.droneage.agriculture.FarmMath;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loaded quarry/work-site markers per dimension. */
public final class QuarryRegistry {
    public record Site(BlockPos pos, int radius, int depth) {}

    private static final Map<ResourceKey<Level>, Map<BlockPos, Site>> BY_LEVEL = new HashMap<>();

    private QuarryRegistry() {}

    public static synchronized void register(Level level, BlockPos pos, int radius, int depth) {
        if (level == null || level.isClientSide) return;
        BlockPos key = pos.immutable();
        BY_LEVEL.computeIfAbsent(level.dimension(), k -> new HashMap<>())
            .put(key, new Site(key, FarmMath.clampRadius(radius), MineMath.clampDepth(depth)));
    }

    public static synchronized void unregister(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) return;
        Map<BlockPos, Site> map = BY_LEVEL.get(level.dimension());
        if (map == null) return;
        map.remove(pos);
        if (map.isEmpty()) BY_LEVEL.remove(level.dimension());
    }

    public static synchronized List<Site> list(Level level) {
        if (level == null) return List.of();
        Map<BlockPos, Site> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return List.of();
        return List.copyOf(new ArrayList<>(map.values()));
    }

    public static synchronized Site nearest(Level level, BlockPos from, double maxDistance) {
        if (level == null || from == null || maxDistance <= 0) return null;
        Map<BlockPos, Site> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return null;
        double maxSqr = maxDistance * maxDistance;
        Site best = null;
        double bestSqr = Double.MAX_VALUE;
        for (Site site : map.values()) {
            double d = site.pos().distSqr(from);
            if (d <= maxSqr && d < bestSqr) {
                bestSqr = d;
                best = site;
            }
        }
        return best;
    }

    public static synchronized void clearAll() {
        BY_LEVEL.clear();
    }
}
