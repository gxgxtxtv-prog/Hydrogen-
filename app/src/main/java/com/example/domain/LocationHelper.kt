package com.example.domain

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class ResolvedLocationResult(
    val cityNameAr: String,
    val latitude: Double,
    val longitude: Double,
    val tzOffsetHours: Double,
    val accuracyMeters: Float,
    val provider: String,
    val recommendedMethod: Int?
)

object LocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationServiceEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = manager.getProviders(true)
        var bestLocation: Location? = null
        for (provider in providers) {
            val l = try {
                manager.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            }
            if (l != null) {
                val isSignificantlyNewer = bestLocation == null || (l.time - bestLocation.time) > 120_000L
                val isMoreAccurate = bestLocation == null || l.accuracy < bestLocation.accuracy
                if (isSignificantlyNewer || (bestLocation.time - l.time <= 120_000L && isMoreAccurate)) {
                    bestLocation = l
                }
            }
        }
        return bestLocation
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchAccurateCurrentLocation(context: Context): ResolvedLocationResult? = withContext(Dispatchers.Main) {
        if (!hasLocationPermission(context)) return@withContext null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@withContext null

        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        val freshFixes = withTimeoutOrNull(8_500L) {
            coroutineScope {
                candidateProviders.map { provider ->
                    async { requestSingleFix(context, manager, provider) }
                }.awaitAll().filterNotNull()
            }
        }.orEmpty()

        val bestFresh = freshFixes.minByOrNull { it.accuracy }
        val fallbackLast = getBestLastKnownLocation(context)
        val chosen = when {
            bestFresh != null && fallbackLast == null -> bestFresh
            bestFresh != null && fallbackLast != null -> {
                if (bestFresh.accuracy <= fallbackLast.accuracy * 1.5f || (bestFresh.time - fallbackLast.time) > 120_000L) {
                    bestFresh
                } else {
                    fallbackLast
                }
            }
            else -> fallbackLast
        } ?: return@withContext null

        resolveCoordinatesToCity(context, chosen)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        manager: LocationManager,
        provider: String
    ): Location? = suspendCancellableCoroutine { cont ->
        val cancelSignal = CancellationSignal()
        cont.invokeOnCancellation {
            try {
                cancelSignal.cancel()
            } catch (_: Exception) {
            }
        }
        try {
            LocationManagerCompat.getCurrentLocation(
                manager,
                provider,
                cancelSignal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                if (cont.isActive) {
                    cont.resume(location)
                }
            }
        } catch (_: Exception) {
            if (cont.isActive) cont.resume(null)
        }
    }

    suspend fun resolveCoordinatesToCity(context: Context, location: Location): ResolvedLocationResult =
        withContext(Dispatchers.IO) {
            val lat = location.latitude
            val lon = location.longitude
            val tz = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
            val address = reverseGeocodeArabic(context, lat, lon)

            val locality = listOfNotNull(
                address?.locality?.takeIf { it.isNotBlank() },
                address?.subAdminArea?.takeIf { it.isNotBlank() },
                address?.adminArea?.takeIf { it.isNotBlank() }
            ).distinct().take(2).joinToString("، ")

            val nearestCurated = findNearestCuratedCity(lat, lon, maxDistanceKm = 55.0)
            val resolvedName = when {
                locality.isNotBlank() -> {
                    val country = address?.countryName?.takeIf { it.isNotBlank() && !locality.contains(it) }
                    if (country != null && !locality.contains("،")) "$locality، $country" else locality
                }
                nearestCurated != null -> nearestCurated.nameAr
                else -> String.format(Locale.US, "موقعي (%.2f, %.2f)", lat, lon)
            }

            val recommendedMethod = detectCalculationMethod(
                countryCode = address?.countryCode,
                lat = lat,
                lon = lon,
                nearestCurated = nearestCurated
            )

            ResolvedLocationResult(
                cityNameAr = resolvedName,
                latitude = lat,
                longitude = lon,
                tzOffsetHours = tz,
                accuracyMeters = location.accuracy,
                provider = location.provider ?: "gps",
                recommendedMethod = recommendedMethod
            )
        }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeArabic(context: Context, lat: Double, lon: Double): Address? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale("ar"))
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(3_500L) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    }
                }
            } else {
                geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun detectCalculationMethod(
        countryCode: String?,
        lat: Double,
        lon: Double,
        nearestCurated: CityInfo? = null
    ): Int {
        return when (countryCode?.uppercase(Locale.US)) {
            "EG" -> 1 // Egyptian General Authority of Survey
            "SA", "KW", "AE", "QA", "BH", "OM", "YE" -> 0 // Umm al-Qura
            "US", "CA" -> 3 // ISNA
            else -> nearestCurated?.recommendedMethod ?: when {
                lat in 21.0..32.0 && lon in 24.5..36.0 -> 1 // Egypt fallback bounds
                lat in 12.0..32.0 && lon in 34.5..60.0 -> 0 // Arabian Peninsula fallback
                else -> 2 // Muslim World League
            }
        }
    }

    private fun findNearestCuratedCity(lat: Double, lon: Double, maxDistanceKm: Double): CityInfo? {
        return PrayerCalculator.curatedCities
            .map { it to distanceKm(lat, lon, it.lat, it.lon) }
            .filter { it.second <= maxDistanceKm }
            .minByOrNull { it.second }
            ?.first
    }

    private fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
