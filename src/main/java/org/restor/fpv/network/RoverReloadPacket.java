package org.restor.fpv.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.fpv.Fpv;
import org.restor.fpv.entity.RoverEntity;

public record RoverReloadPacket(int roverId) implements CustomPacketPayload {
    public static final Type<RoverReloadPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Fpv.MODID, "rover_reload"));
    public static final StreamCodec<FriendlyByteBuf, RoverReloadPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.roverId),
        buf -> new RoverReloadPacket(buf.readInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(RoverReloadPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                rover.reloadCombatWeapon(player);
            } else if (player.level().getEntity(pkt.roverId()) instanceof RoverEntity rover
                && rover.isRemotePilot(player)) {
                rover.reloadCombatWeapon(player);
            } else if (player.level().getEntity(pkt.roverId()) instanceof org.restor.fpv.entity.DroneBoatEntity boat
                && boat.isRemotePilot(player)) {
                boat.reloadCombatWeapon(player);
            }
        });
    }
}
