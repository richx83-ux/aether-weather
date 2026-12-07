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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.data.DayForecast
import com.aether.weather.data.WeatherBundle
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherUiStatus
import com.aether.weather.ui.AetherUiState
import com.aether.weather.ui.atmosphere.settledSnowDraw
import com.aether.weather.ui.atmosphere.snowShelf
import com.aether.weather.ui.components.ConditionBadges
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
import com.aether.weather.util.formatPrecip
import com.aether.weather.util.formatTemp
import com.aether.weather.util.formatTempWithFeels
import com.aether.weather.util.formatUpdated
import com.aether.weather.util.formatWind
import java.util.UUID
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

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

        // Page 0 = live Now + today combined; pages 1.. = days[1..] (no duplicate today).
        val pageCount = weather.days.size.coerceAtMost(10).coerceAtLeast(1)
        val pagerState = rememberPagerState(
            initialPage = state.pagerPage.coerceIn(0, pageCount - 1),
            pageCount = { pageCount }
        )
        val scope = rememberCoroutineScope()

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

        fun goTo(page: Int) {
            val target = page.coerceIn(0, pageCount - 1)
            scope.launch { pagerState.animateScrollToPage(target) }
            onPagerPage(target)
        }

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

        DayNavHeader(
            pagerState = pagerState,
            weather = weather,
            colors = colors,
            onPrev = { goTo(pagerState.currentPage - 1) },
            onNext = { goTo(pagerState.currentPage + 1) },
            onOpenForecast = onOpenForecast
        )

        Spacer(Modifier.height(8.dp))

        // Pager covers hero + hours; chevrons above make day flips reliable on phones.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            beyondViewportPageCount = 1,
            userScrollEnabled = true
        ) { page ->
            // null = Now/today hero + next 12h; page k≥1 → calendar days[k].
            val focusedDay = if (page == 0) null else page
            LandingDayPage(
                weather = weather,
                focusedDayIndex = focusedDay,
                state = state
            )
        }
    }
}

@Composable
private fun DayNavHeader(
    pagerState: PagerState,
    weather: WeatherBundle,
    colors: InkColors,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onOpenForecast: () -> Unit
) {
    val page = pagerState.currentPage
    val canPrev = page > 0
    val canNext = page < pagerState.pageCount - 1
    val label = if (page == 0) {
        "Now"
    } else {
        weather.days.getOrNull(page)?.let { "${it.weekdayShort} ${it.dayOfMonth}" } ?: "Day"
    }
    val subtitle = if (page == 0) {
        weather.placeName
    } else {
        weather.days.getOrNull(page)?.weekdayLong ?: ""
    }

    val shelfId = remember { "day-nav-${UUID.randomUUID()}" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .snowShelf(shelfId)
            .settledSnowDraw(shelfId)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.glass)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NavChevron(
            enabled = canPrev,
            colors = colors,
            contentDescription = "Previous day",
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            onClick = onPrev
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenForecast)
                .padding(vertical = 4.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                label,
                color = colors.primary,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // Subtle tappable cue — underline, not a chip.
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.semantics {
                    contentDescription = if (page == 0) {
                        "Now, open 10-day forecast"
                    } else {
                        "$label, open 10-day forecast"
                    }
                }
            )
            Text(
                subtitle,
                color = colors.muted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        NavChevron(
            enabled = canNext,
            colors = colors,
            contentDescription = "Next day",
            icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            onClick = onNext
        )
    }
}

@Composable
private fun NavChevron(
    enabled: Boolean,
    colors: InkColors,
    contentDescription: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@Composable
private fun LandingDayPage(
    weather: WeatherBundle,
    focusedDayIndex: Int?,
    state: AetherUiState
) {
    val colors = inkColors(state.atmosphere.lightInk)
    val unit = state.settings.tempUnit
    val day: DayForecast? = focusedDayIndex?.let { weather.days.getOrNull(it) }
    val hours = weather.hoursForLanding(focusedDayIndex)

    Column(Modifier.fillMaxSize()) {
        // Non-scrolling hero — easier horizontal swipe target than the hour list.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            if (day == null) {
                val today = weather.days.firstOrNull()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeatherGlyph(
                        icon = WeatherMapping.iconFor(weather.current.weatherCode, weather.current.isDay),
                        tint = colors.primary,
                        size = 46.dp,
                        style = WeatherGlyphStyle.Colored,
                        onDarkSky = colors.onDarkSky
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        formatTempWithFeels(
                            weather.current.temperatureC,
                            weather.current.apparentC,
                            unit
                        ),
                        color = colors.primary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(8.dp))
                    ConditionBadges(
                        tempC = minOf(weather.current.temperatureC, weather.current.apparentC),
                        windKmh = weather.current.windKmh,
                        precipProbability = today?.precipProbability ?: 0,
                        tint = colors.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            WeatherMapping.conditionLabel(
                                weather.current.weatherCode,
                                weather.current.isDay
                            ),
                            color = colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text("${weather.placeName} · now", color = colors.muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(8.dp))
                MetricsLine(
                    wind = formatWind(weather.current.windKmh, unit),
                    hl = if (today != null) {
                        "${formatTemp(today.tempMaxC, unit)} / ${formatTemp(today.tempMinC, unit)}"
                    } else {
                        "—"
                    },
                    rain = formatPrecip(
                        today?.precipProbability ?: 0,
                        today?.precipSumMm ?: weather.current.precipMm
                    ),
                    colors = colors
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    WeatherGlyph(
                        icon = WeatherMapping.iconForDay(
                            day,
                            isDay = focusedDayIndex != 0 || weather.current.isDay
                        ),
                        tint = colors.primary,
                        size = 46.dp,
                        style = WeatherGlyphStyle.Colored,
                        onDarkSky = colors.onDarkSky
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        formatTempWithFeels(day.tempMaxC, day.apparentMaxC, unit),
                        color = colors.primary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.width(8.dp))
                    ConditionBadges(
                        tempC = day.coatTempC(),
                        windKmh = day.coatWindKmh(),
                        precipProbability = day.precipProbability,
                        tint = colors.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            WeatherMapping.conditionLabelForDay(
                                day,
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
                    wind = formatWind(day.windMaxKmh, unit),
                    hl = "${formatTemp(day.tempMaxC, unit)} / ${formatTemp(day.tempMinC, unit)}",
                    rain = formatPrecip(day.precipProbability, day.precipSumMm),
                    colors = colors
                )
            }

            Spacer(Modifier.height(8.dp))
            Text(formatUpdated(weather.fetchedAtMillis), color = colors.muted, fontSize = 11.sp)
        }

        GlassPanel(colors, Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        if (day == null) "Next 12 hours" else "All day",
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
