package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AirlineSeatIndividualSuite
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Coronavirus
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.RiskAnalysisEngine
import com.example.domain.model.DashboardFilter
import com.example.domain.model.RiskLevel
import com.example.ui.components.BilingualTextField
import com.example.ui.components.LanguageToggleButton
import com.example.ui.components.PrototypeDisclaimerBanner
import com.example.ui.components.RiskBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalClinicalColors
import com.example.ui.viewmodel.AnalyzedPatient
import com.example.ui.viewmodel.SmartCareUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: SmartCareUiState,
    onSearchChange: (String) -> Unit,
    onFilterSelect: (DashboardFilter) -> Unit,
    onPatientClick: (Long) -> Unit,
    onNavigateWelcome: () -> Unit,
    onToggleLanguage: () -> Unit,
    onAddPatient: (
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
        ventilatorMode: String
    ) -> Unit,
    modifier: Modifier = Modifier,
    isSplitView: Boolean = false
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.dashboardTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.dashboardSubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateWelcome,
                        modifier = Modifier.testTag("home_welcome_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = strings.backToWelcome
                        )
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
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_patient_button"),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = strings.addPatient,
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        val clinical = LocalClinicalColors.current

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWideList = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Summary KPI Cards (4 in row on wide, 2x2 on narrow/split sidebar)
                item {
                    if (isWideList && !isSplitView) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SummaryStatCard(
                                title = strings.totalPatients,
                                value = uiState.summary.totalPatients.toString(),
                                icon = Icons.Rounded.Groups,
                                accentColor = MaterialTheme.colorScheme.primary,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatCard(
                                title = strings.criticalCases,
                                value = uiState.summary.criticalPatients.toString(),
                                icon = Icons.Rounded.ErrorOutline,
                                accentColor = clinical.criticalText,
                                containerColor = clinical.criticalContainer.copy(alpha = 0.65f),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatCard(
                                title = strings.turnAlerts,
                                value = uiState.summary.turnAlertsCount.toString(),
                                icon = Icons.Rounded.AirlineSeatIndividualSuite,
                                accentColor = clinical.moderateText,
                                containerColor = clinical.moderateContainer.copy(alpha = 0.65f),
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatCard(
                                title = strings.infectionAlerts,
                                value = uiState.summary.activeInfectionAlertsCount.toString(),
                                icon = Icons.Rounded.Coronavirus,
                                accentColor = MaterialTheme.colorScheme.secondary,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryStatCard(
                                    title = strings.totalPatients,
                                    value = uiState.summary.totalPatients.toString(),
                                    icon = Icons.Rounded.Groups,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatCard(
                                    title = strings.criticalCases,
                                    value = uiState.summary.criticalPatients.toString(),
                                    icon = Icons.Rounded.ErrorOutline,
                                    accentColor = clinical.criticalText,
                                    containerColor = clinical.criticalContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SummaryStatCard(
                                    title = strings.turnAlerts,
                                    value = uiState.summary.turnAlertsCount.toString(),
                                    icon = Icons.Rounded.AirlineSeatIndividualSuite,
                                    accentColor = clinical.moderateText,
                                    containerColor = clinical.moderateContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f)
                                )
                                SummaryStatCard(
                                    title = strings.infectionAlerts,
                                    value = uiState.summary.activeInfectionAlertsCount.toString(),
                                    icon = Icons.Rounded.Coronavirus,
                                    accentColor = MaterialTheme.colorScheme.secondary,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // Search Bar (Supports Arabic & English typing + built-in Arabic keyboard)
                item {
                    BilingualTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        label = "",
                        placeholder = strings.searchPlaceholder,
                        fieldModifier = Modifier.testTag("patient_search_input"),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null
                            )
                        },
                        extraTrailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                            {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Clear,
                                        contentDescription = strings.clearSearch
                                    )
                                }
                            }
                        } else null
                    )
                }

                // Filter Chips Row
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DashboardFilter.entries.forEach { filter ->
                            val selected = uiState.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterSelect(filter) },
                                label = {
                                    Text(
                                        text = strings.filterLabel(filter),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }

                // Patients List or Empty State
                if (uiState.filteredPatients.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = strings.noMatchingPatients,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.tryClearFilter,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredPatients,
                        key = { it.details.patient.id }
                    ) { analyzed ->
                        PatientDashboardCard(
                            analyzed = analyzed,
                            nowMillis = uiState.currentTimeMillis,
                            language = language,
                            isSelected = isSplitView && uiState.selectedPatientId == analyzed.details.patient.id,
                            onClick = { onPatientClick(analyzed.details.patient.id) }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    PrototypeDisclaimerBanner()
                }
            }
        }
    }

    if (showAddDialog) {
        AddPatientDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode ->
                onAddPatient(name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(containerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PatientDashboardCard(
    analyzed: AnalyzedPatient,
    nowMillis: Long,
    language: AppLanguage,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val patient = analyzed.details.patient
    val analysis = analyzed.analysis
    val clinical = LocalClinicalColors.current

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("patient_card_${patient.id}")
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = borderStroke,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 3.dp else 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Bed Badge + Name + Risk Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = patient.bedNumber,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = patient.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${patient.age} ${strings.yearsOld} • ${patient.gender}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                RiskBadge(level = analysis.overallRisk)
            }

            // Diagnosis
            Text(
                text = patient.diagnosis,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Mini Vitals Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniVitalPill(
                    label = "SpO2",
                    value = "${patient.spo2}%",
                    isAlert = patient.spo2 < 92,
                    modifier = Modifier.weight(1f)
                )
                MiniVitalPill(
                    label = strings.tempLabel,
                    value = "${RiskAnalysisEngine.formatTemp(patient.temperatureCelsius)}°",
                    isAlert = patient.temperatureCelsius >= 38.0,
                    modifier = Modifier.weight(1f)
                )
                MiniVitalPill(
                    label = strings.bpLabel,
                    value = "${patient.bloodPressureSys}/${patient.bloodPressureDia}",
                    isAlert = patient.bloodPressureSys < 90 || patient.bloodPressureSys > 165,
                    modifier = Modifier.weight(1f)
                )
            }

            // Clinical Quick Chips: Ventilator, Quality %, Overdue Meds, Infection
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (patient.isOnVentilator) {
                    StatusChipPill(
                        icon = Icons.Rounded.Air,
                        text = if (language == AppLanguage.AR) "تنفس صناعي" else "Ventilator",
                        textColor = MaterialTheme.colorScheme.primary,
                        bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    )
                }
                StatusChipPill(
                    icon = Icons.Rounded.Verified,
                    text = if (language == AppLanguage.AR) "جودة ${analysis.quality.compliancePercent}%" else "Quality ${analysis.quality.compliancePercent}%",
                    textColor = if (analysis.quality.compliancePercent == 100) clinical.stableText else clinical.moderateText,
                    bgColor = if (analysis.quality.compliancePercent == 100) clinical.stableContainer else clinical.moderateContainer
                )
                if (analysis.overdueMedicationsCount > 0) {
                    StatusChipPill(
                        icon = Icons.Rounded.Medication,
                        text = if (language == AppLanguage.AR) "دواء مستحق (${analysis.overdueMedicationsCount})" else "Med Due (${analysis.overdueMedicationsCount})",
                        textColor = clinical.criticalText,
                        bgColor = clinical.criticalContainer
                    )
                }
                if (analysis.infection.hasInfectionAlert) {
                    StatusChipPill(
                        icon = Icons.Rounded.WarningAmber,
                        text = strings.infectionAlertChip,
                        textColor = if (analysis.infection.riskLevel == RiskLevel.CRITICAL) clinical.criticalText else clinical.moderateText,
                        bgColor = if (analysis.infection.riskLevel == RiskLevel.CRITICAL) clinical.criticalContainer else clinical.moderateContainer
                    )
                }
            }

            // Footer: Last Turn Time
            val turnColor = when {
                analysis.pressureUlcer.isTurnOverdue -> clinical.criticalText
                analysis.pressureUlcer.minutesUntilTurn <= 25 -> clinical.moderateText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = turnColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${strings.lastTurnPrefix} ${RiskAnalysisEngine.formatRelativeTime(patient.lastTurnTimeMillis, nowMillis, language)} • ${analysis.pressureUlcer.turnStatusText}",
                    style = MaterialTheme.typography.labelMedium,
                    color = turnColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatusChipPill(
    icon: ImageVector,
    text: String,
    textColor: Color,
    bgColor: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}

@Composable
private fun MiniVitalPill(
    label: String,
    value: String,
    isAlert: Boolean,
    modifier: Modifier = Modifier
) {
    val clinical = LocalClinicalColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (isAlert) clinical.criticalContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) clinical.criticalText else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun AddPatientDialog(
    onDismiss: () -> Unit,
    onSave: (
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
        ventilatorMode: String
    ) -> Unit
) {
    val strings = LocalAppStrings.current
    val isAr = strings.language == AppLanguage.AR

    var name by remember { mutableStateOf("") }
    var bedNumber by remember { mutableStateOf("ICU-05") }
    var ageText by remember { mutableStateOf("55") }
    var gender by remember { mutableStateOf(strings.male) }
    var diagnosis by remember { mutableStateOf("") }
    var bpSysText by remember { mutableStateOf("120") }
    var bpDiaText by remember { mutableStateOf("78") }
    var hrText by remember { mutableStateOf("86") }
    var tempText by remember { mutableStateOf("37.1") }
    var spo2Text by remember { mutableStateOf("96") }
    var rrText by remember { mutableStateOf("18") }
    var wbcText by remember { mutableStateOf("8.5") }
    var onVentilator by remember { mutableStateOf(false) }
    var ventMode by remember { mutableStateOf("SIMV • FiO2 50% • PEEP 5") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isAr) "إضافة مريض جديد للرعاية المركزة" else "Add New ICU Patient",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BilingualTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = if (isAr) "اسم المريض (عربي / إنجليزي)" else "Patient Full Name (AR / EN)",
                    fieldModifier = Modifier.testTag("new_patient_name_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bedNumber,
                        onValueChange = { bedNumber = it; errorMsg = null },
                        label = { Text(if (isAr) "رقم السرير" else "Bed #") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it },
                        label = { Text(if (isAr) "العمر" else "Age") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(if (isAr) "الجنس:" else "Gender:", style = MaterialTheme.typography.labelLarge)
                    listOf(strings.male, strings.female).forEach { option ->
                        FilterChip(
                            selected = gender == option,
                            onClick = { gender = option },
                            label = { Text(option) }
                        )
                    }
                }
                BilingualTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it; errorMsg = null },
                    label = if (isAr) "التشخيص المختصر (عربي / إنجليزي)" else "Primary Diagnosis (AR / EN)",
                    singleLine = false,
                    quickSuggestions = if (isAr) {
                        listOf("فشل تنفسي حاد", "صدمة إنتانية", "التهاب رئوي", "ما بعد جراحة")
                    } else {
                        listOf("Respiratory Failure", "Septic Shock", "Pneumonia", "Post-Op")
                    },
                    fieldModifier = Modifier.testTag("new_patient_diagnosis_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) "على جهاز تنفس صناعي؟" else "On Mechanical Ventilator?",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Switch(
                        checked = onVentilator,
                        onCheckedChange = { onVentilator = it }
                    )
                }
                if (onVentilator) {
                    BilingualTextField(
                        value = ventMode,
                        onValueChange = { ventMode = it },
                        label = if (isAr) "إعدادات الجهاز (Mode / FiO2 / PEEP)" else "Ventilator Mode & Settings"
                    )
                }

                Text(
                    text = if (isAr) "العلامات الحيوية الأولية:" else "Initial Vital Signs:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bpSysText,
                        onValueChange = { bpSysText = it },
                        label = { Text(if (isAr) "الانقباضي" else "SBP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bpDiaText,
                        onValueChange = { bpDiaText = it },
                        label = { Text(if (isAr) "الانبساطي" else "DBP") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hrText,
                        onValueChange = { hrText = it },
                        label = { Text(strings.hrLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = spo2Text,
                        onValueChange = { spo2Text = it },
                        label = { Text("SpO2 %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = tempText,
                        onValueChange = { tempText = it },
                        label = { Text("${strings.tempLabel} °C") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rrText,
                        onValueChange = { rrText = it },
                        label = { Text(strings.rrLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = wbcText,
                    onValueChange = { wbcText = it },
                    label = { Text("${strings.wbcLabel} (×10³/µL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || bedNumber.isBlank() || diagnosis.isBlank()) {
                        errorMsg = if (isAr) "يرجى إدخال اسم المريض ورقم السرير والتشخيص." else "Please fill patient name, bed, and diagnosis."
                        return@Button
                    }
                    onSave(
                        name,
                        bedNumber,
                        ageText.toIntOrNull()?.coerceIn(1, 120) ?: 50,
                        gender,
                        diagnosis,
                        bpSysText.toIntOrNull()?.coerceIn(40, 260) ?: 120,
                        bpDiaText.toIntOrNull()?.coerceIn(20, 160) ?: 78,
                        hrText.toIntOrNull()?.coerceIn(20, 240) ?: 85,
                        tempText.toDoubleOrNull()?.coerceIn(33.0, 43.0) ?: 37.0,
                        spo2Text.toIntOrNull()?.coerceIn(40, 100) ?: 96,
                        rrText.toIntOrNull()?.coerceIn(5, 60) ?: 18,
                        wbcText.toDoubleOrNull()?.coerceIn(0.5, 100.0) ?: 8.0,
                        onVentilator,
                        ventMode
                    )
                },
                modifier = Modifier.testTag("confirm_add_patient_button")
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
