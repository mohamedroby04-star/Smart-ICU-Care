package com.example.data.repository

import com.example.data.local.MedicalDeviceEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.NursingNoteEntity
import com.example.data.local.PatientDao
import com.example.data.local.PatientEntity
import com.example.data.local.PatientWithDetails
import com.example.domain.model.DeviceType
import com.example.domain.model.NoteCategory
import kotlinx.coroutines.flow.Flow

class PatientRepository(private val dao: PatientDao) {

    val allPatients: Flow<List<PatientWithDetails>> = dao.observeAllPatientsWithDetails()

    fun observePatient(patientId: Long): Flow<PatientWithDetails?> =
        dao.observePatientById(patientId)

    suspend fun insertPatient(patient: PatientEntity): Long =
        dao.insertPatient(patient)

    suspend fun updatePatient(patient: PatientEntity) =
        dao.updatePatient(patient)

    suspend fun deletePatient(patientId: Long) =
        dao.deletePatientById(patientId)

    suspend fun addDevice(device: MedicalDeviceEntity): Long =
        dao.insertDevice(device)

    suspend fun updateDevice(device: MedicalDeviceEntity) =
        dao.updateDevice(device)

    suspend fun removeDevice(deviceId: Long) =
        dao.deleteDeviceById(deviceId)

    suspend fun addMedication(medication: MedicationEntity): Long =
        dao.insertMedication(medication)

    suspend fun updateMedication(medication: MedicationEntity) =
        dao.updateMedication(medication)

    suspend fun deleteMedication(medicationId: Long) =
        dao.deleteMedicationById(medicationId)

    suspend fun addMedicationLog(log: MedicationLogEntity): Long =
        dao.insertMedicationLog(log)

    suspend fun addNote(note: NursingNoteEntity): Long =
        dao.insertNote(note)

    suspend fun seedSamplePatientsIfEmpty() {
        if (dao.getPatientCount() > 0) return

        val now = System.currentTimeMillis()
        val minute = 60_000L
        val hour = 3_600_000L
        val day = 86_400_000L

        // Patient 1: Critical — On Mechanical Ventilator, Overdue Humidifier Water, Overdue Turn, Active Infection
        val p1Id = dao.insertPatient(
            PatientEntity(
                name = "محمود عبد الله السعيد",
                bedNumber = "ICU-01",
                age = 68,
                gender = "ذكر",
                diagnosis = "فشل تنفسي حاد والتهاب رئوي مكتسب (Acute Respiratory Failure & VAP)",
                admissionDateMillis = now - 6 * day,
                bloodPressureSys = 92,
                bloodPressureDia = 58,
                heartRate = 118,
                temperatureCelsius = 38.6,
                spo2 = 89,
                respiratoryRate = 28,
                sensoryScore = 2,
                moistureScore = 1,
                mobilityScore = 1,
                nutritionScore = 2,
                frictionScore = 1,
                lastTurnTimeMillis = now - (2 * hour + 25 * minute),
                wbcCount = 15.8,
                infectionNotes = "ارتفاع كرات الدم البيضاء مع بلغم قيحي وملاحظة احمرار طفيف بمنطقة العجز.",
                isOnVentilator = true,
                ventilatorMode = "SIMV • FiO2 60% • PEEP 8 • TV 460mL",
                ventCircuitChangedAtMillis = now - 6 * day,
                humidifierWaterChangedAtMillis = now - 28 * hour,
                bundleHobElevated = true,
                bundleOralCare = false,
                bundleHandHygiene = true,
                bundleCatheterCare = true
            )
        )
        dao.insertDevices(
            listOf(
                MedicalDeviceEntity(
                    patientId = p1Id,
                    deviceType = DeviceType.VENTILATOR,
                    insertedAtMillis = now - 5 * day,
                    isActive = true,
                    siteOrNotes = "ETT 7.5mm — وضع SIMV / FiO2 60%"
                ),
                MedicalDeviceEntity(
                    patientId = p1Id,
                    deviceType = DeviceType.URINARY_CATHETER,
                    insertedAtMillis = now - 6 * day,
                    isActive = true,
                    siteOrNotes = "قسطرة فولي 16Fr — تصريف بول عكر قليلاً"
                ),
                MedicalDeviceEntity(
                    patientId = p1Id,
                    deviceType = DeviceType.CENTRAL_LINE,
                    insertedAtMillis = now - 4 * day,
                    isActive = true,
                    siteOrNotes = "Right IJV — ضمادة جافة وسليمة"
                )
            )
        )
        val p1Med1 = dao.insertMedication(
            MedicationEntity(
                patientId = p1Id,
                name = "Meropenem",
                dose = "1g",
                route = "IV / وريد",
                intervalHours = 8,
                lastGivenAtMillis = now - (8 * hour + 20 * minute),
                nextDueAtMillis = now - 20 * minute,
                lastGivenBy = "أ. سارة محمد"
            )
        )
        dao.insertMedication(
            MedicationEntity(
                patientId = p1Id,
                name = "Omeprazole",
                dose = "40mg",
                route = "IV / وريد",
                intervalHours = 24,
                lastGivenAtMillis = now - 6 * hour,
                nextDueAtMillis = now + 18 * hour,
                lastGivenBy = "أ. كريم عادل"
            )
        )
        dao.insertMedicationLogs(
            listOf(
                MedicationLogEntity(
                    patientId = p1Id,
                    medicationId = p1Med1,
                    medicationName = "Meropenem",
                    dose = "1g (IV)",
                    givenAtMillis = now - (8 * hour + 20 * minute),
                    givenBy = "أ. سارة محمد",
                    notes = "تسريب وريدي خلال 30 دقيقة"
                )
            )
        )
        dao.insertNotes(
            listOf(
                NursingNoteEntity(
                    patientId = p1Id,
                    authorName = "أ. سارة محمد (تمريض)",
                    category = NoteCategory.INFECTION,
                    content = "تم سحب مزارع دم وبول وبلغم بناءً على تعليمات الطبيب المناوب بسبب ارتفاع الحرارة إلى 38.6°م.",
                    createdAtMillis = now - 3 * hour
                ),
                NursingNoteEntity(
                    patientId = p1Id,
                    authorName = "أ. كريم عادل (تمريض)",
                    category = NoteCategory.REPOSITION,
                    content = "تم تقليب المريض للجانب الأيمن مع وضع وسائد تفريغ الضغط وحماية الكعبين.",
                    createdAtMillis = now - (2 * hour + 25 * minute)
                )
            )
        )

        // Patient 2: Moderate — Post-Open Heart Surgery
        val p2Id = dao.insertPatient(
            PatientEntity(
                name = "نادية حسن إبراهيم",
                bedNumber = "ICU-02",
                age = 59,
                gender = "أنثى",
                diagnosis = "متابعة ما بعد تبديل الصمام الميترالي (Post MVR)",
                admissionDateMillis = now - 3 * day,
                bloodPressureSys = 118,
                bloodPressureDia = 74,
                heartRate = 94,
                temperatureCelsius = 37.5,
                spo2 = 95,
                respiratoryRate = 20,
                sensoryScore = 3,
                moistureScore = 3,
                mobilityScore = 2,
                nutritionScore = 3,
                frictionScore = 2,
                lastTurnTimeMillis = now - (2 * hour + 40 * minute),
                wbcCount = 10.6,
                infectionNotes = "جرح الصدر نظيف وجاف بدون إفرازات، متابعة دورية للقسطرة الوريدية.",
                isOnVentilator = false,
                ventilatorMode = "",
                ventCircuitChangedAtMillis = now,
                humidifierWaterChangedAtMillis = now,
                bundleHobElevated = true,
                bundleOralCare = true,
                bundleHandHygiene = true,
                bundleCatheterCare = true
            )
        )
        dao.insertDevices(
            listOf(
                MedicalDeviceEntity(
                    patientId = p2Id,
                    deviceType = DeviceType.CENTRAL_LINE,
                    insertedAtMillis = now - 3 * day,
                    isActive = true,
                    siteOrNotes = "Right Subclavian Vein"
                ),
                MedicalDeviceEntity(
                    patientId = p2Id,
                    deviceType = DeviceType.URINARY_CATHETER,
                    insertedAtMillis = now - 2 * day,
                    isActive = true,
                    siteOrNotes = "إدرار البول منتظم (65 مل/ساعة)"
                )
            )
        )
        val p2Med1 = dao.insertMedication(
            MedicationEntity(
                patientId = p2Id,
                name = "Enoxaparin (Clexane)",
                dose = "40mg",
                route = "SC / تحت الجلد",
                intervalHours = 24,
                lastGivenAtMillis = now - 23 * hour,
                nextDueAtMillis = now + 1 * hour,
                lastGivenBy = "د. خالد يوسف"
            )
        )
        dao.insertMedicationLogs(
            listOf(
                MedicationLogEntity(
                    patientId = p2Id,
                    medicationId = p2Med1,
                    medicationName = "Enoxaparin (Clexane)",
                    dose = "40mg (SC)",
                    givenAtMillis = now - 23 * hour,
                    givenBy = "د. خالد يوسف",
                    notes = "الجرعة الوقائية المسائية"
                )
            )
        )
        dao.insertNotes(
            listOf(
                NursingNoteEntity(
                    patientId = p2Id,
                    authorName = "د. خالد يوسف",
                    category = NoteCategory.NURSING,
                    content = "الحالة العامة مستقرة تدريجياً، تم فطام المريضة من جهاز التنفس بنجاح مع متابعة توازن السوائل.",
                    createdAtMillis = now - 5 * hour
                )
            )
        )

        // Patient 3: Critical — Septic Shock & Ventilator with Overdue Circuit (8 days!)
        val p3Id = dao.insertPatient(
            PatientEntity(
                name = "طارق مصطفى كامل",
                bedNumber = "ICU-03",
                age = 74,
                gender = "ذكر",
                diagnosis = "صدمة إنتانية وقصور كلوي حاد (Septic Shock & AKI)",
                admissionDateMillis = now - 8 * day,
                bloodPressureSys = 88,
                bloodPressureDia = 54,
                heartRate = 124,
                temperatureCelsius = 39.1,
                spo2 = 91,
                respiratoryRate = 26,
                sensoryScore = 2,
                moistureScore = 2,
                mobilityScore = 1,
                nutritionScore = 2,
                frictionScore = 2,
                lastTurnTimeMillis = now - (1 * hour + 10 * minute),
                wbcCount = 18.4,
                infectionNotes = "اشتباه عدوى مرتبطة بالقسطرة الوريدية المركزية — جاري تقييم استبدال المسار والوصلات.",
                isOnVentilator = true,
                ventilatorMode = "AC/VC • FiO2 70% • PEEP 10 • RR 18",
                ventCircuitChangedAtMillis = now - 8 * day,
                humidifierWaterChangedAtMillis = now - 10 * hour,
                bundleHobElevated = true,
                bundleOralCare = true,
                bundleHandHygiene = true,
                bundleCatheterCare = false
            )
        )
        dao.insertDevices(
            listOf(
                MedicalDeviceEntity(
                    patientId = p3Id,
                    deviceType = DeviceType.CENTRAL_LINE,
                    insertedAtMillis = now - 8 * day,
                    isActive = true,
                    siteOrNotes = "احمرار طفيف حول موضع الدخول — يتطلب استبدال"
                ),
                MedicalDeviceEntity(
                    patientId = p3Id,
                    deviceType = DeviceType.URINARY_CATHETER,
                    insertedAtMillis = now - 7 * day,
                    isActive = true,
                    siteOrNotes = "مراقبة كمية البول بالساعة"
                ),
                MedicalDeviceEntity(
                    patientId = p3Id,
                    deviceType = DeviceType.VENTILATOR,
                    insertedAtMillis = now - 8 * day,
                    isActive = true,
                    siteOrNotes = "ETT 8.0mm — وصلات منذ 8 أيام"
                )
            )
        )
        val p3Med1 = dao.insertMedication(
            MedicationEntity(
                patientId = p3Id,
                name = "Vancomycin",
                dose = "1g",
                route = "IV / وريد",
                intervalHours = 12,
                lastGivenAtMillis = now - (12 * hour + 15 * minute),
                nextDueAtMillis = now - 15 * minute,
                lastGivenBy = "أ. منى علي"
            )
        )
        dao.insertMedication(
            MedicationEntity(
                patientId = p3Id,
                name = "Norepinephrine Infusion",
                dose = "8mg / 50mL",
                route = "IV Infusion",
                intervalHours = 6,
                lastGivenAtMillis = now - 3 * hour,
                nextDueAtMillis = now + 3 * hour,
                lastGivenBy = "أ. منى علي"
            )
        )
        dao.insertMedicationLogs(
            listOf(
                MedicationLogEntity(
                    patientId = p3Id,
                    medicationId = p3Med1,
                    medicationName = "Vancomycin",
                    dose = "1g (IV)",
                    givenAtMillis = now - (12 * hour + 15 * minute),
                    givenBy = "أ. منى علي",
                    notes = "تسريب بطيء خلال 90 دقيقة"
                )
            )
        )
        dao.insertNotes(
            listOf(
                NursingNoteEntity(
                    patientId = p3Id,
                    authorName = "أ. منى علي (مكافحة عدوى)",
                    category = NoteCategory.INFECTION,
                    content = "توصية باستبدال القسطرة المركزية والبولية ووصلات التنفس لتجاوز المدة القياسية مع ارتفاع الحرارة.",
                    createdAtMillis = now - 2 * hour
                )
            )
        )

        // Patient 4: Stable — Asthma Recovery
        val p4Id = dao.insertPatient(
            PatientEntity(
                name = "هدى سمير المنشاوي",
                bedNumber = "ICU-04",
                age = 46,
                gender = "أنثى",
                diagnosis = "استقرار ما بعد أزمة ربو حادة (Status Asthmaticus Recovery)",
                admissionDateMillis = now - 2 * day,
                bloodPressureSys = 122,
                bloodPressureDia = 78,
                heartRate = 78,
                temperatureCelsius = 36.8,
                spo2 = 98,
                respiratoryRate = 17,
                sensoryScore = 4,
                moistureScore = 4,
                mobilityScore = 3,
                nutritionScore = 4,
                frictionScore = 3,
                lastTurnTimeMillis = now - 45 * minute,
                wbcCount = 7.4,
                infectionNotes = "لا توجد علامات عدوى نشطة، استجابة ممتازة للعلاج.",
                isOnVentilator = false,
                ventilatorMode = "",
                ventCircuitChangedAtMillis = now,
                humidifierWaterChangedAtMillis = now,
                bundleHobElevated = true,
                bundleOralCare = true,
                bundleHandHygiene = true,
                bundleCatheterCare = true
            )
        )
        val p4Med1 = dao.insertMedication(
            MedicationEntity(
                patientId = p4Id,
                name = "Budesonide Nebulizer",
                dose = "0.5mg",
                route = "Inhalation / استنشاق",
                intervalHours = 8,
                lastGivenAtMillis = now - 4 * hour,
                nextDueAtMillis = now + 4 * hour,
                lastGivenBy = "أ. سارة محمد"
            )
        )
        dao.insertMedicationLogs(
            listOf(
                MedicationLogEntity(
                    patientId = p4Id,
                    medicationId = p4Med1,
                    medicationName = "Budesonide Nebulizer",
                    dose = "0.5mg (Neb)",
                    givenAtMillis = now - 4 * hour,
                    givenBy = "أ. سارة محمد",
                    notes = "تحسن واضح في التنفس بعد الجلسة"
                )
            )
        )
        dao.insertNotes(
            listOf(
                NursingNoteEntity(
                    patientId = p4Id,
                    authorName = "أ. سارة محمد (تمريض)",
                    category = NoteCategory.VITALS,
                    content = "العلامات الحيوية مستقرة تماماً وتشبع الأكسجين 98%، والمريضة تتحرك بمساعدة بسيطة.",
                    createdAtMillis = now - 90 * minute
                )
            )
        )
    }
}
