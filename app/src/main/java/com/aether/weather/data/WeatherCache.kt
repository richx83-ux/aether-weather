package com.aether.weather.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class CachedWeatherPayload(
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val fetchedAtMillis: Long,
    val forecastJson: String
)

class WeatherCache(context: Context) {
    private val file = File(context.filesDir, "last_good_forecast.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun save(bundle: WeatherBundle, forecastResponseJson: String) {
        val payload = CachedWeatherPayload(
            placeName = bundle.placeName,
            latitude = bundle.latitude,
            longitude = bundle.longitude,
            timezone = bundle.timezone,
            fetchedAtMillis = bundle.fetchedAtMillis,
            forecastJson = forecastResponseJson
        )
        file.writeText(json.encodeToString(payload))
    }

    fun load(): WeatherBundle? {
        if (!file.exists()) return null
        return runCatching {
            val payload = json.decodeFromString(CachedWeatherPayload.serializer(), file.readText())
            val response = json.decodeFromString(ForecastResponse.serializer(), payload.forecastJson)
            ForecastMapper.toBundle(
                response = response,
                placeName = payload.placeName,
                fetchedAtMillis = payload.fetchedAtMillis
            )
        }.getOrNull()
    }
}
