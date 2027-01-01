package org.restor.droneage.agriculture;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.restor.droneage.component.ModuleType;

/** Right-click refill of agricultural water tanks and seed hoppers. */
public final class FarmInteract {
    private FarmInteract() {}

    public static boolean canSupply(ItemStack held, ModuleType module) {
        if (held == null || held.isEmpty() || module == null) return false;
        if (module == ModuleType.SPRAYER && held.is(Items.WATER_BUCKET)) return true;
        return module == ModuleType.SEEDER && CropType.bySeed(held) != null;
    }

    public static InteractionResult trySupply(ServerPlayer player, Entity entity, InteractionHand hand,
                                              ItemStack held, ModuleType module) {
        if (!canSupply(held, module)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        FarmSupply supply = FarmSupply.of(entity);
        if (module == ModuleType.SPRAYER) {
            int added = supply.addWater(1000);
            if (added <= 0) {
                player.displayClientMessage(Component.translatable("msg.droneage.farm.water_full"), true);
                return InteractionResult.SUCCESS;
            }
            if (!player.getAbilities().instabuild) {
                ItemStack replacement = new ItemStack(Items.BUCKET);
                if (held.getCount() == 1) player.setItemInHand(hand, replacement);
                else {
                    held.shrink(1);
                    if (!player.getInventory().add(replacement)) player.drop(replacement, false);
                }
            }
            player.displayClientMessage(Component.translatable("msg.droneage.farm.water_added", added,
                supply.getWater()), true);
            return InteractionResult.SUCCESS;
        }
        CropType type = CropType.bySeed(held);
        if (type == null) return InteractionResult.PASS;
        String id = CropType.idOf(held);
        int added = supply.addSeeds(id, held.getCount());
        if (added <= 0) {
            player.displayClientMessage(Component.translatable("msg.droneage.farm.seeds_full"), true);
            return InteractionResult.SUCCESS;
        }
        if (!player.getAbilities().instabuild) held.shrink(added);
        player.displayClientMessage(Component.translatable("msg.droneage.farm.seeds_added", added,
            supply.getSeeds()), true);
        return InteractionResult.SUCCESS;
    }
}
