package org.restor.droneage.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.CargoCarry;

/** Client asks the server to pick up a container block with a block entity snapshot. */
public record PickupBlockCargoPacket(BlockPos pos) implements CustomPacketPayload {
    public static final Type<PickupBlockCargoPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "pickup_block_cargo"));
    public static final StreamCodec<FriendlyByteBuf, PickupBlockCargoPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeBlockPos(pkt.pos),
        buf -> new PickupBlockCargoPacket(buf.readBlockPos())
    );
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(PickupBlockCargoPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (!(player.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
            CargoCarry.takeBlockContainer(player, sl, pkt.pos());
        });
    }
}
