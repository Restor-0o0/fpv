package org.restor.droneage.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

/**
 * Keeps the chunks around a remotely controlled craft loaded and ticking with the same
 * radius as a player ticket. A single region ticket moves with the craft, so the world
 * keeps simulating around it even when the pilot's body is far away (camera on player).
 */
public final class CraftChunkLoader {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-chunk");
    private long center = Long.MIN_VALUE;
    private int radius = -1;

    public void update(ServerLevel level, ChunkPos pos) {
        int r = playerRadius(level);
        if (radius == r && center != Long.MIN_VALUE
            && Math.abs(pos.x - ChunkPos.getX(center)) <= 3
            && Math.abs(pos.z - ChunkPos.getZ(center)) <= 3) return;
        release(level);
        level.getChunkSource().addRegionTicket(TicketType.FORCED, pos, r, pos);
        center = pos.toLong();
        radius = r;
        LOG.info("[FPV-CHUNK] loader ticket center=({},{}) r={} sim={}", pos.x, pos.z, r,
            level.getServer() != null ? level.getServer().getPlayerList().getSimulationDistance() : -1);
    }

    public void release(ServerLevel level) {
        if (center != Long.MIN_VALUE && radius >= 0) {
            ChunkPos cp = new ChunkPos(ChunkPos.getX(center), ChunkPos.getZ(center));
            LOG.info("[FPV-CHUNK] loader release center=({},{}) r={}", cp.x, cp.z, radius);
            level.getChunkSource().removeRegionTicket(TicketType.FORCED, cp, radius, cp);
        }
        center = Long.MIN_VALUE;
        radius = -1;
    }

    public int radius() { return Math.max(radius, 0); }

    /** Ticket radius that reproduces the vanilla player ticket level for this server. */
    public static int playerRadius(ServerLevel level) {
        int sim = 8;
        if (level.getServer() != null) {
            sim = level.getServer().getPlayerList().getSimulationDistance();
        }
        sim = Math.max(0, Math.min(sim, 6));
        // Player ticket level = ENTITY_TICKING - simulationDistance; for FORCED
        // tickets addTicketWithRadius(type, pos, r) uses level = FULL - r.
        return 2 + sim;
    }
}
