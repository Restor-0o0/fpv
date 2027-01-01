package org.restor.droneage.api;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Public, stable entry points for add-on packs. Datapack tags let mods add crops, ores and
 * containers without touching DroneAge code; use these constants instead of raw strings.
 */
public final class DroneAgeApi {
    public static final String MODID = "droneage";

    public static final TagKey<Block> CROPS = blockTag("crops");
    public static final TagKey<Block> HARVESTABLE = blockTag("harvestable");
    public static final TagKey<Block> ORES = blockTag("ores");
    public static final TagKey<Block> CONTAINERS = blockTag("containers");
    public static final TagKey<Block> STATIONS = blockTag("stations");
    public static final TagKey<Item> BATTERIES = itemTag("batteries");
    public static final TagKey<Item> SEEDS = itemTag("seeds");

    private DroneAgeApi() {}

    public static TagKey<Block> blockTag(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(MODID, path));
    }

    public static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MODID, path));
    }
}
