package org.restor.fpv.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.restor.fpv.block.PartsPiles;
import org.restor.fpv.rules.Explosive;

/** Heavy rocket ammunition for rover and boat rocket pods. */
public class AssaultRocketItem extends Item {
    public AssaultRocketItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return PartsPiles.placeOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.fpv.assault_rocket.impact",
            DropChargeItem.fmt(Explosive.ASSAULT_ROCKET.param(Explosive.Stat.IMPACT_DAMAGE).f())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.assault_rocket.blast",
            DropChargeItem.fmt(Explosive.ASSAULT_ROCKET.param(Explosive.Stat.POWER).f())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.assault_rocket.terrain",
            Explosive.ASSAULT_ROCKET.param(Explosive.Stat.BLOCKS).i()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.assault_rocket.load").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("tooltip.fpv.mini_rocket.fire").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.component_place"));
    }
}
