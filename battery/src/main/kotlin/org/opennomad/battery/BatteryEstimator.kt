package org.opennomad.battery

import kotlin.math.roundToInt

/**
 * Estima o consumo e a duração restante olhando a queda de % numa janela de tempo.
 * Lógica pura (sem Android), fácil de testar.
 */
class BatteryEstimator(
    private val windowMillis: Long = 2 * 60 * 60_000L,
    private val minSpanMillis: Long = 5 * 60_000L
) {
    private data class Sample(val timeMillis: Long, val percent: Int)

    data class Estimate(val drainPercentPerHour: Float?, val remainingMinutes: Int?)

    private val samples = ArrayDeque<Sample>()

    fun add(timeMillis: Long, percent: Int, isCharging: Boolean): Estimate {
        if (isCharging) {
            samples.clear()
            return Estimate(null, null)
        }
        if (samples.isNotEmpty() && percent > samples.last().percent) {
            samples.clear()
        }
        samples.addLast(Sample(timeMillis, percent))
        while (samples.size > 1 && timeMillis - samples.first().timeMillis > windowMillis) {
            samples.removeFirst()
        }

        val first = samples.first()
        val last = samples.last()
        val span = last.timeMillis - first.timeMillis
        val drop = first.percent - last.percent
        if (span < minSpanMillis || drop <= 0) return Estimate(null, null)

        val perHour = drop * 3_600_000f / span
        val remaining = (last.percent / perHour * 60f).roundToInt()
        return Estimate(perHour, remaining)
    }
}
