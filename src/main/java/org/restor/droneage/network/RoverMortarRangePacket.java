package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.DroneBoatEntity;
import org.restor.droneage.entity.RoverEntity;
import org.restor.droneage.entity.RoverUnit;

public record RoverMortarRangePacket(int roverId, int deltaMeters) implements CustomPacketPayload {
    public static final Type<RoverMortarRangePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_mortar_range"));
    public static final StreamCodec<FriendlyByteBuf, RoverMortarRangePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.roverId);
            buf.writeInt(pkt.deltaMeters);
        },
        buf -> new RoverMortarRangePacket(buf.readInt(), buf.readInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverMortarRangePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            RoverUnit unit = null;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                unit = rover;
            } else if (player.getVehicle() instanceof DroneBoatEntity boat && boat.getId() == pkt.roverId()) {
                unit = boat;
            } else if (player.level().getEntity(pkt.roverId()) instanceof RoverEntity rover
                && rover.isRemotePilot(player)) {
                unit = rover;
            } else if (player.level().getEntity(pkt.roverId()) instanceof DroneBoatEntity boat
                && boat.isRemotePilot(player)) {
                unit = boat;
            }
            if (unit == null || !unit.hasMortarModule()) return;
            unit.setMortarRange(unit.getMortarRange() + pkt.deltaMeters());
            player.displayClientMessage(net.minecraft.network.chat.Component.literal(
                String.format("MORTAR RANGE: %.1f ch (%.0f m)",
                    unit.getMortarRange() / 16f, (float) unit.getMortarRange())), true);
        });
    }
}
