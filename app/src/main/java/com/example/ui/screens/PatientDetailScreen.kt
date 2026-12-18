package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AirlineSeatIndividualSuite
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coronavirus
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.MedicalDeviceEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.MedicationLogEntity
import com.example.data.local.NursingNoteEntity
import com.example.data.local.PatientEntity
import com.example.domain.engine.RiskAnalysisEngine
import com.example.domain.model.AlertSeverity
import com.example.domain.model.DeviceType
import com.example.domain.model.NoteCategory
import com.example.ui.components.BilingualTextField
import com.example.ui.components.ClinicalSectionCard
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.PrototypeDisclaimerBanner
import com.example.ui.components.RiskBadge
import com.example.ui.components.VitalSignTile
import com.example.ui.components.riskColorsFor
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.viewmodel.AnalyzedPatient
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientDetailScreen(
    analyzedPatient: AnalyzedPatient,
    nowMillis: Long,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateVitals: (PatientEntity, Int, Int, Int, Double, Int, Int) -> Unit,
    onUpdateBraden: (PatientEntity, Int, Int, Int, Int, Int) -> Unit,
    onRecordTurn: (PatientEntity) -> Unit,
    onUpdateVentilator: (PatientEntity, Boolean, String) -> Unit,
    onRecordCircuitChanged: (PatientEntity) -> Unit,
    onRecordHumidifierChanged: (PatientEntity) -> Unit,
    onUpdateQualityBundles: (PatientEntity, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateInfection: (PatientEntity, Double, String) -> Unit,
    onAddDevice: (Long, DeviceType, Int, String) -> Unit,
    onToggleDeviceActive: (MedicalDeviceEntity) -> Unit,
    onRemoveDevice: (Long) -> Unit,
    onAddMedication: (Long, String, String, String, Int, Int) -> Unit,
    onRecordMedicationGiven: (MedicationEntity, String, String) -> Unit,
    onDeleteMedication: (Long) -> Unit,
    onAddNote: (Long, String, NoteCategory, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isAr = language == AppLanguage.AR

    val patient = analyzedPatient.details.patient
    val devices = analyzedPatient.details.devices
    val medications = analyzedPatient.details.medications.sortedBy { it.nextDueAtMillis }
    val medLogs = analyzedPatient.details.medicationLogs.sortedByDescending { it.givenAtMillis }
    val notes = analyzedPatient.details.notes.sortedByDescending { it.createdAtMillis }
    val analysis = analyzedPatient.analysis

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showEditVitalsDialog by remember { mutableStateOf(false) }
    var showEditInfectionDialog by remember { mutableStateOf(false) }
    var showAddDeviceDialog by remember { mutableStateOf(false) }
    var showEditVentDialog by remember { mutableStateOf(false) }
    var showAddMedicationDialog by remember { mutableStateOf(false) }
    var medToRecord by remember { mutableStateOf<MedicationEntity?>(null) }

    var newNoteAuthor by remember(language) { mutableStateOf(strings.defaultNurseName) }
    var newNoteCategory by remember { mutableStateOf(NoteCategory.NURSING) }
    var newNoteContent by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = patient.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${strings.bedLabel} ${patient.bedNumber} • ${strings.patientDetailSubtitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.backToDashboard
                            )
                        }
                    }
                },
                actions = {
                    LanguageToggleButton(
                        onToggle = onToggleLanguage,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Demographics & Vital Signs
            item {
                ClinicalSectionCard(
                    title = strings.basicInfoAndVitals,
                    subtitle = "${strings.admissionDateLabel} ${RiskAnalysisEngine.formatDateShort(patient.admissionDateMillis, language)}",
                    icon = Icons.Rounded.MonitorHeart,
                    headerAction = {
                        TextButton(
                            onClick = { showEditVitalsDialog = true },
                            modifier = Modifier.testTag("edit_vitals_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.updateAction)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${patient.age} ${strings.yearsOld} • ${patient.gender} • ${strings.bedLabel} ${patient.bedNumber}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = patient.diagnosis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        RiskBadge(level = analysis.overallRisk)
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VitalSignTile(
                                label = strings.bpLabel,
                                value = "${patient.bloodPressureSys}/${patient.bloodPressureDia}",
                                unit = "mmHg",
                                icon = Icons.Rounded.WaterDrop,
                                isAbnormal = patient.bloodPressureSys < 90 || patient.bloodPressureSys > 165,
                                modifier = Modifier.weight(1f)
                            )
                            VitalSignTile(
                                label = strings.hrLabel,
                                value = "${patient.heartRate}",
                                unit = strings.hrUnit,
                                icon = Icons.Rounded.Favorite,
                                isAbnormal = patient.heartRate > 110 || patient.heartRate < 55,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VitalSignTile(
                                label = strings.tempLabel,
                                value = RiskAnalysisEngine.formatTemp(patient.temperatureCelsius),
                                unit = if (isAr) "°م" else "°C",
                                icon = Icons.Rounded.Thermostat,
                                isAbnormal = patient.temperatureCelsius >= 38.0 || patient.temperatureCelsius < 36.0,
                                modifier = Modifier.weight(1f)
                            )
                            VitalSignTile(
                                label = strings.spo2Label,
                                value = "${patient.spo2}%",
                                unit = "SpO2",
                                icon = Icons.Rounded.Air,
                                isAbnormal = patient.spo2 < 92,
                                modifier = Modifier.weight(1f)
                            )
                            VitalSignTile(
                                label = strings.rrLabel,
                                value = "${patient.respiratoryRate}",
                                unit = strings.rrUnit,
                                icon = Icons.Rounded.MonitorHeart,
                                isAbnormal = patient.respiratoryRate > 24 || patient.respiratoryRate < 11,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Smart Predictions & Instant Alerts
            item {
                ClinicalSectionCard(
                    title = strings.smartAlertsTitle,
                    subtitle = strings.smartAlertsSubtitle,
                    icon = Icons.Rounded.Psychology
                ) {
                    val clinical = LocalClinicalColors.current
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        analysis.smartAlerts.forEach { alert ->
                            val (textColor, bgColor, borderColor) = when (alert.severity) {
                                AlertSeverity.CRITICAL -> Triple(
                                    clinical.criticalText,
                                    clinical.criticalContainer.copy(alpha = 0.7f),
                                    clinical.criticalBorder
                                )
                                AlertSeverity.WARNING -> Triple(
                                    clinical.moderateText,
                                    clinical.moderateContainer.copy(alpha = 0.7f),
                                    clinical.moderateBorder
                                )
                                AlertSeverity.INFO -> Triple(
                                    clinical.stableText,
                                    clinical.stableContainer.copy(alpha = 0.65f),
                                    clinical.stableBorder
                                )
                            }
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = bgColor,
                                border = BorderStroke(1.dp, borderColor)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = alert.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    Text(
                                        text = alert.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Mechanical Ventilator, Tubing/Circuits & Humidifier Water
            item {
                val vent = analysis.ventilator
                val clinical = LocalClinicalColors.current
                ClinicalSectionCard(
                    title = strings.ventilatorAndHumidifierTitle,
                    subtitle = strings.ventilatorAndHumidifierSubtitle,
                    icon = Icons.Rounded.Air,
                    headerAction = {
                        TextButton(
                            onClick = { showEditVentDialog = true },
                            modifier = Modifier.testTag("edit_vent_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.updateAction)
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (patient.isOnVentilator) strings.onVentilatorLabel else strings.notOnVentilatorLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (patient.isOnVentilator) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (patient.isOnVentilator && patient.ventilatorMode.isNotBlank()) {
                                Text(
                                    text = "${strings.ventilatorModeLabel} ${patient.ventilatorMode}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = patient.isOnVentilator,
                            onCheckedChange = { checked ->
                                onUpdateVentilator(
                                    patient,
                                    checked,
                                    if (checked && patient.ventilatorMode.isBlank()) "SIMV • FiO2 50% • PEEP 5" else patient.ventilatorMode
                                )
                            },
                            modifier = Modifier.testTag("ventilator_switch")
                        )
                    }

                    if (vent.isOnVentilator) {
                        // Circuit Tubing Age Card
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = if (vent.isCircuitOverdue) clinical.criticalContainer.copy(alpha = 0.6f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (vent.isCircuitOverdue) clinical.criticalBorder else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.circuitAgeLabel,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        val circuitDate = if (patient.ventCircuitChangedAtMillis > 0L) patient.ventCircuitChangedAtMillis else patient.admissionDateMillis
                                        Text(
                                            text = if (isAr) {
                                                "مركبة منذ: ${vent.circuitDaysElapsed} ${if (vent.circuitDaysElapsed == 1) "يوم" else "أيام"} (${RiskAnalysisEngine.formatDateShort(circuitDate, language)})"
                                            } else {
                                                "In place: ${vent.circuitDaysElapsed} day(s) (${RiskAnalysisEngine.formatDateShort(circuitDate, language)})"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (vent.isCircuitOverdue) clinical.criticalText else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (vent.isCircuitOverdue) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = clinical.criticalContainer
                                        ) {
                                            Text(
                                                text = if (isAr) "تجاوز 7 أيام" else ">= 7 days",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = clinical.criticalText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRecordCircuitChanged(patient)
                                        scope.launch { snackbarHostState.showSnackbar(strings.circuitLoggedMsg) }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("circuit_changed_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.circuitChangedBtn)
                                }
                            }
                        }

                        // Humidifier Water Card ("مياه الموديفاير")
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = if (vent.isHumidifierOverdue) clinical.moderateContainer.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (vent.isHumidifierOverdue) clinical.moderateBorder else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Opacity,
                                            contentDescription = null,
                                            tint = if (vent.isHumidifierOverdue) clinical.moderateText else MaterialTheme.colorScheme.secondary
                                        )
                                        Column {
                                            Text(
                                                text = strings.humidifierWaterLabel,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            val humAnchor = if (patient.humidifierWaterChangedAtMillis > 0L) patient.humidifierWaterChangedAtMillis else patient.admissionDateMillis
                                            Text(
                                                text = if (isAr) {
                                                    "آخر تغيير/تعبئة: ${RiskAnalysisEngine.formatRelativeTime(humAnchor, nowMillis, language)} (${vent.humidifierHoursElapsed} س)"
                                                } else {
                                                    "Last refill/change: ${RiskAnalysisEngine.formatRelativeTime(humAnchor, nowMillis, language)} (${vent.humidifierHoursElapsed}h)"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (vent.isHumidifierOverdue) clinical.moderateText else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (vent.isHumidifierOverdue) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = clinical.moderateContainer
                                        ) {
                                            Text(
                                                text = if (isAr) "تجاوز 24 ساعة" else ">= 24h",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = clinical.moderateText,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        onRecordHumidifierChanged(patient)
                                        scope.launch { snackbarHostState.showSnackbar(strings.humidifierLoggedMsg) }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("humidifier_changed_button")
                                ) {
                                    Icon(Icons.Rounded.WaterDrop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.humidifierChangedBtn)
                                }
                            }
                        }
                    }
                }
            }

            // 4. Medications & Administration Schedule + Log ("الأدوية ومواعيد الإعطاء وخانة تسجيل")
            item {
                val clinical = LocalClinicalColors.current
                ClinicalSectionCard(
                    title = strings.medicationsTitle,
                    subtitle = strings.medicationsSubtitle,
                    icon = Icons.Rounded.Medication,
                    headerAction = {
                        OutlinedButton(
                            onClick = { showAddMedicationDialog = true },
                            modifier = Modifier.testTag("add_medication_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addMedicationBtn)
                        }
                    }
                ) {
                    if (medications.isEmpty()) {
                        Text(
                            text = strings.noMedicationsMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            medications.forEach { med ->
                                val isDue = med.nextDueAtMillis <= nowMillis
                                val borderColor = if (isDue) clinical.criticalBorder else MaterialTheme.colorScheme.outlineVariant
                                val bgColor = if (isDue) clinical.criticalContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = MaterialTheme.shapes.medium,
                                    color = bgColor,
                                    border = BorderStroke(1.dp, borderColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${med.name} • ${med.dose}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isAr) {
                                                        "${med.route} • كل ${med.intervalHours} ساعات"
                                                    } else {
                                                        "${med.route} • Every ${med.intervalHours}h"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (isDue) clinical.criticalContainer else clinical.stableContainer
                                                ) {
                                                    Text(
                                                        text = if (isDue) {
                                                            if (isAr) "مستحق الآن" else "Due Now"
                                                        } else {
                                                            val mins = ((med.nextDueAtMillis - nowMillis) / 60_000L).coerceAtLeast(1)
                                                            if (isAr) "بعد ${RiskAnalysisEngine.formatMinutes(mins, language)}"
                                                            else "In ${RiskAnalysisEngine.formatMinutes(mins, language)}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isDue) clinical.criticalText else clinical.stableText,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteMedication(med.id) }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }

                                        if (med.lastGivenAtMillis != null) {
                                            Text(
                                                text = if (isAr) {
                                                    "آخر إعطاء: ${RiskAnalysisEngine.formatDateTime(med.lastGivenAtMillis, language)} (${med.lastGivenBy})"
                                                } else {
                                                    "Last given: ${RiskAnalysisEngine.formatDateTime(med.lastGivenAtMillis, language)} (${med.lastGivenBy})"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Button(
                                            onClick = { medToRecord = med },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("record_med_${med.id}"),
                                            shape = MaterialTheme.shapes.medium,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isDue) clinical.criticalText else MaterialTheme.colorScheme.primary
                                            )
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(strings.markGivenBtn, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Medication Administration History Log ("خانة تسجيل الإعطاء")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${strings.medLogHeader} (${medLogs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (medLogs.isEmpty()) {
                        Text(
                            text = strings.noMedLogsMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            medLogs.take(10).forEach { log ->
                                MedicationLogRow(log = log, language = language)
                            }
                        }
                    }
                }
            }

            // 5. Infection Control & ICU Quality Bundles
            item {
                val infection = analysis.infection
                val quality = analysis.quality
                val (infText, infBg, infBorder) = riskColorsFor(infection.riskLevel)
                val clinical = LocalClinicalColors.current

                ClinicalSectionCard(
                    title = strings.infectionAndQualityTitle,
                    subtitle = strings.infectionAndQualitySubtitle,
                    icon = Icons.Rounded.Coronavirus,
                    headerAction = {
                        TextButton(
                            onClick = { showEditInfectionDialog = true },
                            modifier = Modifier.testTag("edit_infection_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.updateAction)
                        }
                    }
                ) {
                    // Quality Bundle Compliance Progress
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = null,
                                        tint = if (quality.compliancePercent == 100) clinical.stableText else clinical.moderateText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${strings.qualityComplianceLabel} ${quality.compliancePercent}% (${quality.completedCount}/${quality.totalCount})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { quality.compliancePercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = if (quality.compliancePercent == 100) clinical.stableText else clinical.moderateText
                            )
                            Text(
                                text = strings.qualityChecklistHeader,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            QualityCheckRow(
                                label = strings.hobElevationLabel,
                                checked = patient.bundleHobElevated,
                                onCheckedChange = {
                                    onUpdateQualityBundles(patient, it, patient.bundleOralCare, patient.bundleHandHygiene, patient.bundleCatheterCare)
                                }
                            )
                            QualityCheckRow(
                                label = strings.oralCareLabel,
                                checked = patient.bundleOralCare,
                                onCheckedChange = {
                                    onUpdateQualityBundles(patient, patient.bundleHobElevated, it, patient.bundleHandHygiene, patient.bundleCatheterCare)
                                }
                            )
                            QualityCheckRow(
                                label = strings.handHygieneLabel,
                                checked = patient.bundleHandHygiene,
                                onCheckedChange = {
                                    onUpdateQualityBundles(patient, patient.bundleHobElevated, patient.bundleOralCare, it, patient.bundleCatheterCare)
                                }
                            )
                            QualityCheckRow(
                                label = strings.catheterCareLabel,
                                checked = patient.bundleCatheterCare,
                                onCheckedChange = {
                                    onUpdateQualityBundles(patient, patient.bundleHobElevated, patient.bundleOralCare, patient.bundleHandHygiene, it)
                                }
                            )
                        }
                    }

                    // Infection Lab & Notes Box
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = infBg.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, infBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = infection.summaryText,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = infText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "${strings.tempLabel}: ${RiskAnalysisEngine.formatTemp(patient.temperatureCelsius)}°C",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "${strings.wbcLabel} ${patient.wbcCount} ×10³/µL",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (patient.infectionNotes.isNotBlank()) {
                                Text(
                                    text = "${strings.infectionNotesPrefix} ${patient.infectionNotes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Invasive Devices List
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${strings.devicesHeader} (${devices.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedButton(
                            onClick = { showAddDeviceDialog = true },
                            modifier = Modifier.testTag("add_device_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.addDeviceBtn)
                        }
                    }

                    if (devices.isEmpty()) {
                        Text(
                            text = strings.noDevicesMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            devices.forEach { device ->
                                DeviceRowCard(
                                    device = device,
                                    nowMillis = nowMillis,
                                    language = language,
                                    onToggleActive = { onToggleDeviceActive(device) },
                                    onRemove = { onRemoveDevice(device.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 6. Pressure Ulcer Braden Calculator
            item {
                val pressure = analysis.pressureUlcer
                val (riskText, riskBg, riskBorder) = riskColorsFor(pressure.riskLevel)

                ClinicalSectionCard(
                    title = strings.bradenTitle,
                    subtitle = strings.bradenSubtitle,
                    icon = Icons.Rounded.AirlineSeatIndividualSuite,
                    headerAction = {
                        RiskBadge(level = pressure.riskLevel, useShortLabel = true)
                    }
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = riskBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, riskBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${strings.totalScoreLabel} ${pressure.totalScore} / ${pressure.maxScore}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = riskText
                                    )
                                    val intervalText = if (isAr) {
                                        when (pressure.recommendedIntervalHours) {
                                            2 -> "ساعتين"
                                            3 -> "3 ساعات"
                                            else -> "4 ساعات"
                                        }
                                    } else {
                                        "${pressure.recommendedIntervalHours} hours"
                                    }
                                    Text(
                                        text = "${strings.recommendationPrefix} $intervalText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Text(
                                        text = pressure.turnStatusText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (pressure.isTurnOverdue) riskText else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${strings.lastRecordedTurn} ${RiskAnalysisEngine.formatDateTime(patient.lastTurnTimeMillis, language)} (${RiskAnalysisEngine.formatRelativeTime(patient.lastTurnTimeMillis, nowMillis, language)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = {
                                    onRecordTurn(patient)
                                    scope.launch {
                                        snackbarHostState.showSnackbar(strings.turnRecordedSnackbar)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("record_turn_button"),
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.markTurnNow, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    BradenFactorSelector(
                        label = if (isAr) "1. الإحساس الحسي" else "1. Sensory Perception",
                        selectedScore = patient.sensoryScore,
                        options = if (isAr) {
                            listOf(1 to "محدود تماماً", 2 to "محدود جداً", 3 to "محدود قليلاً", 4 to "طبيعي")
                        } else {
                            listOf(1 to "Completely Limited", 2 to "Very Limited", 3 to "Slightly Limited", 4 to "No Impairment")
                        },
                        onSelect = { onUpdateBraden(patient, it, patient.moistureScore, patient.mobilityScore, patient.nutritionScore, patient.frictionScore) }
                    )
                    BradenFactorSelector(
                        label = if (isAr) "2. الرطوبة الجلدية" else "2. Skin Moisture",
                        selectedScore = patient.moistureScore,
                        options = if (isAr) {
                            listOf(1 to "رطب باستمرار", 2 to "رطب غالباً", 3 to "أحياناً", 4 to "جاف غالباً")
                        } else {
                            listOf(1 to "Constantly Moist", 2 to "Very Moist", 3 to "Occasionally Moist", 4 to "Rarely Moist")
                        },
                        onSelect = { onUpdateBraden(patient, patient.sensoryScore, it, patient.mobilityScore, patient.nutritionScore, patient.frictionScore) }
                    )
                    BradenFactorSelector(
                        label = if (isAr) "3. الحركة" else "3. Mobility",
                        selectedScore = patient.mobilityScore,
                        options = if (isAr) {
                            listOf(1 to "ثابت تماماً", 2 to "محدود جداً", 3 to "محدود قليلاً", 4 to "لا قيود")
                        } else {
                            listOf(1 to "Immobile", 2 to "Very Limited", 3 to "Slightly Limited", 4 to "No Limitations")
                        },
                        onSelect = { onUpdateBraden(patient, patient.sensoryScore, patient.moistureScore, it, patient.nutritionScore, patient.frictionScore) }
                    )
                    BradenFactorSelector(
                        label = if (isAr) "4. التغذية" else "4. Nutrition",
                        selectedScore = patient.nutritionScore,
                        options = if (isAr) {
                            listOf(1 to "سيئة جداً", 2 to "غير كافية", 3 to "كافية", 4 to "ممتازة")
                        } else {
                            listOf(1 to "Very Poor", 2 to "Inadequate", 3 to "Adequate", 4 to "Excellent")
                        },
                        onSelect = { onUpdateBraden(patient, patient.sensoryScore, patient.moistureScore, patient.mobilityScore, it, patient.frictionScore) }
                    )
                    BradenFactorSelector(
                        label = if (isAr) "5. الاحتكاك والقص" else "5. Friction & Shear",
                        selectedScore = patient.frictionScore,
                        options = if (isAr) {
                            listOf(1 to "مشكلة واضحة", 2 to "محتملة", 3 to "لا مشكلة")
                        } else {
                            listOf(1 to "Problem", 2 to "Potential Problem", 3 to "No Apparent Problem")
                        },
                        onSelect = { onUpdateBraden(patient, patient.sensoryScore, patient.moistureScore, patient.mobilityScore, patient.nutritionScore, it) }
                    )
                }
            }

            // 7. Nursing & Clinical Notes
            item {
                ClinicalSectionCard(
                    title = strings.nursingNotesTitle,
                    subtitle = strings.nursingNotesSubtitle,
                    icon = Icons.AutoMirrored.Rounded.NoteAdd
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NoteCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = newNoteCategory == category,
                                    onClick = { newNoteCategory = category },
                                    label = { Text(strings.noteCategoryLabel(category)) }
                                )
                            }
                        }

                        BilingualTextField(
                            value = newNoteAuthor,
                            onValueChange = { newNoteAuthor = it },
                            label = strings.staffNameLabel
                        )

                        BilingualTextField(
                            value = newNoteContent,
                            onValueChange = { newNoteContent = it },
                            label = strings.noteInputLabel,
                            singleLine = false,
                            minLines = 2,
                            maxLines = 4,
                            quickSuggestions = if (isAr) {
                                listOf("المريض مستقر", "تم تغيير الوضع", "سحب مزارع", "تحسن التشبع")
                            } else {
                                listOf("Stable vitals", "Repositioned", "Cultures sent", "SpO2 improved")
                            },
                            fieldModifier = Modifier.testTag("nursing_note_input")
                        )

                        Button(
                            onClick = {
                                if (newNoteContent.isNotBlank()) {
                                    onAddNote(patient.id, newNoteAuthor, newNoteCategory, newNoteContent)
                                    newNoteContent = ""
                                    scope.launch {
                                        snackbarHostState.showSnackbar(strings.noteSavedMsg)
                                    }
                                }
                            },
                            enabled = newNoteContent.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_note_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text(strings.saveNoteBtn, style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (notes.isEmpty()) {
                        Text(
                            text = strings.noNotesMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            notes.forEach { note ->
                                NursingNoteItemCard(note = note, language = language)
                            }
                        }
                    }
                }
            }

            item {
                PrototypeDisclaimerBanner()
            }
        }
    }

    if (showEditVitalsDialog) {
        EditVitalsDialog(
            patient = patient,
            onDismiss = { showEditVitalsDialog = false },
            onSave = { sys, dia, hr, temp, spo2, rr ->
                onUpdateVitals(patient, sys, dia, hr, temp, spo2, rr)
                showEditVitalsDialog = false
            }
        )
    }

    if (showEditVentDialog) {
        EditVentilatorDialog(
            patient = patient,
            onDismiss = { showEditVentDialog = false },
            onSave = { isOn, mode ->
                onUpdateVentilator(patient, isOn, mode)
                showEditVentDialog = false
            }
        )
    }

    if (showEditInfectionDialog) {
        EditInfectionDialog(
            patient = patient,
            onDismiss = { showEditInfectionDialog = false },
            onSave = { wbc, notes ->
                onUpdateInfection(patient, wbc, notes)
                showEditInfectionDialog = false
            }
        )
    }

    if (showAddDeviceDialog) {
        AddDeviceDialog(
            onDismiss = { showAddDeviceDialog = false },
            onSave = { type, days, site ->
                onAddDevice(patient.id, type, days, site)
                showAddDeviceDialog = false
            }
        )
    }

    if (showAddMedicationDialog) {
        AddMedicationDialog(
            onDismiss = { showAddMedicationDialog = false },
            onSave = { name, dose, route, intervalHours, dueInHours ->
                onAddMedication(patient.id, name, dose, route, intervalHours, dueInHours)
                showAddMedicationDialog = false
            }
        )
    }

    medToRecord?.let { med ->
        RecordMedicationGivenDialog(
            medication = med,
            defaultNurse = strings.defaultNurseName,
            onDismiss = { medToRecord = null },
            onConfirm = { nurse, notes ->
                onRecordMedicationGiven(med, nurse, notes)
                medToRecord = null
                scope.launch { snackbarHostState.showSnackbar(strings.givenRecordedMsg) }
            }
        )
    }
}

@Composable
private fun QualityCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MedicationLogRow(
    log: MedicationLogEntity,
    language: AppLanguage
) {
    val clinical = LocalClinicalColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = clinical.stableContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, clinical.stableBorder)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${log.medicationName} (${log.dose})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = clinical.stableText
                )
                Text(
                    text = RiskAnalysisEngine.formatDateTime(log.givenAtMillis, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = if (language == AppLanguage.AR) "تم الإعطاء بواسطة: ${log.givenBy}" else "Administered by: ${log.givenBy}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (log.notes.isNotBlank()) {
                Text(
                    text = log.notes,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun BradenFactorSelector(
    label: String,
    selectedScore: Int,
    options: List<Pair<Int, String>>,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (score, text) ->
                val isSelected = selectedScore == score
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(score) },
                    label = {
                        Text(
                            text = "$text ($score)",
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }
    }
}

@Composable
private fun DeviceRowCard(
    device: MedicalDeviceEntity,
    nowMillis: Long,
    language: AppLanguage,
    onToggleActive: () -> Unit,
    onRemove: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clinical = LocalClinicalColors.current
    val isAr = language == AppLanguage.AR
    val daysInstalled = ((nowMillis - device.insertedAtMillis) / 86_400_000L).toInt().coerceAtLeast(0)
    val isProlonged = device.isActive && daysInstalled >= device.deviceType.alertDaysThreshold

    val bgColor = when {
        !device.isActive -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        isProlonged -> clinical.criticalContainer.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
    val borderColor = if (isProlonged) clinical.criticalBorder else MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MedicalServices,
                        contentDescription = null,
                        tint = if (isProlonged) clinical.criticalText else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = strings.deviceLabel(device.deviceType),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) {
                                "تاريخ التركيب: ${RiskAnalysisEngine.formatDateShort(device.insertedAtMillis, language)} • منذ $daysInstalled ${if (daysInstalled == 1) "يوم" else "أيام"}"
                            } else {
                                "Inserted: ${RiskAnalysisEngine.formatDateShort(device.insertedAtMillis, language)} • $daysInstalled day(s)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onToggleActive) {
                        Text(if (device.isActive) strings.activeStatus else strings.removedStatus)
                    }
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteDeviceDesc,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (device.siteOrNotes.isNotBlank()) {
                Text(
                    text = device.siteOrNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (isProlonged) {
                Text(
                    text = if (isAr) {
                        "تنبيه المدة: تجاوز الحد المرجعي (${device.deviceType.alertDaysThreshold} أيام) — يرجى مراجعة ضرورة الإبقاء أو الاستبدال."
                    } else {
                        "Duration alert: Exceeded ${device.deviceType.alertDaysThreshold} days — review necessity or replace."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = clinical.criticalText
                )
            }
        }
    }
}

@Composable
private fun NursingNoteItemCard(
    note: NursingNoteEntity,
    language: AppLanguage
) {
    val strings = LocalAppStrings.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = strings.noteCategoryLabel(note.category),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = RiskAnalysisEngine.formatDateTime(note.createdAtMillis, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${strings.byAuthorPrefix} ${note.authorName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditVitalsDialog(
    patient: PatientEntity,
    onDismiss: () -> Unit,
    onSave: (Int, Int, Int, Double, Int, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var sys by remember { mutableStateOf(patient.bloodPressureSys.toString()) }
    var dia by remember { mutableStateOf(patient.bloodPressureDia.toString()) }
    var hr by remember { mutableStateOf(patient.heartRate.toString()) }
    var temp by remember { mutableStateOf(RiskAnalysisEngine.formatTemp(patient.temperatureCelsius)) }
    var spo2 by remember { mutableStateOf(patient.spo2.toString()) }
    var rr by remember { mutableStateOf(patient.respiratoryRate.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "تحديث العلامات الحيوية" else "Update Vital Signs", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sys,
                        onValueChange = { sys = it },
                        label = { Text(if (isAr) "الانقباضي" else "SBP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dia,
                        onValueChange = { dia = it },
                        label = { Text(if (isAr) "الانبساطي" else "DBP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hr,
                        onValueChange = { hr = it },
                        label = { Text(strings.hrLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = spo2,
                        onValueChange = { spo2 = it },
                        label = { Text("SpO2 %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = temp,
                        onValueChange = { temp = it },
                        label = { Text("${strings.tempLabel} °C") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rr,
                        onValueChange = { rr = it },
                        label = { Text(strings.rrLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        sys.toIntOrNull()?.coerceIn(40, 260) ?: patient.bloodPressureSys,
                        dia.toIntOrNull()?.coerceIn(20, 160) ?: patient.bloodPressureDia,
                        hr.toIntOrNull()?.coerceIn(20, 240) ?: patient.heartRate,
                        temp.toDoubleOrNull()?.coerceIn(33.0, 43.0) ?: patient.temperatureCelsius,
                        spo2.toIntOrNull()?.coerceIn(40, 100) ?: patient.spo2,
                        rr.toIntOrNull()?.coerceIn(5, 60) ?: patient.respiratoryRate
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun EditVentilatorDialog(
    patient: PatientEntity,
    onDismiss: () -> Unit,
    onSave: (Boolean, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var isOn by remember { mutableStateOf(patient.isOnVentilator) }
    var mode by remember { mutableStateOf(patient.ventilatorMode.ifBlank { "SIMV • FiO2 50% • PEEP 5" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إعدادات جهاز التنفس الصناعي" else "Mechanical Ventilator Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(strings.onVentilatorLabel, style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isOn, onCheckedChange = { isOn = it })
                }
                if (isOn) {
                    BilingualTextField(
                        value = mode,
                        onValueChange = { mode = it },
                        label = if (isAr) "وضع التنفس / FiO2 / PEEP" else "Mode / FiO2 / PEEP",
                        quickSuggestions = listOf("SIMV", "AC/VC", "PSV", "CPAP")
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(isOn, mode) }) { Text(strings.save) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun EditInfectionDialog(
    patient: PatientEntity,
    onDismiss: () -> Unit,
    onSave: (Double, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    var wbc by remember { mutableStateOf(patient.wbcCount.toString()) }
    var notes by remember { mutableStateOf(patient.infectionNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "تحديث مؤشرات العدوى" else "Update Infection Indicators", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = wbc,
                    onValueChange = { wbc = it },
                    label = { Text("${strings.wbcLabel} (×10³/µL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                BilingualTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = if (isAr) "ملاحظات مكافحة العدوى والمزارع" else "Infection Control & Culture Notes",
                    singleLine = false,
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        wbc.toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: patient.wbcCount,
                        notes
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun AddDeviceDialog(
    onDismiss: () -> Unit,
    onSave: (DeviceType, Int, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    var selectedType by remember { mutableStateOf(DeviceType.URINARY_CATHETER) }
    var daysText by remember { mutableStateOf("0") }
    var siteNotes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إضافة قسطرة أو جهاز طبي" else "Add Catheter or Medical Device", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (isAr) "نوع الجهاز:" else "Device Type:", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DeviceType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = {
                                Text(
                                    if (isAr) "${strings.deviceLabel(type)} (تنبيه بعد ${type.alertDaysThreshold} أيام)"
                                    else "${strings.deviceLabel(type)} (Alert >= ${type.alertDaysThreshold}d)"
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                OutlinedTextField(
                    value = daysText,
                    onValueChange = { daysText = it },
                    label = { Text(if (isAr) "عدد أيام التركيب حتى الآن (0 لليوم)" else "Days in place so far (0 for today)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                BilingualTextField(
                    value = siteNotes,
                    onValueChange = { siteNotes = it },
                    label = if (isAr) "موضع التركيب / ملاحظات" else "Insertion Site / Notes",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedType,
                        daysText.toIntOrNull()?.coerceIn(0, 90) ?: 0,
                        siteNotes
                    )
                }
            ) {
                Text(strings.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun AddMedicationDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var name by remember { mutableStateOf("") }
    var dose by remember { mutableStateOf("1g") }
    var route by remember { mutableStateOf("IV") }
    var intervalHours by remember { mutableStateOf("8") }
    var dueInHours by remember { mutableStateOf("0") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isAr) "إضافة دواء لجدول المريض" else "Add Scheduled Medication", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BilingualTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = if (isAr) "اسم الدواء (عربي / إنجليزي)" else "Medication Name (AR / EN)",
                    quickSuggestions = listOf("Meropenem", "Vancomycin", "Enoxaparin", "Omeprazole", "باراسيتامول"),
                    fieldModifier = Modifier.testTag("new_med_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dose,
                        onValueChange = { dose = it },
                        label = { Text(if (isAr) "الجرعة" else "Dose") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    BilingualTextField(
                        value = route,
                        onValueChange = { route = it },
                        label = if (isAr) "طريقة الإعطاء" else "Route",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = intervalHours,
                        onValueChange = { intervalHours = it },
                        label = { Text(if (isAr) "التكرار (كل ساعة)" else "Every (hours)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueInHours,
                        onValueChange = { dueInHours = it },
                        label = { Text(if (isAr) "الجرعة القادمة بعد (س)" else "Next due in (h)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMsg = if (isAr) "يرجى إدخال اسم الدواء" else "Please enter medication name"
                        return@Button
                    }
                    onSave(
                        name,
                        dose.ifBlank { "1 dose" },
                        route.ifBlank { "IV" },
                        intervalHours.toIntOrNull()?.coerceIn(1, 72) ?: 8,
                        dueInHours.toIntOrNull()?.coerceIn(0, 48) ?: 0
                    )
                },
                modifier = Modifier.testTag("confirm_add_med_button")
            ) {
                Text(strings.add)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun RecordMedicationGivenDialog(
    medication: MedicationEntity,
    defaultNurse: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR
    var nurseName by remember { mutableStateOf(defaultNurse) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isAr) "توثيق إعطاء الدواء" else "Confirm Medication Administration",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${medication.name} • ${medication.dose} (${medication.route})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                BilingualTextField(
                    value = nurseName,
                    onValueChange = { nurseName = it },
                    label = strings.staffNameLabel
                )
                BilingualTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = if (isAr) "ملاحظات الإعطاء (اختياري)" else "Administration Notes (Optional)",
                    singleLine = false,
                    quickSuggestions = if (isAr) {
                        listOf("تم الإعطاء وريدياً", "تمت المراقبة بدون حساسية")
                    } else {
                        listOf("Given IV slowly", "Tolerated well")
                    }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nurseName, notes) },
                modifier = Modifier.testTag("confirm_record_med_button")
            ) {
                Text(strings.markGivenBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
