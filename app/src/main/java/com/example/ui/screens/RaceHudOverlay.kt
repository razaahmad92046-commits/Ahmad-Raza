package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ControlInput
import com.example.model.HudTelemetry
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonBrake
import com.example.ui.theme.EmeraldAccel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NitroViolet
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun RaceHudOverlay(
    telemetry: HudTelemetry,
    controlInput: ControlInput,
    onControlChange: ((ControlInput) -> ControlInput) -> Unit,
    onToggleCamera: () -> Unit,
    onToggleTime: () -> Unit,
    onCycleWeather: () -> Unit,
    onPauseToggle: (Boolean) -> Unit,
    onRestartRace: () -> Unit,
    onExitToMenu: () -> Unit
) {
    BackHandler {
        if (!telemetry.isGameOver) {
            onPauseToggle(!telemetry.isPaused)
        } else {
            onExitToMenu()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onControlChange { ControlInput() }
        }
    }

    val distanceText = if (telemetry.distanceMeters >= 1000f) {
        String.format("%.2f KM", telemetry.distanceMeters / 1000f)
    } else {
        "${telemetry.distanceMeters.toInt()} M"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // TOP HUD BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Shield, Distance, Score & Combo
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (i in 1..telemetry.maxShieldHealth) {
                            Icon(
                                Icons.Filled.Favorite,
                                contentDescription = "Shield",
                                tint = if (i <= telemetry.shieldHealth) CrimsonBrake else CarbonElevated,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Column {
                        Text("DIST", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
                        Text(distanceText, style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    }
                    Column {
                        Text("SCORE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${telemetry.score}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            if (telemetry.comboMultiplier > 1) {
                                Spacer(Modifier.width(4.dp))
                                Text("x${telemetry.comboMultiplier}", style = MaterialTheme.typography.labelSmall, color = RacingOrange)
                            }
                        }
                    }
                }
            }

            // Center: Nitro Bar + Near Miss Popup
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, if (telemetry.isNitroActive) NeonCyan else GlassBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .width(210.dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Bolt,
                            contentDescription = "Nitro Meter",
                            tint = if (telemetry.isNitroActive) NeonCyan else NitroViolet,
                            modifier = Modifier.size(16.dp)
                        )
                        LinearProgressIndicator(
                            progress = { telemetry.nitroAmount.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (telemetry.isNitroActive) NeonCyan else NitroViolet,
                            trackColor = CarbonElevated
                        )
                        Text(
                            text = "${(telemetry.nitroAmount * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                AnimatedVisibility(
                    visible = telemetry.nearMissPopupText != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RacingOrange.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = telemetry.nearMissPopupText.orEmpty(),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }
            }

            // Right: Coins + Quick Camera / Day-Night / Weather / Pause
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = GoldCoin, modifier = Modifier.size(16.dp))
                        Text("${telemetry.coinsCollected}", style = MaterialTheme.typography.labelLarge, color = GoldCoin)
                    }
                }

                HudActionIconButton(
                    icon = Icons.Filled.Videocam,
                    contentDesc = "Switch Camera View",
                    tint = NeonCyan,
                    testTag = "hud_camera_button",
                    onClick = onToggleCamera
                )
                HudActionIconButton(
                    icon = Icons.Filled.DarkMode,
                    contentDesc = "Toggle Day or Night",
                    tint = GoldCoin,
                    testTag = "hud_time_button",
                    onClick = onToggleTime
                )
                HudActionIconButton(
                    icon = Icons.Filled.Cloud,
                    contentDesc = "Cycle Weather",
                    tint = TextPrimary,
                    testTag = "hud_weather_button",
                    onClick = onCycleWeather
                )
                HudActionIconButton(
                    icon = Icons.Filled.Pause,
                    contentDesc = "Pause Race",
                    tint = RacingOrange,
                    testTag = "hud_pause_button",
                    onClick = { onPauseToggle(true) }
                )
            }
        }

        // CENTER-BOTTOM SPEEDOMETER & GEAR CLUSTER
        SpeedometerCluster(
            speedKmh = telemetry.speedKmh,
            rpm = telemetry.rpmNormalized,
            gear = telemetry.gear,
            isNitro = telemetry.isNitroActive,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp)
        )

        // BOTTOM-LEFT CORNER: LEFT & RIGHT STEERING BUTTONS
        Row(
            modifier = Modifier.align(Alignment.BottomStart),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            TouchControlButton(
                label = "LEFT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDesc = "Steer Left",
                baseColor = NeonCyan,
                pressed = controlInput.leftPressed,
                width = 94.dp,
                height = 86.dp,
                testTag = "control_left_button",
                onPressedChange = { down ->
                    onControlChange { it.copy(leftPressed = down) }
                }
            )
            TouchControlButton(
                label = "RIGHT",
                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDesc = "Steer Right",
                baseColor = NeonCyan,
                pressed = controlInput.rightPressed,
                width = 94.dp,
                height = 86.dp,
                testTag = "control_right_button",
                onPressedChange = { down ->
                    onControlChange { it.copy(rightPressed = down) }
                }
            )
        }

        // BOTTOM-RIGHT CORNER: NITRO (ABOVE) + BRAKE & ACCELERATOR (BOTTOM)
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TouchControlButton(
                label = "NITRO",
                icon = Icons.Filled.Bolt,
                contentDesc = "Nitro Boost",
                baseColor = NitroViolet,
                pressed = controlInput.nitroPressed,
                width = 114.dp,
                height = 64.dp,
                testTag = "control_nitro_button",
                onPressedChange = { down ->
                    onControlChange { it.copy(nitroPressed = down) }
                }
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                TouchControlButton(
                    label = "BRAKE",
                    icon = Icons.Filled.StopCircle,
                    contentDesc = "Brake",
                    baseColor = CrimsonBrake,
                    pressed = controlInput.brakePressed,
                    width = 88.dp,
                    height = 84.dp,
                    testTag = "control_brake_button",
                    onPressedChange = { down ->
                        onControlChange { it.copy(brakePressed = down) }
                    }
                )
                TouchControlButton(
                    label = "GAS",
                    icon = Icons.Filled.Speed,
                    contentDesc = "Accelerator",
                    baseColor = EmeraldAccel,
                    pressed = controlInput.accelPressed,
                    width = 98.dp,
                    height = 94.dp,
                    testTag = "control_accel_button",
                    onPressedChange = { down ->
                        onControlChange { it.copy(accelPressed = down) }
                    }
                )
            }
        }

        // PAUSE MODAL
        if (telemetry.isPaused && !telemetry.isGameOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.75f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.width(340.dp),
                    shape = RoundedCornerShape(18.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("RACE PAUSED", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        Text(
                            text = "$distanceText  •  ${telemetry.coinsCollected} Coins",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextSecondary
                        )
                        Button(
                            onClick = { onPauseToggle(false) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldAccel, contentColor = VoidBlack)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("RESUME", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestartRace,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = NeonCyan)
                            Spacer(Modifier.width(6.dp))
                            Text("RESTART", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button"),
                            border = BorderStroke(1.dp, GlassBorder)
                        ) {
                            Text("MAIN MENU", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }

        // GAME OVER / REWARDS MODAL
        if (telemetry.isGameOver) {
            val distanceBonus = (telemetry.distanceMeters / 120f).toInt() * 5
            val totalEarned = telemetry.coinsCollected + distanceBonus
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VoidBlack.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.width(380.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = CarbonSurface,
                    border = BorderStroke(1.5.dp, RacingOrange.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("RACE FINISHED", style = MaterialTheme.typography.headlineMedium, color = RacingOrange)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            ResultMetric("DISTANCE", distanceText, NeonCyan)
                            ResultMetric("SCORE", "${telemetry.score}", TextPrimary)
                            ResultMetric("NEAR MISS", "${telemetry.nearMisses}", RacingOrange)
                        }
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = CarbonElevated
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("TOTAL COINS EARNED", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldCoin, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("+$totalEarned", style = MaterialTheme.typography.titleLarge, color = GoldCoin)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = onExitToMenu,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("gameover_menu_button"),
                                border = BorderStroke(1.dp, GlassBorder)
                            ) {
                                Text("MAIN MENU", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                            Button(
                                onClick = onRestartRace,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("gameover_retry_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("RACE AGAIN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
    }
}

@Composable
private fun HudActionIconButton(
    icon: ImageVector,
    contentDesc: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CarbonSurface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, GlassBorder)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SpeedometerCluster(
    speedKmh: Int,
    rpm: Float,
    gear: Int,
    isNitro: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = CarbonSurface.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, if (isNitro) NeonCyan.copy(alpha = 0.7f) else GlassBorder)
    ) {
        Box(
            modifier = Modifier
                .width(156.dp)
                .height(86.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val stroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                val arcSize = Size(size.width, size.height * 1.45f)
                drawArc(
                    color = CarbonElevated.copy(alpha = 0.7f),
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(0f, 4.dp.toPx()),
                    size = arcSize,
                    style = stroke
                )
                val activeColor = if (isNitro) NeonCyan else if (rpm > 0.85f) RacingOrange else EmeraldAccel
                drawArc(
                    color = activeColor,
                    startAngle = 185f,
                    sweepAngle = 170f * rpm.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(0f, 4.dp.toPx()),
                    size = arcSize,
                    style = stroke
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp)
            ) {
                Text(
                    text = "$speedKmh",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                    color = if (isNitro) NeonCyan else TextPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("KM/H", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextSecondary)
                    Text("G$gear", style = MaterialTheme.typography.labelSmall, color = RacingOrange)
                }
            }
        }
    }
}

/**
 * Multi-touch friendly, large, colorful, semi-transparent continuous-press racing pedal/paddle.
 */
@Composable
private fun TouchControlButton(
    label: String,
    icon: ImageVector,
    contentDesc: String,
    baseColor: Color,
    pressed: Boolean,
    width: Dp,
    height: Dp,
    testTag: String,
    onPressedChange: (Boolean) -> Unit
) {
    val bgAlpha = if (pressed) 0.58f else 0.26f
    val borderAlpha = if (pressed) 0.98f else 0.65f

    Surface(
        modifier = Modifier
            .size(width = width, height = height)
            .testTag(testTag)
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val anyDown = event.changes.any { it.pressed }
                        onPressedChange(anyDown)
                    }
                }
            },
        shape = RoundedCornerShape(20.dp),
        color = baseColor.copy(alpha = bgAlpha),
        border = BorderStroke(2.dp, baseColor.copy(alpha = borderAlpha))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (pressed) 0.24f else 0.10f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(34.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextPrimary
                )
            }
        }
    }
}
