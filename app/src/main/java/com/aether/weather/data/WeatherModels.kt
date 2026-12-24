package com.aether.weather.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

enum class AtmospherePalette(val label: String) {
    Sunrise("Sunrise"),
    CloudLine("Cloud Line"),
    Cruising("Cruising"),
    Stratosphere("Stratosphere")
}

enum class WeatherFeel {
    Clear,
    WarmPartly,
    Cloudy,
    Rain,
    Snow,
    Blizzard,
    Storm,
    Fog,
    Frost,
    Night
}

enum class WeatherIcon {
    Sun, Partly, Cloud, CloudDrizzle, Rain, Storm, Snow, Fog, Frost, Moon
}

enum class PrecipMode {
    None,
    Rain,
    Snow,
    Blizzard,
    Mixed,
    Storm
}

data class AtmosphereState(
    val palette: AtmospherePalette,
    val feel: WeatherFeel,
    val icon: WeatherIcon,
    val lightInk: Boolean,
    val dimSky: Boolean,
    val heavyClouds: Boolean,
    val warmSun: Boolean,
    /** Local night (after sunset / is_day=0): Stratosphere base + night overlays. */
    val isNight: Boolean = false,
    val chipLabel: String,
    val supportLine: String,
    /** 0..1 precip intensity from Open-Meteo pop + amount. */
    val precipIntensity: Float = 0f,
    /** 0..1 wind strength → streak angle / bead drift / cloud parallax. */
    val windStrength: Float = 0.25f,
    val precipMode: PrecipMode = PrecipMode.None,
    /** 0..1 cumulus / cirrus cover for drifting cloud field. */
    val cloudDensity: Float = 0f
)

data class HourForecast(
    val timeLabel: String,
    val epochMillis: Long,
    val temperatureC: Double,
    val apparentC: Double = temperatureC,
    val precipProbability: Int,
    val precipMm: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val windKmh: Double = 0.0
) {
    /** Local hour 0–23 from `HH:mm` label. */
    val localHour: Int
        get() = timeLabel.substringBefore(":").toIntOrNull() ?: -1

    /** Inclusive waking window used for day badges / day glyphs: 06:00–18:00. */
    val isWakingHour: Boolean
        get() = localHour in WakingHours.StartHour..WakingHours.EndHour
}

/** Local clock window for day-level coat / umbrella / icon decisions. */
object WakingHours {
    const val StartHour = 6
    const val EndHour = 18
}

data class DayForecast(
    val dateIso: String,
    val dayOfMonth: Int,
    val weekdayShort: String,
    val weekdayLong: String,
    val weatherCode: Int,
    val tempMaxC: Double,
    val tempMinC: Double,
    val apparentMaxC: Double,
    /** Day PoP for badges / grid: max hourly PoP in waking hours (fallback: daily max). */
    val precipProbability: Int,
    val precipSumMm: Double,
    val windMaxKmh: Double,
    /** Full local day 00–23 (hour lists). Day-level signals prefer [wakingHours]. */
    val hours: List<HourForecast>
) {
    val wakingHours: List<HourForecast>
        get() = hours.filter { it.isWakingHour }.ifEmpty { hours }

    /** Coldest waking air/apparent temp for coat badge. */
    fun coatTempC(): Double {
        val wake = wakingHours
        if (wake.isEmpty()) return minOf(tempMaxC, apparentMaxC)
        return wake.minOf { minOf(it.temperatureC, it.apparentC) }
    }

    /** Strongest waking wind for coat badge. */
    fun coatWindKmh(): Double =
        wakingHours.maxOfOrNull { it.windKmh } ?: windMaxKmh

    fun wakingPrecipSumMm(): Double =
        wakingHours.sumOf { it.precipMm }
}

data class CurrentWeather(
    val temperatureC: Double,
    val apparentC: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val windKmh: Double,
    val precipMm: Double
)

data class WeatherBundle(
    val placeName: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val fetchedAtMillis: Long,
    val current: CurrentWeather,
    /** Next hours from now (spans midnight); landing Now shows first 24. */
    val nextHours: List<HourForecast>,
    val days: List<DayForecast>
) {
    fun hoursForLanding(focusedDayIndex: Int?): List<HourForecast> {
        // Now: rolling next 24 hours. Selected day: full local day (00–23 / all available).
        if (focusedDayIndex == null) return nextHours.take(24)
        val day = days.getOrNull(focusedDayIndex) ?: return nextHours.take(24)
        return day.hours.sortedBy { it.epochMillis }
    }
}

data class GeoPlace(
    val id: Long,
    val name: String,
    val country: String?,
    val admin1: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String?
) {
    /** City / locality only — use for saved place + weather header. */
    val primaryLabel: String
        get() = PlaceLabels.primary(name, admin1, country)

    /** City-first with region/country for search disambiguation. */
    val displayName: String
        get() = PlaceLabels.display(name, admin1, country)
}

enum class LocationMode { Auto, Fixed }
enum class TempUnit { Celsius, Fahrenheit }

data class UserSettings(
    val locationMode: LocationMode = LocationMode.Auto,
    val tempUnit: TempUnit = TempUnit.Celsius,
    val fixedPlaceName: String = "London",
    val fixedLatitude: Double = 51.5074,
    val fixedLongitude: Double = -0.1278,
    /** When true, storm lightning pulses the device torch (default off). */
    val flashTorchWithLightning: Boolean = false,
    /** Seasonal border/FX: Auto by date, or Off. Never replaces weather sky. */
    val seasonalThemeMode: SeasonalThemeMode = SeasonalThemeMode.Auto
)

sealed interface WeatherUiStatus {
    data object Loading : WeatherUiStatus
    data object Live : WeatherUiStatus
    data class OfflineCache(val message: String = "Showing last saved forecast · Offline") : WeatherUiStatus
    data class EmptyError(val message: String) : WeatherUiStatus
}

@Serializable
data class ForecastResponse(
    val latitude: Double,
    val longitude: Double,
    val timezone: String = "UTC",
    val current: CurrentBlock? = null,
    val hourly: HourlyBlock? = null,
    val daily: DailyBlock? = null
)

@Serializable
data class CurrentBlock(
    @SerialName("time") val time: String? = null,
    @SerialName("temperature_2m") val temperature2m: Double = 0.0,
    @SerialName("apparent_temperature") val apparentTemperature: Double = 0.0,
    @SerialName("is_day") val isDay: Int = 1,
    @SerialName("precipitation") val precipitation: Double = 0.0,
    @SerialName("weather_code") val weatherCode: Int = 0,
    @SerialName("wind_speed_10m") val windSpeed10m: Double = 0.0
)

@Serializable
data class HourlyBlock(
    val time: List<String> = emptyList(),
    @SerialName("temperature_2m") val temperature2m: List<Double> = emptyList(),
    @SerialName("apparent_temperature") val apparentTemperature: List<Double> = emptyList(),
    @SerialName("precipitation_probability") val precipitationProbability: List<Int> = emptyList(),
    @SerialName("precipitation") val precipitation: List<Double> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
    @SerialName("is_day") val isDay: List<Int> = emptyList(),
    @SerialName("wind_speed_10m") val windSpeed10m: List<Double> = emptyList()
)

@Serializable
data class DailyBlock(
    val time: List<String> = emptyList(),
    @SerialName("weather_code") val weatherCode: List<Int> = emptyList(),
    @SerialName("temperature_2m_max") val temperature2mMax: List<Double> = emptyList(),
    @SerialName("temperature_2m_min") val temperature2mMin: List<Double> = emptyList(),
    @SerialName("apparent_temperature_max") val apparentTemperatureMax: List<Double> = emptyList(),
    @SerialName("precipitation_sum") val precipitationSum: List<Double> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitationProbabilityMax: List<Int> = emptyList(),
    @SerialName("wind_speed_10m_max") val windSpeed10mMax: List<Double> = emptyList()
)

@Serializable
data class GeocodingResponse(
    val results: List<GeocodingResult>? = null
)

@Serializable
data class GeocodingResult(
    val id: Long = 0L,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null,
    val timezone: String? = null
)
