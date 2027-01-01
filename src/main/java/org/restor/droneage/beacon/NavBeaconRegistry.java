package org.restor.droneage.beacon;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loaded navigation beacons per dimension. Block entities register on load and unregister when
 * removed, so dispatchers and delivery logic only ever see beacons in loaded chunks.
 */
public final class NavBeaconRegistry {
    public record Beacon(BlockPos pos, String label, boolean active) {}

    private static final Map<ResourceKey<Level>, Map<BlockPos, Beacon>> BY_LEVEL = new HashMap<>();

    private NavBeaconRegistry() {}

    public static synchronized void register(Level level, BlockPos pos, String label, boolean active) {
        if (level == null || level.isClientSide) return;
        BlockPos key = pos.immutable();
        BY_LEVEL.computeIfAbsent(level.dimension(), k -> new HashMap<>())
            .put(key, new Beacon(key, sanitize(label), active));
    }

    public static synchronized void unregister(Level level, BlockPos pos) {
        if (level == null || level.isClientSide) return;
        Map<BlockPos, Beacon> map = BY_LEVEL.get(level.dimension());
        if (map == null) return;
        map.remove(pos);
        if (map.isEmpty()) BY_LEVEL.remove(level.dimension());
    }

    public static synchronized List<Beacon> list(Level level) {
        if (level == null) return List.of();
        Map<BlockPos, Beacon> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return List.of();
        List<Beacon> out = new ArrayList<>(map.values());
        out.sort(Comparator.comparing(b -> b.label() + b.pos().toShortString()));
        return List.copyOf(out);
    }

    public static synchronized List<Beacon> near(Level level, BlockPos center, double radius) {
        if (level == null || center == null || radius <= 0) return List.of();
        Map<BlockPos, Beacon> map = BY_LEVEL.get(level.dimension());
        if (map == null || map.isEmpty()) return List.of();
        double r2 = radius * radius;
        List<Beacon> out = new ArrayList<>();
        for (Beacon beacon : map.values()) {
            if (beacon.pos().distSqr(center) <= r2) out.add(beacon);
        }
        out.sort(Comparator.comparing(b -> b.label() + b.pos().toShortString()));
        return List.copyOf(out);
    }

    public static String sanitize(String label) {
        if (label == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < label.length() && sb.length() < 32; i++) {
            char c = label.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') c = ' ';
            else if (c < 32 || c == 127) continue;
            sb.append(c);
        }
        return sb.toString().trim();
    }

    public static synchronized void clearDimension(ResourceKey<Level> dimension) {
        if (dimension != null) BY_LEVEL.remove(dimension);
    }

    /** Test hook: forget all loaded beacons. */
    public static synchronized void clearAll() {
        BY_LEVEL.clear();
    }
}
