package com.example.domain.model

enum class RiskLevel(val labelAr: String, val shortLabelAr: String) {
    CRITICAL("عالي الخطورة", "حرج"),
    MODERATE("متوسط الخطر", "متوسط"),
    STABLE("مستقر", "مستقر")
}

enum class DashboardFilter(val labelAr: String) {
    ALL("الكل"),
    CRITICAL("حرج"),
    MODERATE("متوسط"),
    STABLE("مستقر")
}

enum class DeviceType(val labelAr: String, val alertDaysThreshold: Int) {
    URINARY_CATHETER("قسطرة بولية", 5),
    CENTRAL_LINE("وريد مركزي", 7),
    VENTILATOR("جهاز تنفس صناعي", 4),
    ARTERIAL_LINE("قسطرة شريانية", 5)
}

enum class NoteCategory(val labelAr: String) {
    NURSING("متابعة تمريضية"),
    REPOSITION("تغيير وضع"),
    INFECTION("مكافحة عدوى"),
    VITALS("علامات حيوية"),
    MEDICATION("الأدوية"),
    VENTILATOR("التنفس والجودة")
}

enum class AlertSeverity {
    CRITICAL,
    WARNING,
    INFO
}

data class SmartAlert(
    val title: String,
    val description: String,
    val severity: AlertSeverity
)

data class PressureUlcerAssessment(
    val totalScore: Int,
    val maxScore: Int = 19,
    val riskLevel: RiskLevel,
    val recommendedIntervalHours: Int,
    val nextTurnDueMillis: Long,
    val minutesUntilTurn: Long,
    val isTurnOverdue: Boolean,
    val turnStatusText: String
)

data class DeviceRiskStatus(
    val deviceId: Long,
    val deviceType: DeviceType,
    val daysInstalled: Int,
    val isProlonged: Boolean,
    val warningText: String?
)

data class VentilatorAssessment(
    val isOnVentilator: Boolean,
    val circuitDaysElapsed: Int,
    val isCircuitOverdue: Boolean,
    val humidifierHoursElapsed: Long,
    val isHumidifierOverdue: Boolean
)

data class QualityAssessment(
    val compliancePercent: Int,
    val completedCount: Int,
    val totalCount: Int
)

data class InfectionAssessment(
    val hasInfectionAlert: Boolean,
    val riskLevel: RiskLevel,
    val feverAlert: Boolean,
    val elevatedWbcAlert: Boolean,
    val prolongedDevices: List<DeviceRiskStatus>,
    val summaryText: String
)

data class ClinicalRiskAnalysis(
    val overallRisk: RiskLevel,
    val pressureUlcer: PressureUlcerAssessment,
    val infection: InfectionAssessment,
    val ventilator: VentilatorAssessment,
    val quality: QualityAssessment,
    val overdueMedicationsCount: Int,
    val vitalsAbnormalities: List<String>,
    val smartAlerts: List<SmartAlert>
)

data class DashboardSummary(
    val totalPatients: Int,
    val criticalPatients: Int,
    val turnAlertsCount: Int,
    val activeInfectionAlertsCount: Int
)
