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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CameraMode
import com.example.ui.RacingUiState
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun SettingsScreen(
    uiState: RacingUiState,
    onUpdateSettings: (
        musicVolume: Float?,
        sfxVolume: Float?,
        steeringSensitivity: Float?,
        defaultCamera: CameraMode?
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val defaultCamera = CameraMode.entries.getOrElse(uiState.profile.defaultCameraOrdinal) { CameraMode.THIRD_PERSON }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Audio & Steering Sliders
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("AUDIO & CONTROLS", style = MaterialTheme.typography.labelLarge, color = NeonCyan)

                        SliderSettingRow(
                            icon = Icons.Filled.MusicNote,
                            label = "RACING MUSIC VOLUME",
                            valueText = "${(uiState.profile.musicVolume * 100).toInt()}%",
                            value = uiState.profile.musicVolume,
                            valueRange = 0f..1f,
                            testTag = "music_volume_slider",
                            onValueChange = { onUpdateSettings(it, null, null, null) }
                        )

                        SliderSettingRow(
                            icon = Icons.Filled.VolumeUp,
                            label = "ENGINE & NITRO SFX VOLUME",
                            valueText = "${(uiState.profile.sfxVolume * 100).toInt()}%",
                            value = uiState.profile.sfxVolume,
                            valueRange = 0f..1f,
                            testTag = "sfx_volume_slider",
                            onValueChange = { onUpdateSettings(null, it, null, null) }
                        )

                        SliderSettingRow(
                            icon = Icons.Filled.Tune,
                            label = "STEERING SENSITIVITY",
                            valueText = String.format("%.1fx", uiState.profile.steeringSensitivity),
                            value = uiState.profile.steeringSensitivity,
                            valueRange = 0.6f..1.5f,
                            testTag = "steering_sensitivity_slider",
                            onValueChange = { onUpdateSettings(null, null, it, null) }
                        )
                    }
                }

                // Camera & Control Layout Guide
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = CarbonSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("CAMERA & TOUCH LAYOUT", style = MaterialTheme.typography.labelLarge, color = NeonCyan)

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            CameraMode.entries.forEach { cam ->
                                val active = cam == defaultCamera
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .clickable { onUpdateSettings(null, null, null, cam) }
                                        .testTag("settings_cam_${cam.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) NeonCyan.copy(alpha = 0.2f) else CarbonElevated,
                                    border = BorderStroke(1.5.dp, if (active) NeonCyan else GlassBorder)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = if (active) NeonCyan else TextSecondary)
                                        Spacer(Modifier.width(6.dp))
                                        Text(cam.displayName, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonElevated,
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("TOUCH CONTROLS", style = MaterialTheme.typography.labelLarge, color = RacingOrange)
                                Text("• Bottom-Left: LEFT & RIGHT steering paddles (hold for smooth turning)", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("• Bottom-Right: ACCELERATOR & BRAKE pedals + NITRO boost trigger", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("• Multi-touch enabled: Steer, accelerate, and boost simultaneously", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = NeonCyan)
                Spacer(Modifier.width(8.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
            }
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.testTag(testTag),
            colors = SliderDefaults.colors(
                thumbColor = NeonCyan,
                activeTrackColor = NeonCyan,
                inactiveTrackColor = CarbonElevated
            )
        )
    }
}
