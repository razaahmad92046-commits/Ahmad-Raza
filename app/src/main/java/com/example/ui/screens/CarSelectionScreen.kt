package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.ui.RacingUiState
import com.example.ui.theme.CarbonElevated
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.EmeraldAccel
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RacingOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun CarSelectionScreen(
    uiState: RacingUiState,
    onPreviewCar: (String) -> Unit,
    onSelectOrUnlock: (String) -> Unit,
    onOpenGarage: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val previewCar = GameCatalog.getCarById(uiState.previewCarId)
    val cust = uiState.customizations[previewCar.id]
    val isUnlocked = cust?.isUnlocked == true || previewCar.priceCoins == 0
    val isSelected = uiState.profile.selectedCarId == previewCar.id

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(VoidBlack.copy(alpha = 0.85f), Color.Transparent, VoidBlack.copy(alpha = 0.78f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Left scrollable list of 10 supercars
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(280.dp)
                .fillMaxHeight()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("cars_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Text("SUPERCARS (10)", style = MaterialTheme.typography.headlineMedium.copy(fontSize = 19.sp), color = TextPrimary)
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(GameCatalog.supercars, key = { it.id }) { car ->
                    val cUnlocked = uiState.customizations[car.id]?.isUnlocked == true || car.priceCoins == 0
                    val cSelected = uiState.profile.selectedCarId == car.id
                    val isPreview = uiState.previewCarId == car.id

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPreviewCar(car.id) }
                            .testTag("car_item_${car.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPreview) NeonCyan.copy(alpha = 0.2f) else CarbonSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, if (isPreview) NeonCyan else GlassBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(car.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                                Text(car.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            if (cSelected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = EmeraldAccel, modifier = Modifier.size(20.dp))
                            } else if (!cUnlocked) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = GoldCoin, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text("${car.priceCoins}", style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top-right Coins badge
        Box(modifier = Modifier.align(Alignment.TopEnd)) {
            StatBadge(
                icon = { Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = GoldCoin, modifier = Modifier.size(18.dp)) },
                label = "COINS",
                value = "${uiState.profile.coins}"
            )
        }

        // Right Specs & Action Card
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .width(290.dp),
            shape = RoundedCornerShape(16.dp),
            color = CarbonSurface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(previewCar.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                Text(previewCar.name, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp), color = TextPrimary)
                Text(previewCar.tagline, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                StatProgressRow("TOP SPEED", "${previewCar.baseTopSpeedKmh} KM/H", previewCar.baseTopSpeedKmh / 450f, RacingOrange)
                StatProgressRow("ACCEL", "${previewCar.baseAcceleration.toInt()}", previewCar.baseAcceleration / 100f, NeonCyan)
                StatProgressRow("HANDLING", "${previewCar.baseHandling.toInt()}", previewCar.baseHandling / 100f, EmeraldAccel)
                StatProgressRow("NITRO", "${previewCar.baseNitro.toInt()}", previewCar.baseNitro / 100f, GoldCoin)

                uiState.statusMessage?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = GoldCoin)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { onSelectOrUnlock(previewCar.id) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("car_action_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                isSelected -> EmeraldAccel
                                isUnlocked -> NeonCyan
                                else -> RacingOrange
                            },
                            contentColor = VoidBlack
                        )
                    ) {
                        Text(
                            text = when {
                                isSelected -> "SELECTED"
                                isUnlocked -> "SELECT CAR"
                                else -> "UNLOCK ${previewCar.priceCoins}"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (isUnlocked) {
                        OutlinedButton(
                            onClick = {
                                if (!isSelected) onSelectOrUnlock(previewCar.id)
                                onOpenGarage()
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("car_to_garage_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, NeonCyan)
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = "Customize in Garage", tint = NeonCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatProgressRow(
    label: String,
    valueText: String,
    progress: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = CarbonElevated
        )
    }
}
