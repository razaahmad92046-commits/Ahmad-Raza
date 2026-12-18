package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.TimeOfDay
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
fun MainMenuScreen(
    uiState: RacingUiState,
    onPlayClick: () -> Unit,
    onPreviewClick: () -> Unit,
    onGarageClick: () -> Unit,
    onCarSelectClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleShowroomTime: () -> Unit,
    onExitClick: () -> Unit
) {
    val activeCar = GameCatalog.getCarById(uiState.profile.selectedCarId)
    val bestDistKm = String.format("%.2f km", uiState.profile.bestDistanceMeters / 1000f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        VoidBlack.copy(alpha = 0.86f),
                        VoidBlack.copy(alpha = 0.35f),
                        Color.Transparent
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "APEX VELOCITY",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 28.sp),
                    color = TextPrimary
                )
                Text(
                    text = "3D SUPERCAR HIGHWAY RACING",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatBadge(
                    icon = {
                        Icon(
                            Icons.Filled.Speed,
                            contentDescription = "Best Distance",
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = "BEST",
                    value = bestDistKm
                )
                StatBadge(
                    icon = {
                        Icon(
                            Icons.Filled.MonetizationOn,
                            contentDescription = "Coins",
                            tint = GoldCoin,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = "COINS",
                    value = "${uiState.profile.coins}"
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    IconButton(
                        onClick = onToggleShowroomTime,
                        modifier = Modifier.testTag("menu_time_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.showroomTimeOfDay == TimeOfDay.DAY) {
                                Icons.Filled.LightMode
                            } else {
                                Icons.Filled.DarkMode
                            },
                            contentDescription = "Toggle Showroom Lighting",
                            tint = if (uiState.showroomTimeOfDay == TimeOfDay.DAY) GoldCoin else NeonCyan
                        )
                    }
                }
            }
        }

        // Left Vertical Menu Navigation
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .width(312.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onPlayClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("play_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RacingOrange,
                    contentColor = TextPrimary
                ),
                contentPadding = PaddingValues(horizontal = 20.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "PLAY RACE",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTileButton(
                    text = "GARAGE",
                    icon = Icons.Filled.Build,
                    accent = NeonCyan,
                    testTag = "garage_button",
                    modifier = Modifier.weight(1f),
                    onClick = onGarageClick
                )
                MenuTileButton(
                    text = "CARS (10)",
                    icon = Icons.Filled.DirectionsCar,
                    accent = GoldCoin,
                    testTag = "cars_button",
                    modifier = Modifier.weight(1f),
                    onClick = onCarSelectClick
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MenuTileButton(
                    text = "PREVIEW",
                    icon = Icons.Filled.Visibility,
                    accent = NeonCyan,
                    testTag = "preview_button",
                    modifier = Modifier.weight(1f),
                    onClick = onPreviewClick
                )
                MenuTileButton(
                    text = "SETTINGS",
                    icon = Icons.Filled.Settings,
                    accent = TextPrimary,
                    testTag = "settings_button",
                    modifier = Modifier.weight(1f),
                    onClick = onSettingsClick
                )
                MenuTileButton(
                    text = "EXIT",
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    accent = Color(0xFFF87171),
                    testTag = "exit_button",
                    modifier = Modifier.weight(1f),
                    onClick = onExitClick
                )
            }
        }

        // Bottom-Right Active Car Showcase Pill
        Surface(
            modifier = Modifier.align(Alignment.BottomEnd),
            shape = RoundedCornerShape(16.dp),
            color = CarbonSurface.copy(alpha = 0.84f),
            border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = activeCar.brand.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
                Text(
                    text = activeCar.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                    color = TextPrimary
                )
                Text(
                    text = "TOP SPEED ${activeCar.baseTopSpeedKmh} KM/H",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GlassBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CarbonElevated.copy(alpha = 0.84f),
            contentColor = TextPrimary
        ),
        contentPadding = PaddingValues(horizontal = 10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
            maxLines = 1
        )
    }
}

@Composable
fun StatBadge(
    icon: @Composable () -> Unit,
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarbonSurface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            icon()
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = TextSecondary
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
            }
        }
    }
}
