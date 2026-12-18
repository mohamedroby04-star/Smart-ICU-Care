package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import androidx.room.TypeConverter
import com.example.domain.model.DeviceType
import com.example.domain.model.NoteCategory

@Entity(tableName = "patients")
data class PatientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bedNumber: String,
    val age: Int,
    val gender: String,
    val diagnosis: String,
    val admissionDateMillis: Long,
    // Vital Signs
    val bloodPressureSys: Int,
    val bloodPressureDia: Int,
    val heartRate: Int,
    val temperatureCelsius: Double,
    val spo2: Int,
    val respiratoryRate: Int,
    // Simplified Braden Scale Pressure Ulcer Risk Factors
    val sensoryScore: Int,
    val moistureScore: Int,
    val mobilityScore: Int,
    val nutritionScore: Int,
    val frictionScore: Int,
    val lastTurnTimeMillis: Long,
    // Infection Control Indicators
    val wbcCount: Double,
    val infectionNotes: String,
    // Mechanical Ventilator & Humidifier Tracking
    val isOnVentilator: Boolean = false,
    val ventilatorMode: String = "",
    val ventCircuitChangedAtMillis: Long = 0L,
    val humidifierWaterChangedAtMillis: Long = 0L,
    // ICU Quality & Infection Prevention Bundles
    val bundleHobElevated: Boolean = true,
    val bundleOralCare: Boolean = true,
    val bundleHandHygiene: Boolean = true,
    val bundleCatheterCare: Boolean = true
)

@Entity(
    tableName = "medical_devices",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("patientId")]
)
data class MedicalDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val deviceType: DeviceType,
    val insertedAtMillis: Long,
    val isActive: Boolean = true,
    val siteOrNotes: String = ""
)

@Entity(
    tableName = "medications",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("patientId")]
)
data class MedicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val name: String,
    val dose: String,
    val route: String,
    val intervalHours: Int,
    val lastGivenAtMillis: Long? = null,
    val nextDueAtMillis: Long,
    val lastGivenBy: String = ""
)

@Entity(
    tableName = "medication_logs",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("patientId")]
)
data class MedicationLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val medicationId: Long,
    val medicationName: String,
    val dose: String,
    val givenAtMillis: Long,
    val givenBy: String,
    val notes: String = ""
)

@Entity(
    tableName = "nursing_notes",
    foreignKeys = [
        ForeignKey(
            entity = PatientEntity::class,
            parentColumns = ["id"],
            childColumns = ["patientId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("patientId")]
)
data class NursingNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patientId: Long,
    val authorName: String,
    val category: NoteCategory,
    val content: String,
    val createdAtMillis: Long
)

data class PatientWithDetails(
    @Embedded val patient: PatientEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "patientId"
    )
    val devices: List<MedicalDeviceEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "patientId"
    )
    val medications: List<MedicationEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "patientId"
    )
    val medicationLogs: List<MedicationLogEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "patientId"
    )
    val notes: List<NursingNoteEntity>
)

class ClinicalTypeConverters {
    @TypeConverter
    fun fromDeviceType(value: DeviceType): String = value.name

    @TypeConverter
    fun toDeviceType(value: String): DeviceType =
        DeviceType.entries.find { it.name == value } ?: DeviceType.URINARY_CATHETER

    @TypeConverter
    fun fromNoteCategory(value: NoteCategory): String = value.name

    @TypeConverter
    fun toNoteCategory(value: String): NoteCategory =
        NoteCategory.entries.find { it.name == value } ?: NoteCategory.NURSING
}
