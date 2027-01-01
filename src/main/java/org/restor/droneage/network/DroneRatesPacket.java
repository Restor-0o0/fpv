package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.DroneEntity;

// Sets one per-drone rate multiplier (axis: 0 = pitch, 1 = roll, 2 = yaw).
public record DroneRatesPacket(int droneId, int axis, float value) implements CustomPacketPayload {
    public static final Type<DroneRatesPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "drone_rates"));

    public static final StreamCodec<FriendlyByteBuf, DroneRatesPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.droneId);
            buf.writeByte(pkt.axis);
            buf.writeFloat(pkt.value);
        },
        buf -> new DroneRatesPacket(buf.readInt(), buf.readByte(), buf.readFloat())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(DroneRatesPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                Entity entity = player.level().getEntity(pkt.droneId());
                if (entity instanceof DroneEntity drone
                    && (drone.hasPassenger(player) || drone.isRemotePilot(player))) {
                    drone.setRateMultiplier(pkt.axis(), pkt.value());
                }
            }
        });
    }
}
