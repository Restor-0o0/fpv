package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.agriculture.FarmMath;
import org.restor.droneage.agriculture.FieldRegistry;

/** Stores the field radius and keeps the loaded field registry in sync. */
public class FieldMarkerBlockEntity extends BlockEntity {
    private int radius = 8;

    public FieldMarkerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FIELD_MARKER.get(), pos, state);
    }

    public int getRadius() {
        return radius;
    }

    public void setRadius(int radius) {
        this.radius = FarmMath.clampRadius(radius);
        if (level != null && !level.isClientSide) FieldRegistry.register(level, worldPosition, this.radius);
        setChanged();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && !level.isClientSide) FieldRegistry.register(level, worldPosition, radius);
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) FieldRegistry.unregister(level, worldPosition);
        super.setRemoved();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        radius = FarmMath.clampRadius(tag.contains("Radius") ? tag.getInt("Radius") : 8);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Radius", radius);
    }
}
