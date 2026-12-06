package com.aether.weather.util

import com.aether.weather.data.TempUnit
import kotlin.math.roundToInt

fun displayTemp(celsius: Double, unit: TempUnit): Int =
    if (unit == TempUnit.Fahrenheit) (celsius * 9.0 / 5.0 + 32.0).roundToInt()
    else celsius.roundToInt()

fun tempSuffix(unit: TempUnit): String = if (unit == TempUnit.Fahrenheit) "°F" else "°C"

fun formatTemp(celsius: Double, unit: TempUnit): String = "${displayTemp(celsius, unit)}°"

fun formatWind(kmh: Double, unit: TempUnit): String =
    if (unit == TempUnit.Fahrenheit) {
        val mph = (kmh * 0.621371).roundToInt()
        "$mph mph"
    } else {
        "${kmh.roundToInt()} km/h"
    }

fun formatPrecip(probability: Int, amountMm: Double): String {
    return if (amountMm >= 0.1) {
        "$probability% · ${"%.1f".format(amountMm)} mm"
    } else {
        "$probability%"
    }
}

fun formatUpdated(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Not updated"
    val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochMillis }
    val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
    val m = cal.get(java.util.Calendar.MINUTE)
    return "Updated %d:%02d".format(h, m)
}
