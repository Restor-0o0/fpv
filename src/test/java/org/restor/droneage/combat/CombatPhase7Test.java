package org.restor.droneage.combat;

import org.junit.jupiter.api.Test;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.ModuleType;
import org.restor.droneage.component.SharedModules;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatPhase7Test {
    @Test
    void relayNetworkExtendsRangeWithDiminishingCap() {
        assertEquals(1.0, RelayNetwork.chainMultiplier(0), 1e-9);
        assertEquals(1.15, RelayNetwork.chainMultiplier(1), 1e-9);
        assertEquals(1.6, RelayNetwork.chainMultiplier(4), 1e-9);
        assertEquals(1.6, RelayNetwork.chainMultiplier(99), 1e-9);
        assertEquals(0.0, RelayNetwork.effectiveRange(0, 2), 1e-9);
        assertTrue(RelayNetwork.effectiveRange(512, 2) > 512);
    }

    @Test
    void artilleryMathComputesBearingAndRange() {
        assertEquals(10.0, ArtilleryMath.horizontalRange(6, 8), 1e-9);
        assertEquals(180.0, Math.abs(ArtilleryMath.bearingDegrees(0, -10)), 1e-4);
        assertEquals(0.0, ArtilleryMath.bearingDegrees(0, 10), 1e-4);
        assertTrue(ArtilleryMath.inRange(8));
        assertTrue(ArtilleryMath.inRange(400));
        assertFalse(ArtilleryMath.inRange(7.9));
        assertFalse(ArtilleryMath.inRange(401));
        assertFalse(ArtilleryMath.inRange(Double.NaN));
    }

    @Test
    void ewModuleHasFiniteAuraAndCatalogEntry() {
        assertTrue(SharedModules.EW_RADIUS > 0);
        assertTrue(SharedModules.EW_MAX_STRENGTH > 0 && SharedModules.EW_MAX_STRENGTH <= 1);
        assertEquals(ModuleType.EW_JAMMER, ComponentCatalog.MODULE_TYPES.get(ComponentCatalog.MODULE_EW_JAMMER));
        assertEquals(ModuleType.SIGNAL_RELAY, ComponentCatalog.MODULE_TYPES.get(ComponentCatalog.MODULE_SIGNAL_RELAY));
    }
}
