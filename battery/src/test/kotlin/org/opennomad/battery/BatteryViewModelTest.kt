package org.opennomad.battery

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeBattery : BatterySource {
    val flow = MutableSharedFlow<BatteryReading>(replay = 1)
    override fun readings(): Flow<BatteryReading> = flow
}

@OptIn(ExperimentalCoroutinesApi::class)
class BatteryViewModelTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun startsNotReady() {
        val vm = BatteryViewModel(FakeBattery())
        assertFalse(vm.state.value.isReady)
    }

    @Test fun readingsBecomeState() = runTest {
        val fake = FakeBattery()
        val vm = BatteryViewModel(fake)
        val minute = 60_000L

        fake.flow.emit(BatteryReading(100, false, PowerSource.NONE, 30.5f, 0))
        fake.flow.emit(BatteryReading(95, false, PowerSource.NONE, 31.0f, 30 * minute))

        val s = vm.state.value
        assertTrue(s.isReady)
        assertEquals(95, s.percent)
        assertEquals(570, s.estimatedRemainingMinutes)
        assertEquals(31.0f, s.temperatureCelsius!!, 0.01f)
    }
}
