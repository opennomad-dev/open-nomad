package org.opennomad.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryEstimatorTest {
    private val minute = 60_000L

    @Test fun noEstimateWithoutEnoughData() {
        val e = BatteryEstimator()
        e.add(0, 100, false)
        val r = e.add(2 * minute, 99, false)
        assertNull(r.remainingMinutes)
    }

    @Test fun estimatesDrainAndRemaining() {
        val e = BatteryEstimator()
        e.add(0, 100, false)
        val r = e.add(30 * minute, 95, false)
        assertEquals(10f, r.drainPercentPerHour!!, 0.01f)
        assertEquals(570, r.remainingMinutes)
    }

    @Test fun chargingClearsEstimate() {
        val e = BatteryEstimator()
        e.add(0, 100, false)
        e.add(30 * minute, 95, false)
        val r = e.add(40 * minute, 96, true)
        assertNull(r.drainPercentPerHour)
        assertNull(r.remainingMinutes)
    }

    @Test fun percentGoingUpResetsHistory() {
        val e = BatteryEstimator()
        e.add(0, 50, false)
        val r = e.add(30 * minute, 60, false)
        assertNull(r.remainingMinutes)
    }
}
