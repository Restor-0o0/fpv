package org.restor.droneage.combat;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.restor.droneage.antidrone.RadioInterferenceReceiver;
import org.restor.droneage.component.SharedModules;
import org.restor.droneage.entity.NpcDroneEntity;
import org.restor.droneage.entity.VillageDroneEntity;

/** Mobile EW jammer module aura: periodically degrades hostile NPC drones in range. */
public final class ElectronicWarfare {
    private ElectronicWarfare() {}

    public static int jam(Level level, Entity source) {
        if (!(level instanceof ServerLevel sl) || source == null) return 0;
        double radius = SharedModules.EW_RADIUS;
        int affected = 0;
        AABB box = new AABB(source.blockPosition()).inflate(radius, radius * 0.5, radius);
        for (NpcDroneEntity target : sl.getEntitiesOfClass(NpcDroneEntity.class, box, Entity::isAlive)) {
            if (target == source || target instanceof VillageDroneEntity) continue;
            if (target.distanceToSqr(source) > radius * radius) continue;
            target.applyRadioInterference(source.getId(), SharedModules.EW_MAX_STRENGTH, 25);
            affected++;
        }
        return affected;
    }
}
