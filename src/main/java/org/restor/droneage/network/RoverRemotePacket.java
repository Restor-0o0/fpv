package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.RoverEntity;

public record RoverRemotePacket(int roverId, boolean freshClick, Vec3 muzzleLocal, boolean secondary) implements CustomPacketPayload {
    public static final Type<RoverRemotePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_remote"));

    public static final StreamCodec<FriendlyByteBuf, RoverRemotePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.roverId);
            buf.writeBoolean(pkt.freshClick);
            buf.writeBoolean(pkt.secondary);
            buf.writeBoolean(pkt.muzzleLocal != null);
            if (pkt.muzzleLocal != null) {
                buf.writeDouble(pkt.muzzleLocal.x);
                buf.writeDouble(pkt.muzzleLocal.y);
                buf.writeDouble(pkt.muzzleLocal.z);
            }
        },
        buf -> {
            int id = buf.readInt();
            boolean fresh = buf.readBoolean();
            boolean secondary = buf.readBoolean();
            Vec3 muzzle = buf.readBoolean() ? new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()) : null;
            return new RoverRemotePacket(id, fresh, muzzle, secondary);
        }
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverRemotePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            if (player.getVehicle() instanceof RoverEntity rover && rover.getId() == pkt.roverId()) {
                rover.onRoverUseKey(player, pkt.freshClick(), pkt.muzzleLocal(), pkt.secondary());
            } else if (player.level().getEntity(pkt.roverId()) instanceof RoverEntity rover
                && rover.isRemotePilot(player)) {
                rover.onRoverUseKey(player, pkt.freshClick(), pkt.muzzleLocal(), pkt.secondary());
            } else if (player.level().getEntity(pkt.roverId()) instanceof org.restor.droneage.entity.DroneBoatEntity boat
                && boat.isRemotePilot(player)) {
                boat.fireCombatWeapon(player, pkt.freshClick(), pkt.muzzleLocal(), pkt.secondary());
            }
        });
    }
}
