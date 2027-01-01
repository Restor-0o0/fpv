package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.agriculture.FarmMath;
import org.restor.droneage.mining.MineMath;
import org.restor.droneage.mining.QuarryRegistry;

/** Stores quarry radius/depth and keeps the loaded-site registry in sync. */
public class QuarryMarkerBlockEntity extends BlockEntity {
    private int radius = 8;
    private int depth = 4;

    public QuarryMarkerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.QUARRY_MARKER.get(), pos, state);
    }

    public int getRadius() {
        return radius;
    }

    public int getDepth() {
        return depth;
    }

    public void setRadius(int radius) {
        this.radius = FarmMath.clampRadius(radius);
        sync();
    }

    public void setDepth(int depth) {
        this.depth = MineMath.clampDepth(depth);
        sync();
    }

    private void sync() {
        if (level != null && !level.isClientSide) QuarryRegistry.register(level, worldPosition, radius, depth);
        setChanged();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && !level.isClientSide) QuarryRegistry.register(level, worldPosition, radius, depth);
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) QuarryRegistry.unregister(level, worldPosition);
        super.setRemoved();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        radius = FarmMath.clampRadius(tag.contains("Radius") ? tag.getInt("Radius") : 8);
        depth = MineMath.clampDepth(tag.contains("Depth") ? tag.getInt("Depth") : 4);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Radius", radius);
        tag.putInt("Depth", depth);
    }
}
