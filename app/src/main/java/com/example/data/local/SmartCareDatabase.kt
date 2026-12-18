package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        PatientEntity::class,
        MedicalDeviceEntity::class,
        MedicationEntity::class,
        MedicationLogEntity::class,
        NursingNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(ClinicalTypeConverters::class)
abstract class SmartCareDatabase : RoomDatabase() {
    abstract fun patientDao(): PatientDao

    companion object {
        @Volatile
        private var INSTANCE: SmartCareDatabase? = null

        fun getInstance(context: Context): SmartCareDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SmartCareDatabase::class.java,
                    "smart_care_icu_v2.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
