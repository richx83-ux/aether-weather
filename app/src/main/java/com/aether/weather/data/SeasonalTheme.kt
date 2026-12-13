package com.aether.weather.data

import java.time.LocalDate
import java.time.Month

/** Persisted seasonal overlay mode — never replaces weather atmospheres. */
enum class SeasonalThemeMode {
    /** Pick pack from device local date (UK Easter / Bonfire rules). */
    Auto,
    /** No seasonal border/FX. */
    Off
}

/**
 * Seasonal theme packs (border/FX overlays only).
 * No Pride pack by product preference.
 */
enum class SeasonalThemePack {
    Off,
    Christmas,
    Halloween,
    Easter,
    NewYear,
    Valentines,
    BonfireNight,
    AutumnLeaves,
    WinterSolstice
}

data class SeasonalPackInfo(
    val pack: SeasonalThemePack,
    val title: String,
    /** Short range shown on Settings chips / captions. */
    val rangeLabel: String
)

object SeasonalThemeCatalog {
    /** All browsable packs for Settings (excludes Off — Off is the mode toggle). */
    val previewPacks: List<SeasonalPackInfo> = listOf(
        SeasonalPackInfo(SeasonalThemePack.Christmas, "Christmas", "1–25 Dec"),
        SeasonalPackInfo(SeasonalThemePack.Halloween, "Halloween", "Oct"),
        SeasonalPackInfo(SeasonalThemePack.Easter, "Easter", "Easter month"),
        SeasonalPackInfo(SeasonalThemePack.NewYear, "New Year", "26 Dec–5 Jan"),
        SeasonalPackInfo(SeasonalThemePack.Valentines, "Valentine’s", "Feb"),
        SeasonalPackInfo(SeasonalThemePack.BonfireNight, "Bonfire Night", "1–10 Nov"),
        SeasonalPackInfo(SeasonalThemePack.AutumnLeaves, "Autumn", "Sep–Nov*"),
        SeasonalPackInfo(SeasonalThemePack.WinterSolstice, "Solstice", "20–23 Dec")
    )

    fun info(pack: SeasonalThemePack): SeasonalPackInfo? =
        previewPacks.find { it.pack == pack }

    fun easterRangeLabel(year: Int): String {
        val easter = SeasonalCalendar.easterSunday(year)
        val month = easter.month.name.lowercase().replaceFirstChar { it.titlecase() }
        return "$month (Easter ${easter.dayOfMonth})"
    }
}

/**
 * UK-oriented seasonal calendar.
 * Priority when ranges overlap (Auto): Valentine’s → Easter → Halloween →
 * Bonfire → Autumn → New Year → Christmas → Winter Solstice → Off.
 */
object SeasonalCalendar {
    fun resolve(date: LocalDate = LocalDate.now()): SeasonalThemePack {
        val y = date.year
        val m = date.month
        val d = date.dayOfMonth

        // Valentine’s — February
        if (m == Month.FEBRUARY) return SeasonalThemePack.Valentines

        // Easter — whole calendar month containing Western/UK Easter Sunday
        val easter = easterSunday(y)
        if (m == easter.month) return SeasonalThemePack.Easter

        // Halloween — October
        if (m == Month.OCTOBER) return SeasonalThemePack.Halloween

        // Bonfire Night — UK early November (1–10 Nov)
        if (m == Month.NOVEMBER && d in 1..10) return SeasonalThemePack.BonfireNight

        // Autumn leaves — Sep, and Nov after Bonfire window
        if (m == Month.SEPTEMBER) return SeasonalThemePack.AutumnLeaves
        if (m == Month.NOVEMBER && d >= 11) return SeasonalThemePack.AutumnLeaves

        // New Year — late Dec through early Jan
        if (m == Month.DECEMBER && d >= 26) return SeasonalThemePack.NewYear
        if (m == Month.JANUARY && d <= 5) return SeasonalThemePack.NewYear

        // Christmas — 1–25 Dec (covers most of Dec including solstice window)
        if (m == Month.DECEMBER && d in 1..25) return SeasonalThemePack.Christmas

        // Winter Solstice — only if somehow outside Christmas (kept for completeness)
        if (m == Month.DECEMBER && d in 20..23) return SeasonalThemePack.WinterSolstice

        return SeasonalThemePack.Off
    }

    /**
     * Western (Gregorian / Church of England) Easter Sunday — Anonymous Gregorian algorithm.
     */
    fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return LocalDate.of(year, month, day)
    }
}
