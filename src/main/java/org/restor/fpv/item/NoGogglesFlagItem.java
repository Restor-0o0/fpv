package org.restor.fpv.item;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Creative-only flag: allows FPV and remote camera swapping without wearing goggles. */
public class NoGogglesFlagItem extends Item {
    public NoGogglesFlagItem(Properties props) { super(props); }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("tooltip.fpv.no_goggles_flag").withStyle(ChatFormatting.GOLD));
    }
}
