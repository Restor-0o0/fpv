package org.restor.droneage.block;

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

    public static final VoxelShape LAUNCH_BOX = Shapes.or(
        Block.box(1.0, 0, 0.2, 15.0, 1.55, 15.2),
        Block.box(1.4, 1.6, 2.6, 14.6, 11.7, 14.8),
        Block.box(3.2, 0.55, 0.15, 12.8, 1.3, 2.7),
        Block.box(1.5, 1.6, 2.42, 3.65, 10.5, 2.6),
        Block.box(12.35, 1.6, 2.42, 14.5, 10.5, 2.6));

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

    public static final VoxelShape DOCK = Shapes.or(
        Block.box(0.5, 0, 0.5, 15.5, 2.2, 15.5),
        Block.box(1.5, 2.2, 1.5, 14.5, 4.0, 14.5),
        Block.box(2.2, 4.0, 1.0, 13.8, 10.5, 3.6),
        Block.box(2.8, 10.5, 1.2, 13.2, 12.2, 3.4),
        Block.box(3.6, 12.2, 1.4, 5.8, 15.8, 2.8),
        Block.box(1.6, 4.0, 4.0, 3.0, 5.2, 14.0),
        Block.box(13.0, 4.0, 4.0, 14.4, 5.2, 14.0));

    public static final VoxelShape TERMINAL = Shapes.or(
        Block.box(1.2, 0, 2.0, 14.8, 10.2, 14.6),
        Block.box(2.0, 10.2, 3.0, 14.0, 11.0, 14.0),
        Block.box(3.0, 11.0, 3.4, 13.0, 15.2, 5.0),
        Block.box(4.0, 10.6, 6.0, 12.0, 11.4, 10.8),
        Block.box(13.2, 10.6, 11.0, 14.4, 14.6, 12.2));

    public static final VoxelShape BEACON = Shapes.or(
        Block.box(4.4, 0, 4.4, 11.6, 2.2, 11.6),
        Block.box(6.2, 2.2, 6.2, 9.8, 4.0, 9.8),
        Block.box(7.0, 4.0, 7.0, 9.0, 12.2, 9.0),
        Block.box(5.6, 12.2, 5.6, 10.4, 15.0, 10.4),
        Block.box(7.2, 15.0, 7.2, 8.8, 16.0, 8.8));

    public static final VoxelShape SOLAR_PANEL = Shapes.or(
        Block.box(2.0, 0, 2.0, 14.0, 1.2, 14.0),
        Block.box(7.0, 1.2, 7.0, 9.0, 5.2, 9.0),
        Block.box(1.2, 5.2, 2.0, 14.8, 6.2, 14.0),
        Block.box(2.0, 6.2, 3.0, 14.0, 7.0, 13.0));

    public static final VoxelShape LOCKER = Block.box(0.8, 0, 1.2, 15.2, 16.0, 14.4);

    public static final VoxelShape FIELD_MARKER = Shapes.or(
        Block.box(6.2, 0, 6.2, 9.8, 2.5, 9.8),
        Block.box(7.1, 2.5, 7.1, 8.9, 11.5, 8.9),
        Block.box(4.4, 11.5, 6.4, 11.6, 14.2, 7.6),
        Block.box(6.6, 14.2, 7.0, 9.4, 16.0, 7.4));

    public static final VoxelShape QUARRY_MARKER = Shapes.or(
        Block.box(5.6, 0, 5.6, 10.4, 2.2, 10.4),
        Block.box(6.8, 2.2, 6.8, 9.2, 10.5, 9.2),
        Block.box(4.2, 10.5, 6.2, 11.8, 13.2, 7.8),
        Block.box(6.4, 13.2, 6.8, 9.6, 16.0, 7.2));

    private StationShapes() {}
}
