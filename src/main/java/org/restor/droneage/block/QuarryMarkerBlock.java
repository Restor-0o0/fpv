package org.restor.droneage.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.restor.droneage.agriculture.FarmMath;
import org.restor.droneage.block.entity.ModBlockEntities;
import org.restor.droneage.block.entity.QuarryMarkerBlockEntity;
import org.restor.droneage.mining.MineMath;
import org.restor.droneage.mining.QuarryRegistry;

/**
 * Quarry / work-site marker (Phase 4): right-click cycles the horizontal radius, sneak-right-click
 * cycles the working depth. Registered in {@link QuarryRegistry} while loaded.
 */
public class QuarryMarkerBlock extends BaseEntityBlock {
    public static final com.mojang.serialization.MapCodec<QuarryMarkerBlock> CODEC = simpleCodec(QuarryMarkerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    public QuarryMarkerBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return StationShapes.QUARRY_MARKER;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof QuarryMarkerBlockEntity be) {
            if (player.isSecondaryUseActive()) {
                int depth = MineMath.nextDepth(be.getDepth());
                be.setDepth(depth);
                player.displayClientMessage(Component.translatable("msg.droneage.quarry_marker.depth", depth), true);
            } else {
                int radius = FarmMath.nextRadius(be.getRadius());
                be.setRadius(radius);
                player.displayClientMessage(Component.translatable("msg.droneage.quarry_marker.radius", radius), true);
            }
            QuarryRegistry.register(level, pos, be.getRadius(), be.getDepth());
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new QuarryMarkerBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }
}
