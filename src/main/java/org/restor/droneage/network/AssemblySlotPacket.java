package org.restor.droneage.network;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.restor.droneage.DroneAge;
import org.restor.droneage.assembly.AssemblyStationMenu;

/**
 * Creative-mode assembly slot picker: installs one compatible component (or clears the
 * slot when {@code itemId} is -1) and lets the server re-check compatibility.
 */
public record AssemblySlotPacket(int menuId, int slotIndex, int itemId) implements CustomPacketPayload {
    public static final Type<AssemblySlotPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(DroneAge.MODID, "assembly_slot"));

    public static final StreamCodec<FriendlyByteBuf, AssemblySlotPacket> STREAM_CODEC = StreamCodec.of(
        (buf, pkt) -> {
            buf.writeInt(pkt.menuId);
            buf.writeInt(pkt.slotIndex);
            buf.writeInt(pkt.itemId);
        },
        buf -> new AssemblySlotPacket(buf.readInt(), buf.readInt(), buf.readInt())
    );

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static void handle(AssemblySlotPacket pkt, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player) || !player.isCreative()) return;
            if (!(player.containerMenu instanceof AssemblyStationMenu menu)
                || menu.containerId != pkt.menuId() || !menu.stillValid(player)) return;
            ItemStack stack = ItemStack.EMPTY;
            if (pkt.itemId() >= 0) {
                Item item = BuiltInRegistries.ITEM.byId(pkt.itemId());
                if (item == null) return;
                stack = new ItemStack(item);
            }
            menu.creativeSetSlot(pkt.slotIndex(), stack);
        });
    }
}
