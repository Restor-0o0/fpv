package org.restor.droneage.agriculture;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.component.ModuleType;

/** The four FieldMarker operations: spray, seed, harvest and weed. */
public final class FieldOperations {
    private FieldOperations() {}

    public static boolean isAgriModule(ModuleType type) {
        return type == ModuleType.SPRAYER || type == ModuleType.SEEDER
            || type == ModuleType.HARVESTER || type == ModuleType.WEEDER;
    }

    /**
     * Works up to {@code maxBlocks} matching positions in a circular field around the marker.
     * Progress is kept in the supply cursor so repeated calls sweep the whole area.
     */
    public static int work(Level level, BlockPos center, int radius, ModuleType module,
                           FarmSupply supply, int maxBlocks) {
        if (level == null || level.isClientSide || center == null || supply == null
            || !isAgriModule(module) || maxBlocks <= 0) return 0;
        int r = FarmMath.clampRadius(radius);
        int side = FarmMath.sideLength(r);
        int total = side * side;
        int cursor = Math.floorMod(supply.getCursor(), total);
        int done = 0;
        int scanned = 0;
        while (scanned < total && done < maxBlocks) {
            int idx = cursor % total;
            cursor++;
            scanned++;
            int dx = idx % side - r;
            int dz = idx / side - r;
            if (!FarmMath.inRadius(dx, dz, r)) continue;
            BlockPos pos = center.offset(dx, 0, dz);
            if (pos.equals(center)) continue;
            if (process(level, pos, module, supply)) done++;
        }
        supply.setCursor(cursor % total);
        return done;
    }

    private static boolean process(Level level, BlockPos pos, ModuleType module, FarmSupply supply) {
        BlockState state = level.getBlockState(pos);
        return switch (module) {
            case SPRAYER -> spray(level, pos, supply);
            case SEEDER -> seed(level, pos, state, supply);
            case HARVESTER -> harvest(level, pos, state);
            case WEEDER -> weed(level, pos, state);
            default -> false;
        };
    }

    private static boolean spray(Level level, BlockPos pos, FarmSupply supply) {
        BlockPos soilPos = pos.below();
        BlockState soil = level.getBlockState(soilPos);
        if (!(soil.getBlock() instanceof FarmBlock)) return false;
        if (soil.getValue(FarmBlock.MOISTURE) >= 7) return false;
        if (!supply.consumeWater(20)) return false;
        level.setBlock(soilPos, soil.setValue(FarmBlock.MOISTURE, 7), 3);
        return true;
    }

    private static boolean seed(Level level, BlockPos pos, BlockState state, FarmSupply supply) {
        if (!state.isAir()) return false;
        BlockPos soilPos = pos.below();
        BlockState soil = level.getBlockState(soilPos);
        if (!(soil.getBlock() instanceof FarmBlock)) return false;
        CropType crop = CropType.bySeedItemId(supply.getSeedItem());
        if (crop == null || supply.getSeeds() <= 0) return false;
        level.setBlock(pos, crop.defaultState(), 3);
        supply.consumeSeed();
        return true;
    }

    private static boolean harvest(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state)) return false;
        Block.dropResources(state, level, pos, null, null, ItemStack.EMPTY);
        level.setBlock(pos, state.setValue(CropBlock.AGE, 0), 3);
        return true;
    }

    private static boolean weed(Level level, BlockPos pos, BlockState state) {
        Block block = state.getBlock();
        if (block != Blocks.SHORT_GRASS && block != Blocks.TALL_GRASS && block != Blocks.FERN
            && block != Blocks.LARGE_FERN && block != Blocks.DEAD_BUSH) return false;
        level.destroyBlock(pos, false);
        return true;
    }
}
