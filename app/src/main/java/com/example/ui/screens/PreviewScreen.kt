package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.TimeOfDay
import com.example.ui.RacingUiState
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun PreviewScreen(
    uiState: RacingUiState,
    onOrbitDrag: (deltaX: Float, deltaY: Float) -> Unit,
    onCycleCar: (Int) -> Unit,
    onToggleTime: () -> Unit,
    onToggleAutoRotate: () -> Unit,
    onRaceSetup: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val car = GameCatalog.getCarById(uiState.previewCarId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onOrbitDrag(dragAmount.x, dragAmount.y)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top minimal floating bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(end = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("preview_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Column {
                        Text(
                            text = "360° LIVE PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan
                        )
                        Text(
                            text = "Drag anywhere to rotate camera",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, if (uiState.previewAutoRotate) NeonCyan else GlassBorder)
                ) {
                    IconButton(
                        onClick = onToggleAutoRotate,
                        modifier = Modifier.testTag("preview_autorotate_button")
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Toggle Auto Rotate",
                            tint = if (uiState.previewAutoRotate) NeonCyan else TextSecondary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CarbonSurface.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, GlassBorder)
                ) {
                    IconButton(
                        onClick = onToggleTime,
                        modifier = Modifier.testTag("preview_time_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.showroomTimeOfDay == TimeOfDay.DAY) {
                                Icons.Filled.LightMode
                            } else {
                                Icons.Filled.DarkMode
                            },
                            contentDescription = "Toggle Day or Night",
                            tint = if (uiState.showroomTimeOfDay == TimeOfDay.DAY) GoldCoin else NeonCyan
                        )
                    }
                }
            }
        }

        // Bottom minimal switcher & launch bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CarbonSurface.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { onCycleCar(-1) },
                        modifier = Modifier.testTag("preview_prev_car_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Car", tint = NeonCyan)
                    }
                    Column(modifier = Modifier.width(190.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(car.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                        Text(car.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1)
                        Text("${car.baseTopSpeedKmh} KM/H", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    IconButton(
                        onClick = { onCycleCar(1) },
                        modifier = Modifier.testTag("preview_next_car_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Car", tint = NeonCyan)
                    }
                }
            }

            Button(
                onClick = onRaceSetup,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("preview_race_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("PLAY", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
