package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.CarriedCargoEntity;
import org.restor.droneage.entity.CargoCarry;

/** Client actions on a carried cargo container: 0 = drop, 1 = open its inventory. */
public record CargoCarryPacket(int entityId, int action) implements CustomPacketPayload {
    public static final int ACTION_DROP = 0;
    public static final int ACTION_OPEN = 1;
    public static final int ACTION_PLACE = 2;
    public static final Type<CargoCarryPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "cargo_carry"));

    public static final StreamCodec<FriendlyByteBuf, CargoCarryPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.entityId);
            buf.writeVarInt(pkt.action);
        },
        buf -> new CargoCarryPacket(buf.readInt(), buf.readVarInt())
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(CargoCarryPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity e = player.level().getEntity(pkt.entityId());
            if (!(e instanceof CarriedCargoEntity cargo)) return;
            if (pkt.action == ACTION_DROP) {
                if (cargo.getVehicle() == player) CargoCarry.drop(player, cargo);
            } else if (pkt.action == ACTION_OPEN) {
                if (cargo.getVehicle() == player) cargo.openContainer(player);
            } else if (pkt.action == ACTION_PLACE) {
                if (cargo.getVehicle() == player) CargoCarry.placeBlock(player, cargo);
            }
        });
    }
}
