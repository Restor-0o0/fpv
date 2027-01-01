package org.restor.droneage.robot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RobotRulesTest {
    @Test
    void batterySwapNeedsLowDroneAndChargedPack() {
        assertTrue(RobotRules.canSwapBattery(0.10f, 0.85f));
        assertTrue(RobotRules.canSwapBattery(0.249f, 0.80f));
        assertFalse(RobotRules.canSwapBattery(0.25f, 1.0f));
        assertFalse(RobotRules.canSwapBattery(0.10f, 0.79f));
        assertFalse(RobotRules.canSwapBattery(Float.NaN, 1.0f));
    }

    @Test
    void reachAndFollowDistancesUseSquaredBounds() {
        assertTrue(RobotRules.inReach(3.0, 1.0, 2.0, 4.0));
        assertFalse(RobotRules.inReach(4.1, 0.0, 0.0, 4.0));
        assertFalse(RobotRules.inReach(0, 0, 0, 0));
        assertTrue(RobotRules.withinFollowStop(2.8 * 2.8));
        assertFalse(RobotRules.withinFollowStop(2.81 * 2.81));
        assertTrue(RobotRules.exceedsTeleport(32.1 * 32.1));
        assertFalse(RobotRules.exceedsTeleport(32.0 * 32.0));
    }

    @Test
    void carrySlotsAndHandLabelsAreStable() {
        assertEquals(4, RobotRules.CARRY_SLOTS);
        assertEquals("msg.droneage.humanoid.hand_right", RobotRules.handLabel(0));
        assertEquals("msg.droneage.humanoid.hand_left", RobotRules.handLabel(1));
        assertEquals("msg.droneage.humanoid.cargo", RobotRules.handLabel(2));
        assertEquals("msg.droneage.humanoid.cargo", RobotRules.handLabel(3));
    }
}
