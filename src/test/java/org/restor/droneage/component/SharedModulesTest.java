package org.restor.droneage.component;

import org.junit.jupiter.api.Test;
import org.restor.droneage.assembly.ComponentFit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SharedModulesTest {
    @Test
    void everySharedModuleHasCatalogStatsAndAModuleType() {
        for (ModuleType type : new ModuleType[]{
            ModuleType.SIGNAL_RELAY, ModuleType.EW_JAMMER, ModuleType.LIQUID_TANK,
            ModuleType.DRILL, ModuleType.MANIPULATOR}) {
            assertTrue(SharedModules.isShared(type), type.name());
            assertTrue(ComponentCatalog.MODULES.stream().anyMatch(s -> ComponentCatalog.MODULE_TYPES.get(s) == type),
                type.name());
        }
        assertNotNull(ComponentCatalog.MODULE_TYPES.get(ComponentCatalog.MODULE_SIGNAL_RELAY));
        assertNotNull(ComponentCatalog.MODULE_TYPES.get(ComponentCatalog.MODULE_EW_JAMMER));
    }

    @Test
    void freshBatteriesObeyFrameFitRules() {
        assertTrue(ComponentFit.battery(7.0f, false, ComponentCatalog.BATTERY_6S_3000));
        assertTrue(ComponentFit.battery(6.5f, false, ComponentCatalog.BATTERY_4S_2200));
        assertFalse(ComponentFit.battery(7.0f, false, ComponentCatalog.BATTERY_4S_2200));
        assertFalse(ComponentFit.battery(5.0f, false, ComponentCatalog.BATTERY_4S_2200));
        assertTrue(ComponentFit.battery(9.0f, true, ComponentCatalog.BATTERY_4S_2200));
    }

    @Test
    void sharedModulesFitExpectedPlatforms() {
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.SIGNAL_RELAY));
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.LIQUID_TANK));
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.MANIPULATOR));
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.DRILL));
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.EW_JAMMER));
        assertFalse(ComponentFit.module(1.5f, false, ModuleType.DRILL));
        assertTrue(ComponentFit.module(9.0f, true, ModuleType.SIGNAL_RELAY));
        assertFalse(ComponentFit.module(6.0f, true, ModuleType.DRILL));
    }

    @Test
    void relayProvidesRangeBonusAndGroundCompatibility() {
        assertEquals(1.6f, SharedModules.radioRangeMultiplier(ModuleType.SIGNAL_RELAY), 0.0001f);
        assertEquals(1.0f, SharedModules.radioRangeMultiplier(ModuleType.STORAGE), 0.0001f);
        assertTrue(SharedModules.fitsGroundPlatform(ModuleType.LIQUID_TANK));
        assertTrue(SharedModules.fitsGroundPlatform(ModuleType.EW_JAMMER));
        assertFalse(SharedModules.fitsGroundPlatform(ModuleType.ROCKET_POD));
    }
}
