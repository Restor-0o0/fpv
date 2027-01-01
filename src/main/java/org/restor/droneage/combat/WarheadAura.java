package org.restor.droneage.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Marker helper kept for future proximity/altitude fuzes and pure combat checks. */
public final class WarheadAura {
    private WarheadAura() {}

    public static boolean hasLineOfSightClear(Level level, Entity source, Entity target) {
        if (level == null || source == null || target == null) return false;
        return level.clip(new net.minecraft.world.level.ClipContext(
            source.getEyePosition(), target.getEyePosition(),
            net.minecraft.world.level.ClipContext.Block.COLLIDER,
            net.minecraft.world.level.ClipContext.Fluid.NONE, source)).getType()
            == net.minecraft.world.phys.HitResult.Type.MISS;
    }
}
