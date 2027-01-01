package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.RoverEntity;
import org.restor.droneage.entity.RoverUnit;

public record RoverMinePacket(int roverId) implements CustomPacketPayload {
    public static final Type<RoverMinePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_mine"));
    public static final StreamCodec<FriendlyByteBuf, RoverMinePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.roverId),
        buf -> new RoverMinePacket(buf.readInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(RoverMinePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverUnit rover
                && rover instanceof net.minecraft.world.entity.Entity craft
                && craft.getId() == pkt.roverId()) {
                rover.dropMine(player);
            } else if (player.level().getEntity(pkt.roverId()) instanceof RoverUnit rover
                && rover.isRemotePilot(player)) {
                rover.dropMine(player);
            }
        });
    }
}
