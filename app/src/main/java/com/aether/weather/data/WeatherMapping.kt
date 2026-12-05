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

    fun atmosphereFor(code: Int, isDay: Boolean): AtmosphereState {
        val feel = when {
            !isDay && code == 0 -> WeatherFeel.Night
            !isDay && code in listOf(1, 2) -> WeatherFeel.Night
            code == 0 -> WeatherFeel.Clear
            code in listOf(1, 2) -> WeatherFeel.WarmPartly
            code == 3 -> WeatherFeel.Cloudy
            code in listOf(45, 48) -> WeatherFeel.Fog
            code in listOf(71, 73, 75, 77, 85, 86) -> WeatherFeel.Snow
            code in listOf(95, 96, 99) -> WeatherFeel.Storm
            code in listOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82) -> WeatherFeel.Rain
            else -> WeatherFeel.Cloudy
        }
        return atmosphereForFeel(feel)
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
            chipLabel = "Sunrise · Fog",
            supportLine = "Soft peach light thinned by mist — edges dissolve."
        )
        WeatherFeel.Night -> AtmosphereState(
            palette = AtmospherePalette.Stratosphere,
            feel = feel,
            icon = WeatherIcon.Moon,
            lightInk = true,
            dimSky = false,
            heavyClouds = false,
            warmSun = false,
            chipLabel = "Stratosphere · Night",
            supportLine = "A thin moon and quiet air — the day is done."
        )
    }

    fun atmosphereForDay(day: DayForecast): AtmosphereState {
        val icon = iconFor(day.weatherCode, isDay = true)
        return when (icon) {
            WeatherIcon.Moon -> atmosphereForFeel(WeatherFeel.Night)
            WeatherIcon.Sun -> atmosphereForFeel(WeatherFeel.Clear)
            WeatherIcon.Partly -> atmosphereForFeel(WeatherFeel.WarmPartly)
            WeatherIcon.Cloud -> atmosphereForFeel(WeatherFeel.Cloudy)
            WeatherIcon.Rain -> atmosphereForFeel(WeatherFeel.Rain)
            WeatherIcon.Snow -> atmosphereForFeel(WeatherFeel.Snow)
            WeatherIcon.Storm -> atmosphereForFeel(WeatherFeel.Storm)
            WeatherIcon.Fog -> atmosphereForFeel(WeatherFeel.Fog)
        }
    }
}
