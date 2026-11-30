package org.opennomad.compass

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object CompassMath {
    private val labels = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")

    /** Converte qualquer ângulo para o intervalo 0 até menos de 360. */
    fun normalize(degrees: Float): Float {
        val r = degrees % 360f
        return if (r < 0f) r + 360f else r
    }

    /** Ângulo -> ponto cardeal (8 direções). */
    fun cardinal(degrees: Float): String {
        val index = ((normalize(degrees) + 22.5f) / 45f).toInt() % 8
        return labels[index]
    }

    fun decimal(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)

    fun dms(latitude: Double, longitude: Double): String =
        toDms(latitude, 'N', 'S') + " " + toDms(longitude, 'E', 'W')

    fun toDms(value: Double, positive: Char, negative: Char): String {
        val hemisphere = if (value >= 0) positive else negative
        val absolute = abs(value)
        var degrees = absolute.toInt()
        val minutesFull = (absolute - degrees) * 60
        var minutes = minutesFull.toInt()
        var seconds = ((minutesFull - minutes) * 60).roundToInt()
        if (seconds == 60) { seconds = 0; minutes++ }
        if (minutes == 60) { minutes = 0; degrees++ }
        return String.format(Locale.US, "%d°%02d'%02d\"%c", degrees, minutes, seconds, hemisphere)
    }
}
