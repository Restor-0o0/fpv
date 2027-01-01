package org.restor.droneage.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loaded field markers per dimension; agricultural workers pick the nearest one. */
public final class FieldRegistry {
    public record Field(BlockPos pos, int radius) {}

    private static final Map<ResourceKey<Level>, Map<BlockPos, Field>> BY_LEVEL = new HashMap<>();

    private FieldRegistry() {}

    public static synchronized void register(Level level, BlockPos pos, int radius) {
        if (level == null || level.isClientSide) return;
        BlockPos key = pos.immutable();
        BY_LEVEL.computeIfAbsent(level.dimension(), k -> new HashMap<>())
            .put(key, new Field(key, FarmMath.clampRadius(radius)));
    }

    public static synchronized void unregister(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) return;
        Map<BlockPos, Field> map = BY_LEVEL.get(level.dimension());
        if (map == null) return;
        map.remove(pos);
        if (map.isEmpty()) BY_LEVEL.remove(level.dimension());
    }

    public static synchronized List<Field> list(Level level) {
        if (level == null) return List.of();
        Map<BlockPos, Field> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return List.of();
        return List.copyOf(new ArrayList<>(map.values()));
    }

    public static synchronized Field nearest(Level level, BlockPos from, double maxDistance) {
        if (level == null || from == null || maxDistance <= 0) return null;
        Map<BlockPos, Field> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return null;
        double maxSqr = maxDistance * maxDistance;
        Field best = null;
        double bestSqr = Double.MAX_VALUE;
        for (Field field : map.values()) {
            double d = field.pos().distSqr(from);
            if (d <= maxSqr && d < bestSqr) {
                bestSqr = d;
                best = field;
            }
        }
        return best;
    }

    public static synchronized void clearAll() {
        BY_LEVEL.clear();
    }
}
