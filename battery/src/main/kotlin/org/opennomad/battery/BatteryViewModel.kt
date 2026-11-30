package org.opennomad.battery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Veja [BatteryUiState] para o manual de uso na interface. */
class BatteryViewModel(source: BatterySource) : ViewModel() {

    private val estimator = BatteryEstimator()

    val state: StateFlow<BatteryUiState> = source.readings()
        .map { reading ->
            val estimate = estimator.add(
                reading.timestampMillis, reading.percent, reading.isCharging
            )
            BatteryUiState(
                isReady = true,
                percent = reading.percent,
                isCharging = reading.isCharging,
                powerSource = reading.powerSource,
                temperatureCelsius = reading.temperatureCelsius,
                averageDrainPercentPerHour = estimate.drainPercentPerHour,
                estimatedRemainingMinutes = estimate.remainingMinutes
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BatteryUiState())

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory {
            val app = context.applicationContext
            return viewModelFactory {
                initializer { BatteryViewModel(AndroidBatterySource(app)) }
            }
        }
    }
}
