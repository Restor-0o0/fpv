package org.restor.fpv.combat;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Built-in belt-fed weapon: usable by a player on foot and mountable in rover/boat combat modules. */
public class ModGunItem extends Item {
    public enum Kind { MG, AGS, SAM, MORTAR }
    private static final Map<UUID, Long> LAST_FIRE = new ConcurrentHashMap<>();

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

    public boolean fire(ServerLevel level, Entity owner, Vec3 origin, Vec3 dir) {
        Vec3 nd = dir.lengthSqr() > 1.0e-6 ? dir.normalize() : new Vec3(0, 0, 1);
        if (kind == Kind.MG) {
            org.restor.fpv.entity.BulletEntity bullet =
                new org.restor.fpv.entity.BulletEntity(level, origin.x, origin.y, origin.z);
            bullet.setOwner(owner);
            bullet.setDamage(damage);
            bullet.shoot(nd.x, nd.y, nd.z, speed, spread);
            level.addFreshEntity(bullet);
        } else {
            org.restor.fpv.entity.WeaponShellEntity shell =
                new org.restor.fpv.entity.WeaponShellEntity(level, origin.x, origin.y, origin.z,
                    owner, kind, damage, power);
            if (kind == Kind.MORTAR) {
                Vec3 flat = new Vec3(nd.x, 0.0, nd.z);
                if (flat.lengthSqr() < 1.0e-4) flat = new Vec3(0, 0, 1);
                flat = flat.normalize().scale(1.55);
                shell.setDeltaMovement(flat.x, 0.58 + Math.max(0.0, nd.y) * 0.9, flat.z);
            } else {
                shell.shoot(nd.x, nd.y, nd.z, speed, spread);
            }
            level.addFreshEntity(shell);
        }
        level.playSound(null, origin.x, origin.y, origin.z, org.restor.fpv.sound.ModSounds.DART.get(),
            net.minecraft.sounds.SoundSource.PLAYERS, 1.1f, soundPitch);
        return true;
    }

    private boolean consumePlayerAmmo(Player player) {
        if (player.getAbilities().instabuild || org.restor.fpv.rules.ServerRule.INFINITE_AMMO.on()) return true;
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!acceptsAmmo(stack)) continue;
            stack.shrink(1);
            inv.setChanged();
            return true;
        }
        return false;
    }

    private boolean tryPlayerShot(Level level, Player player, boolean notify) {
        long now = level.getGameTime();
        Long last = LAST_FIRE.get(player.getUUID());
        if (last != null && now - last < Math.max(1, cooldownTicks)) return true;
        if (!consumePlayerAmmo(player)) {
            if (notify) {
                player.displayClientMessage(Component.translatable("msg.fpv.gun_no_ammo",
                Component.translatable(ammoItem().getDescriptionId())), true);
            }
            return false;
        }
        LAST_FIRE.put(player.getUUID(), now);
        Vec3 dir = player.getLookAngle();
        Vec3 origin = player.getEyePosition().add(dir.scale(0.35));
        fire((ServerLevel) level, player, origin, dir);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (freshClick) {
            if (level.isClientSide) return InteractionResultHolder.sidedSuccess(held, true);
            return tryPlayerShot(level, player, true)
                ? InteractionResultHolder.success(held) : InteractionResultHolder.fail(held);
        }
        player.startUsingItem(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(held);
        if (!tryPlayerShot(level, player, true)) {
            player.stopUsingItem();
            return InteractionResultHolder.fail(held);
        }
        return InteractionResultHolder.consume(held);
    }

    @Override
    public int getUseDuration(ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        return freshClick ? 0 : 72000;
    }

    @Override
    public void onUseTick(Level level, net.minecraft.world.entity.LivingEntity entity, ItemStack stack, int remaining) {
        if (freshClick || level.isClientSide || !(entity instanceof Player player)) return;
        if (!tryPlayerShot(level, player, false)) player.stopUsingItem();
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
        tooltip.add(Component.translatable("tooltip.fpv.gun.hand").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static final class DropChargeFormat {
        static String fmt(float value) {
            if (Math.abs(value - Math.round(value)) < 0.05f) return Integer.toString(Math.round(value));
            return String.format(java.util.Locale.ROOT, "%.1f", value);
        }
    }
}
