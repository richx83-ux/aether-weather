package com.aether.weather.data

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("aether_settings")

class SettingsStore(private val context: Context) {
    private val locationModeKey = stringPreferencesKey("location_mode")
    private val tempUnitKey = stringPreferencesKey("temp_unit")
    private val placeNameKey = stringPreferencesKey("fixed_place_name")
    private val latKey = doublePreferencesKey("fixed_lat")
    private val lonKey = doublePreferencesKey("fixed_lon")

    val settings: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            locationMode = when (prefs[locationModeKey]) {
                "fixed" -> LocationMode.Fixed
                else -> LocationMode.Auto
            },
            tempUnit = when (prefs[tempUnitKey]) {
                "F" -> TempUnit.Fahrenheit
                else -> TempUnit.Celsius
            },
            fixedPlaceName = prefs[placeNameKey] ?: "London",
            fixedLatitude = prefs[latKey] ?: 51.5074,
            fixedLongitude = prefs[lonKey] ?: -0.1278
        )
    }

    suspend fun setLocationMode(mode: LocationMode) {
        context.dataStore.edit { it[locationModeKey] = if (mode == LocationMode.Fixed) "fixed" else "auto" }
    }

    suspend fun setTempUnit(unit: TempUnit) {
        context.dataStore.edit { it[tempUnitKey] = if (unit == TempUnit.Fahrenheit) "F" else "C" }
    }

    suspend fun setFixedPlace(place: GeoPlace) {
        context.dataStore.edit {
            it[locationModeKey] = "fixed"
            it[placeNameKey] = place.name
            it[latKey] = place.latitude
            it[lonKey] = place.longitude
        }
    }
}
