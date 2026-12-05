package com.aether.weather.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aether.weather.ui.atmosphere.AtmosphereBackdrop
import com.aether.weather.ui.components.ThemeChip
import com.aether.weather.ui.components.inkColors
import com.aether.weather.ui.screens.ForecastScreen
import com.aether.weather.ui.screens.LandingScreen
import com.aether.weather.ui.screens.SettingsOverlay

@Composable
fun AetherRoot(viewModel: WeatherViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = inkColors(state.atmosphere.lightInk)

    Box(Modifier.fillMaxSize()) {
        AtmosphereBackdrop(state.atmosphere)
        ThemeChip(
            label = state.atmosphere.chipLabel,
            colors = colors,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 88.dp, end = 20.dp)
        )

        when (state.screen) {
            AetherScreen.Landing -> LandingScreen(
                state = state,
                onRefresh = { viewModel.refresh(force = true) },
                onSettings = viewModel::openSettings,
                onOpenForecast = viewModel::openForecast
            )
            AetherScreen.Forecast -> ForecastScreen(
                state = state,
                onBack = viewModel::openLanding,
                onRefresh = { viewModel.refresh(force = true) },
                onSettings = viewModel::openSettings,
                onSelectDay = viewModel::selectDay
            )
        }

        if (state.settingsOpen) {
            SettingsOverlay(
                state = state,
                onDismiss = viewModel::closeSettings,
                onLocationMode = viewModel::setLocationMode,
                onTempUnit = viewModel::setTempUnit,
                onPlaceQuery = viewModel::onPlaceQuery,
                onPickPlace = viewModel::pickPlace
            )
        }

        Text(
            text = "Open-Meteo · CC BY 4.0",
            color = colors.muted,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
        )
    }
}
