package org.restor.droneage.energy;

import net.minecraft.nbt.CompoundTag;

/**
 * Small integer energy buffer used by the infrastructure blocks (solar panels, docks and
 * charging stations). It is deliberately independent of any external energy API so the mod
 * works standalone; add-on adapters can feed it later.
 */
public final class EnergyBuffer {
    public static final int MAX_CAPACITY = 100_000;

    private final int capacity;
    private int stored;

    public EnergyBuffer(int capacity) {
        this.capacity = Math.max(0, Math.min(MAX_CAPACITY, capacity));
        this.stored = 0;
    }

    /** Adds up to {@code amount}; returns the amount actually accepted. */
    public int receive(int amount) {
        if (amount <= 0 || stored >= capacity) return 0;
        int accepted = Math.min(amount, capacity - stored);
        stored += accepted;
        return accepted;
    }

    /** Removes up to {@code amount}; returns the amount actually removed. */
    public int extract(int amount) {
        if (amount <= 0 || stored <= 0) return 0;
        int removed = Math.min(amount, stored);
        stored -= removed;
        return removed;
    }

    /** Removes exactly {@code amount} when enough energy is stored. */
    public boolean tryConsume(int amount) {
        if (amount <= 0) return true;
        if (stored < amount) return false;
        stored -= amount;
        return true;
    }

    public int stored() {
        return stored;
    }

    public int capacity() {
        return capacity;
    }

    public boolean isEmpty() {
        return stored <= 0;
    }

    public boolean isFull() {
        return stored >= capacity;
    }

    public float fillFraction() {
        return capacity <= 0 ? 0f : (float) stored / (float) capacity;
    }

    public void setStored(int value) {
        stored = Math.max(0, Math.min(capacity, value));
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Energy", stored);
        tag.putInt("Capacity", capacity);
        return tag;
    }

    public void load(CompoundTag tag) {
        if (tag.contains("Energy")) setStored(tag.getInt("Energy"));
    }
}
