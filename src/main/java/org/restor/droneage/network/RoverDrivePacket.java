package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.DroneBoatEntity;

/** Remote driving input for a transmitter-controlled water drone. */
public record RoverDrivePacket(int entityId, float throttle, float steer) implements CustomPacketPayload {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("droneage-remote");
    private static long lastDriveLog;
    public static final Type<RoverDrivePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_drive"));

    public static final StreamCodec<FriendlyByteBuf, RoverDrivePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.entityId);
            buf.writeFloat(pkt.throttle);
            buf.writeFloat(pkt.steer);
        },
        buf -> new RoverDrivePacket(buf.readInt(), buf.readFloat(), buf.readFloat())
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverDrivePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity e = player.level().getEntity(pkt.entityId());
            if (e instanceof DroneBoatEntity boat && boat.isRemotePilot(player)) {
                boat.setRemoteDrive(pkt.throttle(), pkt.steer());
            } else if (e instanceof org.restor.droneage.entity.RoverEntity rover && rover.isRemotePilot(player)) {
                rover.setRemoteDrive(pkt.throttle(), pkt.steer());
                if (Math.abs(pkt.throttle()) > 0.05f || Math.abs(pkt.steer()) > 0.05f) {
                    long now = System.currentTimeMillis();
                    if (now - lastDriveLog > 1000L) {
                        lastDriveLog = now;
                        LOG.info("[FPV-REMOTE] rover drive packet t={} s={} camera={} auto={} speed={}",
                            pkt.throttle(), pkt.steer(),
                            player.getCamera() == null ? "null" : player.getCamera().getType().toString(),
                            rover.getAutoMode(), rover.getSpeed());
                    }
                }
            }
        });
    }
}
