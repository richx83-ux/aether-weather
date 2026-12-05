package com.aether.weather.data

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
                "temperature_2m,precipitation_probability,precipitation,weather_code,is_day"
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
            return parsed.results.orEmpty().map {
                GeoPlace(
                    id = it.id,
                    name = it.name,
                    country = it.country,
                    admin1 = it.admin1,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    timezone = it.timezone
                )
            }
        }
    }
}
