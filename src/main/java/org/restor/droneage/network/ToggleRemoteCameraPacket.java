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

/** Swaps a remote pilot between the drone FPV camera and their own player camera. */
public record ToggleRemoteCameraPacket(int entityId) implements CustomPacketPayload {
    public static final Type<ToggleRemoteCameraPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "toggle_remote_camera"));

    public static final StreamCodec<FriendlyByteBuf, ToggleRemoteCameraPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.entityId),
        buf -> new ToggleRemoteCameraPacket(buf.readInt())
    );

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(ToggleRemoteCameraPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity e = player.level().getEntity(pkt.entityId());
            if (e instanceof DroneEntity drone && drone.isRemotePilot(player)) {
                drone.toggleRemoteCamera(player);
            } else if (e instanceof org.restor.droneage.entity.RoverEntity rover && rover.isRemotePilot(player)) {
                rover.toggleRemoteCamera(player);
            } else if (e instanceof org.restor.droneage.entity.DroneBoatEntity boat && boat.isRemotePilot(player)) {
                boat.toggleRemoteCamera(player);
            }
        });
    }
}
