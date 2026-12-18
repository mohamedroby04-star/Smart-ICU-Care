package com.example.domain.engine

import com.example.data.local.MedicalDeviceEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PatientEntity
import com.example.data.local.PatientWithDetails
import com.example.domain.model.AlertSeverity
import com.example.domain.model.ClinicalRiskAnalysis
import com.example.domain.model.DashboardSummary
import com.example.domain.model.DeviceRiskStatus
import com.example.domain.model.InfectionAssessment
import com.example.domain.model.PressureUlcerAssessment
import com.example.domain.model.QualityAssessment
import com.example.domain.model.RiskLevel
import com.example.domain.model.SmartAlert
import com.example.domain.model.VentilatorAssessment
import com.example.ui.i18n.AppLanguage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object RiskAnalysisEngine {

    private const val MINUTE_MS = 60_000L
    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 86_400_000L

    fun analyzePatient(
        patient: PatientEntity,
        devices: List<MedicalDeviceEntity>,
        medications: List<MedicationEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.AR
    ): ClinicalRiskAnalysis {
        val pressureAssessment = evaluatePressureUlcer(patient, nowMillis, language)
        val infectionAssessment = evaluateInfection(patient, devices, nowMillis, language)
        val ventilatorAssessment = evaluateVentilator(patient, nowMillis)
        val qualityAssessment = evaluateQualityBundles(patient)
        val vitalsAbnormalities = evaluateVitals(patient, language)
        val overdueMeds = medications.count { it.nextDueAtMillis <= nowMillis }

        val smartAlerts = buildSmartAlerts(
            patient = patient,
            pressure = pressureAssessment,
            infection = infectionAssessment,
            ventilator = ventilatorAssessment,
            quality = qualityAssessment,
            overdueMeds = overdueMeds,
            vitalsIssues = vitalsAbnormalities,
            language = language
        )

        val overallRisk = when {
            vitalsAbnormalities.size >= 2 ||
                (vitalsAbnormalities.isNotEmpty() && infectionAssessment.hasInfectionAlert) ||
                (pressureAssessment.riskLevel == RiskLevel.CRITICAL && infectionAssessment.riskLevel == RiskLevel.CRITICAL) ||
                patient.spo2 < 90 ||
                patient.bloodPressureSys < 90 -> RiskLevel.CRITICAL

            pressureAssessment.riskLevel == RiskLevel.CRITICAL ||
                infectionAssessment.hasInfectionAlert ||
                vitalsAbnormalities.isNotEmpty() ||
                pressureAssessment.riskLevel == RiskLevel.MODERATE ||
                pressureAssessment.isTurnOverdue ||
                ventilatorAssessment.isCircuitOverdue ||
                ventilatorAssessment.isHumidifierOverdue ||
                overdueMeds > 0 -> RiskLevel.MODERATE

            else -> RiskLevel.STABLE
        }

        return ClinicalRiskAnalysis(
            overallRisk = overallRisk,
            pressureUlcer = pressureAssessment,
            infection = infectionAssessment,
            ventilator = ventilatorAssessment,
            quality = qualityAssessment,
            overdueMedicationsCount = overdueMeds,
            vitalsAbnormalities = vitalsAbnormalities,
            smartAlerts = smartAlerts
        )
    }

    fun evaluateVentilator(
        patient: PatientEntity,
        nowMillis: Long = System.currentTimeMillis()
    ): VentilatorAssessment {
        if (!patient.isOnVentilator) {
            return VentilatorAssessment(
                isOnVentilator = false,
                circuitDaysElapsed = 0,
                isCircuitOverdue = false,
                humidifierHoursElapsed = 0,
                isHumidifierOverdue = false
            )
        }
        val circuitAnchor = if (patient.ventCircuitChangedAtMillis > 0L) patient.ventCircuitChangedAtMillis else patient.admissionDateMillis
        val humidifierAnchor = if (patient.humidifierWaterChangedAtMillis > 0L) patient.humidifierWaterChangedAtMillis else patient.admissionDateMillis

        val circuitDays = ((nowMillis - circuitAnchor) / DAY_MS).toInt().coerceAtLeast(0)
        val humidifierHours = ((nowMillis - humidifierAnchor) / HOUR_MS).coerceAtLeast(0L)

        return VentilatorAssessment(
            isOnVentilator = true,
            circuitDaysElapsed = circuitDays,
            isCircuitOverdue = circuitDays >= 7,
            humidifierHoursElapsed = humidifierHours,
            isHumidifierOverdue = humidifierHours >= 24L
        )
    }

    fun evaluateQualityBundles(patient: PatientEntity): QualityAssessment {
        val checks = listOf(
            patient.bundleHobElevated,
            patient.bundleOralCare,
            patient.bundleHandHygiene,
            patient.bundleCatheterCare
        )
        val completed = checks.count { it }
        val total = checks.size
        val percent = ((completed.toFloat() / total.toFloat()) * 100f).toInt()
        return QualityAssessment(
            compliancePercent = percent,
            completedCount = completed,
            totalCount = total
        )
    }

    fun evaluatePressureUlcer(
        patient: PatientEntity,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.AR
    ): PressureUlcerAssessment {
        val total = (patient.sensoryScore +
            patient.moistureScore +
            patient.mobilityScore +
            patient.nutritionScore +
            patient.frictionScore).coerceIn(5, 19)

        val riskLevel = when {
            total <= 10 -> RiskLevel.CRITICAL
            total <= 14 -> RiskLevel.MODERATE
            else -> RiskLevel.STABLE
        }

        val intervalHours = when (riskLevel) {
            RiskLevel.CRITICAL -> 2
            RiskLevel.MODERATE -> 3
            RiskLevel.STABLE -> 4
        }

        val nextDueMillis = patient.lastTurnTimeMillis + intervalHours * HOUR_MS
        val diffMinutes = (nextDueMillis - nowMillis) / MINUTE_MS
        val isOverdue = diffMinutes <= 0

        val turnStatusText = if (language == AppLanguage.AR) {
            when {
                diffMinutes <= 0 -> "متأخر منذ ${formatMinutes(abs(diffMinutes), language)}"
                diffMinutes <= 25 -> "مستحق خلال ${formatMinutes(diffMinutes, language)}"
                else -> "الموعد القادم بعد ${formatMinutes(diffMinutes, language)}"
            }
        } else {
            when {
                diffMinutes <= 0 -> "Overdue by ${formatMinutes(abs(diffMinutes), language)}"
                diffMinutes <= 25 -> "Due in ${formatMinutes(diffMinutes, language)}"
                else -> "Next due in ${formatMinutes(diffMinutes, language)}"
            }
        }

        return PressureUlcerAssessment(
            totalScore = total,
            riskLevel = riskLevel,
            recommendedIntervalHours = intervalHours,
            nextTurnDueMillis = nextDueMillis,
            minutesUntilTurn = diffMinutes,
            isTurnOverdue = isOverdue,
            turnStatusText = turnStatusText
        )
    }

    fun evaluateInfection(
        patient: PatientEntity,
        devices: List<MedicalDeviceEntity>,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.AR
    ): InfectionAssessment {
        val feverAlert = patient.temperatureCelsius >= 38.0 || patient.temperatureCelsius < 36.0
        val wbcAlert = patient.wbcCount >= 11.5 || patient.wbcCount < 4.0

        val activeDevices = devices.filter { it.isActive }
        val deviceStatuses = activeDevices.map { device ->
            val days = ((nowMillis - device.insertedAtMillis) / DAY_MS).toInt().coerceAtLeast(0)
            val isProlonged = days >= device.deviceType.alertDaysThreshold
            val warning = if (isProlonged) {
                if (language == AppLanguage.AR) {
                    "مدة تركيب طويلة ($days أيام) — يتطلب تقييم الاستبدال ومكافحة العدوى"
                } else {
                    "Prolonged duration ($days days) — review necessity & infection risk"
                }
            } else {
                null
            }
            DeviceRiskStatus(
                deviceId = device.id,
                deviceType = device.deviceType,
                daysInstalled = days,
                isProlonged = isProlonged,
                warningText = warning
            )
        }

        val prolongedList = deviceStatuses.filter { it.isProlonged }
        val alertCount = (if (feverAlert) 1 else 0) +
            (if (wbcAlert) 1 else 0) +
            (if (prolongedList.isNotEmpty()) 1 else 0)

        val riskLevel = when {
            alertCount >= 2 || (feverAlert && wbcAlert) -> RiskLevel.CRITICAL
            alertCount == 1 -> RiskLevel.MODERATE
            else -> RiskLevel.STABLE
        }

        val hasAlert = alertCount >= 1

        val summary = if (language == AppLanguage.AR) {
            when {
                feverAlert && wbcAlert && prolongedList.isNotEmpty() -> {
                    val devNames = prolongedList.joinToString(" و") { it.deviceType.labelAr }
                    "اشتباه عدوى مرتفع: حرارة ${formatTemp(patient.temperatureCelsius)}°م وكرات بيضاء ${patient.wbcCount} مع طول مدة ($devNames)"
                }
                feverAlert && wbcAlert ->
                    "مؤشر عدوى نشطة: ارتفاع الحرارة (${formatTemp(patient.temperatureCelsius)}°م) وكرات الدم البيضاء (${patient.wbcCount})"
                prolongedList.isNotEmpty() -> {
                    val dev = prolongedList.first()
                    "تنبيه مدة الجهاز: ${dev.deviceType.labelAr} مركب منذ ${dev.daysInstalled} أيام"
                }
                feverAlert ->
                    "اضطراب درجة الحرارة (${formatTemp(patient.temperatureCelsius)}°م) — يوصى بالمتابعة وسحب مزارع"
                wbcAlert ->
                    "تغير في كرات الدم البيضاء (${patient.wbcCount} ×10³/µL) — يوصى بالمراجعة المخبرية"
                else ->
                    "مؤشرات العدوى ضمن النطاق المستقر ولا توجد أجهزة متجاوزة للمدة"
            }
        } else {
            when {
                feverAlert && wbcAlert && prolongedList.isNotEmpty() ->
                    "High infection suspicion: Temp ${formatTemp(patient.temperatureCelsius)}°C, WBC ${patient.wbcCount}, prolonged invasive device(s)"
                feverAlert && wbcAlert ->
                    "Active infection indicator: Temp ${formatTemp(patient.temperatureCelsius)}°C & WBC ${patient.wbcCount}"
                prolongedList.isNotEmpty() -> {
                    val dev = prolongedList.first()
                    "Device duration alert: ${dev.deviceType.name} in place for ${dev.daysInstalled} days"
                }
                feverAlert ->
                    "Temperature abnormality (${formatTemp(patient.temperatureCelsius)}°C) — consider cultures"
                wbcAlert ->
                    "Abnormal WBC count (${patient.wbcCount} ×10³/µL) — clinical review advised"
                else ->
                    "Infection indicators are within stable range; no prolonged devices"
            }
        }

        return InfectionAssessment(
            hasInfectionAlert = hasAlert,
            riskLevel = riskLevel,
            feverAlert = feverAlert,
            elevatedWbcAlert = wbcAlert,
            prolongedDevices = deviceStatuses,
            summaryText = summary
        )
    }

    fun evaluateVitals(patient: PatientEntity, language: AppLanguage = AppLanguage.AR): List<String> {
        val issues = mutableListOf<String>()
        val isAr = language == AppLanguage.AR
        if (patient.spo2 < 92) {
            issues.add(if (isAr) "انخفاض تشبع الأكسجين (SpO2: ${patient.spo2}%)" else "Low Oxygen Saturation (SpO2: ${patient.spo2}%)")
        }
        if (patient.bloodPressureSys < 90 || patient.bloodPressureSys > 165) {
            issues.add(if (isAr) "اضطراب ضغط الدم (${patient.bloodPressureSys}/${patient.bloodPressureDia} mmHg)" else "Abnormal BP (${patient.bloodPressureSys}/${patient.bloodPressureDia} mmHg)")
        }
        if (patient.heartRate > 110 || patient.heartRate < 55) {
            issues.add(if (isAr) "تغير معدل نبض القلب (${patient.heartRate} نبضة/د)" else "Abnormal Heart Rate (${patient.heartRate} bpm)")
        }
        if (patient.respiratoryRate > 24 || patient.respiratoryRate < 11) {
            issues.add(if (isAr) "تغير معدل التنفس (${patient.respiratoryRate} نفس/د)" else "Abnormal Resp. Rate (${patient.respiratoryRate}/min)")
        }
        if (patient.temperatureCelsius >= 38.0 || patient.temperatureCelsius < 36.0) {
            issues.add(if (isAr) "اضطراب الحرارة (${formatTemp(patient.temperatureCelsius)}°م)" else "Abnormal Temp (${formatTemp(patient.temperatureCelsius)}°C)")
        }
        return issues
    }

    private fun buildSmartAlerts(
        patient: PatientEntity,
        pressure: PressureUlcerAssessment,
        infection: InfectionAssessment,
        ventilator: VentilatorAssessment,
        quality: QualityAssessment,
        overdueMeds: Int,
        vitalsIssues: List<String>,
        language: AppLanguage
    ): List<SmartAlert> {
        val alerts = mutableListOf<SmartAlert>()
        val isAr = language == AppLanguage.AR

        if (pressure.riskLevel == RiskLevel.CRITICAL || pressure.riskLevel == RiskLevel.MODERATE) {
            val causes = if (isAr) {
                buildList {
                    if (patient.mobilityScore <= 2) add("قلة الحركة")
                    if (patient.moistureScore <= 2) add("زيادة الرطوبة")
                    if (patient.sensoryScore <= 2) add("ضعف الإحساس")
                    if (patient.nutritionScore <= 2) add("ضعف التغذية")
                    if (patient.frictionScore <= 2) add("الاحتكاك")
                }.joinToString(" و")
            } else {
                buildList {
                    if (patient.mobilityScore <= 2) add("limited mobility")
                    if (patient.moistureScore <= 2) add("excess moisture")
                    if (patient.sensoryScore <= 2) add("sensory deficit")
                    if (patient.nutritionScore <= 2) add("poor nutrition")
                    if (patient.frictionScore <= 2) add("friction/shear")
                }.joinToString(", ")
            }
            alerts.add(
                SmartAlert(
                    title = if (isAr) {
                        if (pressure.riskLevel == RiskLevel.CRITICAL) "احتمال مرتفع لقرح الفراش (${pressure.totalScore}/${pressure.maxScore})"
                        else "خطر متوسط لقرح الفراش (${pressure.totalScore}/${pressure.maxScore})"
                    } else {
                        if (pressure.riskLevel == RiskLevel.CRITICAL) "High Pressure Ulcer Risk (${pressure.totalScore}/${pressure.maxScore})"
                        else "Moderate Pressure Ulcer Risk (${pressure.totalScore}/${pressure.maxScore})"
                    },
                    description = if (isAr) {
                        val suffix = if (causes.isNotEmpty()) " بسبب $causes" else ""
                        "تقييم المريض يشير لقابلية قرح الفراش$suffix. التوصية: تغيير الوضع كل ${pressure.recommendedIntervalHours} ساعات."
                    } else {
                        val suffix = if (causes.isNotEmpty()) " driven by $causes" else ""
                        "Braden assessment indicates ulcer risk$suffix. Reposition every ${pressure.recommendedIntervalHours}h."
                    },
                    severity = if (pressure.riskLevel == RiskLevel.CRITICAL) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                )
            )
        }

        if (pressure.isTurnOverdue || pressure.minutesUntilTurn <= 25) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) {
                        if (pressure.isTurnOverdue) "تأخر موعد تغيير الوضع" else "اقتراب موعد تغيير الوضع"
                    } else {
                        if (pressure.isTurnOverdue) "Patient Turn Overdue" else "Repositioning Due Soon"
                    },
                    description = pressure.turnStatusText,
                    severity = if (pressure.isTurnOverdue) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                )
            )
        }

        if (ventilator.isOnVentilator && (ventilator.isCircuitOverdue || ventilator.isHumidifierOverdue)) {
            val parts = buildList {
                if (ventilator.isCircuitOverdue) {
                    add(if (isAr) "وصلات التنفس منذ ${ventilator.circuitDaysElapsed} أيام (الحد 7 أيام)" else "Ventilator circuit ${ventilator.circuitDaysElapsed}d old (>=7d)")
                }
                if (ventilator.isHumidifierOverdue) {
                    add(if (isAr) "مياه المرطب منذ ${ventilator.humidifierHoursElapsed} ساعة (الحد 24 ساعة)" else "Humidifier water ${ventilator.humidifierHoursElapsed}h old (>=24h)")
                }
            }
            alerts.add(
                SmartAlert(
                    title = if (isAr) "تنبيه صيانة جهاز التنفس الصناعي والمرطب" else "Ventilator Circuit & Humidifier Alert",
                    description = parts.joinToString(" • "),
                    severity = AlertSeverity.WARNING
                )
            )
        }

        if (infection.hasInfectionAlert) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) {
                        if (infection.riskLevel == RiskLevel.CRITICAL) "مؤشر اشتباه عدوى مرتفع" else "تنبيه مراقبة مكافحة العدوى"
                    } else {
                        if (infection.riskLevel == RiskLevel.CRITICAL) "High Infection Suspicion" else "Infection Control Alert"
                    },
                    description = infection.summaryText,
                    severity = if (infection.riskLevel == RiskLevel.CRITICAL) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                )
            )
        }

        if (quality.compliancePercent < 100) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) "تنبيه حزم الجودة (${quality.compliancePercent}%)" else "Quality Bundle Gap (${quality.compliancePercent}%)",
                    description = if (isAr) {
                        "تم استيفاء ${quality.completedCount} من ${quality.totalCount} من حزم الجودة ومكافحة العدوى اليومية."
                    } else {
                        "${quality.completedCount} of ${quality.totalCount} daily ICU quality & prevention bundles completed."
                    },
                    severity = AlertSeverity.WARNING
                )
            )
        }

        if (overdueMeds > 0) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) "جرعات دوائية مستحقة الآن ($overdueMeds)" else "Medications Due Now ($overdueMeds)",
                    description = if (isAr) {
                        "يوجد $overdueMeds دواء/جرعة حان موعد إعطائها في جدول الأدوية — يرجى الإعطاء والتسجيل."
                    } else {
                        "$overdueMeds scheduled medication dose(s) are due now — please administer and log."
                    },
                    severity = AlertSeverity.CRITICAL
                )
            )
        }

        if (vitalsIssues.isNotEmpty()) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) "تنبيه عدم استقرار العلامات الحيوية" else "Vital Signs Instability",
                    description = vitalsIssues.joinToString(" • "),
                    severity = if (patient.spo2 < 90 || patient.bloodPressureSys < 90) AlertSeverity.CRITICAL else AlertSeverity.WARNING
                )
            )
        }

        if (alerts.isEmpty()) {
            alerts.add(
                SmartAlert(
                    title = if (isAr) "المؤشرات الحيوية والجودة مستقرة" else "Vitals & Quality Indicators Stable",
                    description = if (isAr) {
                        "لا توجد تنبيهات عاجلة حالياً. استمر في المتابعة وتغيير الوضع كل ${pressure.recommendedIntervalHours} ساعات."
                    } else {
                        "No urgent alerts. Continue routine ICU monitoring and turn every ${pressure.recommendedIntervalHours}h."
                    },
                    severity = AlertSeverity.INFO
                )
            )
        }

        return alerts
    }

    fun computeDashboardSummary(
        patients: List<PatientWithDetails>,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.AR
    ): DashboardSummary {
        var criticalCount = 0
        var turnAlerts = 0
        var infectionAlerts = 0

        patients.forEach { item ->
            val analysis = analyzePatient(item.patient, item.devices, item.medications, nowMillis, language)
            if (analysis.overallRisk == RiskLevel.CRITICAL) criticalCount++
            if (analysis.pressureUlcer.isTurnOverdue || analysis.pressureUlcer.minutesUntilTurn <= 25) {
                turnAlerts++
            }
            if (analysis.infection.hasInfectionAlert) infectionAlerts++
        }

        return DashboardSummary(
            totalPatients = patients.size,
            criticalPatients = criticalCount,
            turnAlertsCount = turnAlerts,
            activeInfectionAlertsCount = infectionAlerts
        )
    }

    fun formatRelativeTime(
        timestampMillis: Long,
        nowMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.AR
    ): String {
        val diffMinutes = ((nowMillis - timestampMillis) / MINUTE_MS).coerceAtLeast(0)
        return if (language == AppLanguage.AR) {
            when {
                diffMinutes < 1 -> "الآن"
                diffMinutes < 60 -> "منذ ${formatMinutes(diffMinutes, language)}"
                diffMinutes < 1440 -> {
                    val hours = diffMinutes / 60
                    val remMins = diffMinutes % 60
                    if (remMins == 0L) "منذ ${hours} س" else "منذ ${hours} س و${remMins} د"
                }
                else -> {
                    val days = diffMinutes / 1440
                    "منذ $days ${if (days == 1L) "يوم" else "أيام"}"
                }
            }
        } else {
            when {
                diffMinutes < 1 -> "Just now"
                diffMinutes < 60 -> "${diffMinutes}m ago"
                diffMinutes < 1440 -> {
                    val hours = diffMinutes / 60
                    val remMins = diffMinutes % 60
                    if (remMins == 0L) "${hours}h ago" else "${hours}h ${remMins}m ago"
                }
                else -> "${diffMinutes / 1440}d ago"
            }
        }
    }

    fun formatMinutes(minutes: Long, language: AppLanguage = AppLanguage.AR): String {
        val absMins = abs(minutes)
        val hours = absMins / 60
        val rem = absMins % 60
        return if (language == AppLanguage.AR) {
            when {
                hours == 0L -> "$rem دقيقة"
                rem == 0L -> if (hours == 1L) "ساعة" else if (hours == 2L) "ساعتين" else "$hours ساعات"
                else -> "${hours} س و${rem} د"
            }
        } else {
            when {
                hours == 0L -> "${rem}m"
                rem == 0L -> "${hours}h"
                else -> "${hours}h ${rem}m"
            }
        }
    }

    fun formatDateTime(timestampMillis: Long, language: AppLanguage = AppLanguage.AR): String {
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.US
        val formatter = SimpleDateFormat("dd/MM/yyyy • hh:mm a", locale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatDateShort(timestampMillis: Long, language: AppLanguage = AppLanguage.AR): String {
        val locale = if (language == AppLanguage.AR) Locale("ar") else Locale.US
        val formatter = SimpleDateFormat("dd/MM/yyyy", locale)
        return formatter.format(Date(timestampMillis))
    }

    fun formatTemp(temp: Double): String = String.format(Locale.US, "%.1f", temp)
}
