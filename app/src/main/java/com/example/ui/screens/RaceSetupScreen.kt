package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CameraMode
import com.example.model.DifficultyLevel
import com.example.model.RacingTrack
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import com.example.ui.RacingUiState
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun RaceSetupScreen(
    uiState: RacingUiState,
    onUpdateOptions: (
        track: RacingTrack?,
        time: TimeOfDay?,
        weather: WeatherType?,
        difficulty: DifficultyLevel?,
        camera: CameraMode?
    ) -> Unit,
    onStartRace: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val selectedTrack = RacingTrack.entries.getOrElse(uiState.profile.selectedTrackOrdinal) { RacingTrack.CITY_HIGHWAY }
    val selectedTime = TimeOfDay.entries.getOrElse(uiState.profile.selectedTimeOrdinal) { TimeOfDay.DAY }
    val selectedWeather = WeatherType.entries.getOrElse(uiState.profile.selectedWeatherOrdinal) { WeatherType.CLEAR }
    val selectedDiff = DifficultyLevel.entries.getOrElse(uiState.profile.selectedDifficultyOrdinal) { DifficultyLevel.PRO }
    val selectedCam = CameraMode.entries.getOrElse(uiState.profile.defaultCameraOrdinal) { CameraMode.THIRD_PERSON }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.86f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("setup_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("RACE SETUP", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                }

                Button(
                    onClick = onStartRace,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("start_race_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("START ENGINE", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Left column: 4 Racing Tracks
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("SELECT TRACK", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    RacingTrack.entries.forEach { track ->
                        val active = track == selectedTrack
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateOptions(track, null, null, null, null) }
                                .testTag("track_${track.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) NeonCyan.copy(alpha = 0.16f) else CarbonSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.5.dp, if (active) NeonCyan else GlassBorder)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = track.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) NeonCyan else TextPrimary
                                )
                                Text(
                                    text = track.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Right column: Time, Weather, Difficulty, Camera
                Column(
                    modifier = Modifier
                        .weight(1.2f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Time & Weather Row
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("TIME OF DAY", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TimeOfDay.entries.forEach { t ->
                                    val active = t == selectedTime
                                    OptionChip(
                                        label = t.displayName,
                                        selected = active,
                                        modifier = Modifier.weight(1f).testTag("time_${t.name.lowercase()}"),
                                        onClick = { onUpdateOptions(null, t, null, null, null) }
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("CAMERA", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CameraMode.entries.forEach { c ->
                                    val active = c == selectedCam
                                    OptionChip(
                                        label = if (c == CameraMode.THIRD_PERSON) "3rd Person" else "1st Person",
                                        selected = active,
                                        modifier = Modifier.weight(1f).testTag("cam_${c.name.lowercase()}"),
                                        onClick = { onUpdateOptions(null, null, null, null, c) }
                                    )
                                }
                            }
                        }
                    }

                    // Weather
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("WEATHER CONDITIONS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WeatherType.entries.forEach { w ->
                                val active = w == selectedWeather
                                OptionChip(
                                    label = w.displayName,
                                    selected = active,
                                    modifier = Modifier.weight(1f).testTag("weather_${w.name.lowercase()}"),
                                    onClick = { onUpdateOptions(null, null, w, null, null) }
                                )
                            }
                        }
                    }

                    // Difficulty
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DIFFICULTY", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DifficultyLevel.entries.forEach { d ->
                                val active = d == selectedDiff
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onUpdateOptions(null, null, null, d, null) }
                                        .testTag("diff_${d.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) RacingOrange.copy(alpha = 0.22f) else CarbonElevated.copy(alpha = 0.85f),
                                    border = BorderStroke(1.5.dp, if (active) RacingOrange else GlassBorder)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = d.displayName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                            color = if (active) RacingOrange else TextPrimary
                                        )
                                        Text(
                                            text = "${d.coinMultiplier}x COINS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldCoin
                                        )
                                        Text(
                                            text = d.description,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                            color = TextSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) NeonCyan.copy(alpha = 0.2f) else CarbonElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, if (selected) NeonCyan else GlassBorder)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (selected) NeonCyan else TextPrimary,
                maxLines = 1
            )
        }
    }
}
