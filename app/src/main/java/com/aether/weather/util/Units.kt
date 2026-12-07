package com.aether.weather.util

import com.aether.weather.data.TempUnit
import kotlin.math.roundToInt

fun displayTemp(celsius: Double, unit: TempUnit): Int =
    if (unit == TempUnit.Fahrenheit) (celsius * 9.0 / 5.0 + 32.0).roundToInt()
    else celsius.roundToInt()

fun tempSuffix(unit: TempUnit): String = if (unit == TempUnit.Fahrenheit) "°F" else "°C"

fun formatTemp(celsius: Double, unit: TempUnit): String = "${displayTemp(celsius, unit)}°"

/** Hero temp with feels-like in brackets, e.g. `11° (7°)`. */
fun formatTempWithFeels(tempC: Double, feelsC: Double, unit: TempUnit): String =
    "${formatTemp(tempC, unit)} (${formatTemp(feelsC, unit)})"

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

/** Day banner label, e.g. `Wed 9th Dec` or `Today · 6th Dec`. */
fun formatDayBannerLabel(
    dateIso: String,
    weekdayShort: String,
    dayOfMonth: Int,
    isToday: Boolean,
    locale: java.util.Locale = java.util.Locale.getDefault()
): String {
    val date = runCatching { java.time.LocalDate.parse(dateIso) }.getOrNull()
    val month = date
        ?.month
        ?.getDisplayName(java.time.format.TextStyle.SHORT, locale)
        ?.replace(".", "")
        ?: ""
    val ordinal = dayOfMonth.ordinalSuffix()
    return if (isToday) {
        "Today · $dayOfMonth$ordinal $month".trim()
    } else {
        "$weekdayShort $dayOfMonth$ordinal $month".trim()
    }
}

fun Int.ordinalSuffix(): String {
    val mod100 = this % 100
    if (mod100 in 11..13) return "th"
    return when (this % 10) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
}
