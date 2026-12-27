package org.restor.fpv.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.fpv.Fpv;
import org.restor.fpv.combat.ModGunItem;

// Client -> server: LMB fire request for a built-in FPV weapon held by the player.
public record ModGunFirePacket(boolean fresh) implements CustomPacketPayload {
    public static final Type<ModGunFirePacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Fpv.MODID, "mod_gun_fire"));

    public static final StreamCodec<FriendlyByteBuf, ModGunFirePacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> buf.writeBoolean(pkt.fresh),
        buf -> new ModGunFirePacket(buf.readBoolean())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(ModGunFirePacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof ModGunItem gun)) return;
            if (gun.freshClick() && !pkt.fresh()) return;
            gun.tryPlayerShot((ServerLevel) player.level(), player, pkt.fresh());
        });
    }
}
