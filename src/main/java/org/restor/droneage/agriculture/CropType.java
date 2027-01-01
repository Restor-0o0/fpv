package org.restor.droneage.agriculture;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Vanilla crops the seeder understands. Other mods can extend via datapack tags later. */
public enum CropType {
    WHEAT(Items.WHEAT_SEEDS, Blocks.WHEAT),
    CARROT(Items.CARROT, Blocks.CARROTS),
    POTATO(Items.POTATO, Blocks.POTATOES),
    BEETROOT(Items.BEETROOT_SEEDS, Blocks.BEETROOTS);

    private final Item seed;
    private final net.minecraft.world.level.block.Block crop;

    CropType(Item seed, net.minecraft.world.level.block.Block crop) {
        this.seed = seed;
        this.crop = crop;
    }

    public Item seedItem() {
        return seed;
    }

    public BlockState defaultState() {
        return crop.defaultBlockState();
    }

    public static CropType bySeed(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        for (CropType type : values()) {
            if (stack.is(type.seed)) return type;
        }
        return null;
    }

    public static CropType bySeedItemId(String itemId) {
        if (itemId == null || itemId.isEmpty()) return null;
        for (CropType type : values()) {
            if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(type.seed).toString().equals(itemId)) {
                return type;
            }
        }
        return null;
    }

    public static String idOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return "";
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
