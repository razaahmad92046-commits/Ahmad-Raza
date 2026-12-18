package com.example.engine

import com.example.model.CameraMode
import com.example.model.CarCustomization
import com.example.model.ControlInput
import com.example.model.DifficultyLevel
import com.example.model.GameCatalog
import com.example.model.HudTelemetry
import com.example.model.RacingTrack
import com.example.model.Supercar
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class TrafficType(val halfWidth: Float, val halfLength: Float) {
    SEDAN(0.92f, 2.10f),
    SUV(0.98f, 2.20f),
    TRUCK(1.12f, 2.65f),
    COUPE(0.92f, 2.08f)
}

data class TrafficEntity(
    val id: Int,
    var laneIndex: Int,
    var x: Float,
    var z: Float,
    var speedMps: Float,
    val isOncoming: Boolean,
    val type: TrafficType,
    val colorIndex: Int,
    var nearMissed: Boolean = false
)

enum class PickupType {
    COIN,
    NITRO,
    BARRIER
}

data class WorldPickup(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    val type: PickupType,
    var collected: Boolean = false
)

enum class GameSoundEvent {
    COIN,
    NITRO_PICKUP,
    NEAR_MISS,
    CRASH
}

class RacingWorldSimulation {
    val laneCenters = floatArrayOf(-4.8f, -1.6f, 1.6f, 4.8f)

    // Race configuration
    var activeCar: Supercar = GameCatalog.supercars.first()
    var activeCustomization: CarCustomization? = null
    var track: RacingTrack = RacingTrack.CITY_HIGHWAY
    var timeOfDay: TimeOfDay = TimeOfDay.DAY
    var weather: WeatherType = WeatherType.CLEAR
    var difficulty: DifficultyLevel = DifficultyLevel.PRO
    var cameraMode: CameraMode = CameraMode.THIRD_PERSON
    var steeringSensitivity: Float = 1.0f

    // Player physics state
    var playerX: Float = 1.6f
    var playerZ: Float = 0f
    var speedMps: Float = 18f
    var steerAngle: Float = 0f
    var bodyRollDeg: Float = 0f
    var bodyPitchDeg: Float = 0f
    var wheelSpinDeg: Float = 0f
    var invulnTimer: Float = 0f
    var cameraShake: Float = 0f

    // Gameplay counters
    var distanceMeters: Float = 0f
    var score: Int = 0
    var coinsCollected: Int = 0
    var nearMisses: Int = 0
    var comboMultiplier: Int = 1
    var comboTimer: Float = 0f
    var nitroAmount: Float = 1.0f
    var shieldHealth: Int = 3
    var isNitroActive: Boolean = false
    var isBraking: Boolean = false
    var isPaused: Boolean = false
    var isGameOver: Boolean = false

    // Popup banner
    var nearMissPopup: String? = null
    var nearMissPopupTimer: Float = 0f

    // Curve state
    var curvePhase: Float = 0f
    var curveStrength: Float = 0.00045f

    // World entities
    val trafficList = ArrayList<TrafficEntity>(24)
    val pickupList = ArrayList<WorldPickup>(48)

    private var nextEntityId = 1
    private var nextTrafficSpawnZ = -70f
    private var nextPickupSpawnZ = -45f
    private val rng = Random(System.currentTimeMillis())

    fun startNewRace(
        car: Supercar,
        customization: CarCustomization?,
        track: RacingTrack,
        timeOfDay: TimeOfDay,
        weather: WeatherType,
        difficulty: DifficultyLevel,
        cameraMode: CameraMode,
        steeringSensitivity: Float
    ) {
        this.activeCar = car
        this.activeCustomization = customization
        this.track = track
        this.timeOfDay = timeOfDay
        this.weather = weather
        this.difficulty = difficulty
        this.cameraMode = cameraMode
        this.steeringSensitivity = steeringSensitivity

        playerX = 1.6f
        playerZ = 0f
        speedMps = 22f
        steerAngle = 0f
        bodyRollDeg = 0f
        bodyPitchDeg = 0f
        wheelSpinDeg = 0f
        invulnTimer = 0f
        cameraShake = 0f

        distanceMeters = 0f
        score = 0
        coinsCollected = 0
        nearMisses = 0
        comboMultiplier = 1
        comboTimer = 0f
        nitroAmount = 1.0f
        shieldHealth = 3
        isNitroActive = false
        isBraking = false
        isPaused = false
        isGameOver = false
        nearMissPopup = null
        nearMissPopupTimer = 0f

        trafficList.clear()
        pickupList.clear()
        nextTrafficSpawnZ = -75f
        nextPickupSpawnZ = -45f

        // Pre-populate initial stretch
        while (nextTrafficSpawnZ > -260f) {
            spawnTrafficWave(nextTrafficSpawnZ)
            nextTrafficSpawnZ -= rng.nextInt(38, 62).toFloat() / difficulty.trafficDensity
        }
        while (nextPickupSpawnZ > -240f) {
            spawnPickupLine(nextPickupSpawnZ)
            nextPickupSpawnZ -= rng.nextInt(45, 75).toFloat()
        }
    }

    fun step(
        dt: Float,
        input: ControlInput,
        onEvent: (GameSoundEvent) -> Unit
    ) {
        if (isPaused || isGameOver) return

        val clampedDt = dt.coerceIn(0.001f, 0.05f)

        // Car upgraded stats
        val engBonus = ((activeCustomization?.engineLevel ?: 1) - 1) * 0.055f
        val handBonus = ((activeCustomization?.handlingLevel ?: 1) - 1) * 0.07f
        val nitroBonus = ((activeCustomization?.nitroLevel ?: 1) - 1) * 0.08f

        val maxSpeedMps = (activeCar.baseTopSpeedKmh / 3.6f) * (1f + engBonus)
        val accelRate = (16f + activeCar.baseAcceleration * 0.24f) * (1f + engBonus)
        val handlingSpeed = (7.2f + activeCar.baseHandling * 0.075f) * (1f + handBonus) * steeringSensitivity

        // Nitro logic
        isNitroActive = input.nitroPressed && nitroAmount > 0.02f && !input.brakePressed
        val targetMaxSpeed = if (isNitroActive) maxSpeedMps * 1.32f else maxSpeedMps
        if (isNitroActive) {
            val drainRate = 0.24f / (1f + nitroBonus)
            nitroAmount = (nitroAmount - drainRate * clampedDt).coerceAtLeast(0f)
        } else {
            val regenRate = 0.032f * (1f + nitroBonus * 0.5f)
            nitroAmount = (nitroAmount + regenRate * clampedDt).coerceAtMost(1f)
        }

        // Longitudinal speed physics
        isBraking = input.brakePressed
        val forwardDrive = input.accelPressed || isNitroActive
        if (input.brakePressed) {
            speedMps -= 54f * clampedDt
            bodyPitchDeg = Math3D.lerp(bodyPitchDeg, -3.2f, clampedDt * 10f)
        } else if (isNitroActive) {
            speedMps += accelRate * 2.15f * clampedDt
            bodyPitchDeg = Math3D.lerp(bodyPitchDeg, 3.0f, clampedDt * 8f)
        } else if (input.accelPressed) {
            val speedRatio = (speedMps / targetMaxSpeed).coerceIn(0f, 1f)
            val torqueCurve = 1.0f - 0.55f * speedRatio
            speedMps += accelRate * torqueCurve * clampedDt
            bodyPitchDeg = Math3D.lerp(bodyPitchDeg, 1.5f, clampedDt * 6f)
        } else {
            // Smooth rolling resistance + minimum coast speed of 55 km/h so endless race keeps flowing
            val minCoast = 15.5f
            if (speedMps > minCoast) {
                speedMps -= 7.5f * clampedDt
            } else {
                speedMps = Math3D.lerp(speedMps, minCoast, clampedDt * 2f)
            }
            bodyPitchDeg = Math3D.lerp(bodyPitchDeg, 0f, clampedDt * 6f)
        }
        speedMps = speedMps.coerceIn(11f, targetMaxSpeed)

        // Steering physics
        val steerInput = (if (input.rightPressed) 1f else 0f) - (if (input.leftPressed) 1f else 0f)
        steerAngle = Math3D.lerp(steerAngle, steerInput, clampedDt * 11f)
        val speedFactor = Math3D.clamp(speedMps / 35f, 0.55f, 1.25f)
        playerX += steerAngle * handlingSpeed * speedFactor * clampedDt

        // Keep car inside highway guardrails (-6.45 .. +6.45)
        if (playerX < -6.35f) {
            playerX = -6.35f
            steerAngle = 0f
            speedMps *= 0.992f
        } else if (playerX > 6.35f) {
            playerX = 6.35f
            steerAngle = 0f
            speedMps *= 0.992f
        }

        bodyRollDeg = Math3D.lerp(bodyRollDeg, -steerAngle * 5.2f, clampedDt * 10f)
        wheelSpinDeg = (wheelSpinDeg + speedMps * clampedDt * 115f) % 360f

        // Advance world along -Z
        val dz = speedMps * clampedDt
        playerZ -= dz
        distanceMeters += dz
        curvePhase += dz * 0.008f
        curveStrength = 0.00038f + 0.00028f * sin(distanceMeters * 0.0025f)

        // Score accumulates with speed & combo
        score += (dz * (1.2f + (speedMps / 25f)) * comboMultiplier).toInt().coerceAtLeast(1)

        if (invulnTimer > 0f) invulnTimer = (invulnTimer - clampedDt).coerceAtLeast(0f)
        if (cameraShake > 0f) cameraShake = (cameraShake - clampedDt * 2.5f).coerceAtLeast(0f)
        if (nearMissPopupTimer > 0f) {
            nearMissPopupTimer -= clampedDt
            if (nearMissPopupTimer <= 0f) nearMissPopup = null
        }
        if (comboTimer > 0f) {
            comboTimer -= clampedDt
            if (comboTimer <= 0f) comboMultiplier = 1
        }

        // Update Traffic
        val trafficIter = trafficList.iterator()
        while (trafficIter.hasNext()) {
            val t = trafficIter.next()
            if (t.isOncoming) {
                t.z += t.speedMps * clampedDt // moves toward +Z (toward player)
            } else {
                t.z -= t.speedMps * clampedDt // moves toward -Z (same direction as player)
            }

            // Despawn well behind player
            if (t.z > playerZ + 28f) {
                trafficIter.remove()
                continue
            }

            // Collision & Near-Miss check
            val dx = abs(playerX - t.x)
            val distZ = abs(playerZ - t.z)
            val hitHalfW = 0.94f + t.type.halfWidth - 0.16f
            val hitHalfL = 2.08f + t.type.halfLength - 0.20f

            if (dx < hitHalfW && distZ < hitHalfL) {
                if (invulnTimer <= 0f) {
                    handleCollision(onEvent)
                }
                // Push traffic safely out of collision path
                t.z = playerZ + 18f
            } else if (!t.nearMissed && distZ < hitHalfL + 1.4f && dx < hitHalfW + 1.35f && speedMps > 26f) {
                t.nearMissed = true
                nearMisses += 1
                comboMultiplier = (comboMultiplier + 1).coerceAtMost(8)
                comboTimer = 4.5f
                val bonusCoins = (15 * difficulty.coinMultiplier).toInt()
                coinsCollected += bonusCoins
                score += 250 * comboMultiplier
                nitroAmount = (nitroAmount + 0.18f).coerceAtMost(1f)
                nearMissPopup = "NEAR MISS x$comboMultiplier  +$bonusCoins COINS"
                nearMissPopupTimer = 1.6f
                onEvent(GameSoundEvent.NEAR_MISS)
            }
        }

        // Update Pickups & Obstacles
        val pickIter = pickupList.iterator()
        while (pickIter.hasNext()) {
            val p = pickIter.next()
            if (p.z > playerZ + 22f || p.collected) {
                pickIter.remove()
                continue
            }
            val dx = abs(playerX - p.x)
            val distZ = abs(playerZ - p.z)
            when (p.type) {
                PickupType.COIN -> {
                    if (dx < 1.55f && distZ < 2.2f) {
                        p.collected = true
                        val cVal = (10 * difficulty.coinMultiplier).toInt()
                        coinsCollected += cVal
                        score += 100 * comboMultiplier
                        onEvent(GameSoundEvent.COIN)
                    }
                }
                PickupType.NITRO -> {
                    if (dx < 1.55f && distZ < 2.2f) {
                        p.collected = true
                        nitroAmount = (nitroAmount + 0.42f).coerceAtMost(1f)
                        score += 150
                        nearMissPopup = "NITRO REFILLED"
                        nearMissPopupTimer = 1.2f
                        onEvent(GameSoundEvent.NITRO_PICKUP)
                    }
                }
                PickupType.BARRIER -> {
                    if (dx < 1.85f && distZ < 2.0f) {
                        p.collected = true
                        if (invulnTimer <= 0f) {
                            handleCollision(onEvent)
                        }
                    }
                }
            }
        }

        // Spawn ahead
        val spawnHorizonZ = playerZ - 260f
        while (nextTrafficSpawnZ > spawnHorizonZ) {
            spawnTrafficWave(nextTrafficSpawnZ)
            val gap = rng.nextInt(36, 58).toFloat() / difficulty.trafficDensity
            nextTrafficSpawnZ -= gap.coerceAtLeast(24f)
        }
        while (nextPickupSpawnZ > spawnHorizonZ) {
            spawnPickupLine(nextPickupSpawnZ)
            nextPickupSpawnZ -= rng.nextInt(42, 68).toFloat()
        }
    }

    private fun handleCollision(onEvent: (GameSoundEvent) -> Unit) {
        shieldHealth -= 1
        invulnTimer = 1.8f
        cameraShake = 1.0f
        comboMultiplier = 1
        speedMps = (speedMps * 0.45f).coerceAtLeast(16f)
        onEvent(GameSoundEvent.CRASH)
        if (shieldHealth <= 0) {
            shieldHealth = 0
            isGameOver = true
        }
    }

    private fun spawnTrafficWave(zPos: Float) {
        // Always leave at least 1-2 open lanes so player always has a clean line
        val maxInWave = if (difficulty == DifficultyLevel.APEX_LEGEND) 2 else if (rng.nextFloat() < 0.45f) 2 else 1
        val chosenLanes = (0..3).shuffled(rng).take(maxInWave)
        for (lane in chosenLanes) {
            val isOncoming = when (difficulty) {
                DifficultyLevel.ROOKIE -> false
                DifficultyLevel.PRO -> lane == 0
                DifficultyLevel.APEX_LEGEND -> lane <= 1
            }
            val type = TrafficType.entries[rng.nextInt(TrafficType.entries.size)]
            val baseSpeed = when (type) {
                TrafficType.TRUCK -> rng.nextInt(15, 20).toFloat()
                TrafficType.SUV -> rng.nextInt(19, 25).toFloat()
                TrafficType.SEDAN -> rng.nextInt(21, 28).toFloat()
                TrafficType.COUPE -> rng.nextInt(25, 34).toFloat()
            } * difficulty.trafficSpeedMultiplier

            trafficList.add(
                TrafficEntity(
                    id = nextEntityId++,
                    laneIndex = lane,
                    x = laneCenters[lane],
                    z = zPos + rng.nextFloat() * 8f - 4f,
                    speedMps = baseSpeed,
                    isOncoming = isOncoming,
                    type = type,
                    colorIndex = rng.nextInt(6)
                )
            )
        }

        // Occasional roadblock barrier on shoulder/outer lane in Pro & Apex Legend
        if (difficulty != DifficultyLevel.ROOKIE && rng.nextFloat() < 0.24f) {
            val openLanes = (0..3).filter { it !in chosenLanes }
            if (openLanes.size >= 2) {
                val bLane = openLanes.first()
                pickupList.add(
                    WorldPickup(
                        id = nextEntityId++,
                        x = laneCenters[bLane],
                        y = 0f,
                        z = zPos - 14f,
                        type = PickupType.BARRIER
                    )
                )
            }
        }
    }

    private fun spawnPickupLine(zPos: Float) {
        val lane = rng.nextInt(4)
        val laneX = laneCenters[lane]
        if (rng.nextFloat() < 0.25f) {
            pickupList.add(WorldPickup(nextEntityId++, laneX, 0.75f, zPos, PickupType.NITRO))
        } else {
            val count = rng.nextInt(3, 6)
            for (i in 0 until count) {
                pickupList.add(
                    WorldPickup(
                        id = nextEntityId++,
                        x = laneX,
                        y = 0.75f,
                        z = zPos - i * 4.5f,
                        type = PickupType.COIN
                    )
                )
            }
        }
    }

    fun getTelemetry(): HudTelemetry {
        val kmh = (speedMps * 3.6f).toInt()
        val gearThresholds = intArrayOf(0, 65, 125, 185, 250, 320, 480)
        var gear = 1
        for (g in 1..6) {
            if (kmh >= gearThresholds[g - 1]) gear = g
        }
        val low = gearThresholds[gear - 1].toFloat()
        val high = gearThresholds[gear].toFloat()
        val rpm = (0.22f + 0.76f * ((kmh - low) / (high - low).coerceAtLeast(1f))).coerceIn(0.18f, 0.99f)

        return HudTelemetry(
            speedKmh = kmh,
            rpmNormalized = rpm,
            gear = gear,
            distanceMeters = distanceMeters,
            score = score,
            coinsCollected = coinsCollected,
            nearMisses = nearMisses,
            comboMultiplier = comboMultiplier,
            nitroAmount = nitroAmount,
            shieldHealth = shieldHealth,
            maxShieldHealth = 3,
            isNitroActive = isNitroActive,
            nearMissPopupText = nearMissPopup,
            isPaused = isPaused,
            isGameOver = isGameOver
        )
    }
}
