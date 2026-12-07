package com.aether.weather.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class OpenMeteoClient(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
    private val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }
) {
    fun fetchForecast(latitude: Double, longitude: Double): ForecastResponse {
        val url = "https://api.open-meteo.com/v1/forecast".toHttpUrl().newBuilder()
            .addQueryParameter("latitude", latitude.toString())
            .addQueryParameter("longitude", longitude.toString())
            .addQueryParameter("timezone", "auto")
            .addQueryParameter(
                "current",
                "temperature_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m"
            )
            .addQueryParameter(
                "hourly",
                "temperature_2m,apparent_temperature,precipitation_probability,precipitation," +
                    "weather_code,is_day,wind_speed_10m"
            )
            .addQueryParameter(
                "daily",
                "weather_code,temperature_2m_max,temperature_2m_min,apparent_temperature_max,precipitation_sum,precipitation_probability_max,wind_speed_10m_max"
            )
            .addQueryParameter("forecast_days", "10")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AetherWeather/1.0 (Android; Open-Meteo attribution)")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Open-Meteo forecast HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            return json.decodeFromString(ForecastResponse.serializer(), body)
        }
    }

    fun searchPlaces(query: String): List<GeoPlace> {
        if (query.isBlank()) return emptyList()
        val url = "https://geocoding-api.open-meteo.com/v1/search".toHttpUrl().newBuilder()
            .addQueryParameter("name", query.trim())
            .addQueryParameter("count", "6")
            .addQueryParameter("language", "en")
            .addQueryParameter("format", "json")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AetherWeather/1.0 (Android; Open-Meteo attribution)")
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Open-Meteo geocoding HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            val parsed = json.decodeFromString(GeocodingResponse.serializer(), body)
            return parsed.results.orEmpty().map { it.toGeoPlace() }
        }
    }

    /**
     * Reverse geocode lat/lon to a city-level place.
     * Open-Meteo has no reverse endpoint — uses Nominatim (OSM) and picks
     * city/town/village over county/state (e.g. Birmingham not West Midlands).
     */
    fun reverseGeocode(latitude: Double, longitude: Double): GeoPlace? {
        val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl().newBuilder()
            .addQueryParameter("lat", latitude.toString())
            .addQueryParameter("lon", longitude.toString())
            .addQueryParameter("format", "json")
            .addQueryParameter("addressdetails", "1")
            // zoom 10 ≈ city; avoids street-level noise while staying below region
            .addQueryParameter("zoom", "10")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "AetherWeather/1.0 (Android; Open-Meteo + Nominatim reverse)")
            .get()
            .build()

        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string().orEmpty()
            val parsed = runCatching {
                json.decodeFromString(NominatimReverse.serializer(), body)
            }.getOrNull() ?: return null
            val addr = parsed.address
            val city = sequenceOf(
                addr?.city,
                addr?.town,
                addr?.village,
                addr?.municipality,
                addr?.cityDistrict,
                addr?.suburb,
                parsed.name
            ).mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
                .firstOrNull { candidate ->
                    !candidate.equals(addr?.county, ignoreCase = true) &&
                        !candidate.equals(addr?.state, ignoreCase = true) &&
                        !candidate.equals(addr?.stateDistrict, ignoreCase = true) &&
                        !candidate.equals(addr?.country, ignoreCase = true)
                }
                ?: sequenceOf(addr?.city, addr?.town, addr?.village, addr?.municipality, parsed.name)
                    .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }
                    .firstOrNull()
                ?: return null
            val region = addr?.stateDistrict ?: addr?.county ?: addr?.state
            GeoPlace(
                id = parsed.placeId ?: 0L,
                name = city,
                country = addr?.country,
                admin1 = region,
                latitude = latitude,
                longitude = longitude,
                timezone = null
            )
        }
    }

    private fun GeocodingResult.toGeoPlace() = GeoPlace(
        id = id,
        name = name,
        country = country,
        admin1 = admin1,
        latitude = latitude,
        longitude = longitude,
        timezone = timezone
    )
}

@Serializable
private data class NominatimReverse(
    @SerialName("place_id") val placeId: Long? = null,
    val name: String? = null,
    val address: NominatimAddress? = null
)

@Serializable
private data class NominatimAddress(
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val municipality: String? = null,
    @SerialName("city_district") val cityDistrict: String? = null,
    val suburb: String? = null,
    val county: String? = null,
    @SerialName("state_district") val stateDistrict: String? = null,
    val state: String? = null,
    val country: String? = null
)
