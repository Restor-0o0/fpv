package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.PlaneEntity;

public record PlaneTargetStreamPacket(int planeId, boolean active, double x, double y,
                                       double z) implements CustomPacketPayload {
    public static final Type<PlaneTargetStreamPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "plane_target_stream"));

    public static final StreamCodec<FriendlyByteBuf, PlaneTargetStreamPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.planeId);
            buf.writeBoolean(pkt.active);
            buf.writeDouble(pkt.x);
            buf.writeDouble(pkt.y);
            buf.writeDouble(pkt.z);
        },
        buf -> new PlaneTargetStreamPacket(buf.readInt(), buf.readBoolean(), buf.readDouble(), buf.readDouble(),
            buf.readDouble())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(PlaneTargetStreamPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity e = player.level().getEntity(pkt.planeId());
            if (e instanceof PlaneEntity plane && plane.hasPassenger(player)) {
                if (!pkt.active()) {
                    plane.setTargetStreaming(null);
                    return;
                }
                if (!Double.isFinite(pkt.x()) || !Double.isFinite(pkt.y()) || !Double.isFinite(pkt.z())) return;
                Vec3 center = new Vec3(pkt.x(), pkt.y(), pkt.z());
                if (center.distanceToSqr(plane.position()) <= 1024.0 * 1024.0) {
                    plane.setTargetStreaming(center);
                }
            }
        });
    }
}
