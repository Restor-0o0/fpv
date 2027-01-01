package org.restor.droneage.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.block.entity.DispatchTerminalBlockEntity;

import java.util.UUID;

/** Client -> server order from the dispatcher terminal: hold or resume one craft. */
public record DispatchCommandPacket(BlockPos pos, UUID target, int action) implements CustomPacketPayload {
    public static final int HOLD = 0;
    public static final int RESUME = 1;

    public static final Type<DispatchCommandPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "dispatch_command"));

    public static final StreamCodec<FriendlyByteBuf, DispatchCommandPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeBlockPos(pkt.pos);
            buf.writeUUID(pkt.target);
            buf.writeByte(pkt.action);
        },
        buf -> new DispatchCommandPacket(buf.readBlockPos(), buf.readUUID(), buf.readUnsignedByte())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(DispatchCommandPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            BlockPos pos = pkt.pos();
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
            if (pkt.action() != HOLD && pkt.action() != RESUME) return;
            if (player.level().getBlockEntity(pos) instanceof DispatchTerminalBlockEntity be) {
                be.applyCommand(player, pkt.target(), pkt.action() == HOLD);
            }
        });
    }
}
