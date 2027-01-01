package org.restor.droneage.mining;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/** Persistent state carried by mining/logging workers: drill tier, cursor and saplings. */
public final class MineSupply {
    public static final int SAPLING_CAPACITY = 64;
    static final String TIER = "DroneAgeMineTier";
    static final String CURSOR = "DroneAgeMineCursor";
    static final String SAPLING = "DroneAgeMineSapling";
    static final String SAPPLINGS = "DroneAgeMineSaplings";

    private final CompoundTag data;

    public MineSupply(CompoundTag data) {
        this.data = data;
    }

    public static MineSupply of(Entity entity) {
        return new MineSupply(entity.getPersistentData());
    }

    public int getTier() {
        int t = data.contains(TIER) ? data.getInt(TIER) : 2;
        return MineMath.clampTier(t);
    }

    public boolean upgradeTier(int tier) {
        int next = MineMath.clampTier(tier);
        int current = getTier();
        if (next <= current) return false;
        data.putInt(TIER, next);
        return true;
    }

    public void setTier(int tier) {
        data.putInt(TIER, MineMath.clampTier(tier));
    }

    public int getCursor() {
        return Math.max(0, data.getInt(CURSOR));
    }

    public void setCursor(int cursor) {
        data.putInt(CURSOR, Math.max(0, cursor));
    }

    public String getSaplingItem() {
        return data.getString(SAPLING);
    }

    public int getSaplings() {
        return Math.max(0, Math.min(SAPLING_CAPACITY, data.getInt(SAPPLINGS)));
    }

    public int addSaplings(String itemId, int count) {
        if (itemId == null || itemId.isEmpty() || count <= 0) return 0;
        String currentType = getSaplingItem();
        int current = getSaplings();
        if (current > 0 && !itemId.equals(currentType)) return 0;
        int added = Math.min(count, SAPLING_CAPACITY - current);
        if (added <= 0) return 0;
        data.putString(SAPLING, itemId);
        data.putInt(SAPPLINGS, current + added);
        return added;
    }

    public boolean consumeSapling() {
        int current = getSaplings();
        if (current <= 0) return false;
        data.putInt(SAPPLINGS, current - 1);
        if (current - 1 <= 0) data.putString(SAPLING, "");
        return true;
    }
}
