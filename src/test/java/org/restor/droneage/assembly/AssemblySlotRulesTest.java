package org.restor.droneage.assembly;

import org.junit.jupiter.api.Test;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.ComponentStats;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssemblySlotRulesTest {
    @Test
    void fiveInchFrameOffersOnlyModulesThatFit() {
        List<ComponentStats> modules = AssemblySlotRules.moduleOptions(ComponentCatalog.FRAME_5INCH, false);
        assertTrue(modules.contains(ComponentCatalog.MODULE_PAYLOAD_BAY));
        assertTrue(modules.contains(ComponentCatalog.MODULE_WARHEAD));
        assertTrue(modules.contains(ComponentCatalog.MODULE_DART_GUN));
        assertTrue(modules.contains(ComponentCatalog.MODULE_STORAGE));
        assertTrue(modules.contains(ComponentCatalog.MODULE_ROCKET_POD));
        assertTrue(modules.contains(ComponentCatalog.MODULE_SIGNAL_RELAY));
        assertTrue(modules.contains(ComponentCatalog.MODULE_EW_JAMMER));
        assertTrue(modules.contains(ComponentCatalog.MODULE_LIQUID_TANK));
        assertTrue(modules.contains(ComponentCatalog.MODULE_DRILL));
        assertTrue(modules.contains(ComponentCatalog.MODULE_MANIPULATOR));
        assertTrue(modules.contains(ComponentCatalog.MODULE_SPRAYER));
        assertTrue(modules.contains(ComponentCatalog.MODULE_SEEDER));
        assertTrue(modules.contains(ComponentCatalog.MODULE_HARVESTER));
        assertTrue(modules.contains(ComponentCatalog.MODULE_WEEDER));
        assertTrue(modules.contains(ComponentCatalog.MODULE_LUMBERJACK));
        assertTrue(modules.contains(ComponentCatalog.MODULE_AQUATIC_COLLECTOR));
        assertTrue(modules.contains(ComponentCatalog.MODULE_ORE_SCANNER));
        assertFalse(modules.contains(ComponentCatalog.MODULE_TARGETING));
        assertEquals(17, modules.size());
    }

    @Test
    void tinyWhoopCannotFitAnyModule() {
        assertTrue(AssemblySlotRules.moduleOptions(ComponentCatalog.FRAME_TINY_WHOOP, false).isEmpty());
    }

    @Test
    void fixedWingModulesFollowAirframeRules() {
        List<ComponentStats> trainer = AssemblySlotRules.moduleOptions(ComponentCatalog.PLANE_FRAME_TRAINER, true);
        assertTrue(trainer.contains(ComponentCatalog.MODULE_WARHEAD));
        assertTrue(trainer.contains(ComponentCatalog.MODULE_STORAGE));
        assertFalse(trainer.contains(ComponentCatalog.MODULE_PAYLOAD_BAY));
        assertFalse(trainer.contains(ComponentCatalog.MODULE_DART_GUN));
        assertFalse(trainer.contains(ComponentCatalog.MODULE_ROCKET_POD));
        assertFalse(trainer.contains(ComponentCatalog.MODULE_TARGETING));

        List<ComponentStats> spotter = AssemblySlotRules.moduleOptions(ComponentCatalog.PLANE_FRAME_SCOUT, true);
        assertTrue(spotter.contains(ComponentCatalog.MODULE_TARGETING));
        assertTrue(spotter.contains(ComponentCatalog.MODULE_SIGNAL_RELAY));
        assertTrue(spotter.contains(ComponentCatalog.MODULE_LIQUID_TANK));
        assertTrue(spotter.contains(ComponentCatalog.MODULE_EW_JAMMER));
        assertEquals(6, spotter.size());
    }

    @Test
    void firmwareOptionsRespectMinimumFrameSize() {
        assertEquals(List.of(ComponentCatalog.FIRMWARE_COMPANION, ComponentCatalog.FIRMWARE_SCOUT,
                ComponentCatalog.FIRMWARE_TRADER, ComponentCatalog.FIRMWARE_COURIER,
                ComponentCatalog.FIRMWARE_FARMER),
            AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_CINEWHOOP));
        assertEquals(7, AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_5INCH).size());
        assertTrue(AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_TINY_WHOOP).isEmpty());
    }
}
