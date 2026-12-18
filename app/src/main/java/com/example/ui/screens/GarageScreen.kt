package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GameCatalog
import com.example.model.RimFinish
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageScreen(
    uiState: RacingUiState,
    onPaintChange: (carId: String, paintId: String) -> Unit,
    onRimChange: (carId: String, rim: RimFinish) -> Unit,
    onUpgradeStat: (carId: String, stat: String, cost: Int) -> Unit,
    onRaceNow: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val car = GameCatalog.getCarById(uiState.previewCarId)
    val cust = uiState.customizations[car.id]
    val activePaintId = cust?.paintId ?: car.defaultPaintId
    val activeRim = cust?.rimFinish ?: RimFinish.CHROME
    val engineLv = cust?.engineLevel ?: 1
    val handlingLv = cust?.handlingLevel ?: 1
    val nitroLv = cust?.nitroLevel ?: 1

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    listOf(VoidBlack.copy(alpha = 0.88f), Color.Transparent, VoidBlack.copy(alpha = 0.65f))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        // Left customization panel
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(340.dp)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Column {
                    Text("GARAGE CUSTOMIZATION", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                    Text("${car.brand} ${car.name}", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                }
            }

            // Paint Swatches
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val paintName = GameCatalog.getPaintById(activePaintId).name
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("BODY PAINT", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                        Text(paintName, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameCatalog.paintColors.forEach { paint ->
                            val selected = paint.id == activePaintId
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable { onPaintChange(car.id, paint.id) }
                                    .testTag("paint_${paint.id}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = Color(paint.hex),
                                    border = BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) NeonCyan else GlassBorder
                                    )
                                ) {
                                    if (selected) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = paint.name,
                                                tint = if (paint.id == "pearl_white" || paint.id == "giallo_orion") VoidBlack else TextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Rim Finish
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ALLOY RIM FINISH", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        RimFinish.entries.forEach { rim ->
                            val selected = rim == activeRim
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clickable { onRimChange(car.id, rim) }
                                    .testTag("rim_${rim.name.lowercase()}"),
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) NeonCyan.copy(alpha = 0.2f) else CarbonElevated,
                                border = BorderStroke(1.dp, if (selected) NeonCyan else GlassBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(rim.colorHex))
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = rim.displayName.substringAfter(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Performance Upgrades
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CarbonSurface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, GlassBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("TUNING UPGRADES", style = MaterialTheme.typography.labelLarge, color = NeonCyan)
                    UpgradeRow("ENGINE POWER", engineLv, "engine", uiState.profile.coins) { cost ->
                        onUpgradeStat(car.id, "engine", cost)
                    }
                    UpgradeRow("SUSPENSION", handlingLv, "handling", uiState.profile.coins) { cost ->
                        onUpgradeStat(car.id, "handling", cost)
                    }
                    UpgradeRow("NITRO TURBO", nitroLv, "nitro", uiState.profile.coins) { cost ->
                        onUpgradeStat(car.id, "nitro", cost)
                    }
                }
            }
        }

        // Top-right Coins + Play shortcut
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatBadge(
                icon = { Icon(Icons.Filled.MonetizationOn, contentDescription = "Coins", tint = GoldCoin, modifier = Modifier.size(18.dp)) },
                label = "COINS",
                value = "${uiState.profile.coins}"
            )
            Button(
                onClick = onRaceNow,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("garage_race_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RacingOrange, contentColor = TextPrimary)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("RACE", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun UpgradeRow(
    label: String,
    level: Int,
    tag: String,
    coins: Int,
    onUpgrade: (Int) -> Unit
) {
    val cost = level * 450
    val isMax = level >= 5
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
                for (i in 1..5) {
                    Box(
                        modifier = Modifier
                            .width(22.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (i <= level) NeonCyan else CarbonElevated)
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = { onUpgrade(cost) },
            enabled = !isMax && coins >= cost,
            modifier = Modifier
                .height(48.dp)
                .testTag("upgrade_${tag}_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = RacingOrange,
                contentColor = TextPrimary,
                disabledContainerColor = CarbonElevated,
                disabledContentColor = TextSecondary
            )
        ) {
            Text(
                text = if (isMax) "MAX" else "+LV ($cost)",
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}
