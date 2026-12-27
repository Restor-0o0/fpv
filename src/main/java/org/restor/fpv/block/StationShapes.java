package org.restor.fpv.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

// Silhouettes for the station blocks. They are no longer full cubes, so each one
// needs an explicit outline / collision box matching its model.
public final class StationShapes {
    public static final VoxelShape TABLE = Shapes.or(
        Block.box(0, 12, 0, 16, 16, 16),
        Block.box(1, 0, 1, 4, 12, 4),
        Block.box(12, 0, 1, 15, 12, 4),
        Block.box(1, 0, 12, 4, 12, 15),
        Block.box(12, 0, 12, 15, 12, 15),
        Block.box(1, 3, 1, 15, 5, 15));

    public static final VoxelShape DESK = Shapes.or(
        Block.box(0.5, 9.2, 1.2, 15.5, 10.7, 15.0),
        Block.box(1.1, 0, 2.1, 2.2, 9.4, 3.2),
        Block.box(13.8, 0, 2.1, 14.9, 9.4, 3.2),
        Block.box(1.1, 0, 12.6, 2.2, 9.4, 13.7),
        Block.box(13.8, 0, 12.6, 14.9, 9.4, 13.7),
        Block.box(9.8, 1.4, 9.0, 14.6, 9.4, 14.2),
        Block.box(3.2, 10.6, 4.2, 9.2, 15.3, 8.8),
        Block.box(10.2, 11.0, 10.5, 14.6, 14.8, 11.2),
        Block.box(1.3, 10.6, 12.5, 2.6, 15.8, 13.7));

    public static final VoxelShape CHARGING = Shapes.or(
        Block.box(0.8, 0, 0.8, 15.2, 2.0, 15.2),
        Block.box(1.4, 2.0, 1.3, 14.6, 9.2, 14.6),
        Block.box(1.2, 9.2, 1.2, 14.8, 10.2, 14.8),
        Block.box(1.8, 10.2, 13.0, 2.5, 12.6, 13.7));

    public static final VoxelShape LAUNCHER = Shapes.or(
        Block.box(0.8, 0, 0.6, 15.2, 2.2, 15.4),
        Block.box(11.2, 2.2, 11.4, 14.8, 8.4, 14.8),
        Block.box(1.3, 2.2, 11.3, 4.3, 6.0, 14.5),
        Block.box(4.4, 2.8, 1.0, 11.6, 5.3, 14.6));

    public static final VoxelShape PAD = Shapes.or(
        Block.box(0.8, 0, 0.8, 15.2, 2.6, 15.2),
        Block.box(12.0, 2.6, 12.1, 14.8, 8.6, 14.8));

    public static final VoxelShape GUARD = Shapes.or(
        Block.box(0.8, 0, 0.8, 15.2, 1.95, 15.2),
        Block.box(2.6, 1.95, 13.0, 13.4, 11.4, 14.4),
        Block.box(4.0, 1.95, 5.8, 12.0, 7.0, 7.6),
        Block.box(1.8, 1.95, 12.6, 2.9, 11.8, 13.5),
        Block.box(13.1, 1.95, 12.6, 14.2, 11.8, 13.5),
        Block.box(1.4, 11.8, 4.8, 14.6, 12.9, 14.8));

    public static final VoxelShape MAST = Shapes.or(
        Block.box(1.8, 0, 1.8, 14.2, 2.0, 14.2),
        Block.box(4.0, 2.0, 4.0, 12.0, 6.2, 12.0),
        Block.box(7.2, 6.2, 7.2, 8.8, 12.0, 8.8));

    public static final VoxelShape PEDESTAL = Shapes.or(
        Block.box(3.0, 0, 3.0, 13.0, 1.75, 13.0),
        Block.box(4.2, 1.75, 4.2, 11.8, 5.05, 11.8),
        Block.box(6.0, 5.05, 6.0, 10.0, 8.9, 10.0),
        Block.box(3.6, 9.8, 7.0, 12.4, 10.7, 9.0),
        Block.box(7.0, 8.9, 7.0, 9.0, 13.5, 9.0));

    private StationShapes() {}
}
