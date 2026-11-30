package org.opennomad.compass

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class FakeHeading : HeadingSensor {
    val flow = MutableSharedFlow<HeadingReading>(replay = 1)
    override val isAvailable = true
    override fun headings(): Flow<HeadingReading> = flow
}

private class FakeLocation : LocationSource {
    val flow = MutableSharedFlow<LocationReading>(replay = 1)
    override fun locations(): Flow<LocationReading> = flow
}

@OptIn(ExperimentalCoroutinesApi::class)
class CompassViewModelTest {

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test fun withoutPermissionThereAreNoCoordinates() = runTest {
        val heading = FakeHeading()
        val vm = CompassViewModel(heading, FakeLocation())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        heading.flow.emit(HeadingReading(90f, SensorAccuracy.HIGH))
        runCurrent()

        val s = vm.state.value
        assertEquals(90f, s.headingDegrees, 0.01f)
        assertEquals("E", s.direction)
        assertFalse(s.hasLocationPermission)
        assertFalse(s.isTrueNorth)
        assertNull(s.coordinatesDecimal)
    }

    @Test fun headingAndLocationAreCombinedWithDeclination() = runTest {
        val heading = FakeHeading()
        val location = FakeLocation()
        val vm = CompassViewModel(heading, location)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        vm.onLocationPermissionResult(true)
        heading.flow.emit(HeadingReading(90f, SensorAccuracy.HIGH))
        location.flow.emit(
            LocationReading(-23.55, -46.63, altitudeMeters = 700.0, accuracyMeters = 5f, declinationDegrees = -22f)
        )
        runCurrent()

        val s = vm.state.value
        assertEquals(68f, s.headingDegrees, 0.01f)
        assertEquals("E", s.direction)
        assertTrue(s.isTrueNorth)
        assertTrue(s.hasLocationPermission)
        assertNotNull(s.coordinatesDms)
        assertEquals(-23.55, s.latitude!!, 0.0001)
    }
}
