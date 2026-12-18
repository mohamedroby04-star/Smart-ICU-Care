package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.CreatorWatermarkOverlay
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.PatientDetailScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.SmartCareTheme
import com.example.ui.viewmodel.SmartCareUiState
import com.example.ui.viewmodel.SmartCareViewModel

private enum class AppScreen {
    WELCOME,
    MAIN
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: SmartCareViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            SmartCareTheme(language = uiState.language) {
                Box(modifier = Modifier.fillMaxSize()) {
                    SmartCareApp(
                        uiState = uiState,
                        viewModel = viewModel
                    )
                    CreatorWatermarkOverlay()
                }
            }
        }
    }
}

@Composable
fun SmartCareApp(
    uiState: SmartCareUiState,
    viewModel: SmartCareViewModel
) {
    val strings = LocalAppStrings.current
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.WELCOME) }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "root_screen_transition"
    ) { screen ->
        when (screen) {
            AppScreen.WELCOME -> {
                WelcomeScreen(
                    onEnterDashboard = { currentScreen = AppScreen.MAIN },
                    onToggleLanguage = viewModel::toggleLanguage
                )
            }

            AppScreen.MAIN -> {
                if (uiState.isLoading) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isExpanded = maxWidth >= 840.dp
                        val selectedPatient = uiState.selectedPatient
                            ?: if (isExpanded) uiState.filteredPatients.firstOrNull() else null

                        if (isExpanded) {
                            BackHandler {
                                currentScreen = AppScreen.WELCOME
                            }
                            Row(modifier = Modifier.fillMaxSize()) {
                                DashboardScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterSelect = viewModel::selectFilter,
                                    onPatientClick = { id -> viewModel.selectPatient(id) },
                                    onNavigateWelcome = { currentScreen = AppScreen.WELCOME },
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onAddPatient = { name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode ->
                                        viewModel.addPatient(
                                            name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode,
                                            onCreated = { newId -> viewModel.selectPatient(newId) }
                                        )
                                    },
                                    isSplitView = true,
                                    modifier = Modifier
                                        .width(410.dp)
                                        .fillMaxHeight()
                                )

                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    if (selectedPatient != null) {
                                        PatientDetailScreen(
                                            analyzedPatient = selectedPatient,
                                            nowMillis = uiState.currentTimeMillis,
                                            showBackButton = false,
                                            onBack = { viewModel.selectPatient(null) },
                                            onToggleLanguage = viewModel::toggleLanguage,
                                            onUpdateVitals = viewModel::updateVitals,
                                            onUpdateBraden = viewModel::updateBradenScores,
                                            onRecordTurn = { viewModel.recordTurnCompleted(it) },
                                            onUpdateVentilator = viewModel::updateVentilatorStatus,
                                            onRecordCircuitChanged = viewModel::recordVentCircuitChanged,
                                            onRecordHumidifierChanged = viewModel::recordHumidifierWaterChanged,
                                            onUpdateQualityBundles = viewModel::updateQualityBundles,
                                            onUpdateInfection = viewModel::updateInfectionData,
                                            onAddDevice = viewModel::addDevice,
                                            onToggleDeviceActive = viewModel::toggleDeviceActive,
                                            onRemoveDevice = viewModel::removeDevice,
                                            onAddMedication = viewModel::addMedication,
                                            onRecordMedicationGiven = viewModel::recordMedicationGiven,
                                            onDeleteMedication = viewModel::deleteMedication,
                                            onAddNote = viewModel::addNursingNote
                                        )
                                    } else {
                                        Surface(
                                            modifier = Modifier.fillMaxSize(),
                                            color = MaterialTheme.colorScheme.background
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(24.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = strings.selectPatientPrompt,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            if (selectedPatient != null) {
                                BackHandler {
                                    viewModel.selectPatient(null)
                                }
                                PatientDetailScreen(
                                    analyzedPatient = selectedPatient,
                                    nowMillis = uiState.currentTimeMillis,
                                    showBackButton = true,
                                    onBack = { viewModel.selectPatient(null) },
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onUpdateVitals = viewModel::updateVitals,
                                    onUpdateBraden = viewModel::updateBradenScores,
                                    onRecordTurn = { viewModel.recordTurnCompleted(it) },
                                    onUpdateVentilator = viewModel::updateVentilatorStatus,
                                    onRecordCircuitChanged = viewModel::recordVentCircuitChanged,
                                    onRecordHumidifierChanged = viewModel::recordHumidifierWaterChanged,
                                    onUpdateQualityBundles = viewModel::updateQualityBundles,
                                    onUpdateInfection = viewModel::updateInfectionData,
                                    onAddDevice = viewModel::addDevice,
                                    onToggleDeviceActive = viewModel::toggleDeviceActive,
                                    onRemoveDevice = viewModel::removeDevice,
                                    onAddMedication = viewModel::addMedication,
                                    onRecordMedicationGiven = viewModel::recordMedicationGiven,
                                    onDeleteMedication = viewModel::deleteMedication,
                                    onAddNote = viewModel::addNursingNote
                                )
                            } else {
                                BackHandler {
                                    currentScreen = AppScreen.WELCOME
                                }
                                DashboardScreen(
                                    uiState = uiState,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onFilterSelect = viewModel::selectFilter,
                                    onPatientClick = { id -> viewModel.selectPatient(id) },
                                    onNavigateWelcome = { currentScreen = AppScreen.WELCOME },
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onAddPatient = { name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode ->
                                        viewModel.addPatient(
                                            name, bed, age, gender, diag, sys, dia, hr, temp, spo2, rr, wbc, onVent, ventMode,
                                            onCreated = { newId -> viewModel.selectPatient(newId) }
                                        )
                                    },
                                    isSplitView = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
