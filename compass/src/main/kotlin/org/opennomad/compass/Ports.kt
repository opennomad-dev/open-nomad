package org.opennomad.compass

import kotlinx.coroutines.flow.Flow

/** Leitura da bússola. [magneticHeadingDegrees] é relativo ao norte magnético (0..360). */
data class HeadingReading(
    val magneticHeadingDegrees: Float,
    val accuracy: SensorAccuracy
)

/** Posição do GPS. [declinationDegrees] é a diferença entre norte magnético e verdadeiro neste local. */
data class LocationReading(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val accuracyMeters: Float? = null,
    val declinationDegrees: Float = 0f
)

/** Interface do sensor de bússola (nos testes usamos uma versão falsa). */
interface HeadingSensor {
    val isAvailable: Boolean
    fun headings(): Flow<HeadingReading>
}

/** Interface do GPS (nos testes usamos uma versão falsa). */
interface LocationSource {
    fun locations(): Flow<LocationReading>
}
