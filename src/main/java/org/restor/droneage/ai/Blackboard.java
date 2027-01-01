package org.restor.droneage.ai;

import java.util.HashMap;
import java.util.Map;

/** Small tick-based memory store used by behavior-tree, utility and role code. */
public final class Blackboard {
    private record Entry(Object value, long expiresAt) {}

    private final Map<String, Entry> entries = new HashMap<>();
    private long tick;

    public long tick() {
        return tick;
    }

    public void advance() {
        tick++;
    }

    public void put(String key, Object value) {
        entries.put(key, new Entry(value, Long.MAX_VALUE));
    }

    public void remember(String key, Object value, long ttlTicks) {
        long expires = ttlTicks <= 0 ? tick - 1 : tick + ttlTicks;
        entries.put(key, new Entry(value, expires));
    }

    public boolean has(String key) {
        Entry e = entries.get(key);
        if (e == null) return false;
        if (e.expiresAt() < tick) {
            entries.remove(key);
            return false;
        }
        return true;
    }

    public Object get(String key) {
        if (!has(key)) return null;
        return entries.get(key).value();
    }

    public <T> T get(String key, Class<T> type) {
        Object value = get(key);
        return type.isInstance(value) ? type.cast(value) : null;
    }

    public int size() {
        return entries.size();
    }

    public void clear() {
        entries.clear();
    }
}
