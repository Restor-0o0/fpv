package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.DroneBoatEntity;
import org.restor.droneage.entity.RoverEntity;
import org.restor.droneage.entity.RoverUnit;

/** Toggles the mortar module between high-angle arc mode and direct-fire cannon mode. */
public record RoverMortarModePacket(int roverId) implements CustomPacketPayload {
    public static final Type<RoverMortarModePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_mortar_mode"));
    public static final StreamCodec<FriendlyByteBuf, RoverMortarModePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.roverId),
        buf -> new RoverMortarModePacket(buf.readInt()));

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverMortarModePacket pkt, IPayloadContext context) {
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
            boolean cannon = !unit.hasMortarCannonMode();
            unit.setMortarCannonMode(cannon);
            player.displayClientMessage(Component.translatable(
                cannon ? "msg.droneage.mortar_mode_cannon" : "msg.droneage.mortar_mode_arc"), true);
        });
    }
}
