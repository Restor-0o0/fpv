package org.restor.droneage.api;

import org.junit.jupiter.api.Test;
import org.restor.droneage.automation.FleetLimits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiAndLimitsTest {
    @Test
    void apiExposesNamespacedDatapackTags() {
        assertEquals("droneage", DroneAgeApi.MODID);
        assertEquals("droneage:crops", DroneAgeApi.CROPS.location().toString());
        assertEquals("droneage:ores", DroneAgeApi.ORES.location().toString());
        assertEquals("droneage:containers", DroneAgeApi.CONTAINERS.location().toString());
        assertEquals("droneage:batteries", DroneAgeApi.BATTERIES.location().toString());
        assertEquals("droneage:seeds", DroneAgeApi.SEEDS.location().toString());
        assertNotEquals(DroneAgeApi.CROPS, DroneAgeApi.HARVESTABLE);
    }

    @Test
    void robotDeploymentLimitIsClampedAndEnforced() {
        assertTrue(FleetLimits.canDeployRobot(0, 8));
        assertTrue(FleetLimits.canDeployRobot(7, 8));
        assertFalse(FleetLimits.canDeployRobot(8, 8));
        assertFalse(FleetLimits.canDeployRobot(-1, 8));
        assertFalse(FleetLimits.canDeployRobot(64, 999));
        assertEquals(64, FleetLimits.clampLimit(999, FleetLimits.HARD_MAX_ROBOTS));
        assertEquals(1, FleetLimits.clampLimit(0, 8));
    }
}
