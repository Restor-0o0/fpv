package org.restor.fpv.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Creative-only flag: allows FPV and remote camera swapping without wearing goggles. */
public class NoGogglesFlagItem extends Item {
    public NoGogglesFlagItem(Properties props) { super(props); }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.fpv.no_goggles_flag").withStyle(ChatFormatting.GOLD));
    }
}
