package org.restor.droneage.delivery;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeliveryLogicTest {
    @Test
    void planFillsAnEmptySlotUpToStackLimit() {
        DeliveryLogic.TransferPlan p = DeliveryLogic.plan(20, 0, 64);
        assertEquals(20, p.moved());
        assertEquals(0, p.sourceRemaining());
        assertEquals(20, p.targetCount());
    }

    @Test
    void planRespectsDestinationStackLimitAndLeavesRemainder() {
        DeliveryLogic.TransferPlan p = DeliveryLogic.plan(40, 60, 64);
        assertEquals(4, p.moved());
        assertEquals(36, p.sourceRemaining());
        assertEquals(64, p.targetCount());
    }

    @Test
    void planOnFullTargetMovesNothing() {
        DeliveryLogic.TransferPlan p = DeliveryLogic.plan(10, 64, 64);
        assertEquals(0, p.moved());
        assertEquals(10, p.sourceRemaining());
        assertEquals(64, p.targetCount());
    }

    @Test
    void planClampsInvalidNumbers() {
        DeliveryLogic.TransferPlan p = DeliveryLogic.plan(-5, 999, 16);
        assertEquals(0, p.moved());
        assertEquals(0, p.sourceRemaining());
        assertEquals(16, p.targetCount());
    }

    @Test
    void courierFirmwareAndModeAreWired() {
        assertEquals(org.restor.droneage.component.FirmwareType.COURIER,
            org.restor.droneage.component.ComponentCatalog.FIRMWARE_TYPES.get(
                org.restor.droneage.component.ComponentCatalog.FIRMWARE_COURIER));
        var courier = org.restor.droneage.component.FirmwareType.COURIER;
        assertTrue(courier.modes().contains(org.restor.droneage.entity.DroneMode.DELIVER));
        assertEquals(org.restor.droneage.entity.DroneMode.OFF,
            courier.next(org.restor.droneage.entity.DroneMode.DELIVER));
        assertTrue(org.restor.droneage.entity.DroneMode.DELIVER.isAutonomous());
    }
}
