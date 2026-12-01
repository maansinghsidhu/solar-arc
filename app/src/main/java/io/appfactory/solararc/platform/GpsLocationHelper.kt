package io.appfactory.solararc.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import io.appfactory.solararc.domain.model.GeoCoordinate

object GpsLocationHelper {
    fun hasLocationPermission(context: Context): Boolean {
        val fine =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        val coarse =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun readBestLastKnownLocation(context: Context): GeoCoordinate? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val best: Location? =
            if (hasLocationPermission(context) && manager != null) {
                val providers =
                    listOf(
                        LocationManager.GPS_PROVIDER,
                        LocationManager.NETWORK_PROVIDER,
                        LocationManager.PASSIVE_PROVIDER,
                    )
                providers
                    .mapNotNull { provider ->
                        runCatching {
                            @Suppress("MissingPermission")
                            manager.getLastKnownLocation(provider)
                        }.getOrNull()
                    }
                    .maxByOrNull { it.time }
            } else {
                null
            }
        return best?.let {
            GeoCoordinate(
                latitudeDeg = it.latitude.coerceIn(-90.0, 90.0),
                longitudeDeg = it.longitude.coerceIn(-180.0, 180.0),
                elevationMeters = if (it.hasAltitude()) it.altitude else 0.0,
            )
        }
    }
}
