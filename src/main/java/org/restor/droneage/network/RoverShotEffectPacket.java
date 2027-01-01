package org.restor.droneage.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;

/** Server -> client: replay a rover shot with the weapon mod's own client-side muzzle/tracer effects. */
public record RoverShotEffectPacket(ItemStack weapon,
                                    double mx, double my, double mz,
                                    double dx, double dy, double dz,
                                    double tx, double ty, double tz,
                                    boolean hitBlock, int hitDir, float damage) implements CustomPacketPayload {
    public static final Type<RoverShotEffectPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "rover_shot_effect"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RoverShotEffectPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, pkt.weapon);
            buf.writeDouble(pkt.mx); buf.writeDouble(pkt.my); buf.writeDouble(pkt.mz);
            buf.writeDouble(pkt.dx); buf.writeDouble(pkt.dy); buf.writeDouble(pkt.dz);
            buf.writeDouble(pkt.tx); buf.writeDouble(pkt.ty); buf.writeDouble(pkt.tz);
            buf.writeBoolean(pkt.hitBlock);
            buf.writeVarInt(pkt.hitDir);
            buf.writeFloat(pkt.damage);
        },
        buf -> new RoverShotEffectPacket(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readBoolean(), buf.readVarInt(), buf.readFloat())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverShotEffectPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> org.restor.droneage.client.RoverNativeEffects.play(pkt));
    }
}
