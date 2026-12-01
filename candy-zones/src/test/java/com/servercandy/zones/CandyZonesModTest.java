package com.servercandy.zones;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CandyZonesModTest {

    @Test
    void testModIdConstant() {
        assertEquals("candy_zones", CandyZonesMod.MOD_ID);
    }

    @Test
    void testLoggerNotNull() {
        assertNotNull(CandyZonesMod.LOGGER);
    }
}
