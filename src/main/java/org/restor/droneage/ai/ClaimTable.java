package org.restor.droneage.ai;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Reservation table with owner+target leases and expiry, used for work-site dispatch. */
public final class ClaimTable<T> {
    public record Claim<T>(UUID owner, T target, long expiresAt) {
        boolean expired(long now) {
            return expiresAt <= now;
        }
    }

    private final Map<UUID, Claim<T>> byOwner = new HashMap<>();
    private final Map<T, Claim<T>> byTarget = new HashMap<>();

    public boolean available(T target, UUID owner, long now) {
        Claim<T> claim = byTarget.get(target);
        if (claim == null) return true;
        if (claim.expired(now)) {
            byTarget.remove(target);
            byOwner.remove(claim.owner(), claim);
            return true;
        }
        return claim.owner().equals(owner);
    }

    public boolean claim(UUID owner, T target, long now, int ttlTicks) {
        if (owner == null || target == null) return false;
        if (!available(target, owner, now)) return false;
        release(owner, now);
        long expires = now + Math.max(1, ttlTicks);
        Claim<T> claim = new Claim<>(owner, target, expires);
        byOwner.put(owner, claim);
        byTarget.put(target, claim);
        return true;
    }

    public boolean release(UUID owner, long now) {
        Claim<T> claim = byOwner.remove(owner);
        if (claim == null) return false;
        byTarget.remove(claim.target(), claim);
        return true;
    }

    public T targetOf(UUID owner, long now) {
        Claim<T> claim = byOwner.get(owner);
        if (claim == null) return null;
        if (claim.expired(now)) {
            release(owner, now);
            return null;
        }
        return claim.target();
    }

    public int size() {
        return byOwner.size();
    }

    public void clear() {
        byOwner.clear();
        byTarget.clear();
    }
}
