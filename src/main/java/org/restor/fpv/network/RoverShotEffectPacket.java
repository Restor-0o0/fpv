package org.restor.fpv.network;

import net.minecraft.network.FriendlyByteBuf;
import org.restor.fpv.compat.StreamCodec;
import org.restor.fpv.compat.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.restor.fpv.compat.IPayloadContext;
import org.restor.fpv.Fpv;

/** Server -> client: replay a rover shot with the weapon mod's own client-side muzzle/tracer effects. */
public record RoverShotEffectPacket(ItemStack weapon,
                                    double mx, double my, double mz,
                                    double dx, double dy, double dz,
                                    double tx, double ty, double tz,
                                    boolean hitBlock, int hitDir, float damage) implements CustomPacketPayload {
    public static final Type<RoverShotEffectPacket> TYPE =
        new Type<>(new ResourceLocation(Fpv.MODID, "rover_shot_effect"));

    public static final StreamCodec<FriendlyByteBuf, RoverShotEffectPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeItem(pkt.weapon);
            buf.writeDouble(pkt.mx); buf.writeDouble(pkt.my); buf.writeDouble(pkt.mz);
            buf.writeDouble(pkt.dx); buf.writeDouble(pkt.dy); buf.writeDouble(pkt.dz);
            buf.writeDouble(pkt.tx); buf.writeDouble(pkt.ty); buf.writeDouble(pkt.tz);
            buf.writeBoolean(pkt.hitBlock);
            buf.writeVarInt(pkt.hitDir);
            buf.writeFloat(pkt.damage);
        },
        buf -> new RoverShotEffectPacket(buf.readItem(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readDouble(), buf.readDouble(), buf.readDouble(),
            buf.readBoolean(), buf.readVarInt(), buf.readFloat())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(RoverShotEffectPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> org.restor.fpv.client.RoverNativeEffects.play(pkt));
    }
}
