package com.sadhna.tracker.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SadhnaSettingsEntity::class,
        SadhnaLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class SadhnaDatabase : RoomDatabase() {
    abstract fun sadhnaDao(): SadhnaDao

    companion object {
        @Volatile
        private var instance: SadhnaDatabase? = null

        fun getInstance(context: Context): SadhnaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SadhnaDatabase::class.java,
                    "sadhna_tracker.db"
                ).build().also { instance = it }
            }
        }
    }
}
