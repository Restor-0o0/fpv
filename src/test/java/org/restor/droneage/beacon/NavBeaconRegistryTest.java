package org.restor.droneage.beacon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NavBeaconRegistryTest {
    @Test
    void labelSanitizerStripsControlCharactersAndTruncates() {
        assertEquals("Waypoint 1", NavBeaconRegistry.sanitize("  Waypoint\t1\n"));
        assertEquals("", NavBeaconRegistry.sanitize(null));
        String longLabel = "0123456789012345678901234567890123456789";
        assertEquals(32, NavBeaconRegistry.sanitize(longLabel).length());
        assertEquals("ab", NavBeaconRegistry.sanitize("a\u0000b"));
    }
}
