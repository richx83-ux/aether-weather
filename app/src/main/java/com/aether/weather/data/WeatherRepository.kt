package com.aether.weather.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import kotlin.coroutines.resume

class WeatherRepository(
    private val context: Context,
    private val api: OpenMeteoClient = OpenMeteoClient(),
    private val cache: WeatherCache = WeatherCache(context)
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun searchPlaces(query: String): List<GeoPlace> = withContext(Dispatchers.IO) {
        api.searchPlaces(query)
    }

    suspend fun loadWeather(settings: UserSettings): Pair<WeatherBundle, WeatherUiStatus> =
        withContext(Dispatchers.IO) {
            val target = resolveLocation(settings)
            try {
                val response = api.fetchForecast(target.latitude, target.longitude)
                val bundle = ForecastMapper.toBundle(response, target.name)
                val raw = json.encodeToString(ForecastResponse.serializer(), response)
                cache.save(bundle, raw)
                bundle to WeatherUiStatus.Live
            } catch (e: Exception) {
                val cached = cache.load()
                if (cached != null) {
                    cached to WeatherUiStatus.OfflineCache()
                } else {
                    WeatherBundle(
                        placeName = target.name,
                        latitude = target.latitude,
                        longitude = target.longitude,
                        timezone = "UTC",
                        fetchedAtMillis = 0L,
                        current = CurrentWeather(0.0, 0.0, 0, true, 0.0, 0.0),
                        nextHours = emptyList(),
                        days = emptyList()
                    ) to WeatherUiStatus.EmptyError(
                        e.message ?: "No connection and nothing saved yet."
                    )
                }
            }
        }

    private data class Target(val name: String, val latitude: Double, val longitude: Double)

    private suspend fun resolveLocation(settings: UserSettings): Target {
        if (settings.locationMode == LocationMode.Fixed) {
            return Target(settings.fixedPlaceName, settings.fixedLatitude, settings.fixedLongitude)
        }
        val device = currentDeviceLocation()
        if (device != null) {
            // City-first label (never region/admin1 alone when a place name exists).
            val label = reverseGeocodeCity(device.first, device.second) ?: "Current location"
            return Target(label, device.first, device.second)
        }
        // Fallback when permission missing / location unavailable
        return Target(settings.fixedPlaceName.ifBlank { "London" }, 51.5074, -0.1278)
    }

    @SuppressLint("MissingPermission")
    private suspend fun currentDeviceLocation(): Pair<Double, Double>? {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (fine != PackageManager.PERMISSION_GRANTED && coarse != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine { cont ->
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }
            client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) cont.resume(loc.latitude to loc.longitude)
                    else {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (last != null) cont.resume(last.latitude to last.longitude)
                                else cont.resume(null)
                            }
                            .addOnFailureListener { cont.resume(null) }
                    }
                }
                .addOnFailureListener { cont.resume(null) }
        }
    }

    /**
     * Resolve a city/locality label for GPS.
     * 1) Open-Meteo reverse → [GeoPlace.name] (city)
     * 2) Android Geocoder with city-first field order (locality before adminArea)
     */
    private fun reverseGeocodeCity(lat: Double, lon: Double): String? {
        val fromOpenMeteo = runCatching { api.reverseGeocode(lat, lon) }.getOrNull()
        if (fromOpenMeteo != null) {
            return fromOpenMeteo.primaryLabel
        }
        return reverseGeocodeAndroid(lat, lon)
    }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeAndroid(lat: Double, lon: Double): String? {
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lon, 3)
            for (address in results.orEmpty()) {
                val label = PlaceLabels.fromAndroidAddress(
                    locality = address.locality,
                    subLocality = address.subLocality,
                    featureName = address.featureName,
                    thoroughfare = address.thoroughfare,
                    subAdminArea = address.subAdminArea,
                    adminArea = address.adminArea,
                    countryName = address.countryName
                )
                // Prefer a result that resolved to locality/subLocality/feature — not bare admin.
                if (address.locality != null || address.subLocality != null) {
                    return label
                }
                if (label != null &&
                    !label.equals(address.adminArea, ignoreCase = true)
                ) {
                    return label
                }
            }
            // Last resort: first address city-first chain (may be admin if nothing else).
            val first = results?.firstOrNull() ?: return null
            PlaceLabels.fromAndroidAddress(
                locality = first.locality,
                subLocality = first.subLocality,
                featureName = first.featureName,
                thoroughfare = first.thoroughfare,
                subAdminArea = first.subAdminArea,
                adminArea = first.adminArea,
                countryName = first.countryName
            )
        }.getOrNull()
    }
}
