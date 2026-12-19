package com.foodsharing;

import com.foodsharing.util.HaversineUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HaversineUtilTest {

    @Test
    void samePointReturnsZeroDistance() {
        double km = HaversineUtil.distanceKm(17.968901, 79.594054, 17.968901, 79.594054);
        assertEquals(0.0, km, 0.001);
    }

    @Test
    void warangalToHyderabadDistanceIsRealistic() {
        // Warangal (~17.9689, 79.5941) to Hyderabad (~17.3850, 78.4867) is ~134 km straight-line
        double km = HaversineUtil.distanceKm(17.968901, 79.594054, 17.385044, 78.486671);
        assertTrue(km > 125.0 && km < 145.0, "Expected ~134 km, got " + km);
    }

    @Test
    void nearbyWarangalLocationsAreWithinFiveKm() {
        // Hanamkonda to Nakkalagutta
        double km = HaversineUtil.distanceKm(18.000142, 79.560856, 18.006214, 79.566322);
        assertTrue(km > 0.5 && km < 2.0, "Expected ~0.9 km, got " + km);
    }
}
