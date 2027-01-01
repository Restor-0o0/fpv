package org.restor.droneage.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.restor.droneage.mining.OreScanner;

import java.util.List;
import java.util.Map;

/** Handheld ore scanner: right-click a block to count ores in a 17x17x11 volume around it. */
public class OreScannerItem extends Item {
    public OreScannerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        Map<String, Integer> counts = OreScanner.scan(ctx.getLevel(), ctx.getClickedPos(), 8, 8);
        if (counts.isEmpty()) {
            player.displayClientMessage(Component.translatable("msg.droneage.ore_scanner.none"), false);
            return InteractionResult.CONSUME;
        }
        StringBuilder body = new StringBuilder();
        int total = 0;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            total += e.getValue();
            if (body.length() > 0) body.append(", ");
            body.append(e.getKey()).append(" x").append(e.getValue());
        }
        player.displayClientMessage(Component.translatable("msg.droneage.ore_scanner.result", total, body),
            false);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.droneage.ore_scanner").withStyle(ChatFormatting.GRAY));
    }
}
