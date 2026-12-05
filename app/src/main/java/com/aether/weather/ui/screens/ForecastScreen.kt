package com.aether.weather.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherUiStatus
import com.aether.weather.ui.AetherUiState
import com.aether.weather.ui.components.EmptyErrorBlock
import com.aether.weather.ui.components.GlassPanel
import com.aether.weather.ui.components.HourRowItem
import com.aether.weather.ui.components.MetricsLine
import com.aether.weather.ui.components.StatusBanner
import com.aether.weather.ui.components.TopActionRow
import com.aether.weather.ui.components.WeatherGlyph
import com.aether.weather.ui.components.inkColors
import com.aether.weather.ui.theme.SelectFill
import com.aether.weather.util.formatPrecip
import com.aether.weather.util.formatTemp
import com.aether.weather.util.formatUpdated
import com.aether.weather.util.formatWind
import com.aether.weather.util.tempSuffix
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForecastScreen(
    state: AetherUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onSelectDay: (Int) -> Unit
) {
    val colors = inkColors(state.atmosphere.lightInk)
    val weather = state.weather
    val unit = state.settings.tempUnit

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 52.dp, bottom = 22.dp)
    ) {
        StatusBanner(state.status, colors)

        if (state.status is WeatherUiStatus.EmptyError && weather?.days.isNullOrEmpty()) {
            EmptyErrorBlock(
                title = "Forecast unavailable",
                body = "We couldn’t load days ahead, and there’s no cached forecast to show.",
                colors = colors,
                onRetry = onRefresh
            )
            return
        }
        if (weather == null) {
            Text("Loading…", color = colors.soft)
            return
        }

        val days = weather.days.take(10)
        val pagerState = rememberPagerState(
            initialPage = state.selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0)),
            pageCount = { days.size.coerceAtLeast(1) }
        )
        LaunchedEffect(state.selectedDayIndex, days.size) {
            val target = state.selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
            if (pagerState.currentPage != target && !pagerState.isScrollInProgress) {
                pagerState.scrollToPage(target)
            }
        }
        LaunchedEffect(pagerState) {
            snapshotFlow { pagerState.settledPage }
                .distinctUntilChanged()
                .collect { onSelectDay(it) }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.glass)
                    .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                    .clickable(onClick = onBack)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        null,
                        tint = colors.primary,
                        modifier = Modifier.height(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Today", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(weather.placeName, color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Next 10 days · ${tempSuffix(unit)}",
                    color = colors.muted,
                    fontSize = 11.sp
                )
            }
            TopActionRow(colors, state.refreshing, onRefresh, onSettings)
        }

        Spacer(Modifier.height(8.dp))
        Text(formatUpdated(weather.fetchedAtMillis), color = colors.muted, fontSize = 11.sp)
        Spacer(Modifier.height(10.dp))

        GlassPanel(colors, Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "NEXT 10 DAYS · RAIN % · SWIPE OR TAP",
                    color = colors.muted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (row in 0 until 2) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            for (col in 0 until 5) {
                                val index = row * 5 + col
                                val day = days.getOrNull(index)
                                if (day == null) {
                                    Spacer(Modifier.weight(1f))
                                } else {
                                    val selected = index == state.selectedDayIndex
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected) {
                                                    SelectFill.copy(
                                                        alpha = if (state.atmosphere.lightInk) 0.28f else 0.55f
                                                    )
                                                } else {
                                                    androidx.compose.ui.graphics.Color.Transparent
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                if (selected) colors.glassBorder
                                                else androidx.compose.ui.graphics.Color.Transparent,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { onSelectDay(index) }
                                            .padding(vertical = 7.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(day.weekdayShort.uppercase(), color = colors.muted, fontSize = 9.sp)
                                        Text(
                                            "${day.dayOfMonth}",
                                            color = colors.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        WeatherGlyph(
                                            WeatherMapping.iconFor(day.weatherCode, true),
                                            colors.primary,
                                            size = 22.dp
                                        )
                                        Text(
                                            formatTemp(day.tempMaxC, unit),
                                            color = colors.primary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "${day.precipProbability}%",
                                            color = colors.muted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            beyondViewportPageCount = 1
        ) { page ->
            val selected = days.getOrNull(page)
            GlassPanel(colors, Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            selected?.weekdayLong ?: "Day",
                            color = colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text("Hour by hour", color = colors.muted, fontSize = 11.sp)
                    }
                    if (selected != null) {
                        Spacer(Modifier.height(6.dp))
                        MetricsLine(
                            feels = formatTemp(selected.apparentMaxC, unit),
                            wind = formatWind(selected.windMaxKmh, unit),
                            hl = "${formatTemp(selected.tempMaxC, unit)} / ${formatTemp(selected.tempMinC, unit)}",
                            rain = formatPrecip(selected.precipProbability, selected.precipSumMm),
                            colors = colors
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    LazyColumn {
                        items(selected?.hours.orEmpty()) { hour ->
                            HourRowItem(hour, unit, colors)
                        }
                    }
                }
            }
        }
    }
}
