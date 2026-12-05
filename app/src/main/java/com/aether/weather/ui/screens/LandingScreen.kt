package com.aether.weather.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.data.DayForecast
import com.aether.weather.data.WeatherBundle
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherUiStatus
import com.aether.weather.ui.AetherUiState
import com.aether.weather.ui.components.CtaButton
import com.aether.weather.ui.components.EmptyErrorBlock
import com.aether.weather.ui.components.GlassPanel
import com.aether.weather.ui.components.HourRowItem
import com.aether.weather.ui.components.MetricsLine
import com.aether.weather.ui.components.StatusBanner
import com.aether.weather.ui.components.TopActionRow
import com.aether.weather.ui.components.WeatherGlyph
import com.aether.weather.ui.components.inkColors
import com.aether.weather.util.formatPrecip
import com.aether.weather.util.formatTemp
import com.aether.weather.util.formatUpdated
import com.aether.weather.util.formatWind
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LandingScreen(
    state: AetherUiState,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onOpenForecast: () -> Unit,
    onPagerPage: (Int) -> Unit
) {
    val colors = inkColors(state.atmosphere.lightInk)
    val weather = state.weather

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp)
            .padding(top = 52.dp, bottom = 22.dp)
    ) {
        StatusBanner(state.status, colors)

        if (state.status is WeatherUiStatus.EmptyError && weather?.days.isNullOrEmpty()) {
            EmptyErrorBlock(
                title = "Weather will wait",
                body = "No connection and nothing saved yet. Try again when you’re back online.",
                colors = colors,
                onRetry = onRefresh
            )
            return
        }

        if (weather == null) {
            Text("Loading…", color = colors.soft)
            return
        }

        val pageCount = 1 + weather.days.size.coerceAtMost(10)
        val pagerState = rememberPagerState(
            initialPage = state.pagerPage.coerceIn(0, pageCount - 1),
            pageCount = { pageCount }
        )

        LaunchedEffect(state.pagerPage, pageCount) {
            val target = state.pagerPage.coerceIn(0, pageCount - 1)
            if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(target)
            }
        }
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { onPagerPage(it) }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            val focusedDay = if (page == 0) null else page - 1
            LandingDayPage(
                weather = weather,
                focusedDayIndex = focusedDay,
                state = state,
                onRefresh = onRefresh,
                onSettings = onSettings,
                onOpenForecast = onOpenForecast
            )
        }
    }
}

@Composable
private fun LandingDayPage(
    weather: WeatherBundle,
    focusedDayIndex: Int?,
    state: AetherUiState,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onOpenForecast: () -> Unit
) {
    val colors = inkColors(state.atmosphere.lightInk)
    val unit = state.settings.tempUnit
    val day: DayForecast? = focusedDayIndex?.let { weather.days.getOrNull(it) }
    val hours = weather.hoursForLanding(focusedDayIndex)

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                "Aether",
                color = colors.primary,
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-1.5).sp
            )
            TopActionRow(colors, state.refreshing, onRefresh, onSettings)
        }

        Spacer(Modifier.height(10.dp))

        if (day == null) {
            // Live now
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(
                    WeatherMapping.iconFor(weather.current.weatherCode, weather.current.isDay),
                    colors.primary,
                    size = 34.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    formatTemp(weather.current.temperatureC, unit),
                    color = colors.primary,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        WeatherMapping.conditionLabel(weather.current.weatherCode, weather.current.isDay),
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text("${weather.placeName} · now", color = colors.muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            val today = weather.days.firstOrNull()
            MetricsLine(
                feels = formatTemp(weather.current.apparentC, unit),
                wind = formatWind(weather.current.windKmh, unit),
                hl = if (today != null) {
                    "${formatTemp(today.tempMaxC, unit)} / ${formatTemp(today.tempMinC, unit)}"
                } else "—",
                rain = formatPrecip(
                    today?.precipProbability ?: 0,
                    today?.precipSumMm ?: weather.current.precipMm
                ),
                colors = colors
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeatherGlyph(
                    WeatherMapping.iconFor(day.weatherCode, isDay = focusedDayIndex != 0 || weather.current.isDay),
                    colors.primary,
                    size = 34.dp
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    formatTemp(day.tempMaxC, unit),
                    color = colors.primary,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        WeatherMapping.conditionLabel(
                            day.weatherCode,
                            isDay = focusedDayIndex != 0 || weather.current.isDay
                        ),
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        "${weather.placeName} · ${day.weekdayLong}",
                        color = colors.muted,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            MetricsLine(
                feels = formatTemp(day.apparentMaxC, unit),
                wind = formatWind(day.windMaxKmh, unit),
                hl = "${formatTemp(day.tempMaxC, unit)} / ${formatTemp(day.tempMinC, unit)}",
                rain = formatPrecip(day.precipProbability, day.precipSumMm),
                colors = colors
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(formatUpdated(weather.fetchedAtMillis), color = colors.muted, fontSize = 11.sp)

        Spacer(Modifier.height(12.dp))
        CtaButton("10-day forecast", colors, onOpenForecast)

        Spacer(Modifier.height(12.dp))
        GlassPanel(colors, Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (day == null) "Next 9 hours" else day.weekdayLong,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text("Rain % · mm when wet", color = colors.muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(6.dp))
                LazyColumn {
                    items(hours) { hour ->
                        HourRowItem(hour, unit, colors)
                    }
                }
            }
        }
    }
}
