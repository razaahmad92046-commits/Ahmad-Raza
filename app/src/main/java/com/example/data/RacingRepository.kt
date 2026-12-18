package com.example.data

import com.example.model.CameraMode
import com.example.model.CarCustomization
import com.example.model.DifficultyLevel
import com.example.model.GameCatalog
import com.example.model.RacingTrack
import com.example.model.RimFinish
import com.example.model.TimeOfDay
import com.example.model.WeatherType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RacingRepository(private val dao: RacingDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map {
        it ?: PlayerProfileEntity()
    }

    val carCustomizationsFlow: Flow<Map<String, CarCustomization>> =
        dao.observeAllCars().map { list ->
            val map = mutableMapOf<String, CarCustomization>()
            for (car in GameCatalog.supercars) {
                val entity = list.find { it.carId == car.id }
                map[car.id] = if (entity != null) {
                    CarCustomization(
                        carId = entity.carId,
                        isUnlocked = entity.isUnlocked,
                        paintId = entity.paintId,
                        rimFinish = RimFinish.entries.getOrElse(entity.rimFinishOrdinal) { RimFinish.CHROME },
                        engineLevel = entity.engineLevel.coerceIn(1, 5),
                        handlingLevel = entity.handlingLevel.coerceIn(1, 5),
                        nitroLevel = entity.nitroLevel.coerceIn(1, 5)
                    )
                } else {
                    defaultCustomizationFor(car.id)
                }
            }
            map
        }

    suspend fun ensureInitialized() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val existingCars = dao.getAllCarsOnce()
        if (existingCars.size < GameCatalog.supercars.size) {
            val defaults = GameCatalog.supercars.map { car ->
                val def = defaultCustomizationFor(car.id)
                CarCustomizationEntity(
                    carId = def.carId,
                    isUnlocked = def.isUnlocked,
                    paintId = def.paintId,
                    rimFinishOrdinal = def.rimFinish.ordinal,
                    engineLevel = def.engineLevel,
                    handlingLevel = def.handlingLevel,
                    nitroLevel = def.nitroLevel
                )
            }
            dao.insertCarsIfMissing(defaults)
        }
    }

    suspend fun selectCar(carId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedCarId = carId))
    }

    suspend fun purchaseCar(carId: String, price: Int): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.coins < price) return false
        val existing = dao.getAllCarsOnce().find { it.carId == carId }
        val updatedCar = (existing ?: defaultEntityFor(carId)).copy(isUnlocked = true)
        dao.upsertCar(updatedCar)
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins - price,
                selectedCarId = carId
            )
        )
        return true
    }

    suspend fun updateCarPaint(carId: String, paintId: String) {
        val existing = dao.getAllCarsOnce().find { it.carId == carId } ?: defaultEntityFor(carId)
        dao.upsertCar(existing.copy(paintId = paintId))
    }

    suspend fun updateCarRim(carId: String, rimFinish: RimFinish) {
        val existing = dao.getAllCarsOnce().find { it.carId == carId } ?: defaultEntityFor(carId)
        dao.upsertCar(existing.copy(rimFinishOrdinal = rimFinish.ordinal))
    }

    suspend fun upgradeCarStat(carId: String, stat: String, cost: Int): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        if (profile.coins < cost) return false
        val existing = dao.getAllCarsOnce().find { it.carId == carId } ?: defaultEntityFor(carId)
        val updated = when (stat) {
            "engine" -> if (existing.engineLevel < 5) existing.copy(engineLevel = existing.engineLevel + 1) else return false
            "handling" -> if (existing.handlingLevel < 5) existing.copy(handlingLevel = existing.handlingLevel + 1) else return false
            "nitro" -> if (existing.nitroLevel < 5) existing.copy(nitroLevel = existing.nitroLevel + 1) else return false
            else -> return false
        }
        dao.upsertCar(updated)
        dao.upsertProfile(profile.copy(coins = profile.coins - cost))
        return true
    }

    suspend fun recordRaceResult(coinsEarned: Int, distanceMeters: Float, score: Int) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                coins = profile.coins + coinsEarned,
                bestScore = maxOf(profile.bestScore, score),
                bestDistanceMeters = maxOf(profile.bestDistanceMeters, distanceMeters),
                totalRaces = profile.totalRaces + 1
            )
        )
    }

    suspend fun updateRaceOptions(
        track: RacingTrack? = null,
        timeOfDay: TimeOfDay? = null,
        weather: WeatherType? = null,
        difficulty: DifficultyLevel? = null,
        cameraMode: CameraMode? = null
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                selectedTrackOrdinal = track?.ordinal ?: current.selectedTrackOrdinal,
                selectedTimeOrdinal = timeOfDay?.ordinal ?: current.selectedTimeOrdinal,
                selectedWeatherOrdinal = weather?.ordinal ?: current.selectedWeatherOrdinal,
                selectedDifficultyOrdinal = difficulty?.ordinal ?: current.selectedDifficultyOrdinal,
                defaultCameraOrdinal = cameraMode?.ordinal ?: current.defaultCameraOrdinal
            )
        )
    }

    suspend fun updateSettings(
        musicVolume: Float? = null,
        sfxVolume: Float? = null,
        steeringSensitivity: Float? = null,
        defaultCamera: CameraMode? = null
    ) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                musicVolume = musicVolume ?: current.musicVolume,
                sfxVolume = sfxVolume ?: current.sfxVolume,
                steeringSensitivity = steeringSensitivity ?: current.steeringSensitivity,
                defaultCameraOrdinal = defaultCamera?.ordinal ?: current.defaultCameraOrdinal
            )
        )
    }

    private fun defaultCustomizationFor(carId: String): CarCustomization {
        val car = GameCatalog.getCarById(carId)
        return CarCustomization(
            carId = carId,
            isUnlocked = car.priceCoins == 0,
            paintId = car.defaultPaintId,
            rimFinish = RimFinish.CHROME,
            engineLevel = 1,
            handlingLevel = 1,
            nitroLevel = 1
        )
    }

    private fun defaultEntityFor(carId: String): CarCustomizationEntity {
        val def = defaultCustomizationFor(carId)
        return CarCustomizationEntity(
            carId = def.carId,
            isUnlocked = def.isUnlocked,
            paintId = def.paintId,
            rimFinishOrdinal = def.rimFinish.ordinal,
            engineLevel = def.engineLevel,
            handlingLevel = def.handlingLevel,
            nitroLevel = def.nitroLevel
        )
    }
}
