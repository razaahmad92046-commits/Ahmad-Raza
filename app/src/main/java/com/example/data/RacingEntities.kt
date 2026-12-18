package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 3500,
    val selectedCarId: String = "lamborghini_svj",
    val bestScore: Int = 0,
    val bestDistanceMeters: Float = 0f,
    val totalRaces: Int = 0,
    val selectedTrackOrdinal: Int = 0,
    val selectedTimeOrdinal: Int = 0,
    val selectedWeatherOrdinal: Int = 0,
    val selectedDifficultyOrdinal: Int = 1,
    val defaultCameraOrdinal: Int = 0,
    val musicVolume: Float = 0.65f,
    val sfxVolume: Float = 0.85f,
    val steeringSensitivity: Float = 1.0f
)

@Entity(tableName = "car_customizations")
data class CarCustomizationEntity(
    @PrimaryKey val carId: String,
    val isUnlocked: Boolean,
    val paintId: String,
    val rimFinishOrdinal: Int,
    val engineLevel: Int,
    val handlingLevel: Int,
    val nitroLevel: Int
)
