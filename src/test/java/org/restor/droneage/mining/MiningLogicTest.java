package org.restor.droneage.mining;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.restor.droneage.assembly.ComponentFit;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.component.ModuleType;
import org.restor.droneage.entity.DroneMode;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningLogicTest {
    @Test
    void drillTiersMatchBlockHardnessLimits() {
        assertTrue(MineMath.canDrill(1, 1.5f));
        assertFalse(MineMath.canDrill(1, 1.6f));
        assertTrue(MineMath.canDrill(2, 3.0f));
        assertFalse(MineMath.canDrill(2, 3.6f));
        assertTrue(MineMath.canDrill(3, 5.0f));
        assertFalse(MineMath.canDrill(3, -1.0f));
        assertEquals(3, MineMath.clampTier(99));
        assertEquals(2, MineMath.nextDepth(2) == 4 ? 2 : -1);
        assertEquals(8, MineMath.clampDepth(99));
    }

    @Test
    void mineSupplyUpgradesTierAndCountsSaplings() {
        CompoundTag data = new CompoundTag();
        MineSupply supply = new MineSupply(data);
        assertEquals(2, supply.getTier());
        assertFalse(supply.upgradeTier(1));
        assertFalse(supply.upgradeTier(2));
        assertTrue(supply.upgradeTier(3));
        assertEquals(3, supply.getTier());
        assertEquals(32, supply.addSaplings("minecraft:oak_sapling", 32));
        assertEquals(32, supply.addSaplings("minecraft:oak_sapling", 64));
        assertEquals(0, supply.addSaplings("minecraft:birch_sapling", 1));
        assertTrue(supply.consumeSapling());
        assertEquals(63, supply.getSaplings());
        supply.setCursor(12);
        assertEquals(12, supply.getCursor());
    }

    @Test
    void modesRequireMatchingModules() {
        assertTrue(MiningOperations.compatible(DroneMode.MINE, ModuleType.DRILL));
        assertTrue(MiningOperations.compatible(DroneMode.LUMBER, ModuleType.LUMBERJACK));
        assertTrue(MiningOperations.compatible(DroneMode.AQUATIC, ModuleType.AQUATIC_COLLECTOR));
        assertTrue(MiningOperations.compatible(DroneMode.SCAN, ModuleType.ORE_SCANNER));
        assertFalse(MiningOperations.compatible(DroneMode.MINE, ModuleType.LUMBERJACK));
        assertFalse(MiningOperations.compatible(DroneMode.SCAN, ModuleType.DRILL));
        assertFalse(MiningOperations.compatible(DroneMode.FARM, ModuleType.DRILL));
        assertTrue(DroneMode.MINE.isWorkMode());
        assertTrue(DroneMode.SCAN.isWorkMode());
        assertFalse(DroneMode.PATROL.isWorkMode());
        assertTrue(OreScanner.isOre("iron_ore"));
        assertTrue(OreScanner.isOre("deepslate_diamond_ore"));
        assertFalse(OreScanner.isOre("stone"));
    }

    @Test
    void minerModulesAndFirmwareAreInCatalog() {
        for (ModuleType type : new ModuleType[]{ModuleType.LUMBERJACK, ModuleType.AQUATIC_COLLECTOR, ModuleType.ORE_SCANNER}) {
            assertTrue(ComponentCatalog.MODULES.stream().anyMatch(
                s -> ComponentCatalog.MODULE_TYPES.get(s) == type), type.name());
            assertTrue(ComponentFit.module(5.0f, false, type), type.name());
        }
        assertEquals(FirmwareType.MINER, ComponentCatalog.FIRMWARE_TYPES.get(ComponentCatalog.FIRMWARE_MINER));
        assertTrue(FirmwareType.MINER.modes().containsAll(java.util.List.of(
            DroneMode.MINE, DroneMode.LUMBER, DroneMode.AQUATIC, DroneMode.SCAN)));
        assertFalse(FirmwareType.MINER.canFight());
    }
}
