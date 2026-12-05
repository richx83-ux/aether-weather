package com.aether.weather.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.DayForecast
import com.aether.weather.data.GeoPlace
import com.aether.weather.data.LocationMode
import com.aether.weather.data.SettingsStore
import com.aether.weather.data.TempUnit
import com.aether.weather.data.UserSettings
import com.aether.weather.data.WeatherBundle
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherRepository
import com.aether.weather.data.WeatherUiStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AetherScreen { Landing, Forecast }

data class AetherUiState(
    val settings: UserSettings = UserSettings(),
    val weather: WeatherBundle? = null,
    val status: WeatherUiStatus = WeatherUiStatus.Loading,
    val refreshing: Boolean = false,
    val screen: AetherScreen = AetherScreen.Landing,
    val selectedDayIndex: Int = 0,
    val settingsOpen: Boolean = false,
    val placeQuery: String = "",
    val placeSuggestions: List<GeoPlace> = emptyList(),
    val atmosphere: AtmosphereState = WeatherMapping.atmosphereForFeel(
        com.aether.weather.data.WeatherFeel.Clear
    )
)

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
            val hasData = bundle.days.isNotEmpty() || bundle.todayHours.isNotEmpty() ||
                bundle.fetchedAtMillis > 0L
            val finalStatus = when {
                status is WeatherUiStatus.EmptyError && !hasData -> status
                status is WeatherUiStatus.OfflineCache -> status
                !hasData -> WeatherUiStatus.EmptyError("Weather will wait")
                else -> status
            }
            _state.update { current ->
                val dayIndex = current.selectedDayIndex.coerceIn(0, (bundle.days.size - 1).coerceAtLeast(0))
                current.copy(
                    weather = if (hasData) bundle else current.weather,
                    status = finalStatus,
                    refreshing = false,
                    selectedDayIndex = dayIndex,
                    atmosphere = resolveAtmosphere(
                        screen = current.screen,
                        weather = if (hasData) bundle else current.weather,
                        dayIndex = dayIndex
                    )
                )
            }
        }
    }

    fun openForecast() {
        _state.update {
            val weather = it.weather
            it.copy(
                screen = AetherScreen.Forecast,
                atmosphere = resolveAtmosphere(AetherScreen.Forecast, weather, it.selectedDayIndex)
            )
        }
    }

    fun openLanding() {
        _state.update {
            it.copy(
                screen = AetherScreen.Landing,
                atmosphere = resolveAtmosphere(AetherScreen.Landing, it.weather, it.selectedDayIndex)
            )
        }
    }

    fun selectDay(index: Int) {
        _state.update {
            val weather = it.weather
            val safe = index.coerceIn(0, ((weather?.days?.size ?: 1) - 1).coerceAtLeast(0))
            it.copy(
                selectedDayIndex = safe,
                atmosphere = resolveAtmosphere(AetherScreen.Forecast, weather, safe)
            )
        }
    }

    fun openSettings() = _state.update { it.copy(settingsOpen = true) }
    fun closeSettings() = _state.update { it.copy(settingsOpen = false, placeSuggestions = emptyList()) }

    fun setLocationMode(mode: LocationMode) {
        viewModelScope.launch { settingsStore.setLocationMode(mode) }
    }

    fun setTempUnit(unit: TempUnit) {
        viewModelScope.launch { settingsStore.setTempUnit(unit) }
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
            _state.update {
                it.copy(
                    placeQuery = place.name,
                    placeSuggestions = emptyList(),
                    settings = it.settings.copy(
                        locationMode = LocationMode.Fixed,
                        fixedPlaceName = place.name,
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
        screen: AetherScreen,
        weather: WeatherBundle?,
        dayIndex: Int
    ): AtmosphereState {
        if (weather == null) {
            return WeatherMapping.atmosphereForFeel(com.aether.weather.data.WeatherFeel.Clear)
        }
        return if (screen == AetherScreen.Forecast) {
            weather.days.getOrNull(dayIndex)?.let { day ->
                WeatherMapping.atmosphereForDay(
                    day = day,
                    isToday = dayIndex == 0,
                    isDayNow = weather.current.isDay
                )
            } ?: WeatherMapping.atmosphereFor(weather.current.weatherCode, weather.current.isDay)
        } else {
            WeatherMapping.atmosphereFor(weather.current.weatherCode, weather.current.isDay)
        }
    }
}
