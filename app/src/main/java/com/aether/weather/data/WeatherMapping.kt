package com.aether.weather.data

object WeatherMapping {

    private val snowCodes = listOf(71, 73, 75, 77, 85, 86)
    private val heavySnowCodes = listOf(75, 86)
    private val stormCodes = listOf(95, 96, 99)

    /** WMO 51–57: drizzle / freezing drizzle — not rain. */
    /** Liquid drizzle only — freezing drizzle (56/57) maps to Frost. */
    private val drizzleCodes = listOf(51, 53, 55)
    /** WMO 61–67, 80–82: rain / rain showers. */
    private val rainCodes = listOf(61, 63, 66, 80, 81)
    private val heavyRainCodes = listOf(65, 67, 82)
    private val allRainCodes = rainCodes + heavyRainCodes
    private val dryOrCloudyCodes = listOf(0, 1, 2, 3)

    fun iconFor(code: Int, isDay: Boolean): WeatherIcon = when (code) {
        0 -> if (isDay) WeatherIcon.Sun else WeatherIcon.Moon
        1, 2 -> if (isDay) WeatherIcon.Partly else WeatherIcon.Cloud
        3 -> WeatherIcon.Cloud
        45 -> WeatherIcon.Fog
        48 -> WeatherIcon.Frost // depositing rime fog
        // Freezing drizzle → frost crystal glyph (distinct from liquid drizzle).
        56, 57 -> WeatherIcon.Frost
        // Drizzle ≠ rain: few beads, never multi-streak rain.
        in drizzleCodes -> WeatherIcon.CloudDrizzle
        in rainCodes -> WeatherIcon.Rain
        in heavyRainCodes -> WeatherIcon.Rain
        71, 73, 75, 77, 85, 86 -> WeatherIcon.Snow
        95, 96, 99 -> WeatherIcon.Storm
        else -> if (isDay) WeatherIcon.Cloud else WeatherIcon.Moon
    }

    /**
     * Day-grid / day-summary glyph: Open-Meteo daily weather_code is the *most severe*
     * condition of the day, which overstates rain on mostly-cloudy + drizzle days.
     * Prefer the dominant hourly condition (daytime hours), with a hard precip softener.
     */
    fun iconForDay(day: DayForecast, isDay: Boolean = true): WeatherIcon =
        iconFor(representativeDayCode(day), isDay)

    fun conditionLabelForDay(day: DayForecast, isDay: Boolean = true): String =
        conditionLabel(representativeDayCode(day), isDay, day.windMaxKmh)

    private fun isPrecipWet(code: Int): Boolean =
        code in drizzleCodes || code in allRainCodes

    /**
     * Representative WMO code for day glyphs / day atmosphere.
     *
     * Rules (in order):
     * 1. Prefer waking-hour (06:00–18:00) majority — not overnight.
     * 2. If waking hours are majority rain/drizzle/showers → keep wet glyph.
     * 3. Light-precip soften only when precip is truly light AND hours aren’t majority wet.
     */
    fun representativeDayCode(day: DayForecast): Int {
        val precip = day.wakingPrecipSumMm().takeIf { day.wakingHours.isNotEmpty() }
            ?: day.precipSumMm
        // Day-level icons/badges: waking window only (hour lists still show overnight).
        val samples = day.wakingHours

        val wetSamples = samples.filter { isPrecipWet(it.weatherCode) }
        val wetMajority = when {
            samples.isNotEmpty() && wetSamples.size * 2 >= samples.size -> true
            wetSamples.isNotEmpty() &&
                (dominantHourlyCode(samples)?.let { isPrecipWet(it) } == true) -> true
            else -> false
        }

        val modeCode = when {
            wetMajority && wetSamples.isNotEmpty() ->
                dominantHourlyCode(wetSamples) ?: dominantHourlyCode(samples)
            else ->
                dominantHourlyCode(samples)
        } ?: day.weatherCode

        if (wetMajority) {
            // Hours are wet: keep drizzle/rain. Only nudge extreme heavy codes on tiny totals.
            return when {
                modeCode in heavyRainCodes && precip < 0.8 -> 61
                else -> modeCode
            }
        }

        // Dry/cloudy majority — soft-cap severe daily codes when precip is light.
        return softenForDayGlyph(modeCode, precip, modeCode, samples)
    }

    /**
     * Hard caps so light *dryish* days cannot show multi-streak rain glyphs.
     * Not applied when hourly majority is already rain/drizzle/showers.
     */
    fun softenForDayGlyph(
        code: Int,
        precipSumMm: Double,
        modeCode: Int? = null,
        samples: List<HourForecast> = emptyList()
    ): Int {
        val sampleCodes = samples.map { it.weatherCode }
        val wetMajority = sampleCodes.isNotEmpty() &&
            sampleCodes.count { isPrecipWet(it) } * 2 >= sampleCodes.size
        if (wetMajority) {
            return modeCode?.takeIf { isPrecipWet(it) } ?: code
        }

        val hasSnow = (modeCode in snowCodes) || sampleCodes.any { it in snowCodes } ||
            code in snowCodes
        val hasStorm = (modeCode in stormCodes) || sampleCodes.any { it in stormCodes }

        // Very light day (e.g. Rain 9% · 0.2 mm) and hours not wet-majority.
        if (precipSumMm < 1.0) {
            return when {
                hasSnow -> when {
                    modeCode in snowCodes -> modeCode!!
                    code in snowCodes -> code
                    else -> 71
                }
                hasStorm && precipSumMm >= 0.8 -> modeCode?.takeIf { it in stormCodes } ?: 95
                modeCode in dryOrCloudyCodes -> modeCode!!
                modeCode in listOf(45, 48) -> modeCode!!
                // Trace wet code on a near-dry day with dryish hours:
                precipSumMm < 0.25 -> 3
                modeCode in drizzleCodes || code in drizzleCodes -> 51
                else -> 51
            }
        }

        return softenSeverePrecipCode(code, precipSumMm)
    }

    private fun dominantHourlyCode(samples: List<HourForecast>): Int? {
        if (samples.isEmpty()) return null
        return samples
            .groupingBy { it.weatherCode }
            .eachCount()
            // Prefer common codes; on ties prefer the *milder* category among dry,
            // but when comparing wet codes the caller already narrowed the sample set.
            .maxWithOrNull(compareBy({ it.value }, { -categorySeverity(it.key) }))
            ?.key
    }

    /** Downgrade rain/shower codes when the day’s rain amount is light. */
    fun softenSeverePrecipCode(code: Int, precipSumMm: Double): Int = when {
        code in heavyRainCodes && precipSumMm < 1.0 -> 51 // drizzle
        code in heavyRainCodes && precipSumMm < 3.0 -> 61 // slight rain
        code in allRainCodes && precipSumMm < 1.0 -> 51
        code in listOf(63, 81) && precipSumMm < 1.5 -> 51
        code in listOf(61, 80) && precipSumMm < 1.2 -> 51
        else -> code
    }

    private fun categorySeverity(code: Int): Int = when (code) {
        0 -> 0
        1, 2 -> 1
        3 -> 2
        45, 48 -> 3
        in drizzleCodes -> 4
        in rainCodes -> 6
        in heavyRainCodes -> 8
        in snowCodes -> 7
        95, 96, 99 -> 9
        else -> 2
    }

    fun conditionLabel(code: Int, isDay: Boolean, windKmh: Double = 0.0): String = when {
        isBlizzard(code, windKmh) -> "Blizzard"
        code == 0 -> if (isDay) "Clear" else "Clear night"
        code in listOf(1, 2) -> "Partly cloudy"
        code == 3 -> "Cloudy"
        code == 45 -> "Fog"
        code == 48 || code in listOf(56, 57) -> "Frost"
        code in listOf(51, 53, 55) -> "Drizzle"
        code in listOf(61, 63, 65, 66, 67, 80, 81, 82) -> "Rain"
        code in snowCodes -> "Snow"
        code in listOf(95, 96, 99) -> "Storms"
        else -> "Cloudy"
    }

    /** Daytime condition feel (ignores clock). Optional wind upgrades heavy snow → blizzard. */
    fun daytimeFeel(code: Int, windKmh: Double = 0.0): WeatherFeel = when (code) {
        0 -> WeatherFeel.Clear
        1, 2 -> WeatherFeel.WarmPartly
        3 -> WeatherFeel.Cloudy
        45 -> WeatherFeel.Fog
        // Rime fog + freezing drizzle → frosted-window atmosphere.
        48, 56, 57 -> WeatherFeel.Frost
        71, 73, 75, 77, 85, 86 ->
            if (isBlizzard(code, windKmh)) WeatherFeel.Blizzard else WeatherFeel.Snow
        95, 96, 99 -> WeatherFeel.Storm
        // Liquid drizzle keeps a cloudy sky feel; rain showers own the Rain atmosphere.
        51, 53, 55 -> WeatherFeel.Cloudy
        61, 63, 65, 66, 67, 80, 81, 82 -> WeatherFeel.Rain
        else -> WeatherFeel.Cloudy
    }

    /**
     * Severe snow / blizzard: heavy snow codes (75, 86) or any snow with strong wind (≥40 km/h).
     */
    fun isBlizzard(code: Int, windKmh: Double): Boolean {
        if (code !in snowCodes) return false
        if (code in heavySnowCodes) return true
        return windKmh >= 40.0
    }

    /**
     * Atmosphere from Open-Meteo weather code + local day/night.
     * Night uses Stratosphere + moon/stars, while keeping rain/snow/storm/fog overlays.
     */
    fun atmosphereFor(code: Int, isDay: Boolean, windKmh: Double = 0.0): AtmosphereState {
        val feel = daytimeFeel(code, windKmh)
        return if (isDay) atmosphereForFeel(feel) else nightAtmosphere(code, feel, windKmh)
    }

    fun atmosphereForFeel(feel: WeatherFeel): AtmosphereState = when (feel) {
        WeatherFeel.Clear -> AtmosphereState(
            palette = AtmospherePalette.Cruising,
            feel = feel,
            icon = WeatherIcon.Sun,
            // Bright cruising blue: dark slate chrome (white ink washes out).
            lightInk = false,
            dimSky = false,
            heavyClouds = false,
            warmSun = true,
            isNight = false,
            chipLabel = "Cruising · Clear",
            supportLine = "Thin cirrus and a hard blue — pressure falling slowly.",
            // Clear day: sky + animated sun, no decorative cumulus.
            cloudDensity = 0f,
            windStrength = 0.12f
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
            supportLine = "Soft peach light and still air — the day opens gently.",
            cloudDensity = 0.46f,
            windStrength = 0.22f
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
            supportLine = "Cool grey depth — shade under the piles.",
            cloudDensity = 0.78f,
            windStrength = 0.32f
        )
        WeatherFeel.Rain -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Rain,
            lightInk = false,
            dimSky = true,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Rain",
            supportLine = "Grey curtains of rain — streets gloss under a cool sky.",
            cloudDensity = 0.90f,
            windStrength = 0.4f
        )
        WeatherFeel.Snow -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Snow,
            lightInk = false,
            dimSky = true,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Snow",
            supportLine = "Quiet flakes over a grey vault — the city hush thickens.",
            cloudDensity = 0.88f,
            windStrength = 0.28f
        )
        WeatherFeel.Blizzard -> AtmosphereState(
            palette = AtmospherePalette.Stratosphere,
            feel = feel,
            icon = WeatherIcon.Snow,
            lightInk = true,
            dimSky = true,
            heavyClouds = true,
            warmSun = false,
            isNight = false,
            chipLabel = "Stratosphere · Blizzard",
            supportLine = "Wind-driven snow and a white roar — lean into the gust.",
            cloudDensity = 0.96f,
            windStrength = 0.92f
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
            supportLine = "Dark stacks and sudden light — keep the windows shut.",
            cloudDensity = 1f,
            windStrength = 0.7f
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
            supportLine = "Soft peach light thinned by mist — edges dissolve.",
            cloudDensity = 0.30f,
            windStrength = 0.12f
        )
        WeatherFeel.Frost -> AtmosphereState(
            palette = AtmospherePalette.CloudLine,
            feel = feel,
            icon = WeatherIcon.Frost,
            lightInk = false,
            dimSky = true,
            heavyClouds = false,
            warmSun = false,
            isNight = false,
            chipLabel = "Cloud Line · Frost",
            supportLine = "Ice lace on the glass — the world goes quiet and pale.",
            cloudDensity = 0.22f,
            windStrength = 0.10f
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
            supportLine = "A thin moon and quiet air — the day is done.",
            cloudDensity = 0.10f,
            windStrength = 0.15f
        )
    }

    private fun nightAtmosphere(
        code: Int,
        dayFeel: WeatherFeel,
        windKmh: Double
    ): AtmosphereState {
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
            chipLabel = "Stratosphere · ${conditionLabel(code, isDay = false, windKmh)}",
            supportLine = when (dayFeel) {
                WeatherFeel.Rain -> "Night rain on dark air — the streets take the light."
                WeatherFeel.Snow -> "Quiet flakes under a deep sky — the city hush thickens."
                WeatherFeel.Blizzard -> "Night blizzard — white sheets erase the street."
                WeatherFeel.Storm -> "Dark stacks and sudden light — keep the windows shut."
                WeatherFeel.Fog -> "Mist over a violet night — edges dissolve."
                WeatherFeel.Frost -> "Frost blooms on the pane — cold stars beyond the lace."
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
        // Match day glyphs: hourly majority + light-precip softener, not daily “most severe”.
        return atmosphereFor(representativeDayCode(day), isDay, day.windMaxKmh)
    }

    fun precipModeFor(code: Int, feel: WeatherFeel, windKmh: Double = 0.0): PrecipMode = when {
        feel == WeatherFeel.Storm || code in listOf(95, 96, 99) -> PrecipMode.Storm
        feel == WeatherFeel.Blizzard || isBlizzard(code, windKmh) -> PrecipMode.Blizzard
        // Freezing rain / sleet-ish → lighter mix
        code in listOf(66, 67) -> PrecipMode.Mixed
        feel == WeatherFeel.Snow || code in snowCodes -> PrecipMode.Snow
        // True rain only (61+). Drizzle 51–57: glyph beads only, no streak field.
        feel == WeatherFeel.Rain || code in listOf(61, 63, 65, 80, 81, 82) ->
            PrecipMode.Rain
        else -> PrecipMode.None
    }

    /** Cover density for drifting cloud field from WMO code + feel. */
    fun cloudDensityFor(weatherCode: Int, feel: WeatherFeel, heavyClouds: Boolean): Float = when {
        feel == WeatherFeel.Storm || weatherCode in listOf(95, 96, 99) -> 1f
        feel == WeatherFeel.Blizzard -> 0.96f
        heavyClouds || feel == WeatherFeel.Rain || feel == WeatherFeel.Snow -> 0.88f
        feel == WeatherFeel.Cloudy || weatherCode == 3 -> 0.74f
        feel == WeatherFeel.WarmPartly || weatherCode in listOf(1, 2) -> 0.46f
        feel == WeatherFeel.Fog || weatherCode == 45 -> 0.30f
        feel == WeatherFeel.Frost || weatherCode in listOf(48, 56, 57) -> 0.22f
        feel == WeatherFeel.Clear || weatherCode == 0 -> 0f // clear: no decorative clouds
        feel == WeatherFeel.Night -> 0.10f
        else -> 0.55f
    }

    /**
     * Attach Open-Meteo-driven precip intensity (pop + mm), wind, and cloud density.
     */
    fun withPrecip(
        state: AtmosphereState,
        weatherCode: Int,
        precipProbability: Int,
        precipMm: Double,
        windKmh: Double
    ): AtmosphereState {
        val wind = (windKmh / 45.0).toFloat().coerceIn(0.08f, 1f)
        val density = cloudDensityFor(weatherCode, state.feel, state.heavyClouds)
        var mode = precipModeFor(weatherCode, state.feel, windKmh)
        // Trace precip (< ~1 mm) should not fill the sky with rain streaks.
        if (mode == PrecipMode.Rain && precipMm < 1.0) {
            mode = PrecipMode.None
        }
        if (mode == PrecipMode.None) {
            return state.copy(
                precipMode = PrecipMode.None,
                precipIntensity = 0f,
                windStrength = wind.coerceAtLeast(
                    if (state.feel == WeatherFeel.Fog || state.feel == WeatherFeel.Frost) 0.1f else wind
                ),
                cloudDensity = density
            )
        }
        val popTerm = (precipProbability / 100f).coerceIn(0f, 1f) * 0.45f
        val mmTerm = (precipMm / 8.0).toFloat().coerceIn(0f, 1f) * 0.55f
        var intensity = (popTerm + mmTerm).coerceIn(0.12f, 1f)
        // Keep particles visible on forecast days even when mm is low but code is wet.
        intensity = when (mode) {
            PrecipMode.Storm -> intensity.coerceAtLeast(0.75f)
            PrecipMode.Blizzard -> intensity.coerceAtLeast(0.88f)
            PrecipMode.Rain, PrecipMode.Snow -> intensity.coerceAtLeast(0.42f)
            PrecipMode.Mixed -> intensity.coerceAtLeast(0.38f)
            PrecipMode.None -> 0f
        }
        val windOut = when (mode) {
            PrecipMode.Blizzard -> wind.coerceAtLeast(0.72f)
            else -> wind
        }
        return state.copy(
            precipMode = mode,
            precipIntensity = intensity,
            windStrength = windOut,
            cloudDensity = density
        )
    }

    /** Settings live preview — not persisted; live weather remains the default driver. */
    fun previewAtmosphere(feel: WeatherFeel, isNight: Boolean): AtmosphereState {
        val code = when (feel) {
            WeatherFeel.Clear, WeatherFeel.WarmPartly, WeatherFeel.Night -> 0
            WeatherFeel.Cloudy -> 3
            WeatherFeel.Fog -> 45
            WeatherFeel.Frost -> 48
            WeatherFeel.Rain -> 63
            WeatherFeel.Snow -> 73
            WeatherFeel.Blizzard -> 75
            WeatherFeel.Storm -> 95
        }
        val base = atmosphereFor(
            code = code,
            isDay = !isNight,
            windKmh = if (feel == WeatherFeel.Blizzard) 55.0 else 0.0
        )
        val (pop, mm, wind) = when (feel) {
            WeatherFeel.Rain -> Triple(85, 5.0, 22.0)
            WeatherFeel.Snow -> Triple(80, 4.0, 14.0)
            WeatherFeel.Blizzard -> Triple(95, 10.0, 55.0)
            WeatherFeel.Storm -> Triple(95, 12.0, 38.0)
            WeatherFeel.Cloudy -> Triple(35, 0.4, 16.0)
            WeatherFeel.Fog -> Triple(10, 0.0, 6.0)
            WeatherFeel.Frost -> Triple(15, 0.2, 8.0)
            else -> Triple(5, 0.0, 10.0)
        }
        return withPrecip(base, code, pop, mm, wind)
    }
}
