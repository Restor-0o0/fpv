package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.RoverEntity;

public record RoverCargoPacket(int roverId) implements CustomPacketPayload {
    public static final Type<RoverCargoPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_cargo"));

    public static final StreamCodec<FriendlyByteBuf, RoverCargoPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.roverId),
        buf -> new RoverCargoPacket(buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverCargoPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                rover.openCargoMenu(player);
            }
        });
    }
}
