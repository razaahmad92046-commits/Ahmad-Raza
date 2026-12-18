package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RacingDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM car_customizations")
    fun observeAllCars(): Flow<List<CarCustomizationEntity>>

    @Query("SELECT * FROM car_customizations")
    suspend fun getAllCarsOnce(): List<CarCustomizationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCar(car: CarCustomizationEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCarsIfMissing(cars: List<CarCustomizationEntity>)
}
