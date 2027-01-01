package org.restor.droneage.energy;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyBufferTest {
    @Test
    void receiveRespectsCapacityAndReportsAcceptedAmount() {
        EnergyBuffer buffer = new EnergyBuffer(100);
        assertEquals(60, buffer.receive(60));
        assertEquals(40, buffer.receive(60));
        assertEquals(100, buffer.stored());
        assertEquals(0, buffer.receive(1));
        assertTrue(buffer.isFull());
    }

    @Test
    void extractAndConsumeNeverGoNegative() {
        EnergyBuffer buffer = new EnergyBuffer(50);
        buffer.receive(30);
        assertEquals(10, buffer.extract(10));
        assertTrue(buffer.tryConsume(20));
        assertFalse(buffer.tryConsume(1));
        assertEquals(0, buffer.stored());
        assertEquals(0, buffer.extract(5));
    }

    @Test
    void rejectsNonPositiveValuesAndClampsLoad() {
        EnergyBuffer buffer = new EnergyBuffer(20);
        assertEquals(0, buffer.receive(-5));
        assertEquals(0, buffer.receive(0));
        CompoundTag tag = new CompoundTag();
        tag.putInt("Energy", 999);
        buffer.load(tag);
        assertEquals(20, buffer.stored());
        tag.putInt("Energy", -4);
        buffer.load(tag);
        assertEquals(0, buffer.stored());
    }

    @Test
    void saveLoadRoundTripsStoredEnergy() {
        EnergyBuffer source = new EnergyBuffer(400);
        source.receive(123);
        CompoundTag tag = source.save();
        EnergyBuffer target = new EnergyBuffer(400);
        target.load(tag);
        assertEquals(123, target.stored());
        assertEquals(400, target.capacity());
    }

    @Test
    void solarGenerationFollowsDaySkyAndWeather() {
        assertEquals(SolarEnergy.CLEAR_PULSE, SolarEnergy.generation(true, true, false));
        assertEquals(SolarEnergy.RAIN_PULSE, SolarEnergy.generation(true, true, true));
        assertEquals(0, SolarEnergy.generation(true, false, false));
        assertEquals(0, SolarEnergy.generation(false, true, false));
        assertEquals(2.0f, SolarEnergy.boostMultiplier(true), 0.0001f);
        assertEquals(1.0f, SolarEnergy.boostMultiplier(false), 0.0001f);
    }
}
