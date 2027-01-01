package org.restor.droneage.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.restor.droneage.agriculture.FieldRegistry;
import org.restor.droneage.mining.QuarryRegistry;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Per-dimension leases on field/quarry markers so two workers do not pick the same site. */
public final class WorkClaims {
    private static final Map<ResourceKey<Level>, ClaimTable<BlockPos>> FIELD = new HashMap<>();
    private static final Map<ResourceKey<Level>, ClaimTable<BlockPos>> SITE = new HashMap<>();

    private WorkClaims() {}

    private static ClaimTable<BlockPos> table(Map<ResourceKey<Level>, ClaimTable<BlockPos>> all, Level level,
                                              boolean create) {
        ResourceKey<Level> dim = level.dimension();
        ClaimTable<BlockPos> t = all.get(dim);
        if (t == null && create) {
            t = new ClaimTable<>();
            all.put(dim, t);
        }
        return t;
    }

    public static boolean claimField(Level level, BlockPos pos, UUID owner) {
        if (level == null || level.isClientSide || pos == null || owner == null) return false;
        return table(FIELD, level, true).claim(owner, pos.immutable(), level.getGameTime(), AiTuning.WORK_CLAIM_TTL);
    }

    public static boolean fieldAvailable(Level level, BlockPos pos, UUID owner) {
        if (level == null || level.isClientSide || pos == null) return false;
        ClaimTable<BlockPos> t = table(FIELD, level, false);
        return t == null || t.available(pos, owner, level.getGameTime());
    }

    public static FieldRegistry.Field nearestField(Level level, BlockPos from, double maxDistance, UUID owner) {
        FieldRegistry.Field best = null;
        double bestD = Double.MAX_VALUE;
        for (FieldRegistry.Field f : FieldRegistry.list(level)) {
            if (!fieldAvailable(level, f.pos(), owner)) continue;
            double d = f.pos().distSqr(from);
            if (d <= maxDistance * maxDistance && d < bestD) {
                bestD = d;
                best = f;
            }
        }
        return best;
    }

    public static void releaseField(Level level, UUID owner) {
        if (level == null || level.isClientSide || owner == null) return;
        ClaimTable<BlockPos> t = table(FIELD, level, false);
        if (t != null) t.release(owner, level.getGameTime());
    }

    public static boolean claimSite(Level level, BlockPos pos, UUID owner) {
        if (level == null || level.isClientSide || pos == null || owner == null) return false;
        return table(SITE, level, true).claim(owner, pos.immutable(), level.getGameTime(), AiTuning.WORK_CLAIM_TTL);
    }

    public static boolean siteAvailable(Level level, BlockPos pos, UUID owner) {
        if (level == null || level.isClientSide || pos == null) return false;
        ClaimTable<BlockPos> t = table(SITE, level, false);
        return t == null || t.available(pos, owner, level.getGameTime());
    }

    public static QuarryRegistry.Site nearestSite(Level level, BlockPos from, double maxDistance, UUID owner) {
        QuarryRegistry.Site best = null;
        double bestD = Double.MAX_VALUE;
        for (QuarryRegistry.Site s : QuarryRegistry.list(level)) {
            if (!siteAvailable(level, s.pos(), owner)) continue;
            double d = s.pos().distSqr(from);
            if (d <= maxDistance * maxDistance && d < bestD) {
                bestD = d;
                best = s;
            }
        }
        return best;
    }

    public static void releaseSite(Level level, UUID owner) {
        if (level == null || level.isClientSide || owner == null) return;
        ClaimTable<BlockPos> t = table(SITE, level, false);
        if (t != null) t.release(owner, level.getGameTime());
    }

    public static void clearAll() {
        FIELD.clear();
        SITE.clear();
    }
}
