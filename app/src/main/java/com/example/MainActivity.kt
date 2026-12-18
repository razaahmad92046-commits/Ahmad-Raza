package com.example

import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.engine.RacingViewport3D
import com.example.ui.AppScreen
import com.example.ui.RacingViewModel
import com.example.ui.screens.CarSelectionScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.RaceHudOverlay
import com.example.ui.screens.RaceSetupScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ApexVelocityTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RacingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force 360-degree sensor landscape orientation & immersive full-screen
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        configureImmersiveMode()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            ApexVelocityTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
                val controlInput by viewModel.controlInput.collectAsStateWithLifecycle()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Persistent full-screen 3D OpenGL ES 2.0 Viewport
                    RacingViewport3D(
                        renderer = viewModel.renderer,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Compose HUD & Menus layered seamlessly on top
                    when (uiState.currentScreen) {
                        AppScreen.MAIN_MENU -> MainMenuScreen(
                            uiState = uiState,
                            onPlayClick = { viewModel.navigateTo(AppScreen.RACE_SETUP) },
                            onPreviewClick = { viewModel.navigateTo(AppScreen.PREVIEW) },
                            onGarageClick = { viewModel.navigateTo(AppScreen.GARAGE) },
                            onCarSelectClick = { viewModel.navigateTo(AppScreen.CAR_SELECT) },
                            onSettingsClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                            onToggleShowroomTime = { viewModel.toggleShowroomTime() },
                            onExitClick = { finishAffinity() }
                        )

                        AppScreen.RACE_SETUP -> RaceSetupScreen(
                            uiState = uiState,
                            onUpdateOptions = { track, time, weather, diff, cam ->
                                viewModel.updateRaceConfig(track, time, weather, diff, cam)
                            },
                            onStartRace = { viewModel.startRace() },
                            onBack = { viewModel.navigateBackToMenu() }
                        )

                        AppScreen.CAR_SELECT -> CarSelectionScreen(
                            uiState = uiState,
                            onPreviewCar = { viewModel.setPreviewCar(it) },
                            onSelectOrUnlock = { viewModel.selectOrUnlockCar(it) },
                            onOpenGarage = { viewModel.navigateTo(AppScreen.GARAGE) },
                            onBack = { viewModel.navigateBackToMenu() }
                        )

                        AppScreen.GARAGE -> GarageScreen(
                            uiState = uiState,
                            onPaintChange = { carId, paintId -> viewModel.setCarPaint(carId, paintId) },
                            onRimChange = { carId, rim -> viewModel.setCarRim(carId, rim) },
                            onUpgradeStat = { carId, stat, cost -> viewModel.upgradeStat(carId, stat, cost) },
                            onRaceNow = { viewModel.navigateTo(AppScreen.RACE_SETUP) },
                            onBack = { viewModel.navigateBackToMenu() }
                        )

                        AppScreen.PREVIEW -> PreviewScreen(
                            uiState = uiState,
                            onOrbitDrag = { dx, dy -> viewModel.orbitPreview(dx, dy) },
                            onCycleCar = { delta -> viewModel.cyclePreviewCar(delta) },
                            onToggleTime = { viewModel.toggleShowroomTime() },
                            onToggleAutoRotate = { viewModel.togglePreviewAutoRotate() },
                            onRaceSetup = { viewModel.navigateTo(AppScreen.RACE_SETUP) },
                            onBack = { viewModel.navigateBackToMenu() }
                        )

                        AppScreen.SETTINGS -> SettingsScreen(
                            uiState = uiState,
                            onUpdateSettings = { music, sfx, sens, cam ->
                                viewModel.updateSettings(music, sfx, sens, cam)
                            },
                            onBack = { viewModel.navigateBackToMenu() }
                        )

                        AppScreen.RACING -> RaceHudOverlay(
                            telemetry = telemetry,
                            controlInput = controlInput,
                            onControlChange = { viewModel.updateControl(it) },
                            onToggleCamera = { viewModel.toggleCameraMode() },
                            onToggleTime = { viewModel.toggleLiveTimeOfDay() },
                            onCycleWeather = { viewModel.cycleLiveWeather() },
                            onPauseToggle = { viewModel.setPaused(it) },
                            onRestartRace = { viewModel.startRace() },
                            onExitToMenu = { viewModel.navigateBackToMenu() }
                        )
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            configureImmersiveMode()
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        configureImmersiveMode()
        viewModel.onAppResume()
    }

    private fun configureImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}
