package ua.kpi.practical_work.pr4.pz16

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import androidx.core.content.ContextCompat
import ua.kpi.practical_work.pr4.core.GeoPoint

/**
 * Компонент взаємодії з геолокаційним сервісом Android (LocationManager).
 * Забезпечує перевірку дозволів, підписку на оновлення GPS/Network і коректне звільнення ресурсів.
 */
class LocationTracker(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private var activeListener: LocationListener? = null

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isGpsEnabled(): Boolean =
        locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

    @SuppressLint("MissingPermission")
    fun startUpdates(onLocationChanged: (GeoPoint, String) -> Unit) {
        if (!hasLocationPermission()) return
        stopUpdates()

        // Спершу намагаємося отримати останню відому позицію для миттєвого відображення
        val lastKnown = getBestLastKnownLocation()
        if (lastKnown != null) {
            onLocationChanged(
                GeoPoint(lastKnown.latitude, lastKnown.longitude),
                "GPS (остання зафіксована позиція)"
            )
        }

        val listener = LocationListener { location ->
            onLocationChanged(
                GeoPoint(location.latitude, location.longitude),
                "GPS у реальному часі (${location.provider})"
            )
        }
        activeListener = listener

        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                5000L, // мінімальний інтервал 5 с для економії акумулятора
                15f,   // мінімальне зміщення 15 м
                listener
            )
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            locationManager.requestLocationUpdates(
                LocationManager.NETWORK_PROVIDER,
                5000L,
                15f,
                listener
            )
        }
    }

    fun stopUpdates() {
        activeListener?.let { locationManager.removeUpdates(it) }
        activeListener = null
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(): Location? {
        val providers = locationManager.getProviders(true)
        var best: Location? = null
        for (provider in providers) {
            val loc = locationManager.getLastKnownLocation(provider) ?: continue
            if (best == null || loc.accuracy < best.accuracy) {
                best = loc
            }
        }
        return best
    }
}