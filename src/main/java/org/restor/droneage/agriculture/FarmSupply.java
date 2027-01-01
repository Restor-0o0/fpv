package org.restor.droneage.agriculture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Small consumable store carried by agricultural workers: water (mB), one seed type and a
 * scan cursor. Stored flat in entity persistent data so the headless logic can be tested on a
 * plain CompoundTag.
 */
public final class FarmSupply {
    public static final int WATER_CAPACITY = 4_000;
    public static final int SEED_CAPACITY = 64;

    static final String WATER = "DroneAgeFarmWater";
    static final String SEED_ITEM = "DroneAgeFarmSeedItem";
    static final String SEEDS = "DroneAgeFarmSeeds";
    static final String CURSOR = "DroneAgeFarmCursor";

    private final CompoundTag data;

    public FarmSupply(CompoundTag data) {
        this.data = data;
    }

    public static FarmSupply of(Entity entity) {
        return new FarmSupply(entity.getPersistentData());
    }

    public int getWater() {
        return Math.max(0, Math.min(WATER_CAPACITY, data.getInt(WATER)));
    }

    public int addWater(int amount) {
        if (amount <= 0) return 0;
        int current = getWater();
        int added = Math.min(amount, WATER_CAPACITY - current);
        data.putInt(WATER, current + added);
        return added;
    }

    public boolean consumeWater(int amount) {
        int current = getWater();
        if (amount <= 0) return true;
        if (current < amount) return false;
        data.putInt(WATER, current - amount);
        return true;
    }

    public String getSeedItem() {
        return data.getString(SEED_ITEM);
    }

    public void setSeedItem(String itemId) {
        data.putString(SEED_ITEM, itemId == null ? "" : itemId);
    }

    public int getSeeds() {
        return Math.max(0, Math.min(SEED_CAPACITY, data.getInt(SEEDS)));
    }

    /** Adds seeds of one type; a different type is only accepted when the hopper is empty. */
    public int addSeeds(String itemId, int count) {
        if (itemId == null || itemId.isEmpty() || count <= 0) return 0;
        String currentType = getSeedItem();
        int current = getSeeds();
        if (current > 0 && !itemId.equals(currentType)) return 0;
        int added = Math.min(count, SEED_CAPACITY - current);
        if (added <= 0) return 0;
        setSeedItem(itemId);
        data.putInt(SEEDS, current + added);
        return added;
    }

    public boolean consumeSeed() {
        int current = getSeeds();
        if (current <= 0) return false;
        data.putInt(SEEDS, current - 1);
        if (current - 1 <= 0) setSeedItem("");
        return true;
    }

    public int getCursor() {
        return Math.max(0, data.getInt(CURSOR));
    }

    public void setCursor(int cursor) {
        data.putInt(CURSOR, Math.max(0, cursor));
    }
}
