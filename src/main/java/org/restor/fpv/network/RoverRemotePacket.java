package org.restor.fpv.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.fpv.Fpv;
import org.restor.fpv.entity.RoverEntity;

public record RoverRemotePacket(int roverId, boolean freshClick) implements CustomPacketPayload {
    public static final Type<RoverRemotePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Fpv.MODID, "rover_remote"));

    public static final StreamCodec<FriendlyByteBuf, RoverRemotePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.roverId);
            buf.writeBoolean(pkt.freshClick);
        },
        buf -> new RoverRemotePacket(buf.readInt(), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverRemotePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                rover.onRoverUseKey(player, pkt.freshClick());
            }
        });
    }
}
