package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RacingSoundEngine
import com.example.data.PlayerProfileEntity
import com.example.data.RacingDatabase
import com.example.data.RacingRepository
import com.example.engine.GameSoundEvent
import com.example.engine.RacingRenderer
import com.example.model.CameraMode
import com.example.model.CarCustomization
import com.example.model.ControlInput
import com.example.model.DifficultyLevel
import com.example.model.GameCatalog
import com.example.model.HudTelemetry
import com.example.model.RacingTrack
import com.example.model.RimFinish
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppScreen {
    MAIN_MENU,
    RACE_SETUP,
    CAR_SELECT,
    GARAGE,
    PREVIEW,
    SETTINGS,
    RACING
}

data class RacingUiState(
    val currentScreen: AppScreen = AppScreen.MAIN_MENU,
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val customizations: Map<String, CarCustomization> = emptyMap(),
    val previewCarId: String = GameCatalog.supercars.first().id,
    val showroomTimeOfDay: TimeOfDay = TimeOfDay.NIGHT,
    val previewAutoRotate: Boolean = true,
    val statusMessage: String? = null
)

class RacingViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = RacingRepository(
        RacingDatabase.getInstance(application).racingDao()
    )

    val soundEngine = RacingSoundEngine()

    private val _currentScreen = MutableStateFlow(AppScreen.MAIN_MENU)
    private val _previewCarId = MutableStateFlow(GameCatalog.supercars.first().id)
    private val _showroomTime = MutableStateFlow(TimeOfDay.NIGHT)
    private val _previewAutoRotate = MutableStateFlow(true)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _telemetry = MutableStateFlow(HudTelemetry())
    val telemetry: StateFlow<HudTelemetry> = _telemetry.asStateFlow()

    private val _controlInput = MutableStateFlow(ControlInput())
    val controlInput: StateFlow<ControlInput> = _controlInput.asStateFlow()

    private var raceRewardRecorded = false

    val uiState: StateFlow<RacingUiState> = combine(
        _currentScreen,
        repository.profileFlow,
        repository.carCustomizationsFlow,
        _previewCarId,
        _showroomTime,
        _previewAutoRotate,
        _statusMessage
    ) { arr ->
        val screen = arr[0] as AppScreen
        val profile = arr[1] as PlayerProfileEntity
        @Suppress("UNCHECKED_CAST")
        val cust = arr[2] as Map<String, CarCustomization>
        val previewId = arr[3] as String
        val showTime = arr[4] as TimeOfDay
        val autoRotate = arr[5] as Boolean
        val msg = arr[6] as String?
        RacingUiState(
            currentScreen = screen,
            profile = profile,
            customizations = cust,
            previewCarId = previewId,
            showroomTimeOfDay = showTime,
            previewAutoRotate = autoRotate,
            statusMessage = msg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = RacingUiState()
    )

    val renderer = RacingRenderer(
        onTelemetry = { tel ->
            _telemetry.value = tel
            if (tel.isGameOver && !raceRewardRecorded) {
                raceRewardRecorded = true
                viewModelScope.launch {
                    val distanceBonus = (tel.distanceMeters / 120f).toInt() * 5
                    val totalCoins = tel.coinsCollected + distanceBonus
                    repository.recordRaceResult(
                        coinsEarned = totalCoins,
                        distanceMeters = tel.distanceMeters,
                        score = tel.score
                    )
                }
            }
        },
        onSoundEvent = { ev ->
            soundEngine.triggerEvent(ev)
        },
        onAudioContinuous = { rpm, _, accel, brake, nitro, turnHard ->
            soundEngine.updateRaceAudio(
                racing = _currentScreen.value == AppScreen.RACING && !rendererIsPaused(),
                rpm = rpm,
                accel = accel,
                brake = brake,
                nitro = nitro,
                turnHard = turnHard
            )
        }
    )

    private fun rendererIsPaused(): Boolean = renderer.sim.isPaused || renderer.sim.isGameOver

    init {
        soundEngine.start()
        viewModelScope.launch {
            repository.ensureInitialized()
            uiState.collect { state ->
                soundEngine.musicVolume = state.profile.musicVolume
                soundEngine.sfxVolume = state.profile.sfxVolume

                val showId = if (
                    state.currentScreen == AppScreen.CAR_SELECT ||
                    state.currentScreen == AppScreen.GARAGE ||
                    state.currentScreen == AppScreen.PREVIEW
                ) {
                    state.previewCarId
                } else {
                    state.profile.selectedCarId
                }
                renderer.showroomCar = GameCatalog.getCarById(showId)
                renderer.showroomCustomization = state.customizations[showId]
                renderer.showroomTimeOfDay = state.showroomTimeOfDay
                renderer.showroomAutoRotate = if (state.currentScreen == AppScreen.PREVIEW) {
                    state.previewAutoRotate
                } else {
                    true
                }
                renderer.isRacingMode = (state.currentScreen == AppScreen.RACING)
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        soundEngine.playUiClick()
        _statusMessage.value = null
        if (screen == AppScreen.CAR_SELECT || screen == AppScreen.GARAGE || screen == AppScreen.PREVIEW) {
            _previewCarId.value = uiState.value.profile.selectedCarId
        }
        if (screen == AppScreen.PREVIEW) {
            renderer.showroomElevationY = 1.85f
        }
        _currentScreen.value = screen
    }

    fun navigateBackToMenu() {
        soundEngine.playUiClick()
        renderer.sim.isPaused = false
        renderer.showroomAutoRotate = true
        renderer.showroomElevationY = 1.95f
        _controlInput.value = ControlInput()
        renderer.inputRef.set(ControlInput())
        _currentScreen.value = AppScreen.MAIN_MENU
    }

    fun cyclePreviewCar(delta: Int) {
        soundEngine.playUiClick()
        val cars = GameCatalog.supercars
        val idx = cars.indexOfFirst { it.id == _previewCarId.value }.coerceAtLeast(0)
        val next = (idx + delta + cars.size) % cars.size
        _previewCarId.value = cars[next].id
    }

    fun orbitPreview(deltaX: Float, deltaY: Float) {
        if (_previewAutoRotate.value) {
            _previewAutoRotate.value = false
        }
        renderer.showroomOrbitDeg = (renderer.showroomOrbitDeg - deltaX * 0.35f) % 360f
        renderer.showroomElevationY = (renderer.showroomElevationY + deltaY * 0.01f).coerceIn(0.85f, 4.0f)
    }

    fun togglePreviewAutoRotate() {
        soundEngine.playUiClick()
        _previewAutoRotate.value = !_previewAutoRotate.value
    }

    fun setPreviewCar(carId: String) {
        soundEngine.playUiClick()
        _previewCarId.value = carId
        _statusMessage.value = null
    }

    fun toggleShowroomTime() {
        soundEngine.playUiClick()
        _showroomTime.value = if (_showroomTime.value == TimeOfDay.DAY) TimeOfDay.NIGHT else TimeOfDay.DAY
    }

    fun selectOrUnlockCar(carId: String) {
        soundEngine.playUiClick()
        val state = uiState.value
        val car = GameCatalog.getCarById(carId)
        val cust = state.customizations[carId]
        viewModelScope.launch {
            if (cust?.isUnlocked == true || car.priceCoins == 0) {
                repository.selectCar(carId)
                _statusMessage.value = "${car.brand} ${car.name} selected!"
            } else {
                val ok = repository.purchaseCar(carId, car.priceCoins)
                if (ok) {
                    soundEngine.triggerEvent(GameSoundEvent.COIN)
                    _statusMessage.value = "Unlocked ${car.brand} ${car.name}!"
                } else {
                    _statusMessage.value = "Need ${car.priceCoins - state.profile.coins} more coins!"
                }
            }
        }
    }

    fun setCarPaint(carId: String, paintId: String) {
        soundEngine.playUiClick()
        viewModelScope.launch {
            repository.updateCarPaint(carId, paintId)
        }
    }

    fun setCarRim(carId: String, rimFinish: RimFinish) {
        soundEngine.playUiClick()
        viewModelScope.launch {
            repository.updateCarRim(carId, rimFinish)
        }
    }

    fun upgradeStat(carId: String, stat: String, cost: Int) {
        soundEngine.playUiClick()
        viewModelScope.launch {
            val ok = repository.upgradeCarStat(carId, stat, cost)
            if (ok) {
                soundEngine.triggerEvent(GameSoundEvent.NITRO_PICKUP)
                _statusMessage.value = "Upgraded $stat!"
            } else {
                _statusMessage.value = "Insufficient coins or maxed out"
            }
        }
    }

    fun updateRaceConfig(
        track: RacingTrack? = null,
        timeOfDay: TimeOfDay? = null,
        weather: WeatherType? = null,
        difficulty: DifficultyLevel? = null,
        cameraMode: CameraMode? = null
    ) {
        soundEngine.playUiClick()
        viewModelScope.launch {
            repository.updateRaceOptions(track, timeOfDay, weather, difficulty, cameraMode)
        }
    }

    fun updateSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        steeringSensitivity: Float? = null,
        defaultCamera: CameraMode? = null
    ) {
        viewModelScope.launch {
            repository.updateSettings(musicVolume, sfxVolume, steeringSensitivity, defaultCamera)
        }
    }

    fun startRace() {
        soundEngine.playUiClick()
        val state = uiState.value
        val profile = state.profile
        val car = GameCatalog.getCarById(profile.selectedCarId)
        val cust = state.customizations[car.id]
        val track = RacingTrack.entries.getOrElse(profile.selectedTrackOrdinal) { RacingTrack.CITY_HIGHWAY }
        val time = TimeOfDay.entries.getOrElse(profile.selectedTimeOrdinal) { TimeOfDay.DAY }
        val weather = WeatherType.entries.getOrElse(profile.selectedWeatherOrdinal) { WeatherType.CLEAR }
        val diff = DifficultyLevel.entries.getOrElse(profile.selectedDifficultyOrdinal) { DifficultyLevel.PRO }
        val cam = CameraMode.entries.getOrElse(profile.defaultCameraOrdinal) { CameraMode.THIRD_PERSON }

        raceRewardRecorded = false
        _controlInput.value = ControlInput()
        renderer.inputRef.set(ControlInput())
        renderer.sim.startNewRace(
            car = car,
            customization = cust,
            track = track,
            timeOfDay = time,
            weather = weather,
            difficulty = diff,
            cameraMode = cam,
            steeringSensitivity = profile.steeringSensitivity
        )
        _telemetry.value = renderer.sim.getTelemetry()
        _currentScreen.value = AppScreen.RACING
    }

    fun updateControl(transform: (ControlInput) -> ControlInput) {
        val next = transform(_controlInput.value)
        _controlInput.value = next
        renderer.inputRef.set(next)
    }

    fun toggleCameraMode() {
        soundEngine.playUiClick()
        val next = if (renderer.sim.cameraMode == CameraMode.THIRD_PERSON) {
            CameraMode.FIRST_PERSON
        } else {
            CameraMode.THIRD_PERSON
        }
        renderer.sim.cameraMode = next
    }

    fun toggleLiveTimeOfDay() {
        soundEngine.playUiClick()
        renderer.sim.timeOfDay = if (renderer.sim.timeOfDay == TimeOfDay.DAY) TimeOfDay.NIGHT else TimeOfDay.DAY
    }

    fun cycleLiveWeather() {
        soundEngine.playUiClick()
        val entries = WeatherType.entries
        renderer.sim.weather = entries[(renderer.sim.weather.ordinal + 1) % entries.size]
    }

    fun setPaused(paused: Boolean) {
        soundEngine.playUiClick()
        renderer.sim.isPaused = paused
        _telemetry.value = renderer.sim.getTelemetry()
    }

    fun onAppPause() {
        soundEngine.pause()
        if (_currentScreen.value == AppScreen.RACING && !renderer.sim.isGameOver) {
            renderer.sim.isPaused = true
            _telemetry.value = renderer.sim.getTelemetry()
        }
    }

    fun onAppResume() {
        soundEngine.resume()
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}
