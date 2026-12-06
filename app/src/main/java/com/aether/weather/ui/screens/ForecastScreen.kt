package com.aether.weather.ui.screens

import android.util.Log
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val NAV_TAG = "AetherNav"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForecastScreen(
    state: AetherUiState,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
    onSelectDay: (Int) -> Unit
) {
    val colors = inkColors(state.atmosphere.lightInk)
    val weather = state.weather
    val unit = state.settings.tempUnit

    Box(modifier = Modifier.fillMaxSize()) {
        // Hoisted to Box scope so the toast overlay sibling can read/write it.
        var confirmToast by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(confirmToast) {
            if (confirmToast != null) {
                delay(1600)
                confirmToast = null
            }
        }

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
            val selectedIndex = state.selectedDayIndex.coerceIn(0, (days.size - 1).coerceAtLeast(0))
            // Selection is source of truth (grid / banner / chevrons). Pager follows one-way.
            val pagerState = rememberPagerState(
                initialPage = selectedIndex,
                pageCount = { days.size.coerceAtLeast(1) }
            )
            val scope = rememberCoroutineScope()
            val rootScroll = rememberScrollState()

            var dayFocusEpoch by remember { mutableIntStateOf(0) }
            var dayFocusIndex by remember { mutableIntStateOf(selectedIndex) }

            // One-way: ViewModel selection → pager page. Never pager → selection.
            LaunchedEffect(selectedIndex, days.size) {
                if (pagerState.currentPage != selectedIndex) {
                    Log.d(NAV_TAG, "pager follow selection=$selectedIndex (was ${pagerState.currentPage})")
                    pagerState.scrollToPage(selectedIndex)
                }
            }

            fun focusDay(index: Int, source: String) {
                val target = index.coerceIn(0, (days.size - 1).coerceAtLeast(0))
                val label = days.getOrNull(target)?.weekdayShort ?: "Day"
                Log.d(
                    NAV_TAG,
                    "focusDay source=$source target=$target ($label) " +
                        "vmSelected=${state.selectedDayIndex} pager=${pagerState.currentPage} " +
                        "epoch=$dayFocusEpoch"
                )
                dayFocusIndex = target
                dayFocusEpoch += 1
                confirmToast = "Selected $label"
                onSelectDay(target)
                scope.launch {
                    if (pagerState.currentPage != target) {
                        pagerState.animateScrollToPage(target)
                    }
                    // Header/settings are pinned above this scroll, so scrolling the
                    // detail column to max brings the hour panel on-screen safely.
                    kotlinx.coroutines.yield()
                    val destination = rootScroll.maxValue
                    Log.d(NAV_TAG, "scrollToDetail max=$destination value=${rootScroll.value}")
                    if (destination > 0) {
                        rootScroll.animateScrollTo(destination, animationSpec = tween(280))
                    }
                    Log.d(
                        NAV_TAG,
                        "focusDay done target=$target pager=${pagerState.currentPage}/${pagerState.settledPage}"
                    )
                }
            }

            // Pinned chrome — never inside verticalScroll (focusDay must not hide settings).
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        weather.placeName,
                        color = colors.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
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

            // Day grid is intentionally OUTSIDE verticalScroll — nested scroll
            // cancels Compose double-tap recognition on the cells.
            GlassPanel(colors, Modifier.fillMaxWidth()) {
                Column {
                        Text(
                            "NEXT 10 DAYS · TAP A DAY FOR HOURS · BACK FOR NOW",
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
                                            val selected = index == selectedIndex
                                            // Proven Pixel path (eeb4c/376861e): plain clickable
                                            // fires; pointerInput onTap/onDoubleTap also kept.
                                            // Every activation → focusDay (incl. NOW). No home.
                                            fun activate(source: String) {
                                                Log.d(
                                                    NAV_TAG,
                                                    "grid click index=$index " +
                                                        "label=${day.weekdayShort} now=$isToday " +
                                                        "selected=$selected source=$source"
                                                )
                                                focusDay(index, source)
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxWidth()
                                                    .heightIn(min = 96.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (selected || isToday) {
                                                            SelectFill.copy(
                                                                alpha = when {
                                                                    isToday && !selected ->
                                                                        if (state.atmosphere.lightInk) {
                                                                            0.16f
                                                                        } else {
                                                                            0.28f
                                                                        }
                                                                    else ->
                                                                        if (state.atmosphere.lightInk) {
                                                                            0.28f
                                                                        } else {
                                                                            0.55f
                                                                        }
                                                                }
                                                            )
                                                        } else {
                                                            androidx.compose.ui.graphics.Color.Transparent
                                                        }
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (selected || isToday) {
                                                            colors.glassBorder
                                                        } else {
                                                            androidx.compose.ui.graphics.Color.Transparent
                                                        },
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    // Pixel-proven path (376861e): combinedClickable
                                                    // without onDoubleClick so onClick is immediate.
                                                    // Every tap/long-press → focusDay (incl. NOW).
                                                    .combinedClickable(
                                                        onClick = {
                                                            activate(
                                                                if (selected) {
                                                                    "grid-reselect"
                                                                } else {
                                                                    "grid-click"
                                                                }
                                                            )
                                                        },
                                                        onLongClick = {
                                                            activate("grid-long")
                                                        }
                                                    )
                                                    .padding(vertical = 7.dp, horizontal = 2.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Text(
                                                    if (isToday) {
                                                        "NOW"
                                                    } else {
                                                        day.weekdayShort.uppercase()
                                                    },
                                                    color = colors.muted,
                                                    fontSize = 9.sp,
                                                    fontWeight = if (isToday) {
                                                        FontWeight.Bold
                                                    } else {
                                                        FontWeight.Normal
                                                    }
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

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rootScroll)
            ) {
                val selectedDay = days.getOrNull(selectedIndex)
                val dayHeaderShelfId = remember { "forecast-day-header-${UUID.randomUUID()}" }
                val bannerTitle = selectedDay?.let { day ->
                    formatDayBannerLabel(
                        dateIso = day.dateIso,
                        weekdayShort = day.weekdayShort,
                        dayOfMonth = day.dayOfMonth,
                        isToday = selectedIndex == 0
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
                        enabled = selectedIndex > 0,
                        colors = colors,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous day",
                        onClick = { focusDay(selectedIndex - 1, "chevron-prev") }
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
                            .combinedClickable(
                                onClick = {
                                    Log.d(NAV_TAG, "banner click selected=$selectedIndex")
                                    focusDay(selectedIndex, "banner-click")
                                },
                                onDoubleClick = {
                                    Log.d(NAV_TAG, "banner double selected=$selectedIndex")
                                    focusDay(selectedIndex, "banner-double")
                                }
                            )
                            .padding(vertical = 6.dp)
                    )
                    ForecastChevron(
                        enabled = selectedIndex < days.lastIndex,
                        colors = colors,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next day",
                        onClick = { focusDay(selectedIndex + 1, "chevron-next") }
                    )
                }

                Spacer(Modifier.height(8.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 420.dp)
                        .height(480.dp),
                    beyondViewportPageCount = 1,
                    // Swipes must not drive selection (one-way: selection → pager).
                    userScrollEnabled = false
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
                    val hourListState = rememberLazyListState()
                    LaunchedEffect(dayFocusEpoch, page) {
                        if (page == dayFocusIndex) {
                            Log.d(NAV_TAG, "hourList scrollToTop page=$page epoch=$dayFocusEpoch")
                            hourListState.scrollToItem(0)
                        }
                    }
                    GlassPanel(colors, Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize()) {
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
                                Text("Hour by hour", color = colors.muted, fontSize = 11.sp)
                            }
                            if (selected != null) {
                                Spacer(Modifier.height(6.dp))
                                MetricsLine(
                                    feels = formatTemp(selected.apparentMaxC, unit),
                                    wind = formatWind(selected.windMaxKmh, unit),
                                    hl = "${formatTemp(selected.tempMaxC, unit)} / ${formatTemp(selected.tempMinC, unit)}",
                                    rain = formatPrecip(
                                        selected.precipProbability,
                                        selected.precipSumMm
                                    ),
                                    colors = colors
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            LazyColumn(
                                state = hourListState,
                                modifier = Modifier.weight(1f).fillMaxWidth()
                            ) {
                                items(selected?.hours.orEmpty()) { hour ->
                                    HourRowItem(hour, unit, colors)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }

        confirmToast?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Text(
                    text = message,
                    color = colors.ctaFg,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.ctaBg)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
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
