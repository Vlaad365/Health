package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import com.example.data.firebase.HealthAiReport
import com.example.data.metrics.ExtendedMetricsSummary
import com.example.data.model.ActivityLog
import com.example.data.model.BodyMetric
import com.example.data.model.CycleLog
import com.example.data.model.CyclePhase
import com.example.data.model.IntakeStatus
import com.example.data.model.LabResult
import com.example.data.model.MealLog
import com.example.data.model.Medication
import com.example.data.model.MedicationIntake
import com.example.data.model.MoodLog
import com.example.data.model.ScheduleSlot
import com.example.data.model.SleepLog
import com.example.data.model.TrainerUserState
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WellnessLog
import com.example.data.model.WorkoutOfTheDayRecommendation
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Immutable
data class DailyTrendPoint(
    val dateKey: String,
    val label: String,
    val value: Float
)

@Immutable
data class CyclePrediction(
    val currentDay: Int,
    val currentPhase: CyclePhase,
    val daysUntilNextPeriod: Int,
    val nextPeriodDateLabel: String,
    val hasHistory: Boolean
)

@Immutable
data class ScheduledDoseItem(
    val medication: Medication,
    val doseTime: String,
    val slot: ScheduleSlot,
    val intake: MedicationIntake?,
    val status: IntakeStatus,
    val courseProgress: Pair<Int, Int>?
)

@Immutable
data class MedicationDaySummary(
    val totalScheduledDoses: Int,
    val takenCount: Int,
    val skippedCount: Int,
    val pendingCount: Int,
    val prnTakenTodayCount: Int,
    val adherence7DaysPercent: Int
)

@Immutable
data class DoseSlotGroup(
    val slot: ScheduleSlot,
    val doses: List<ScheduledDoseItem>,
    val takenCount: Int
)

@Immutable
data class HealthDashboardData(
    val profile: UserProfile,
    val selectedDateKey: String,
    val totalStepsToday: Long,
    val hardwareStepsToday: Long,
    val caloriesBurnedToday: Long,
    val workoutMinutesToday: Long,
    val totalWaterTodayMl: Long,
    val sleepMinutesToday: Long,
    val sleepQualityToday: Int,
    val caloriesInToday: Long,
    val proteinToday: Long,
    val fatToday: Long,
    val carbsToday: Long,
    val allMedications: List<Medication>,
    val activeMedications: List<Medication>,
    val pausedOrCompletedMedications: List<Medication>,
    val asNeededMedications: List<Medication>,
    val scheduledDosesToday: List<ScheduledDoseItem>,
    val lowStockMedications: List<Medication>,
    val medicationDaySummary: MedicationDaySummary,
    val recentMedicationIntakes: List<MedicationIntake>,
    val allMedicationIntakesToday: List<MedicationIntake>,
    val takenMedicationIdsToday: Set<String>,
    val latestBodyMetric: BodyMetric?,
    val latestMoodToday: MoodLog?,
    val todayCycleLog: CycleLog?,
    val cyclePrediction: CyclePrediction,
    val activityLogsToday: List<ActivityLog>,
    val sleepLogsToday: List<SleepLog>,
    val waterLogsToday: List<WaterLog>,
    val mealLogsToday: List<MealLog>,
    val allBodyMetrics: List<BodyMetric>,
    val allMoodLogs: List<MoodLog>,
    val allCycleLogs: List<CycleLog>,
    val allSleepLogs: List<SleepLog> = emptyList(),
    val allMealLogs: List<MealLog> = emptyList(),
    val allLabResults: List<LabResult> = emptyList(),
    val allWellnessLogs: List<WellnessLog> = emptyList(),
    val vitalBodyMetrics: List<BodyMetric> = emptyList(),
    val bodyCompMetrics: List<BodyMetric> = emptyList(),
    val dosesBySlot: List<DoseSlotGroup> = emptyList(),
    val prnTakenCountByMedId: Map<String, Int> = emptyMap(),
    val skippedMedicationIntakes: List<MedicationIntake> = emptyList(),
    val takenMedicationIntakes: List<MedicationIntake> = emptyList(),
    val extendedMetrics: ExtendedMetricsSummary = ExtendedMetricsSummary(),
    val workoutPlans: List<WorkoutPlan> = emptyList(),
    val workoutSessions: List<WorkoutSession> = emptyList(),
    val trainerState: TrainerUserState = TrainerUserState(),
    val effectiveStreak: Long = 0L,
    val workoutOfTheDay: WorkoutOfTheDayRecommendation? = null,
    val steps7Days: List<DailyTrendPoint>,
    val water7Days: List<DailyTrendPoint>,
    val sleep7Days: List<DailyTrendPoint>,
    val calories7Days: List<DailyTrendPoint>,
    val wellnessScore: Int
)

enum class AiChatRole(
    val shortTitle: String,
    val fullTitle: String,
    val subtitle: String,
    val starterPrompts: List<String>
) {
    THERAPIST(
        shortTitle = "Терапевт",
        fullTitle = "Терапевт-аналитик",
        subtitle = "Общее самочувствие, пульс, давление, сон и взаимосвязи показателей",
        starterPrompts = listOf(
            "Оцени мои показатели за неделю",
            "Что влияет на мой пульс и давление?",
            "На что обратить внимание сегодня?"
        )
    ),
    NUTRITION_FITNESS(
        shortTitle = "Нутрициолог",
        fullTitle = "Нутрициолог и тренер",
        subtitle = "Питание, КБЖУ, гидратация, шаги, тренировки и восстановление",
        starterPrompts = listOf(
            "Разбери мой баланс калорий и БЖУ",
            "Хватает ли мне воды и активности?",
            "Предложи сбалансированный ужин на сегодня"
        )
    ),
    SLEEP_STRESS(
        shortTitle = "Сон и стресс",
        fullTitle = "Сомнолог и антистресс",
        subtitle = "Режим сна, усталость, эмоциональный фон и дыхательные практики",
        starterPrompts = listOf(
            "Как улучшить качество моего сна?",
            "Помоги снизить уровень стресса сейчас",
            "Как связаны мой сон и настроение?"
        )
    ),
    PHARMACIST(
        shortTitle = "Фармацевт",
        fullTitle = "Фармацевт-консультант",
        subtitle = "График лекарств и витаминов, режим приёма и общие рекомендации",
        starterPrompts = listOf(
            "Проверь мой график лекарств и витаминов",
            "Как лучше распределить добавки по времени?",
            "Что важно учитывать при приёме моих препаратов?"
        )
    )
}

enum class AiResponseMode(val label: String) {
    DEEP("Подробно"),
    FAST("Быстро")
}

@Immutable
data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val role: AiChatRole = AiChatRole.THERAPIST,
    val modelLabel: String? = null,
    val timestampMillis: Long = System.currentTimeMillis()
)

sealed interface AiReportState {
    data object Idle : AiReportState
    data object Loading : AiReportState
    data class Success(val report: HealthAiReport, val topic: String) : AiReportState
    data class Error(val message: String) : AiReportState
}
