package org.opennomad.battery

import kotlinx.coroutines.flow.Flow

data class BatteryReading(
    val percent: Int,
    val isCharging: Boolean,
    val powerSource: PowerSource,
    val temperatureCelsius: Float?,
    val timestampMillis: Long
)

/** Interface da fonte de dados da bateria (nos testes usamos uma versão falsa). */
interface BatterySource {
    fun readings(): Flow<BatteryReading>
}
