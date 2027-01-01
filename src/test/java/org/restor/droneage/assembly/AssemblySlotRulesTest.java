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
        assertFalse(modules.contains(ComponentCatalog.MODULE_TARGETING));
        assertEquals(5, modules.size());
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
        assertEquals(3, spotter.size());
    }

    @Test
    void firmwareOptionsRespectMinimumFrameSize() {
        assertEquals(List.of(ComponentCatalog.FIRMWARE_COMPANION, ComponentCatalog.FIRMWARE_SCOUT,
                ComponentCatalog.FIRMWARE_TRADER),
            AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_CINEWHOOP));
        assertEquals(4, AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_5INCH).size());
        assertTrue(AssemblySlotRules.firmwareOptions(ComponentCatalog.FRAME_TINY_WHOOP).isEmpty());
    }
}
