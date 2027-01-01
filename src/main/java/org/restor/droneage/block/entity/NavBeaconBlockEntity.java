package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.beacon.NavBeaconRegistry;
import org.restor.droneage.block.NavBeaconBlock;

/** Stores a beacon label and active flag, keeps the loaded-beacon registry in sync. */
public class NavBeaconBlockEntity extends BlockEntity {
    public static final int MAX_LABEL = 32;
    private String label = "WAYPOINT";
    private boolean active = true;

    public NavBeaconBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NAV_BEACON.get(), pos, state);
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return active;
    }

    public void setLabel(String label) {
        this.label = NavBeaconRegistry.sanitize(label);
        sync();
    }

    public void setActive(boolean active) {
        this.active = active;
        if (level != null && !level.isClientSide && getBlockState().hasProperty(NavBeaconBlock.ACTIVE)) {
            level.setBlock(worldPosition, getBlockState().setValue(NavBeaconBlock.ACTIVE, active), 3);
        }
        sync();
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        if (level != null && !level.isClientSide) {
            NavBeaconRegistry.register(level, worldPosition, label, active);
        }
    }

    @Override
    public void setRemoved() {
        if (level != null && !level.isClientSide) {
            NavBeaconRegistry.unregister(level, worldPosition);
        }
        super.setRemoved();
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            NavBeaconRegistry.register(level, worldPosition, label, active);
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        label = NavBeaconRegistry.sanitize(tag.getString("Label"));
        if (label.isEmpty()) label = "WAYPOINT";
        active = !tag.contains("Active") || tag.getBoolean("Active");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Label", label);
        tag.putBoolean("Active", active);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
