package com.aether.weather.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aether.weather.data.GeoPlace
import com.aether.weather.data.LocationMode
import com.aether.weather.data.SeasonalThemeCatalog
import com.aether.weather.data.SeasonalThemeMode
import com.aether.weather.data.SeasonalThemePack
import com.aether.weather.data.TempUnit
import com.aether.weather.ui.AetherUiState
import com.aether.weather.ui.AtmospherePreviewKind
import com.aether.weather.ui.atmosphere.TorchController
import com.aether.weather.ui.atmosphere.settledSnowDraw
import com.aether.weather.ui.atmosphere.snowShelf
import com.aether.weather.ui.theme.Ink
import com.aether.weather.ui.theme.InkMuted
import com.aether.weather.ui.theme.InkSoft
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
    state: AetherUiState,
    onDismiss: () -> Unit,
    onLocationMode: (LocationMode) -> Unit,
    onTempUnit: (TempUnit) -> Unit,
    onPlaceQuery: (String) -> Unit,
    onPickPlace: (GeoPlace) -> Unit,
    onAtmospherePreview: (AtmospherePreviewKind) -> Unit,
    onAtmospherePreviewNight: (Boolean) -> Unit,
    onFlashTorchWithLightning: (Boolean) -> Unit,
    onSeasonalThemeMode: (SeasonalThemeMode) -> Unit,
    onSeasonalPreviewPack: (SeasonalThemePack) -> Unit
) {
    val context = LocalContext.current
    val hasFlash = remember(context) { TorchController.deviceHasFlash(context) }
    val cameraGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.CAMERA
    ) == PackageManager.PERMISSION_GRANTED
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onFlashTorchWithLightning(true)
    }

    Box(Modifier.fillMaxSize()) {
        // Scrim is lighter so the live atmosphere preview stays visible behind the sheet.
        Box(
            Modifier
                .fillMaxSize()
                .background(Color(0x280E1420))
                .clickable(onClick = onDismiss)
        )
        val sheetShelfId = remember { "settings-sheet-${UUID.randomUUID()}" }
        val screenH = LocalConfiguration.current.screenHeightDp.dp
        // Cap sheet so ~half the sky stays visible for Background live preview.
        val sheetMax = (screenH * 0.52f).coerceIn(300.dp, 460.dp)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = sheetMax)
                .snowShelf(sheetShelfId)
                .settledSnowDraw(sheetShelfId)
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(Color(0xCCFFFFFF))
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
                    .height(3.dp)
                    .fillMaxWidth(0.1f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0x331A2233))
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Settings",
                    color = Ink,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "Done",
                    color = Ink,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x141A2233))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("Location")
            SegmentedTwo(
                left = "Auto",
                right = "Fixed",
                leftSelected = state.settings.locationMode == LocationMode.Auto,
                onLeft = { onLocationMode(LocationMode.Auto) },
                onRight = { onLocationMode(LocationMode.Fixed) }
            )
            Text(
                if (state.settings.locationMode == LocationMode.Auto) {
                    "Uses device location for “now”."
                } else {
                    "Search and pin a place."
                },
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (state.settings.locationMode == LocationMode.Fixed) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.placeQuery.ifBlank { state.settings.fixedPlaceName },
                    onValueChange = onPlaceQuery,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 52.dp),
                    singleLine = true,
                    placeholder = { Text("Search city") },
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0x1F1A2233),
                        unfocusedBorderColor = Color(0x1F1A2233),
                        focusedContainerColor = Color(0xD9FFFFFF),
                        unfocusedContainerColor = Color(0xD9FFFFFF)
                    )
                )
                state.placeSuggestions.forEach { place ->
                    Text(
                        place.displayName,
                        color = Ink,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onPickPlace(place) }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("Units")
            SegmentedTwo(
                left = "°C",
                right = "°F",
                leftSelected = state.settings.tempUnit == TempUnit.Celsius,
                onLeft = { onTempUnit(TempUnit.Celsius) },
                onRight = { onTempUnit(TempUnit.Fahrenheit) }
            )
            Text(
                "Wind: km/h with °C, mph with °F.",
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            Spacer(Modifier.height(12.dp))
            SectionLabel("Background")
            Text(
                "Sky stays visible above — browse previews live.",
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PreviewChip("Live", state.atmospherePreviewKind == AtmospherePreviewKind.Live) {
                    onAtmospherePreview(AtmospherePreviewKind.Live)
                }
                PreviewChip("Clear", state.atmospherePreviewKind == AtmospherePreviewKind.Clear) {
                    onAtmospherePreview(AtmospherePreviewKind.Clear)
                }
                PreviewChip("Cloudy", state.atmospherePreviewKind == AtmospherePreviewKind.Cloudy) {
                    onAtmospherePreview(AtmospherePreviewKind.Cloudy)
                }
                PreviewChip("Fog", state.atmospherePreviewKind == AtmospherePreviewKind.Fog) {
                    onAtmospherePreview(AtmospherePreviewKind.Fog)
                }
                PreviewChip("Frost", state.atmospherePreviewKind == AtmospherePreviewKind.Frost) {
                    onAtmospherePreview(AtmospherePreviewKind.Frost)
                }
                PreviewChip("Rain", state.atmospherePreviewKind == AtmospherePreviewKind.Rain) {
                    onAtmospherePreview(AtmospherePreviewKind.Rain)
                }
                PreviewChip("Snow", state.atmospherePreviewKind == AtmospherePreviewKind.Snow) {
                    onAtmospherePreview(AtmospherePreviewKind.Snow)
                }
                PreviewChip("Blizzard", state.atmospherePreviewKind == AtmospherePreviewKind.Blizzard) {
                    onAtmospherePreview(AtmospherePreviewKind.Blizzard)
                }
                PreviewChip("Storm", state.atmospherePreviewKind == AtmospherePreviewKind.Storm) {
                    onAtmospherePreview(AtmospherePreviewKind.Storm)
                }
            }
            Spacer(Modifier.height(8.dp))
            SegmentedTwo(
                left = "Day",
                right = "Night",
                leftSelected = !state.atmospherePreviewNight,
                onLeft = { onAtmospherePreviewNight(false) },
                onRight = { onAtmospherePreviewNight(true) }
            )
            Text(
                if (state.atmospherePreviewKind == AtmospherePreviewKind.Live) {
                    "Live forecast atmosphere."
                } else {
                    "Preview only — Done returns to live weather."
                },
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp)
            )

            if (hasFlash) {
                Spacer(Modifier.height(10.dp))
                TorchToggleRow(
                    checked = state.settings.flashTorchWithLightning,
                    onCheckedChange = { wantOn ->
                        if (!wantOn) {
                            onFlashTorchWithLightning(false)
                        } else if (cameraGranted) {
                            onFlashTorchWithLightning(true)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                )
                Text(
                    "Torch pulses with Storm lightning. Off by default.",
                    color = InkMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel("Seasonal")
            Text(
                "Border & lights only — weather sky stays. Auto uses device date.",
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            SegmentedTwo(
                left = "Auto",
                right = "Off",
                leftSelected = state.settings.seasonalThemeMode == SeasonalThemeMode.Auto,
                onLeft = { onSeasonalThemeMode(SeasonalThemeMode.Auto) },
                onRight = { onSeasonalThemeMode(SeasonalThemeMode.Off) }
            )
            val year = remember { LocalDate.now().year }
            val easterRange = remember(year) { SeasonalThemeCatalog.easterRangeLabel(year) }
            val activePack = state.displayedSeasonalPack
            Text(
                when {
                    state.seasonalPreviewPack != null ->
                        "Preview — Done returns to ${if (state.settings.seasonalThemeMode == SeasonalThemeMode.Auto) "Auto" else "Off"}."
                    state.settings.seasonalThemeMode == SeasonalThemeMode.Off ->
                        "Seasonal overlays off."
                    else -> {
                        val info = SeasonalThemeCatalog.info(activePack)
                        if (info != null) "Now: ${info.title} (${info.rangeLabel})"
                        else "Now: none for today’s date."
                    }
                },
                color = InkMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SeasonalThemeCatalog.previewPacks.forEach { info ->
                    val range = if (info.pack == SeasonalThemePack.Easter) easterRange else info.rangeLabel
                    val selected = state.seasonalPreviewPack == info.pack ||
                        (state.seasonalPreviewPack == null &&
                            state.settings.seasonalThemeMode == SeasonalThemeMode.Auto &&
                            activePack == info.pack)
                    SeasonalPackChip(
                        title = info.title,
                        range = range,
                        selected = selected,
                        onClick = { onSeasonalPreviewPack(info.pack) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Open-Meteo · CC BY 4.0",
                color = InkSoft,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun SeasonalPackChip(
    title: String,
    range: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Ink else Color.White)
            .border(1.dp, if (selected) Ink else Color(0x1F1A2233), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            title,
            color = if (selected) Color.White else Ink,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 12.sp
        )
        Text(
            range,
            color = if (selected) Color.White.copy(alpha = 0.75f) else InkMuted,
            fontSize = 10.sp
        )
    }
}

@Composable
private fun TorchToggleRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x0F1A2233))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Flash torch with lightning",
            color = Ink,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (checked) Ink else Color(0x331A2233))
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                if (checked) "On" else "Off",
                color = if (checked) Color.White else InkSoft,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun PreviewChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) Color.White else Ink,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        fontSize = 12.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Ink else Color.White)
            .border(1.dp, if (selected) Ink else Color(0x1F1A2233), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        color = InkMuted,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SegmentedTwo(
    left: String,
    right: String,
    leftSelected: Boolean,
    onLeft: () -> Unit,
    onRight: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x0F1A2233))
            .padding(3.dp)
    ) {
        SegmentChip(left, leftSelected, Modifier.weight(1f), onLeft)
        SegmentChip(right, !leftSelected, Modifier.weight(1f), onRight)
    }
}

@Composable
private fun SegmentChip(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Ink else InkSoft,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 13.sp
        )
    }
}
