package com.aether.weather.ui.screens

import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.data.WeatherFeel
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherUiStatus
import com.aether.weather.ui.AetherUiState
import com.aether.weather.ui.atmosphere.settledSnowDraw
import com.aether.weather.ui.atmosphere.snowShelf
import com.aether.weather.ui.components.EmptyErrorBlock
import com.aether.weather.ui.components.GlassPanel
import com.aether.weather.ui.components.HourRowItem
import com.aether.weather.ui.components.InkColors
import com.aether.weather.ui.components.MetricsLine
import com.aether.weather.ui.components.StatusBanner
import com.aether.weather.ui.components.TopActionRow
import com.aether.weather.ui.components.WeatherGlyph
import com.aether.weather.ui.components.WeatherGlyphStyle
import com.aether.weather.ui.components.inkColors
import com.aether.weather.ui.theme.SelectFill
import com.aether.weather.util.formatDayBannerLabel
import com.aether.weather.util.formatPrecip
import com.aether.weather.util.formatTemp
import com.aether.weather.util.formatUpdated
import com.aether.weather.util.formatWind
import com.aether.weather.util.tempSuffix
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForecastScreen(
    state: AetherUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onSelectDay: (Int) -> Unit,
    /** Tap TODAY cell / Today control → landing Now (not day-0 forecast). */
    onTodayToNow: () -> Unit,
    /** Re-tap an already-selected non-NOW day → Landing focused on that day. */
    onOpenLandingDay: (Int) -> Unit
) {
    val colors = inkColors(
        state.displayedAtmosphere.lightInk,
        fog = state.displayedAtmosphere.feel == WeatherFeel.Fog
    )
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
        val scope = rememberCoroutineScope()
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
        fun goTo(page: Int) {
            val target = page.coerceIn(0, (days.size - 1).coerceAtLeast(0))
            scope.launch { pagerState.animateScrollToPage(target) }
            onSelectDay(target)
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
                    .clickable(onClick = onTodayToNow)
                    .padding(horizontal = 11.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Now",
                        tint = colors.primary,
                        modifier = Modifier.height(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Now", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                    "NEXT 10 DAYS · RE-TAP DAY FOR LANDING · NOW / ← NOW HOME",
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
                                    val isToday = index == 0
                                    val selected = index == state.selectedDayIndex
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                if (selected || isToday) {
                                                    SelectFill.copy(
                                                        alpha = when {
                                                            isToday && !selected ->
                                                                if (state.displayedAtmosphere.lightInk) 0.16f else 0.28f
                                                            else ->
                                                                if (state.displayedAtmosphere.lightInk) 0.28f else 0.55f
                                                        }
                                                    )
                                                } else {
                                                    androidx.compose.ui.graphics.Color.Transparent
                                                }
                                            )
                                            .border(
                                                1.dp,
                                                if (selected || isToday) colors.glassBorder
                                                else androidx.compose.ui.graphics.Color.Transparent,
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                // Plain clickable (fires on Pixel). NOW → live
                                                // Landing Now. First tap other day → select on
                                                // Forecast; re-tap selected → Landing that day.
                                                when {
                                                    isToday -> {
                                                        Log.d("AetherNav", "grid NOW → returnToNow")
                                                        onTodayToNow()
                                                    }
                                                    selected -> {
                                                        Log.d(
                                                            "AetherNav",
                                                            "grid reselect → openLandingDay($index)"
                                                        )
                                                        onOpenLandingDay(index)
                                                    }
                                                    else -> {
                                                        Log.d(
                                                            "AetherNav",
                                                            "grid select → selectDay($index)"
                                                        )
                                                        onSelectDay(index)
                                                    }
                                                }
                                            }
                                            .padding(vertical = 7.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            if (isToday) "NOW" else day.weekdayShort.uppercase(),
                                            color = colors.muted,
                                            fontSize = 9.sp,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            "${day.dayOfMonth}",
                                            color = colors.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        WeatherGlyph(
                                            icon = WeatherMapping.iconForDay(day, true),
                                            tint = colors.primary,
                                            size = 26.dp,
                                            style = WeatherGlyphStyle.Colored,
                                            onDarkSky = colors.onDarkSky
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

        val selectedLabel = days.getOrNull(pagerState.currentPage)
        val dayHeaderShelfId = remember { "forecast-day-header-${UUID.randomUUID()}" }
        val bannerTitle = selectedLabel?.let { day ->
            formatDayBannerLabel(
                dateIso = day.dateIso,
                weekdayShort = day.weekdayShort,
                dayOfMonth = day.dayOfMonth,
                isToday = pagerState.currentPage == 0
            )
        } ?: "Day"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .snowShelf(dayHeaderShelfId)
                .settledSnowDraw(dayHeaderShelfId)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.glass)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ForecastChevron(
                enabled = pagerState.currentPage > 0,
                colors = colors,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = "Previous day",
                onClick = { goTo(pagerState.currentPage - 1) }
            )
            Text(
                bannerTitle,
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(bannerTitle) {
                        detectTapGestures(onDoubleTap = { onTodayToNow() })
                    }
                    .padding(vertical = 6.dp)
            )
            ForecastChevron(
                enabled = pagerState.currentPage < days.lastIndex,
                colors = colors,
                icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = "Next day",
                onClick = { goTo(pagerState.currentPage + 1) }
            )
        }

        Spacer(Modifier.height(8.dp))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            beyondViewportPageCount = 1
        ) { page ->
            val selected = days.getOrNull(page)
            val pageTitle = selected?.let { day ->
                formatDayBannerLabel(
                    dateIso = day.dateIso,
                    weekdayShort = day.weekdayShort,
                    dayOfMonth = day.dayOfMonth,
                    isToday = page == 0
                )
            } ?: "Day"
            GlassPanel(colors, Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(page) {
                                detectTapGestures(onDoubleTap = { onTodayToNow() })
                            }
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                pageTitle,
                                color = colors.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                            Text(
                                "Hour by hour · double-tap home",
                                color = colors.muted,
                                fontSize = 11.sp
                            )
                        }
                        if (selected != null) {
                            Spacer(Modifier.height(6.dp))
                            MetricsLine(
                                wind = formatWind(selected.windMaxKmh, unit),
                                hl = "${formatTemp(selected.tempMaxC, unit)} / ${formatTemp(selected.tempMinC, unit)}",
                                rain = formatPrecip(selected.precipProbability, selected.precipSumMm),
                                colors = colors,
                                feels = formatTemp(selected.apparentMaxC, unit)
                            )
                            Spacer(Modifier.height(6.dp))
                        }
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

@Composable
private fun ForecastChevron(
    enabled: Boolean,
    colors: InkColors,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (enabled) colors.primary else colors.muted.copy(alpha = 0.35f),
            modifier = Modifier.size(32.dp)
        )
    }
}
