package org.opennomad.compass

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn

/** Veja [CompassUiState] para o manual de uso na interface. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompassViewModel(
    private val headingSensor: HeadingSensor,
    private val locationSource: LocationSource
) : ViewModel() {

    private val permissionGranted = MutableStateFlow(false)

    private val headings: Flow<HeadingReading?> = headingSensor.headings()
        .map<HeadingReading, HeadingReading?> { it }
        .onStart { emit(null) }

    private val locations: Flow<LocationReading?> = permissionGranted.flatMapLatest { granted ->
        if (granted) {
            locationSource.locations()
                .map<LocationReading, LocationReading?> { it }
                .onStart { emit(null) }
        } else {
            flowOf(null)
        }
    }

    val state: StateFlow<CompassUiState> =
        combine(headings, locations, permissionGranted) { heading, location, granted ->
            buildState(heading, location, granted)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CompassUiState())

    /** A tela chama isso com o resultado do pedido de permissão ACCESS_FINE_LOCATION. */
    fun onLocationPermissionResult(granted: Boolean) {
        permissionGranted.value = granted
    }

    private fun buildState(
        heading: HeadingReading?,
        location: LocationReading?,
        granted: Boolean
    ): CompassUiState {
        val declination = location?.declinationDegrees ?: 0f
        val degrees = heading
            ?.let { CompassMath.normalize(it.magneticHeadingDegrees + declination) }
            ?: 0f
        return CompassUiState(
            headingDegrees = degrees,
            direction = CompassMath.cardinal(degrees),
            isTrueNorth = heading != null && location != null,
            latitude = location?.latitude,
            longitude = location?.longitude,
            altitudeMeters = location?.altitudeMeters,
            locationAccuracyMeters = location?.accuracyMeters,
            coordinatesDecimal = location?.let { CompassMath.decimal(it.latitude, it.longitude) },
            coordinatesDms = location?.let { CompassMath.dms(it.latitude, it.longitude) },
            accuracy = heading?.accuracy ?: SensorAccuracy.UNKNOWN,
            hasLocationPermission = granted,
            isCompassAvailable = headingSensor.isAvailable
        )
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val app = context.applicationContext
            return viewModelFactory {
                initializer {
                    CompassViewModel(AndroidHeadingSensor(app), AndroidLocationSource(app))
                }
            }
        }
    }
}
