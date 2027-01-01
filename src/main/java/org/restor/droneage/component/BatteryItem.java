package org.restor.droneage.component;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.restor.droneage.item.BatteryCharge;

import java.util.List;

// Battery component: capacity drives flight time, weight drives hover throttle.
public class BatteryItem extends ComponentItem {
    public BatteryItem(ComponentStats stats) {
        super(stats);
    }

    public int getCells() {
        return getStats().batteryCells();
    }

    public int getCapacity() {
        return getStats().batteryCapacity();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.droneage.battery.charge",
            Math.round(Math.max(0f, BatteryCharge.get(stack)) * 100f)));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return BatteryCharge.get(stack) < 0.999f;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Math.max(0f, BatteryCharge.get(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        float charge = Math.max(0f, BatteryCharge.get(stack));
        if (charge < 0.25f) return 0xCC5544;
        if (charge < 0.6f) return 0xFFB733;
        return 0x66CC66;
    }
}
