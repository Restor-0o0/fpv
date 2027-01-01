package org.restor.droneage.mining;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.agriculture.FarmMath;
import org.restor.droneage.component.ModuleType;
import org.restor.droneage.entity.DroneMode;

/** Mining, logging and underwater collection site operations. */
public final class MiningOperations {
    private MiningOperations() {}

    public static boolean compatible(DroneMode mode, ModuleType module) {
        if (mode == null || module == null) return false;
        return switch (mode) {
            case MINE -> module == ModuleType.DRILL;
            case LUMBER -> module == ModuleType.LUMBERJACK;
            case AQUATIC -> module == ModuleType.AQUATIC_COLLECTOR;
            case SCAN -> module == ModuleType.ORE_SCANNER;
            default -> false;
        };
    }

    public static int work(Level level, BlockPos center, int radius, int depth, DroneMode mode,
                           ModuleType module, MineSupply supply, int maxBlocks) {
        if (level == null || level.isClientSide || center == null || supply == null
            || !compatible(mode, module) || maxBlocks <= 0) return 0;
        if (mode == DroneMode.SCAN) return 0;
        int r = FarmMath.clampRadius(radius);
        int d = MineMath.clampDepth(depth);
        int side = FarmMath.sideLength(r);
        int height = mode == DroneMode.LUMBER ? 13 : d;
        int total = side * side * height;
        int cursor = Math.floorMod(supply.getCursor(), total);
        int done = 0;
        int scanned = 0;
        while (scanned < total && done < maxBlocks) {
            int idx = cursor % total;
            cursor++;
            scanned++;
            int layer = idx % height;
            int plane = idx / height;
            int dx = plane % side - r;
            int dz = plane / side - r;
            BlockPos pos = switch (mode) {
                case LUMBER -> center.offset(dx, layer, dz);
                default -> center.offset(dx, -(layer + 1), dz);
            };
            if (pos.equals(center)) continue;
            boolean ok = switch (mode) {
                case MINE -> drill(level, pos, supply);
                case LUMBER -> chop(level, pos, supply);
                case AQUATIC -> collectAquatic(level, pos);
                default -> false;
            };
            if (ok) done++;
        }
        supply.setCursor(cursor % total);
        return done;
    }

    private static boolean drill(Level level, BlockPos pos, MineSupply supply) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (level.getBlockEntity(pos) != null) return false;
        if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) return false;
        Block block = state.getBlock();
        if (block == Blocks.BEDROCK || block == Blocks.BARRIER || block == Blocks.COMMAND_BLOCK
            || block == Blocks.CHAIN_COMMAND_BLOCK || block == Blocks.REPEATING_COMMAND_BLOCK
            || block == Blocks.STRUCTURE_BLOCK || block == Blocks.JIGSAW) return false;
        float hardness = state.getDestroySpeed(level, pos);
        if (!MineMath.canDrill(supply.getTier(), hardness)) return false;
        Block.dropResources(state, level, pos, null, null, ItemStack.EMPTY);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return true;
    }

    private static boolean chop(Level level, BlockPos pos, MineSupply supply) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(BlockTags.LOGS)) return false;
        BlockState below = level.getBlockState(pos.below());
        boolean base = below.is(BlockTags.DIRT);
        Block.dropResources(state, level, pos, null, null, ItemStack.EMPTY);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        if (base && supply.getSaplings() > 0) {
            ResourceLocation id = ResourceLocation.tryParse(supply.getSaplingItem());
            Item item = id == null ? null : BuiltInRegistries.ITEM.get(id);
            if (item instanceof BlockItem bi && bi.getBlock() instanceof SaplingBlock
                && level.getBlockState(pos).isAir()) {
                level.setBlock(pos, bi.getBlock().defaultBlockState(), 3);
                supply.consumeSapling();
            }
        }
        return true;
    }

    private static boolean collectAquatic(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        boolean target = block == Blocks.CLAY || block == Blocks.SAND || block == Blocks.GRAVEL
            || block == Blocks.MUD || block == Blocks.KELP || block == Blocks.KELP_PLANT
            || block == Blocks.SEAGRASS || block == Blocks.TALL_SEAGRASS;
        if (!target) return false;
        boolean wet = level.getFluidState(pos).is(FluidTags.WATER)
            || level.getFluidState(pos.above()).is(FluidTags.WATER)
            || block == Blocks.KELP || block == Blocks.KELP_PLANT
            || block == Blocks.SEAGRASS || block == Blocks.TALL_SEAGRASS;
        if (!wet) return false;
        Block.dropResources(state, level, pos, null, null, ItemStack.EMPTY);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        return true;
    }
}
