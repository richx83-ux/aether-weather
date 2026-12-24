package com.aether.weather.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aether.weather.data.HourForecast
import com.aether.weather.data.TempUnit
import com.aether.weather.data.WeatherMapping
import com.aether.weather.data.WeatherUiStatus
import com.aether.weather.ui.atmosphere.settledSnowDraw
import com.aether.weather.ui.atmosphere.snowShelf
import com.aether.weather.ui.theme.Ink
import com.aether.weather.util.formatPrecip
import com.aether.weather.util.formatTemp
import java.util.UUID

data class InkColors(
    val primary: Color,
    val soft: Color,
    val muted: Color,
    val glass: Color,
    val glassBorder: Color,
    val ctaBg: Color,
    val ctaFg: Color,
    /** Atmosphere is dark (night / storm) — use light neon glyphs. */
    val onDarkSky: Boolean
)

fun inkColors(lightInk: Boolean, fog: Boolean = false): InkColors = if (lightInk) {
    InkColors(
        primary = Color(0xFFF4F7FF),
        soft = if (fog) Color(0xE6F4F7FF) else Color(0xB8F4F7FF),
        muted = if (fog) Color(0xD6F4F7FF) else Color(0xB8F4F7FF),
        glass = if (fog) Color(0x52FFFFFF) else Color(0x29FFFFFF),
        glassBorder = if (fog) Color(0x73FFFFFF) else Color(0x47FFFFFF),
        ctaBg = Color(0xF2FFFFFF),
        ctaFg = Color(0xFF2A3A6A),
        onDarkSky = true
    )
} else {
    InkColors(
        primary = Ink,
        soft = if (fog) Color(0xE01A2233) else Color(0xB81A2233),
        muted = if (fog) Color(0xC71A2233) else Color(0x8C1A2233),
        // Slightly denser day glass so slate chrome holds over bright sky wash.
        glass = if (fog) Color(0xA8FFFFFF) else Color(0x66FFFFFF),
        glassBorder = if (fog) Color(0xB3FFFFFF) else Color(0x8CFFFFFF),
        ctaBg = Ink,
        ctaFg = Color.White,
        onDarkSky = false
    )
}

@Composable
fun GlassPanel(
    colors: InkColors,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val shelfId = remember { "glass-${UUID.randomUUID()}" }
    Box(
        modifier = modifier
            .snowShelf(shelfId)
            .settledSnowDraw(shelfId)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.glass)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(20.dp))
            .padding(12.dp)
    ) { content() }
}

@Composable
fun IconGlassButton(
    onClick: () -> Unit,
    colors: InkColors,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.glass)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun StatusBanner(status: WeatherUiStatus, colors: InkColors) {
    val text = when (status) {
        is WeatherUiStatus.OfflineCache -> status.message
        else -> return
    }
    val shelfId = remember { "banner-${UUID.randomUUID()}" }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .snowShelf(shelfId)
            .settledSnowDraw(shelfId)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.glass)
            .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = colors.soft, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = colors.soft, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
fun HourRowItem(
    hour: HourForecast,
    unit: TempUnit,
    colors: InkColors
) {
    val icon = WeatherMapping.iconFor(hour.weatherCode, hour.isDay)
    val label = WeatherMapping.conditionLabel(hour.weatherCode, hour.isDay)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            hour.timeLabel,
            color = colors.soft,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(42.dp)
        )
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WeatherGlyph(
                icon = icon,
                tint = colors.primary,
                size = 24.dp,
                // Same distinct glyph set as hero / 10-day cells.
                style = WeatherGlyphStyle.Colored,
                onDarkSky = colors.onDarkSky
            )
            Spacer(Modifier.width(6.dp))
            Text(label, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
        Text(
            formatPrecip(hour.precipProbability, hour.precipMm),
            color = if (hour.precipMm >= 0.1) colors.soft else colors.muted,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.width(72.dp)
        )
        Text(
            formatTemp(hour.temperatureC, unit),
            color = colors.primary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.width(40.dp)
        )
    }
}

@Composable
fun MetricsLine(
    wind: String,
    hl: String,
    rain: String,
    colors: InkColors,
    /** Omit when feels-like is already shown beside the hero temp. */
    feels: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (feels != null) {
            Metric("Feels", feels, colors)
        }
        Metric("Wind", wind, colors)
        Metric("H/L", hl, colors)
        Metric("Rain", rain, colors)
    }
}

@Composable
private fun Metric(label: String, value: String, colors: InkColors) {
    Text(
        text = "$label $value",
        color = colors.soft,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
}

@Composable
fun EmptyErrorBlock(
    title: String,
    body: String,
    colors: InkColors,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.glass)
                .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = colors.primary)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = colors.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            body,
            color = colors.soft,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Spacer(Modifier.height(18.dp))
        CtaButton("Try again", colors, onRetry)
    }
}

@Composable
fun CtaButton(label: String, colors: InkColors, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.ctaBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 10.dp)
    ) {
        Text(label, color = colors.ctaFg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
fun TopActionRow(
    colors: InkColors,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    onSettings: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconGlassButton(onRefresh, colors) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = "Refresh",
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        IconGlassButton(onSettings, colors) {
            Icon(
                Icons.Rounded.Settings,
                contentDescription = "Settings",
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
