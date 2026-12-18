package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.MedicalDeviceEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.NursingNoteEntity
import com.example.data.local.PatientEntity
import com.example.data.local.PatientWithDetails
import com.example.data.local.SmartCareDatabase
import com.example.data.repository.PatientRepository
import com.example.domain.engine.RiskAnalysisEngine
import com.example.domain.model.ClinicalRiskAnalysis
import com.example.domain.model.DashboardFilter
import com.example.domain.model.DashboardSummary
import com.example.domain.model.DeviceType
import com.example.domain.model.NoteCategory
import com.example.domain.model.RiskLevel
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AnalyzedPatient(
    val details: PatientWithDetails,
    val analysis: ClinicalRiskAnalysis
)

data class SmartCareUiState(
    val isLoading: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val allPatients: List<AnalyzedPatient> = emptyList(),
    val filteredPatients: List<AnalyzedPatient> = emptyList(),
    val summary: DashboardSummary = DashboardSummary(0, 0, 0, 0),
    val searchQuery: String = "",
    val selectedFilter: DashboardFilter = DashboardFilter.ALL,
    val selectedPatientId: Long? = null,
    val currentTimeMillis: Long = System.currentTimeMillis()
) {
    val selectedPatient: AnalyzedPatient?
        get() = allPatients.firstOrNull { it.details.patient.id == selectedPatientId }
}

class SmartCareViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("smart_care_prefs", Context.MODE_PRIVATE)
    private val repository: PatientRepository

    private val languageFlow = MutableStateFlow(
        if (prefs.getString("app_lang", "ar") == "en") AppLanguage.EN else AppLanguage.AR
    )
    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(DashboardFilter.ALL)
    private val selectedPatientId = MutableStateFlow<Long?>(null)
    private val seededReady = MutableStateFlow(false)

    private val minuteTicker = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(30_000L)
        }
    }

    val uiState: StateFlow<SmartCareUiState>

    init {
        val db = SmartCareDatabase.getInstance(application)
        repository = PatientRepository(db.patientDao())

        viewModelScope.launch {
            try {
                repository.seedSamplePatientsIfEmpty()
            } finally {
                seededReady.value = true
            }
        }

        val filtersAndTime = combine(
            searchQuery,
            selectedFilter,
            selectedPatientId,
            languageFlow,
            combine(seededReady, minuteTicker) { ready, now -> ready to now }
        ) { query, filter, selectedId, lang, (ready, now) ->
            FilterParams(query, filter, selectedId, lang, ready, now)
        }

        uiState = combine(repository.allPatients, filtersAndTime) { patients, params ->
            val analyzed = patients.map { item ->
                AnalyzedPatient(
                    details = item,
                    analysis = RiskAnalysisEngine.analyzePatient(
                        patient = item.patient,
                        devices = item.devices,
                        medications = item.medications,
                        nowMillis = params.now,
                        language = params.lang
                    )
                )
            }

            val summary = RiskAnalysisEngine.computeDashboardSummary(patients, params.now, params.lang)
            val trimmedQuery = params.query.trim()

            val filtered = analyzed.filter { item ->
                val matchesFilter = when (params.filter) {
                    DashboardFilter.ALL -> true
                    DashboardFilter.CRITICAL -> item.analysis.overallRisk == RiskLevel.CRITICAL
                    DashboardFilter.MODERATE -> item.analysis.overallRisk == RiskLevel.MODERATE
                    DashboardFilter.STABLE -> item.analysis.overallRisk == RiskLevel.STABLE
                }
                val matchesQuery = trimmedQuery.isEmpty() ||
                    item.details.patient.name.contains(trimmedQuery, ignoreCase = true) ||
                    item.details.patient.bedNumber.contains(trimmedQuery, ignoreCase = true) ||
                    item.details.patient.diagnosis.contains(trimmedQuery, ignoreCase = true)
                matchesFilter && matchesQuery
            }

            SmartCareUiState(
                isLoading = !params.ready && patients.isEmpty(),
                language = params.lang,
                allPatients = analyzed,
                filteredPatients = filtered,
                summary = summary,
                searchQuery = params.query,
                selectedFilter = params.filter,
                selectedPatientId = params.selectedId,
                currentTimeMillis = params.now
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SmartCareUiState(language = languageFlow.value)
        )
    }

    private data class FilterParams(
        val query: String,
        val filter: DashboardFilter,
        val selectedId: Long?,
        val lang: AppLanguage,
        val ready: Boolean,
        val now: Long
    )

    fun toggleLanguage() {
        val next = if (languageFlow.value == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        languageFlow.value = next
        prefs.edit().putString("app_lang", next.code).apply()
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun selectFilter(filter: DashboardFilter) {
        selectedFilter.value = filter
    }

    fun selectPatient(patientId: Long?) {
        selectedPatientId.value = patientId
    }

    fun addPatient(
        name: String,
        bedNumber: String,
        age: Int,
        gender: String,
        diagnosis: String,
        bpSys: Int,
        bpDia: Int,
        heartRate: Int,
        temperature: Double,
        spo2: Int,
        respiratoryRate: Int,
        wbcCount: Double,
        isOnVentilator: Boolean,
        ventilatorMode: String,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val newId = repository.insertPatient(
                PatientEntity(
                    name = name.trim(),
                    bedNumber = bedNumber.trim().uppercase(),
                    age = age,
                    gender = gender,
                    diagnosis = diagnosis.trim(),
                    admissionDateMillis = now,
                    bloodPressureSys = bpSys,
                    bloodPressureDia = bpDia,
                    heartRate = heartRate,
                    temperatureCelsius = temperature,
                    spo2 = spo2,
                    respiratoryRate = respiratoryRate,
                    sensoryScore = 3,
                    moistureScore = 3,
                    mobilityScore = 2,
                    nutritionScore = 3,
                    frictionScore = 2,
                    lastTurnTimeMillis = now,
                    wbcCount = wbcCount,
                    infectionNotes = if (languageFlow.value == AppLanguage.AR) {
                        "قبول جديد بوحدة الرعاية المركزة — قيد التقييم التمريضي."
                    } else {
                        "New ICU admission — initial nursing assessment in progress."
                    },
                    isOnVentilator = isOnVentilator,
                    ventilatorMode = ventilatorMode.ifBlank { if (isOnVentilator) "SIMV • FiO2 50% • PEEP 5" else "" },
                    ventCircuitChangedAtMillis = now,
                    humidifierWaterChangedAtMillis = now
                )
            )
            if (isOnVentilator) {
                repository.addDevice(
                    MedicalDeviceEntity(
                        patientId = newId,
                        deviceType = DeviceType.VENTILATOR,
                        insertedAtMillis = now,
                        isActive = true,
                        siteOrNotes = ventilatorMode.ifBlank { "SIMV • FiO2 50%" }
                    )
                )
            }
            repository.addNote(
                NursingNoteEntity(
                    patientId = newId,
                    authorName = if (languageFlow.value == AppLanguage.AR) "فريق القبول (ICU)" else "ICU Admission Team",
                    category = NoteCategory.NURSING,
                    content = if (languageFlow.value == AppLanguage.AR) {
                        "تم استقبال المريض في السرير ${bedNumber.trim().uppercase()} — ${diagnosis.trim()}"
                    } else {
                        "Admitted to bed ${bedNumber.trim().uppercase()} — ${diagnosis.trim()}"
                    },
                    createdAtMillis = now
                )
            )
            onCreated(newId)
        }
    }

    fun updateVitals(
        patient: PatientEntity,
        bpSys: Int,
        bpDia: Int,
        heartRate: Int,
        temperature: Double,
        spo2: Int,
        respiratoryRate: Int
    ) {
        viewModelScope.launch {
            repository.updatePatient(
                patient.copy(
                    bloodPressureSys = bpSys,
                    bloodPressureDia = bpDia,
                    heartRate = heartRate,
                    temperatureCelsius = temperature,
                    spo2 = spo2,
                    respiratoryRate = respiratoryRate
                )
            )
            repository.addNote(
                NursingNoteEntity(
                    patientId = patient.id,
                    authorName = if (languageFlow.value == AppLanguage.AR) "فريق التمريض" else "ICU Nursing",
                    category = NoteCategory.VITALS,
                    content = "BP $bpSys/$bpDia • HR $heartRate • Temp ${RiskAnalysisEngine.formatTemp(temperature)}°C • SpO2 $spo2% • RR $respiratoryRate",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateBradenScores(
        patient: PatientEntity,
        sensory: Int,
        moisture: Int,
        mobility: Int,
        nutrition: Int,
        friction: Int
    ) {
        viewModelScope.launch {
            repository.updatePatient(
                patient.copy(
                    sensoryScore = sensory,
                    moistureScore = moisture,
                    mobilityScore = mobility,
                    nutritionScore = nutrition,
                    frictionScore = friction
                )
            )
        }
    }

    fun recordTurnCompleted(patient: PatientEntity, staffName: String? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isAr = languageFlow.value == AppLanguage.AR
            repository.updatePatient(patient.copy(lastTurnTimeMillis = now))
            repository.addNote(
                NursingNoteEntity(
                    patientId = patient.id,
                    authorName = staffName ?: if (isAr) "مناوب التمريض" else "ICU Nurse",
                    category = NoteCategory.REPOSITION,
                    content = if (isAr) "تم تغيير وضع المريض (تقليب وقائي) وفحص نقاط الضغط." else "Patient repositioned and pressure points inspected.",
                    createdAtMillis = now
                )
            )
        }
    }

    fun updateVentilatorStatus(patient: PatientEntity, isOnVentilator: Boolean, mode: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.updatePatient(
                patient.copy(
                    isOnVentilator = isOnVentilator,
                    ventilatorMode = mode.trim(),
                    ventCircuitChangedAtMillis = if (patient.ventCircuitChangedAtMillis == 0L) now else patient.ventCircuitChangedAtMillis,
                    humidifierWaterChangedAtMillis = if (patient.humidifierWaterChangedAtMillis == 0L) now else patient.humidifierWaterChangedAtMillis
                )
            )
        }
    }

    fun recordVentCircuitChanged(patient: PatientEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isAr = languageFlow.value == AppLanguage.AR
            repository.updatePatient(patient.copy(ventCircuitChangedAtMillis = now))
            repository.addNote(
                NursingNoteEntity(
                    patientId = patient.id,
                    authorName = if (isAr) "فريق التمريض / التنفس" else "ICU Respiratory",
                    category = NoteCategory.VENTILATOR,
                    content = if (isAr) "تم استبدال وصلات جهاز التنفس الصناعي (Ventilator Circuit) وفق إجراءات مكافحة العدوى." else "Ventilator circuit/tubing changed per infection control protocol.",
                    createdAtMillis = now
                )
            )
        }
    }

    fun recordHumidifierWaterChanged(patient: PatientEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isAr = languageFlow.value == AppLanguage.AR
            repository.updatePatient(patient.copy(humidifierWaterChangedAtMillis = now))
            repository.addNote(
                NursingNoteEntity(
                    patientId = patient.id,
                    authorName = if (isAr) "فريق التمريض" else "ICU Nursing",
                    category = NoteCategory.VENTILATOR,
                    content = if (isAr) "تم تفريغ وتغيير مياه المرطب (Humidifier Sterile Water) وتفقد مستوى التدفئة." else "Humidifier sterile water refilled/changed and heater checked.",
                    createdAtMillis = now
                )
            )
        }
    }

    fun updateQualityBundles(
        patient: PatientEntity,
        hobElevated: Boolean,
        oralCare: Boolean,
        handHygiene: Boolean,
        catheterCare: Boolean
    ) {
        viewModelScope.launch {
            repository.updatePatient(
                patient.copy(
                    bundleHobElevated = hobElevated,
                    bundleOralCare = oralCare,
                    bundleHandHygiene = handHygiene,
                    bundleCatheterCare = catheterCare
                )
            )
        }
    }

    fun updateInfectionData(patient: PatientEntity, wbcCount: Double, infectionNotes: String) {
        viewModelScope.launch {
            repository.updatePatient(
                patient.copy(
                    wbcCount = wbcCount,
                    infectionNotes = infectionNotes.trim()
                )
            )
        }
    }

    fun addDevice(patientId: Long, deviceType: DeviceType, daysInstalled: Int, siteOrNotes: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val insertedAt = now - daysInstalled.coerceAtLeast(0) * 86_400_000L
            repository.addDevice(
                MedicalDeviceEntity(
                    patientId = patientId,
                    deviceType = deviceType,
                    insertedAtMillis = insertedAt,
                    isActive = true,
                    siteOrNotes = siteOrNotes.trim()
                )
            )
        }
    }

    fun toggleDeviceActive(device: MedicalDeviceEntity) {
        viewModelScope.launch {
            repository.updateDevice(device.copy(isActive = !device.isActive))
        }
    }

    fun removeDevice(deviceId: Long) {
        viewModelScope.launch {
            repository.removeDevice(deviceId)
        }
    }

    fun addMedication(
        patientId: Long,
        name: String,
        dose: String,
        route: String,
        intervalHours: Int,
        dueInHours: Int
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.addMedication(
                MedicationEntity(
                    patientId = patientId,
                    name = name.trim(),
                    dose = dose.trim(),
                    route = route.trim(),
                    intervalHours = intervalHours.coerceAtLeast(1),
                    lastGivenAtMillis = null,
                    nextDueAtMillis = now + dueInHours * 3_600_000L,
                    lastGivenBy = ""
                )
            )
        }
    }

    fun recordMedicationGiven(medication: MedicationEntity, givenBy: String, notes: String = "") {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isAr = languageFlow.value == AppLanguage.AR
            val nurse = givenBy.ifBlank { if (isAr) "فريق التمريض" else "ICU Nurse" }
            val nextDue = now + medication.intervalHours.coerceAtLeast(1) * 3_600_000L

            repository.updateMedication(
                medication.copy(
                    lastGivenAtMillis = now,
                    nextDueAtMillis = nextDue,
                    lastGivenBy = nurse
                )
            )
            repository.addMedicationLog(
                MedicationLogEntity(
                    patientId = medication.patientId,
                    medicationId = medication.id,
                    medicationName = medication.name,
                    dose = "${medication.dose} (${medication.route})",
                    givenAtMillis = now,
                    givenBy = nurse,
                    notes = notes.trim()
                )
            )
        }
    }

    fun deleteMedication(medicationId: Long) {
        viewModelScope.launch {
            repository.deleteMedication(medicationId)
        }
    }

    fun addNursingNote(
        patientId: Long,
        authorName: String,
        category: NoteCategory,
        content: String
    ) {
        if (content.isBlank()) return
        val isAr = languageFlow.value == AppLanguage.AR
        viewModelScope.launch {
            repository.addNote(
                NursingNoteEntity(
                    patientId = patientId,
                    authorName = authorName.ifBlank { if (isAr) "ممرض الرعاية" else "ICU Nurse" },
                    category = category,
                    content = content.trim(),
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }
}
