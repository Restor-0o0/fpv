package org.restor.droneage.mining;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SaplingBlock;
import org.restor.droneage.agriculture.CropType;
import org.restor.droneage.component.ModuleType;

/** Right-click drill-tier upgrades and sapling loading for mining workers. */
public final class MiningInteract {
    private MiningInteract() {}

    public static boolean isPickaxe(ItemStack stack) {
        return stack.is(Items.WOODEN_PICKAXE) || stack.is(Items.STONE_PICKAXE)
            || stack.is(Items.IRON_PICKAXE) || stack.is(Items.DIAMOND_PICKAXE)
            || stack.is(Items.NETHERITE_PICKAXE) || stack.is(Items.GOLDEN_PICKAXE);
    }

    public static int tierForPickaxe(ItemStack stack) {
        if (stack.is(Items.DIAMOND_PICKAXE) || stack.is(Items.NETHERITE_PICKAXE)) return 3;
        if (stack.is(Items.IRON_PICKAXE)) return 2;
        if (isPickaxe(stack)) return 1;
        return 0;
    }

    public static boolean isSapling(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem bi
            && bi.getBlock() instanceof SaplingBlock;
    }

    public static boolean canUse(ItemStack held, ModuleType module) {
        if (held == null || held.isEmpty() || module == null) return false;
        if (module == ModuleType.DRILL) return isPickaxe(held);
        return module == ModuleType.LUMBERJACK && isSapling(held);
    }

    public static InteractionResult tryUse(ServerPlayer player, Entity entity, InteractionHand hand,
                                           ItemStack held, ModuleType module) {
        if (!canUse(held, module)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        MineSupply supply = MineSupply.of(entity);
        if (module == ModuleType.DRILL) {
            int tier = tierForPickaxe(held);
            boolean upgraded = supply.upgradeTier(tier);
            player.displayClientMessage(Component.translatable(
                upgraded ? "msg.droneage.mining.tier_upgraded" : "msg.droneage.mining.tier_current",
                Component.translatable(MineMath.tierTranslationKey(supply.getTier()))), true);
            return InteractionResult.SUCCESS;
        }
        String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
        int added = supply.addSaplings(id, held.getCount());
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("msg.droneage.mining.saplings_full"), true);
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) held.shrink(added);
        player.displayClientMessage(Component.translatable("msg.droneage.mining.saplings_added",
            added, supply.getSaplings()), true);
        return InteractionResult.SUCCESS;
    }
}
