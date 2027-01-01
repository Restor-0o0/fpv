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

public record RoverSwitchGunPacket(int roverId) implements CustomPacketPayload {
    public static final Type<RoverSwitchGunPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_switch_gun"));
    public static final StreamCodec<FriendlyByteBuf, RoverSwitchGunPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.roverId),
        buf -> new RoverSwitchGunPacket(buf.readInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(RoverSwitchGunPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                rover.switchActiveGun(player);
            } else if (player.level().getEntity(pkt.roverId()) instanceof RoverEntity rover
                && rover.isRemotePilot(player)) {
                rover.switchActiveGun(player);
            } else if (player.level().getEntity(pkt.roverId()) instanceof DroneBoatEntity boat
                && boat.isRemotePilot(player)) {
                boat.switchActiveGun(player);
            } else if (player.getVehicle() instanceof RoverUnit unit
                && unit instanceof net.minecraft.world.entity.Entity e
                && e.getId() == pkt.roverId()) {
                unit.switchActiveGun(player);
            }
        });
    }
}
