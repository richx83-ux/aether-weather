package com.aether.weather.data

object WeatherMapping {

    fun iconFor(code: Int, isDay: Boolean): WeatherIcon = when (code) {
        0 -> if (isDay) WeatherIcon.Sun else WeatherIcon.Moon
        1, 2 -> if (isDay) WeatherIcon.Partly else WeatherIcon.Cloud
        3 -> WeatherIcon.Cloud
        45, 48 -> WeatherIcon.Fog
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherIcon.Rain
        71, 73, 75, 77, 85, 86 -> WeatherIcon.Snow
        95, 96, 99 -> WeatherIcon.Storm
        else -> if (isDay) WeatherIcon.Cloud else WeatherIcon.Moon
    }

    fun conditionLabel(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Clear" else "Clear night"
        1, 2 -> "Partly cloudy"
        3 -> "Cloudy"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain"
        71, 73, 75, 77, 85, 86 -> "Snow"
        95, 96, 99 -> "Storms"
        else -> "Cloudy"
    }

    /** Daytime condition feel (ignores clock). */
    fun daytimeFeel(code: Int): WeatherFeel = when (code) {
        0 -> WeatherFeel.Clear
        1, 2 -> WeatherFeel.WarmPartly
        3 -> WeatherFeel.Cloudy
        45, 48 -> WeatherFeel.Fog
        71, 73, 75, 77, 85, 86 -> WeatherFeel.Snow
        95, 96, 99 -> WeatherFeel.Storm
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherFeel.Rain
        else -> WeatherFeel.Cloudy
    }

    /**
     * Atmosphere from Open-Meteo weather code + local day/night.
     * Night uses Stratosphere + moon/stars, while keeping rain/snow/storm/fog overlays.
     */
    fun atmosphereFor(code: Int, isDay: Boolean): AtmosphereState {
        val feel = daytimeFeel(code)
        return if (isDay) atmosphereForFeel(feel) else nightAtmosphere(code, feel)
    }

    fun atmosphereForFeel(feel: WeatherFeel): AtmosphereState = when (feel) {
        WeatherFeel.Clear -> AtmosphereState(
            palette = AtmospherePalette.Cruising,
            feel = feel,
            icon = WeatherIcon.Sun,
            lightInk = true,
            dimSky = false,
            heavyClouds = false,
            warmSun = false,
            isNight = false,
            chipLabel = "Cruising · Clear",
            supportLine = "Thin cirrus and a hard blue — pressure falling slowly."
        )
        WeatherFeel.WarmPartly -> AtmosphereState(
            palette = AtmospherePalette.Sunrise,
            feel = feel,
            icon = WeatherIcon.Partly,
            lightInk = false,
            dimSky = false,
            heavyClouds = false,
            warmSun = true,
            isNight = false,
            chipLabel = "Sunrise · Clear",
            supportLine = "Soft peach light and still air — the day opens gently."
        )
        WeatherFeel.Cloudy -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Cloud,
            lightInk = false,
            dimSky = false,
            heavyClouds = false,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Cloudy",
            supportLine = "Bright depth above the city — cool shade under the piles."
        )
        WeatherFeel.Rain -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Rain,
            lightInk = false,
            dimSky = false,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Rain",
            supportLine = "Soft curtains of rain — streets gloss under a cool sky."
        )
        WeatherFeel.Snow -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Snow,
            lightInk = false,
            dimSky = false,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Snow",
            supportLine = "Quiet flakes over pale blue — the city hush thickens."
        )
        WeatherFeel.Storm -> AtmosphereState(
            palette = AtmospherePalette.Stratosphere,
            feel = feel,
            icon = WeatherIcon.Storm,
            lightInk = true,
            dimSky = true,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Stratosphere · Storm",
            supportLine = "Dark stacks and sudden light — keep the windows shut."
        )
        WeatherFeel.Fog -> AtmosphereState(
            palette = AtmospherePalette.Sunrise,
            feel = feel,
            icon = WeatherIcon.Fog,
            lightInk = false,
            dimSky = false,
            heavyClouds = false,
            warmSun = false,
            isNight = false,
            chipLabel = "Sunrise · Fog",
            supportLine = "Soft peach light thinned by mist — edges dissolve."
        )
        WeatherFeel.Night -> AtmosphereState(
            palette = AtmospherePalette.Stratosphere,
            feel = feel,
            icon = WeatherIcon.Moon,
            lightInk = true,
            dimSky = true,
            heavyClouds = false,
            warmSun = false,
            isNight = true,
            chipLabel = "Stratosphere · Night",
            supportLine = "A thin moon and quiet air — the day is done."
        )
    }

    private fun nightAtmosphere(code: Int, dayFeel: WeatherFeel): AtmosphereState {
        val clearNight = dayFeel == WeatherFeel.Clear || dayFeel == WeatherFeel.WarmPartly
        if (clearNight) {
            return atmosphereForFeel(WeatherFeel.Night).copy(
                supportLine = "A thin moon and quiet air — the day is done."
            )
        }
        val base = atmosphereForFeel(dayFeel)
        return base.copy(
            palette = AtmospherePalette.Stratosphere,
            lightInk = true,
            dimSky = true,
            warmSun = false,
            isNight = true,
            icon = iconFor(code, isDay = false),
            chipLabel = "Stratosphere · ${conditionLabel(code, isDay = false)}",
            supportLine = when (dayFeel) {
                WeatherFeel.Rain -> "Night rain on dark air — the streets take the light."
                WeatherFeel.Snow -> "Quiet flakes under a deep sky — the city hush thickens."
                WeatherFeel.Storm -> "Dark stacks and sudden light — keep the windows shut."
                WeatherFeel.Fog -> "Mist over a violet night — edges dissolve."
                WeatherFeel.Cloudy -> "Cloud piles under a dark vault — cool shade holds."
                else -> "A thin moon and quiet air — the day is done."
            }
        )
    }

    /**
     * Forecast day sky: use daytime feel for upcoming days;
     * for "today" respect current local night via [isDayNow].
     */
    fun atmosphereForDay(day: DayForecast, isToday: Boolean, isDayNow: Boolean): AtmosphereState {
        val isDay = if (isToday) isDayNow else true
        return atmosphereFor(day.weatherCode, isDay)
    }

    fun precipModeFor(code: Int, feel: WeatherFeel): PrecipMode = when {
        feel == WeatherFeel.Storm || code in listOf(95, 96, 99) -> PrecipMode.Storm
        // Freezing rain / sleet-ish → lighter mix
        code in listOf(66, 67) -> PrecipMode.Mixed
        feel == WeatherFeel.Snow || code in listOf(71, 73, 75, 77, 85, 86) -> PrecipMode.Snow
        feel == WeatherFeel.Rain || code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 80, 81, 82) ->
            PrecipMode.Rain
        else -> PrecipMode.None
    }

    /**
     * Attach Open-Meteo-driven precip intensity (pop + mm) and wind for particle systems.
     */
    fun withPrecip(
        state: AtmosphereState,
        weatherCode: Int,
        precipProbability: Int,
        precipMm: Double,
        windKmh: Double
    ): AtmosphereState {
        val mode = precipModeFor(weatherCode, state.feel)
        if (mode == PrecipMode.None) {
            return state.copy(precipMode = PrecipMode.None, precipIntensity = 0f)
        }
        val popTerm = (precipProbability / 100f).coerceIn(0f, 1f) * 0.45f
        val mmTerm = (precipMm / 8.0).toFloat().coerceIn(0f, 1f) * 0.55f
        var intensity = (popTerm + mmTerm).coerceIn(0.12f, 1f)
        // Keep particles visible on forecast days even when mm is low but code is wet.
        intensity = when (mode) {
            PrecipMode.Storm -> intensity.coerceAtLeast(0.75f)
            PrecipMode.Rain, PrecipMode.Snow -> intensity.coerceAtLeast(0.42f)
            PrecipMode.Mixed -> intensity.coerceAtLeast(0.38f)
            PrecipMode.None -> 0f
        }
        val wind = (windKmh / 45.0).toFloat().coerceIn(0.08f, 1f)
        return state.copy(
            precipMode = mode,
            precipIntensity = intensity,
            windStrength = wind
        )
    }

    /** Settings live preview — not persisted; live weather remains the default driver. */
    fun previewAtmosphere(feel: WeatherFeel, isNight: Boolean): AtmosphereState {
        val code = when (feel) {
            WeatherFeel.Clear, WeatherFeel.WarmPartly, WeatherFeel.Night -> 0
            WeatherFeel.Cloudy -> 3
            WeatherFeel.Fog -> 45
            WeatherFeel.Rain -> 63
            WeatherFeel.Snow -> 73
            WeatherFeel.Storm -> 95
        }
        val base = atmosphereFor(code, isDay = !isNight)
        val (pop, mm, wind) = when (feel) {
            WeatherFeel.Rain -> Triple(85, 5.0, 22.0)
            WeatherFeel.Snow -> Triple(80, 4.0, 14.0)
            WeatherFeel.Storm -> Triple(95, 12.0, 38.0)
            WeatherFeel.Cloudy -> Triple(35, 0.4, 16.0)
            else -> Triple(5, 0.0, 10.0)
        }
        return withPrecip(base, code, pop, mm, wind)
    }
}
