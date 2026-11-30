package org.opennomad.compass

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.GeomagneticField
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/** GPS puro (sem Google Play Services, funciona offline e sem internet). */
class AndroidLocationSource(private val context: Context) : LocationSource {

    @SuppressLint("MissingPermission")
    override fun locations(): Flow<LocationReading> = callbackFlow {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(location.toReading())
            }

            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}

            @Deprecated("Obrigatório em Android antigo")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }

        try {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                trySend(it.toReading())
            }
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, 2000L, 1f, listener, Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            close()
            return@callbackFlow
        } catch (e: IllegalArgumentException) {
            close()
            return@callbackFlow
        }

        awaitClose { manager.removeUpdates(listener) }
    }.conflate()

    private fun Location.toReading(): LocationReading {
        val declination = GeomagneticField(
            latitude.toFloat(),
            longitude.toFloat(),
            (if (hasAltitude()) altitude else 0.0).toFloat(),
            System.currentTimeMillis()
        ).declination
        return LocationReading(
            latitude = latitude,
            longitude = longitude,
            altitudeMeters = if (hasAltitude()) altitude else null,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
            declinationDegrees = declination
        )
    }
}
