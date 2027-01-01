package org.restor.droneage.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.restor.droneage.block.PartsPiles;
import org.restor.droneage.warhead.WarheadType;

import java.util.List;

public class DropChargeItem extends Item {
    public DropChargeItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return PartsPiles.placeOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        WarheadType blast = WarheadType.DROP;
        tooltip.add(Component.translatable("tooltip.droneage.warhead.power", fmt(blast.power()))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.ordnance.terrain", fmt(blast.blockPower()))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.ordnance.mob", fmt(blast.mobDamageMul()))
            .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.drop_charge.load").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.droneage.ordnance.unload").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.droneage.drop_charge.fuze").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.component_place"));
    }

    static String fmt(float v) {
        String out = String.format(java.util.Locale.ROOT, "%.2f", v);
        while (out.endsWith("0")) out = out.substring(0, out.length() - 1);
        return out.endsWith(".") ? out.substring(0, out.length() - 1) : out;
    }
}
