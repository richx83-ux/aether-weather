package com.aether.weather.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object ForecastMapper {
    private val hourParser = DateTimeFormatter.ISO_LOCAL_DATE_TIME
    private val dayParser = DateTimeFormatter.ISO_LOCAL_DATE
    private val hourLabel = DateTimeFormatter.ofPattern("HH:mm")

    fun toBundle(
        response: ForecastResponse,
        placeName: String,
        fetchedAtMillis: Long = System.currentTimeMillis()
    ): WeatherBundle {
        val zone = runCatching { ZoneId.of(response.timezone) }.getOrDefault(ZoneId.systemDefault())
        val current = response.current ?: CurrentBlock()
        val hourly = response.hourly ?: HourlyBlock()
        val daily = response.daily ?: DailyBlock()

        val hours = hourly.time.indices.mapNotNull { i ->
            val raw = hourly.time.getOrNull(i) ?: return@mapNotNull null
            val ldt = runCatching { LocalDateTime.parse(raw, hourParser) }.getOrNull()
                ?: return@mapNotNull null
            HourForecast(
                timeLabel = ldt.format(hourLabel),
                epochMillis = ldt.atZone(zone).toInstant().toEpochMilli(),
                temperatureC = hourly.temperature2m.getOrElse(i) { 0.0 },
                precipProbability = hourly.precipitationProbability.getOrElse(i) { 0 },
                precipMm = hourly.precipitation.getOrElse(i) { 0.0 },
                weatherCode = hourly.weatherCode.getOrElse(i) { 0 },
                isDay = hourly.isDay.getOrElse(i) { 1 } == 1
            )
        }

        val now = LocalDateTime.now(zone)
        val todayHours = hours.filter {
            val t = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(it.epochMillis),
                zone
            )
            t.toLocalDate() == now.toLocalDate() && !t.isBefore(now.withMinute(0).withSecond(0).withNano(0))
        }.ifEmpty {
            hours.filter {
                val t = LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(it.epochMillis),
                    zone
                )
                t.toLocalDate() == now.toLocalDate()
            }
        }

        val days = daily.time.indices.take(10).mapNotNull { i ->
            val raw = daily.time.getOrNull(i) ?: return@mapNotNull null
            val date = runCatching { LocalDate.parse(raw, dayParser) }.getOrNull()
                ?: return@mapNotNull null
            val dayHours = hours.filter {
                LocalDateTime.ofInstant(
                    java.time.Instant.ofEpochMilli(it.epochMillis),
                    zone
                ).toLocalDate() == date
            }
            DayForecast(
                dateIso = raw,
                dayOfMonth = date.dayOfMonth,
                weekdayShort = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.UK),
                weekdayLong = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.UK),
                weatherCode = daily.weatherCode.getOrElse(i) { 0 },
                tempMaxC = daily.temperature2mMax.getOrElse(i) { 0.0 },
                tempMinC = daily.temperature2mMin.getOrElse(i) { 0.0 },
                apparentMaxC = daily.apparentTemperatureMax.getOrElse(i) { 0.0 },
                precipProbability = daily.precipitationProbabilityMax.getOrElse(i) { 0 },
                precipSumMm = daily.precipitationSum.getOrElse(i) { 0.0 },
                windMaxKmh = daily.windSpeed10mMax.getOrElse(i) { 0.0 },
                hours = dayHours
            )
        }

        return WeatherBundle(
            placeName = placeName,
            latitude = response.latitude,
            longitude = response.longitude,
            timezone = response.timezone,
            fetchedAtMillis = fetchedAtMillis,
            current = CurrentWeather(
                temperatureC = current.temperature2m,
                apparentC = current.apparentTemperature,
                weatherCode = current.weatherCode,
                isDay = current.isDay == 1,
                windKmh = current.windSpeed10m,
                precipMm = current.precipitation
            ),
            todayHours = todayHours,
            days = days
        )
    }
}
