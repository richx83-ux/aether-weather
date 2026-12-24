package com.aether.weather.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.DayForecast
import com.aether.weather.data.GeoPlace
import com.aether.weather.data.LocationMode
import com.aether.weather.data.SeasonalCalendar
import com.aether.weather.data.SeasonalThemeMode
import com.aether.weather.data.SeasonalThemePack
import com.aether.weather.data.SettingsStore
import com.aether.weather.data.TempUnit
import com.aether.weather.data.UserSettings
import com.aether.weather.data.WeatherBundle
import com.aether.weather.data.WeatherFeel
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherRepository
import com.aether.weather.data.WeatherUiStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class AetherScreen { Landing, Forecast }

/** Settings Background browser — session-only; live weather remains the default. */
enum class AtmospherePreviewKind { Live, Clear, Cloudy, Fog, Frost, Rain, Snow, Blizzard, Storm }

/**
 * Day browse focus:
 * - null = live “now” (landing current)
 * - 0..n-1 = a forecast day
 *
 * Swipe cycles now ↔ day0 ↔ … ↔ day9.
 */
data class AetherUiState(
    val settings: UserSettings = UserSettings(),
    val weather: WeatherBundle? = null,
    val status: WeatherUiStatus = WeatherUiStatus.Loading,
    val refreshing: Boolean = false,
    val screen: AetherScreen = AetherScreen.Landing,
    /** null = Now; otherwise index into weather.days */
    val focusedDayIndex: Int? = null,
    val settingsOpen: Boolean = false,
    val placeQuery: String = "",
    val placeSuggestions: List<GeoPlace> = emptyList(),
    val atmosphere: AtmosphereState = WeatherMapping.atmosphereForFeel(
        WeatherFeel.Clear
    ),
    val atmospherePreviewKind: AtmospherePreviewKind = AtmospherePreviewKind.Live,
    val atmospherePreviewNight: Boolean = false,
    /**
     * Session-only seasonal pack preview while Settings is open.
     * null = follow Auto/Off mode (no forced preview).
     */
    val seasonalPreviewPack: SeasonalThemePack? = null
) {
    /**
     * Landing pager: page 0 = live Now + today (combined);
     * page k≥1 = `days[k]` (skips a duplicate today page).
     * `focusedDayIndex` 0 or null both map to page 0.
     */
    val pagerPage: Int
        get() = when (val i = focusedDayIndex) {
            null, 0 -> 0
            else -> i
        }

    val selectedDayIndex: Int
        get() = focusedDayIndex ?: 0

    /** Backdrop shown behind UI (preview while browsing in Settings). */
    val displayedAtmosphere: AtmosphereState
        get() = when (atmospherePreviewKind) {
            AtmospherePreviewKind.Live -> atmosphere
            AtmospherePreviewKind.Clear ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Clear, atmospherePreviewNight)
            AtmospherePreviewKind.Cloudy ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Cloudy, atmospherePreviewNight)
            AtmospherePreviewKind.Fog ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Fog, atmospherePreviewNight)
            AtmospherePreviewKind.Frost ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Frost, atmospherePreviewNight)
            AtmospherePreviewKind.Rain ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Rain, atmospherePreviewNight)
            AtmospherePreviewKind.Snow ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Snow, atmospherePreviewNight)
            AtmospherePreviewKind.Blizzard ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Blizzard, atmospherePreviewNight)
            AtmospherePreviewKind.Storm ->
                WeatherMapping.previewAtmosphere(WeatherFeel.Storm, atmospherePreviewNight)
        }

    /**
     * Active seasonal overlay pack. Settings preview overrides; otherwise Auto
     * resolves from device date, or Off.
     */
    val displayedSeasonalPack: SeasonalThemePack
        get() {
            seasonalPreviewPack?.let { return it }
            return when (settings.seasonalThemeMode) {
                SeasonalThemeMode.Off -> SeasonalThemePack.Off
                SeasonalThemeMode.Auto -> SeasonalCalendar.resolve(LocalDate.now())
            }
        }
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val repository = WeatherRepository(application)

    private val _state = MutableStateFlow(AetherUiState())
    val state: StateFlow<AetherUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            settingsStore.settings.collect { settings ->
                _state.update { it.copy(settings = settings) }
                refresh(force = true)
            }
        }
    }

    fun refresh(force: Boolean = false) {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    refreshing = true,
                    status = if (force || it.weather == null) WeatherUiStatus.Loading else it.status
                )
            }
            val settings = _state.value.settings
            val (bundle, status) = repository.loadWeather(settings)
            val hasData = bundle.days.isNotEmpty() || bundle.nextHours.isNotEmpty() ||
                bundle.fetchedAtMillis > 0L
            val finalStatus = when {
                status is WeatherUiStatus.EmptyError && !hasData -> status
                status is WeatherUiStatus.OfflineCache -> status
                !hasData -> WeatherUiStatus.EmptyError("Weather will wait")
                else -> status
            }
            _state.update { current ->
                val maxDay = (bundle.days.size - 1).coerceAtLeast(0)
                val focused = current.focusedDayIndex?.coerceIn(0, maxDay)
                current.copy(
                    weather = if (hasData) bundle else current.weather,
                    status = finalStatus,
                    refreshing = false,
                    focusedDayIndex = focused,
                    atmosphere = resolveAtmosphere(
                        weather = if (hasData) bundle else current.weather,
                        focusedDayIndex = focused
                    )
                )
            }
        }
    }

    fun openForecast() {
        _state.update {
            val focus = it.focusedDayIndex ?: 0
            it.copy(
                screen = AetherScreen.Forecast,
                focusedDayIndex = focus,
                atmosphere = resolveAtmosphere(it.weather, focus)
            )
        }
    }

    /** Leave 10-day and restore landing on live Now (not a focused calendar day). */
    fun openLanding() = returnToNow()

    /**
     * Leave 10-day Forecast and show Landing focused on calendar day [index]
     * (grid index 1:1 with `days[]`). Landing pager page = index + 1
     * (page 0 remains live Now / null focus).
     */
    fun openLandingDay(index: Int) {
        _state.update {
            val weather = it.weather
            val safe = index.coerceIn(0, ((weather?.days?.size ?: 1) - 1).coerceAtLeast(0))
            android.util.Log.d(
                "AetherNav",
                "ViewModel.openLandingDay($safe) wasScreen=${it.screen} wasFocus=${it.focusedDayIndex}"
            )
            it.copy(
                screen = AetherScreen.Landing,
                focusedDayIndex = safe,
                atmosphere = resolveAtmosphere(weather, safe)
            )
        }
    }

    /** Today / Now: landing screen with focusedDayIndex = null. */
    fun returnToNow() {
        _state.update {
            it.copy(
                screen = AetherScreen.Landing,
                focusedDayIndex = null,
                atmosphere = resolveAtmosphere(it.weather, null)
            )
        }
    }

    fun selectDay(index: Int) {
        _state.update {
            val weather = it.weather
            val safe = index.coerceIn(0, ((weather?.days?.size ?: 1) - 1).coerceAtLeast(0))
            android.util.Log.d(
                "AetherNav",
                "ViewModel.selectDay($safe) was=${it.focusedDayIndex}"
            )
            it.copy(
                focusedDayIndex = safe,
                atmosphere = resolveAtmosphere(weather, safe)
            )
        }
    }

    fun focusNow() {
        _state.update {
            it.copy(
                focusedDayIndex = null,
                atmosphere = resolveAtmosphere(it.weather, null)
            )
        }
    }

    /** Landing page 0 = Now/today; page k≥1 = days[k]. */
    fun onPagerPage(page: Int) {
        _state.update {
            val weather = it.weather
            val dayCount = weather?.days?.size ?: 0
            val last = (dayCount - 1).coerceAtLeast(0)
            val focused = if (page <= 0) null else page.coerceIn(1, last)
            it.copy(
                focusedDayIndex = focused,
                atmosphere = resolveAtmosphere(weather, focused)
            )
        }
    }

    fun shiftFocus(delta: Int) {
        _state.update { current ->
            val dayCount = current.weather?.days?.size ?: 0
            if (dayCount == 0) return@update current
            // Positions: 0=Now/today, 1..last = days[1]..days[last]
            val pos = when (val i = current.focusedDayIndex) {
                null, 0 -> 0
                else -> i
            } + delta
            val clamped = pos.coerceIn(0, dayCount - 1)
            val focused = if (clamped == 0) null else clamped
            current.copy(
                focusedDayIndex = focused,
                atmosphere = resolveAtmosphere(current.weather, focused)
            )
        }
    }

    fun openSettings() = _state.update {
        it.copy(
            settingsOpen = true,
            atmospherePreviewKind = AtmospherePreviewKind.Live,
            atmospherePreviewNight = false,
            seasonalPreviewPack = null
        )
    }

    fun closeSettings() = _state.update {
        it.copy(
            settingsOpen = false,
            placeSuggestions = emptyList(),
            atmospherePreviewKind = AtmospherePreviewKind.Live,
            seasonalPreviewPack = null
        )
    }

    fun setAtmospherePreview(kind: AtmospherePreviewKind) {
        _state.update { it.copy(atmospherePreviewKind = kind) }
    }

    fun setAtmospherePreviewNight(night: Boolean) {
        _state.update { it.copy(atmospherePreviewNight = night) }
    }

    fun setLocationMode(mode: LocationMode) {
        viewModelScope.launch { settingsStore.setLocationMode(mode) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { settingsStore.setTempUnit(unit) }
    }

    fun setFlashTorchWithLightning(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setFlashTorchWithLightning(enabled) }
    }

    fun setSeasonalThemeMode(mode: SeasonalThemeMode) {
        viewModelScope.launch { settingsStore.setSeasonalThemeMode(mode) }
        // Clear pack preview so Auto/Off takes effect immediately while sheet is open.
        _state.update { it.copy(seasonalPreviewPack = null) }
    }

    /** Session-only pack preview (Settings); does not persist. */
    fun setSeasonalPreviewPack(pack: SeasonalThemePack) {
        _state.update { it.copy(seasonalPreviewPack = pack) }
    }

    fun onPlaceQuery(query: String) {
        _state.update { it.copy(placeQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val results = runCatching { repository.searchPlaces(query) }.getOrDefault(emptyList())
            _state.update { it.copy(placeSuggestions = results) }
        }
    }

    fun pickPlace(place: GeoPlace) {
        viewModelScope.launch {
            settingsStore.setFixedPlace(place)
            val city = place.primaryLabel
            _state.update {
                it.copy(
                    placeQuery = city,
                    placeSuggestions = emptyList(),
                    settings = it.settings.copy(
                        locationMode = LocationMode.Fixed,
                        fixedPlaceName = city,
                        fixedLatitude = place.latitude,
                        fixedLongitude = place.longitude
                    )
                )
            }
        }
    }

    fun selectedDay(): DayForecast? {
        val weather = _state.value.weather ?: return null
        return weather.days.getOrNull(_state.value.selectedDayIndex)
    }

    private fun resolveAtmosphere(
        weather: WeatherBundle?,
        focusedDayIndex: Int?
    ): AtmosphereState {
        if (weather == null) {
            return WeatherMapping.atmosphereForFeel(com.aether.weather.data.WeatherFeel.Clear)
        }
        val base = if (focusedDayIndex == null) {
            WeatherMapping.atmosphereFor(
                weather.current.weatherCode,
                weather.current.isDay,
                weather.current.windKmh
            )
        } else {
            weather.days.getOrNull(focusedDayIndex)?.let { day ->
                WeatherMapping.atmosphereForDay(
                    day = day,
                    isToday = focusedDayIndex == 0,
                    isDayNow = weather.current.isDay
                )
            } ?: WeatherMapping.atmosphereFor(
                weather.current.weatherCode,
                weather.current.isDay,
                weather.current.windKmh
            )
        }
        return if (focusedDayIndex == null) {
            val today = weather.days.firstOrNull()
            WeatherMapping.withPrecip(
                state = base,
                weatherCode = weather.current.weatherCode,
                precipProbability = today?.precipProbability ?: 0,
                precipMm = maxOf(weather.current.precipMm, today?.precipSumMm ?: 0.0),
                windKmh = weather.current.windKmh
            )
        } else {
            val day = weather.days.getOrNull(focusedDayIndex)
            if (day == null) base
            else WeatherMapping.withPrecip(
                state = base,
                weatherCode = WeatherMapping.representativeDayCode(day),
                precipProbability = day.precipProbability,
                precipMm = day.precipSumMm,
                windKmh = day.windMaxKmh
            )
        }
    }
}
