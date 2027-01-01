package org.restor.droneage.ai;

import java.util.List;

/** Pure formation/separation math for swarm patrols and anti-collision. */
public final class SwarmPlanner {
    public record Vec2(double x, double z) {}

    private SwarmPlanner() {}

    public static Vec2 separation(Vec2 self, List<Vec2> neighbours, double minDistance) {
        if (self == null || neighbours == null || minDistance <= 0) return new Vec2(0, 0);
        double sx = 0;
        double sz = 0;
        for (Vec2 other : neighbours) {
            if (other == null) continue;
            double dx = self.x() - other.x();
            double dz = self.z() - other.z();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d >= minDistance) continue;
            if (d < 1.0e-4) {
                sx += 1.0;
                sz += 0.0;
                continue;
            }
            double push = (minDistance - d) / minDistance;
            sx += dx / d * push;
            sz += dz / d * push;
        }
        return new Vec2(sx, sz);
    }

    public static Vec2 orbitSlot(int index, int count, double radius) {
        if (count <= 0) return new Vec2(radius, 0);
        double angle = Math.PI * 2.0 * (index % count) / count;
        return new Vec2(Math.cos(angle) * radius, Math.sin(angle) * radius);
    }

    public static Vec2 clamp(Vec2 v, double maxLength) {
        if (v == null) return new Vec2(0, 0);
        double len = Math.sqrt(v.x() * v.x() + v.z() * v.z());
        if (len <= maxLength || len < 1.0e-9) return v;
        return new Vec2(v.x() / len * maxLength, v.z() / len * maxLength);
    }
}
