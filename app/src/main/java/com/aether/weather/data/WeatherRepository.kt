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
                        todayHours = emptyList(),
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
            val label = reverseGeocode(device.first, device.second) ?: "Current location"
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

    @Suppress("DEPRECATION")
    private fun reverseGeocode(lat: Double, lon: Double): String? {
        return runCatching {
            if (!Geocoder.isPresent()) return null
            val geocoder = Geocoder(context, Locale.getDefault())
            val results = geocoder.getFromLocation(lat, lon, 1)
            val first = results?.firstOrNull() ?: return null
            first.locality ?: first.subAdminArea ?: first.adminArea ?: first.countryName
        }.getOrNull()
    }
}
