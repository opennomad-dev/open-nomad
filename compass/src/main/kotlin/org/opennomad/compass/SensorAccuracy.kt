package org.opennomad.compass

import android.hardware.SensorManager

/** Qualidade da leitura do sensor. Se for LOW/UNRELIABLE, peça ao usuário para calibrar (movimento em "8"). */
enum class SensorAccuracy {
    UNKNOWN, UNRELIABLE, LOW, MEDIUM, HIGH;

    companion object {
        fun fromAndroid(value: Int): SensorAccuracy = when (value) {
            SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> HIGH
            SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> MEDIUM
            SensorManager.SENSOR_STATUS_ACCURACY_LOW -> LOW
            SensorManager.SENSOR_STATUS_UNRELIABLE -> UNRELIABLE
            else -> UNKNOWN
        }
    }
}
