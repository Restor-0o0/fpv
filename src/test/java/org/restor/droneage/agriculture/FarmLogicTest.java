package org.restor.droneage.agriculture;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.restor.droneage.assembly.ComponentFit;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.component.ModuleType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FarmLogicTest {
    @Test
    void fieldRadiusMathClampsAndCyclesSteps() {
        assertEquals(4, FarmMath.clampRadius(1));
        assertEquals(24, FarmMath.clampRadius(99));
        assertEquals(8, FarmMath.nextRadius(4));
        assertEquals(24, FarmMath.nextRadius(16));
        assertEquals(4, FarmMath.nextRadius(24));
        assertTrue(FarmMath.inRadius(0, 0, 8));
        assertTrue(FarmMath.inRadius(8, 0, 8));
        assertTrue(FarmMath.inRadius(5, 6, 8));
        assertFalse(FarmMath.inRadius(6, 6, 8));
        assertEquals(17, FarmMath.sideLength(8));
    }

    @Test
    void supplyStoresWaterAndSeedsWithinCaps() {
        CompoundTag data = new CompoundTag();
        FarmSupply supply = new FarmSupply(data);
        assertEquals(1000, supply.addWater(1000));
        assertEquals(3000, supply.addWater(5000));
        assertEquals(4000, supply.getWater());
        assertTrue(supply.consumeWater(1500));
        assertEquals(2500, supply.getWater());
        assertFalse(supply.consumeWater(3000));

        assertEquals(32, supply.addSeeds("minecraft:wheat_seeds", 32));
        assertEquals(32, supply.addSeeds("minecraft:wheat_seeds", 64));
        assertEquals(0, supply.addSeeds("minecraft:carrot", 5));
        assertTrue(supply.consumeSeed());
        assertEquals(63, supply.getSeeds());
        assertEquals("minecraft:wheat_seeds", supply.getSeedItem());
    }

    @Test
    void supplyCursorAndEmptySeedTypeReset() {
        CompoundTag data = new CompoundTag();
        FarmSupply supply = new FarmSupply(data);
        supply.setCursor(14);
        assertEquals(14, supply.getCursor());
        supply.addSeeds("minecraft:carrot", 1);
        assertTrue(supply.consumeSeed());
        assertEquals(0, supply.getSeeds());
        assertEquals("", supply.getSeedItem());
        assertEquals(64, supply.addSeeds("minecraft:potato", 99));
    }

    @Test
    void agriModulesAndFarmerFirmwareAreWired() {
        for (ModuleType type : new ModuleType[]{ModuleType.SPRAYER, ModuleType.SEEDER,
            ModuleType.HARVESTER, ModuleType.WEEDER}) {
            assertTrue(FieldOperations.isAgriModule(type), type.name());
            assertTrue(ComponentCatalog.MODULES.stream().anyMatch(
                s -> ComponentCatalog.MODULE_TYPES.get(s) == type), type.name());
        }
        assertFalse(FieldOperations.isAgriModule(ModuleType.STORAGE));
        assertEquals(FirmwareType.FARMER, ComponentCatalog.FIRMWARE_TYPES.get(ComponentCatalog.FIRMWARE_FARMER));
        assertTrue(FirmwareType.FARMER.modes().contains(org.restor.droneage.entity.DroneMode.FARM));
        assertTrue(ComponentFit.module(5.0f, false, ModuleType.HARVESTER));
        assertFalse(ComponentFit.module(9.0f, true, ModuleType.SPRAYER));
    }
}
