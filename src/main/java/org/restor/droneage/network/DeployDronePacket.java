package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.entity.BoatCarrier;
import org.restor.droneage.entity.FpvDroneCarrier;
import org.restor.droneage.entity.LargePlaneCarrier;
import org.restor.droneage.entity.RoverCarrier;
import org.restor.droneage.entity.SmallPlaneCarrier;

public record DeployDronePacket(int entityId) implements CustomPacketPayload {
    public static final Type<DeployDronePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "deploy_drone"));
    public static final StreamCodec<FriendlyByteBuf, DeployDronePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeInt(pkt.entityId),
        buf -> new DeployDronePacket(buf.readInt()));
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    public static void handle(DeployDronePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Entity entity = player.level().getEntity(pkt.entityId());
            if (entity instanceof FpvDroneCarrier c && c.canDeployCraft(player)) {
                if (c.hasFpvDrone()) { c.deployFpvDrone(player); return; }
            }
            if (entity instanceof SmallPlaneCarrier c && c.canDeployCraft(player)) {
                if (c.hasSmallPlane()) { c.deploySmallPlane(player); return; }
            }
            if (entity instanceof LargePlaneCarrier c && c.canDeployCraft(player)) {
                if (c.hasLargePlane()) { c.deployLargePlane(player); return; }
            }
            if (entity instanceof RoverCarrier c && c.canDeployCraft(player)) {
                if (c.hasRover()) { c.deployRover(player); return; }
            }
            if (entity instanceof BoatCarrier c && c.canDeployCraft(player)) {
                if (c.hasBoat()) { c.deployBoat(player); return; }
            }
        });
    }
}
