package org.restor.droneage.warhead;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class WarheadItem extends Item {
    private final WarheadType type;

    public WarheadItem(WarheadType type) {
        super(new Item.Properties().stacksTo(16));
        this.type = type;
    }

    public WarheadType getType() { return type; }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        return org.restor.droneage.block.PartsPiles.placeOn(ctx);
    }

    public static WarheadType typeOf(ItemStack stack) {
        return stack.getItem() instanceof WarheadItem w ? w.type : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.droneage.warhead.power", String.format("%.1f", type.power()))
            .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.ordnance.terrain", String.format("%.1f", type.blockPower()))
            .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.ordnance.mob", String.format("%.1f", type.mobDamageMul()))
            .withStyle(net.minecraft.ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.warhead.mass", String.format("%.1f", type.mass()))
            .withStyle(net.minecraft.ChatFormatting.GRAY));
        if (type.submunitions() > 0) {
            tooltip.add(Component.translatable("tooltip.droneage.warhead.cluster", type.submunitions())
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
        if (type.incendiary()) {
            tooltip.add(Component.translatable("tooltip.droneage.warhead.incendiary")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
        if (type.penetration() > 1.5f) {
            tooltip.add(Component.translatable("tooltip.droneage.warhead.shaped")
                .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.droneage.warhead.mount")
            .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.warhead.carriers", carriers())
            .withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.component_place"));
    }

    private static final String[][] CARRIERS = {
        {"2.5", "entity.droneage.kamikaze_drone"},
        {"3.0", "entity.droneage.plane_interceptor"},
        {"4.0", "entity.droneage.plane_kamikaze"},
        {"8.0", "entity.droneage.plane_longrange"},
        {"16.0", "entity.droneage.plane_loiter"},
    };

    private Component carriers() {
        MutableComponent list = Component.empty();
        boolean first = true;
        for (String[] entry : CARRIERS) {
            if (type.mass() > Float.parseFloat(entry[0])) continue;
            if (!first) list.append(", ");
            list.append(Component.translatable(entry[1]));
            first = false;
        }
        if (first) return Component.translatable("tooltip.droneage.warhead.carriers.none");
        return list;
    }
}
