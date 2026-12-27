package org.restor.fpv.combat;

import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Built-in belt-fed weapon for rover and boat combat modules. Ammo is drawn straight from a compatible cargo ammo slot. */
public class ModGunItem extends Item {
    public enum Kind { MG, AGS, SAM, MORTAR }

    private final Kind kind;
    private final Supplier<Item> ammo;
    private final int cooldownTicks;
    private final float damage;
    private final float power;
    private final float speed;
    private final float spread;
    private final boolean freshClick;
    private final float soundPitch;

    public ModGunItem(Item.Properties props, Kind kind, Supplier<Item> ammo, int cooldownTicks,
                      float damage, float power, float speed, float spread,
                      boolean freshClick, float soundPitch) {
        super(props);
        this.kind = kind;
        this.ammo = ammo;
        this.cooldownTicks = cooldownTicks;
        this.damage = damage;
        this.power = power;
        this.speed = speed;
        this.spread = spread;
        this.freshClick = freshClick;
        this.soundPitch = soundPitch;
    }

    public Kind kind() { return kind; }
    public Item ammoItem() { return ammo.get(); }
    public int cooldownTicks() { return cooldownTicks; }
    public float damage() { return damage; }
    public float power() { return power; }
    public float speed() { return speed; }
    public float spread() { return spread; }
    public boolean freshClick() { return freshClick; }
    public float soundPitch() { return soundPitch; }

    public boolean acceptsAmmo(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ammoItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.fpv.gun.caliber",
            Component.translatable(ammoItem().getDescriptionId())).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.gun.damage",
            DropChargeFormat.fmt(damage)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.fpv.gun.rate",
            DropChargeFormat.fmt(20.0f / Math.max(1, cooldownTicks))).withStyle(ChatFormatting.GRAY));
        if (power > 0.0f) {
            tooltip.add(Component.translatable("tooltip.fpv.gun.blast",
                DropChargeFormat.fmt(power)).withStyle(ChatFormatting.GRAY));
        }
        if (kind == Kind.SAM) {
            tooltip.add(Component.translatable("tooltip.fpv.gun.sam").withStyle(ChatFormatting.GOLD));
        } else if (kind == Kind.MORTAR) {
            tooltip.add(Component.translatable("tooltip.fpv.gun.mortar").withStyle(ChatFormatting.GOLD));
        } else if (kind == Kind.AGS) {
            tooltip.add(Component.translatable("tooltip.fpv.gun.ags").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("tooltip.fpv.gun.load").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static final class DropChargeFormat {
        static String fmt(float value) {
            if (Math.abs(value - Math.round(value)) < 0.05f) return Integer.toString(Math.round(value));
            return String.format(java.util.Locale.ROOT, "%.1f", value);
        }
    }
}
