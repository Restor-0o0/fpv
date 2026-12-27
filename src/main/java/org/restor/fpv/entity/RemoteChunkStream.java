package org.restor.fpv.entity;

import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.HashSet;
import java.util.Set;

/** Streams chunks around a remote-controlled craft's camera to the pilot's client. */
public final class RemoteChunkStream {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fpv-chunk");
    private static final int MAX_PENDING_TICKETS = 6;
    private final Set<Long> streamed = new HashSet<>();
    private final Set<Long> tickets = new HashSet<>();
    private long lastCenter = Long.MIN_VALUE;

    public void update(ServerLevel sl, ServerPlayer pilot, ChunkPos center, int radius, int baseBudget) {
        int r = Mth.clamp(radius, 0, 12);
        if (r == 0) { clear(sl); return; }
        // Vanilla keeps re-centering the client's chunk cache on the pilot's body; while the
        // camera is on the craft the cache must stay centred on the craft.
        long centerKey = center.pack();
        if (centerKey != lastCenter) {
            pilot.connection.send(new ClientboundSetChunkCacheCenterPacket(center.x(), center.z()));
            lastCenter = centerKey;
        }
        int budget = baseBudget;
        float mspt = org.restor.fpv.ServerTickMonitor.msptTenths() / 10f;
        // Sending a burst of full chunk packets stalls the integrated server and the client;
        // keep the stream smooth and back off further when the server is already overloaded.
        if (mspt > 45f) budget = Math.max(1, baseBudget / 2);
        else if (mspt > 30f) budget = Math.max(2, baseBudget - 1);
        int sent = 0;
        ring:
        for (int d = 0; d <= r; d++) {
            for (int dx = -d; dx <= d; dx++) {
                for (int dz = -d; dz <= d; dz++) {
                    if (d > 0 && Math.abs(dx) != d && Math.abs(dz) != d) continue;
                    if (sent >= budget) break ring;
                    int cx = center.x() + dx;
                    int cz = center.z() + dz;
                    long key = ChunkPos.pack(cx, cz);
                    if (streamed.contains(key)) continue;
                    LevelChunk chunk = sl.getChunkSource().getChunkNow(cx, cz);
                    if (chunk != null) {
                        pilot.connection.send(new ClientboundLevelChunkWithLightPacket(chunk, sl.getLightEngine(), null, null));
                        streamed.add(key);
                        sent++;
                        if (tickets.remove(key)) removeTicket(sl, key);
                    } else if (tickets.size() < MAX_PENDING_TICKETS && tickets.add(key)) {
                        addTicket(sl, key);
                    }
                }
            }
        }
        int forget = r + 2;
        streamed.removeIf(k -> chunkDist(k, center) > forget);
        tickets.removeIf(k -> {
            if (chunkDist(k, center) > forget) { removeTicket(sl, k); return true; }
            return false;
        });
        if (sl.getGameTime() % 20 == 0) {
            int loaded = 0;
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (sl.getChunkSource().getChunkNow(center.x() + dx, center.z() + dz) != null) loaded++;
                }
            }
            LOG.info("[FPV-CHUNK] stream center=({},{}) r={} sent={} streamed={} pending={} loaded9x9={} pilotPos=({},{},{})",
                center.x(), center.z(), r, sent, streamed.size(), tickets.size(), loaded,
                String.format(java.util.Locale.ROOT, "%.1f", pilot.getX()),
                String.format(java.util.Locale.ROOT, "%.1f", pilot.getY()),
                String.format(java.util.Locale.ROOT, "%.1f", pilot.getZ()));
        }
    }

    public void clear(ServerLevel sl) {
        for (long k : tickets) removeTicket(sl, k);
        tickets.clear();
        streamed.clear();
        lastCenter = Long.MIN_VALUE;
    }

    private static int chunkDist(long key, ChunkPos center) {
        return Math.max(Math.abs(ChunkPos.getX(key) - center.x()), Math.abs(ChunkPos.getZ(key) - center.z()));
    }
    private static void addTicket(ServerLevel sl, long key) {
        ChunkPos cp = new ChunkPos(ChunkPos.getX(key), ChunkPos.getZ(key));
        sl.getChunkSource().addTicketWithRadius(TicketType.FORCED, cp, 1);
    }
    private static void removeTicket(ServerLevel sl, long key) {
        ChunkPos cp = new ChunkPos(ChunkPos.getX(key), ChunkPos.getZ(key));
        sl.getChunkSource().removeTicketWithRadius(TicketType.FORCED, cp, 1);
    }
}
