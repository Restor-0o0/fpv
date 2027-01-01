package org.restor.droneage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.restor.droneage.block.SolarPanelBlock;
import org.restor.droneage.energy.EnergyBuffer;
import org.restor.droneage.energy.SolarEnergy;
import org.restor.droneage.energy.SolarEnergyReceiver;

/** Generates solar energy on a one-second pulse and feeds adjacent docks/charging stations. */
public class SolarPanelBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4_000;
    public static final int PUSH_PER_PULSE = 24;

    private final EnergyBuffer energy = new EnergyBuffer(CAPACITY);

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL.get(), pos, state);
    }

    public int storedEnergy() {
        return energy.stored();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolarPanelBlockEntity be) {
        if (Math.floorMod(level.getGameTime() + pos.asLong(), SolarEnergy.PULSE_TICKS) != 0) return;
        BlockPos above = pos.above();
        boolean raining = level.isRainingAt(above);
        int generated = SolarEnergy.generation(level.isDay(), level.canSeeSky(above), raining);
        boolean changed = generated > 0 && be.energy.receive(generated) > 0;

        // Distribute buffered energy to neighbouring infrastructure.
        for (Direction dir : Direction.values()) {
            if (be.energy.isEmpty()) break;
            BlockPos neighborPos = pos.relative(dir);
            if (level.getBlockEntity(neighborPos) instanceof SolarEnergyReceiver receiver) {
                int offer = Math.min(PUSH_PER_PULSE, be.energy.stored());
                int accepted = receiver.receiveSolarEnergy(offer);
                if (accepted > 0) {
                    be.energy.extract(accepted);
                    changed = true;
                }
            }
        }

        boolean lit = generated > 0 || !be.energy.isEmpty();
        if (state.getValue(SolarPanelBlock.LIT) != lit) {
            level.setBlock(pos, state.setValue(SolarPanelBlock.LIT, lit), 3);
        }
        if (changed) be.setChanged();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Energy")) energy.load(tag.getCompound("Energy"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Energy", energy.save());
    }
}
