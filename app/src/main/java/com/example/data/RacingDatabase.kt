package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [PlayerProfileEntity::class, CarCustomizationEntity::class],
    version = 1,
    exportSchema = false
)
abstract class RacingDatabase : RoomDatabase() {
    abstract fun racingDao(): RacingDao

    companion object {
        @Volatile
        private var INSTANCE: RacingDatabase? = null

        fun getInstance(context: Context): RacingDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RacingDatabase::class.java,
                    "apex_velocity_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
