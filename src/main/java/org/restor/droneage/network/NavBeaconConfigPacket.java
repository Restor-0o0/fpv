package org.restor.droneage.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.block.entity.NavBeaconBlockEntity;

/** Client -> server rename/toggle for a navigation beacon. */
public record NavBeaconConfigPacket(BlockPos pos, String label, boolean active) implements CustomPacketPayload {
    public static final Type<NavBeaconConfigPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "nav_beacon_config"));

    public static final StreamCodec<FriendlyByteBuf, NavBeaconConfigPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeBlockPos(pkt.pos);
            buf.writeUtf(pkt.label, NavBeaconBlockEntity.MAX_LABEL);
            buf.writeBoolean(pkt.active);
        },
        buf -> new NavBeaconConfigPacket(buf.readBlockPos(),
            buf.readUtf(NavBeaconBlockEntity.MAX_LABEL), buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(NavBeaconConfigPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            BlockPos pos = pkt.pos();
            if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64) return;
            if (player.level().getBlockEntity(pos) instanceof NavBeaconBlockEntity be) {
                be.setLabel(pkt.label());
                be.setActive(pkt.active());
            }
        });
    }
}
