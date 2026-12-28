package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkoutCategory(
    val labelRu: String,
    val shortLabelRu: String,
    val descriptionRu: String
) {
    HOME(
        labelRu = "Дома без инвентаря",
        shortLabelRu = "Дома",
        descriptionRu = "Функциональные тренировки с весом тела"
    ),
    GYM(
        labelRu = "Силовые в зале",
        shortLabelRu = "Зал",
        descriptionRu = "Сплиты, база и работа с отягощением"
    ),
    CARDIO(
        labelRu = "Кардио и жиросжигание",
        shortLabelRu = "Кардио",
        descriptionRu = "ВИИТ, табата, выносливость и энергия"
    ),
    STRETCH(
        labelRu = "Растяжка и шпагат",
        shortLabelRu = "Растяжка",
        descriptionRu = "Мобильность, гибкость, осанка и шпагат"
    ),
    LFK(
        labelRu = "ЛФК и восстановление",
        shortLabelRu = "ЛФК",
        descriptionRu = "Спина, шея, колени, стопы, запястья и суставы"
    ),
    YOGA_PILATES(
        labelRu = "Йога и пилатес",
        shortLabelRu = "Йога",
        descriptionRu = "Баланс, глубокий кор, гибкость и сон"
    ),
    WARMUP(
        labelRu = "Зарядки и разминки",
        shortLabelRu = "Зарядка",
        descriptionRu = "Бодрое утро и офисные перерывы 5–10 мин"
    ),
    SCULPT(
        labelRu = "Ягодицы, пресс и рельеф",
        shortLabelRu = "Рельеф",
        descriptionRu = "Тонус ягодиц, пресса, талии и рук"
    ),
    DANCE(
        labelRu = "Танцы и аэробика",
        shortLabelRu = "Танцы",
        descriptionRu = "Ритмичное кардио, связки и лёгкое жиросжигание"
    ),
    BANDS(
        labelRu = "Фитнес-резинки",
        shortLabelRu = "Резинки",
        descriptionRu = "Домашняя силовая с эспандерами и мини-петлями"
    ),
    KETTLEBELL(
        labelRu = "Гири и функционал",
        shortLabelRu = "Гири",
        descriptionRu = "Махи, трастеры, взрывная сила и выносливость"
    ),
    CALISTHENICS(
        labelRu = "Турник и воркаут",
        shortLabelRu = "Воркаут",
        descriptionRu = "Подтягивания, брусья, уголок и контроль тела"
    ),
    RUN_WALK(
        labelRu = "Бег и ходьба",
        shortLabelRu = "Бег",
        descriptionRu = "Интервалы, активная ходьба и заминка бегуна"
    ),
    BREATH_ANTI(
        labelRu = "Дыхание и антистресс",
        shortLabelRu = "Дыхание",
        descriptionRu = "Дыхательные протоколы, перезагрузка и глубокий сон"
    );

    companion object {
        fun fromRaw(raw: String): WorkoutCategory =
            entries.firstOrNull { it.name == raw } ?: HOME
    }
}

enum class WorkoutDifficulty(val labelRu: String) {
    BEGINNER("Новичок"),
    INTERMEDIATE("Средний"),
    ADVANCED("Продвинутый");

    companion object {
        fun fromRaw(raw: String): WorkoutDifficulty =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class TrainerTabSection(val labelRu: String) {
    PROGRAMS("Программы"),
    EXERCISES("Упражнения"),
    COURSES("Курсы"),
    CALENDAR("Календарь"),
    TIMER("Таймер"),
    PROGRESS("Прогресс"),
    MINE("Мои")
}

enum class DurationFilter(val labelRu: String, val minMin: Long, val maxMin: Long) {
    ALL("Любая", 0L, 999L),
    QUICK("До 12 мин", 0L, 12L),
    MEDIUM("15–25 мин", 13L, 28L),
    LONG("30–45 мин", 29L, 45L),
    EXTENDED("45+ мин", 46L, 999L);

    fun matches(minutes: Long): Boolean = minutes in minMin..maxMin
}

enum class MuscleZone(
    val labelRu: String,
    val showFront: Boolean,
    val showBack: Boolean
) {
    CHEST("Грудь", true, false),
    BACK("Спина", false, true),
    SHOULDERS("Плечи", true, true),
    BICEPS("Бицепс", true, false),
    TRICEPS("Трицепс", false, true),
    CORE("Пресс и кор", true, false),
    QUADS("Квадрицепсы", true, false),
    HAMSTRINGS("Бицепс бедра", false, true),
    GLUTES("Ягодицы", false, true),
    CALVES("Икры и стопы", true, true);

    companion object {
        fun fromRaw(raw: String): MuscleZone? = entries.firstOrNull { it.name == raw }

        fun inferFromText(muscleText: String, exerciseName: String = ""): List<MuscleZone> {
            val s = "$muscleText $exerciseName".lowercase()
            val found = linkedSetOf<MuscleZone>()
            if (listOf("груд", "отжиман", "жим лёжа", "жим лежа", "пуловер", "кроссовер", "брусь").any { it in s }) found.add(CHEST)
            if (listOf("спин", "поясниц", "лопат", "тяга", "подтягиван", "шея", "шей", "позвоноч", "осанк", "трапец", "широч").any { it in s }) found.add(BACK)
            if (listOf("плеч", "дельт", "вращен", "махи в сторон", "жим стоя", "армейск").any { it in s }) found.add(SHOULDERS)
            if (listOf("бицепс", "подъём на бицепс", "подъем на бицепс", "молотк").any { it in s }) found.add(BICEPS)
            if (listOf("трицепс", "разгибан рук", "француз").any { it in s }) found.add(TRICEPS)
            if (listOf("пресс", "кор", "живот", "планк", "скруч", "тали", "косые", "уголок", "дыхан", "велосипед").any { it in s }) found.add(CORE)
            if (listOf("квадр", "присед", "выпад", "ног", "бёдр", "бедр", "колен", "трастер", "стульчик").any { it in s }) found.add(QUADS)
            if (listOf("задняя", "бицепс бедра", "румынск", "тяга на прям", "растяжк", "шпагат", "наклон").any { it in s }) found.add(HAMSTRINGS)
            if (listOf("ягодиц", "мостик", "махи ногой", "сумо", "плие", "отведен", "таз", "гир").any { it in s }) found.add(GLUTES)
            if (listOf("икр", "стоп", "голеностоп", "скакалк", "прыжк", "бег", "ходьб", "носк").any { it in s }) found.add(CALVES)
            if (found.isEmpty()) found.add(CORE)
            return found.toList()
        }
    }
}

enum class IntervalTimerMode(
    val labelRu: String,
    val subtitleRu: String
) {
    TABATA("Табата", "20с работа / 10с отдых × 8"),
    EMOM("EMOM", "Каждую минуту на протяжении N мин"),
    AMRAP("AMRAP", "Максимум раундов за время"),
    CUSTOM("Свой режим", "Настройте интервалы вручную");

    companion object {
        fun fromRaw(raw: String): IntervalTimerMode =
            entries.firstOrNull { it.name == raw } ?: TABATA
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class WorkoutExercise(
    val id: String = "",
    val name: String = "",
    val muscleGroup: String = "",
    val sets: Long = 3L,
    val reps: String = "12",
    val durationSeconds: Long = 45L,
    val restSeconds: Long = 30L,
    val youtubeVideoId: String = "",
    val youtubeSearchQuery: String = "",
    val videoTitle: String = "",
    val instructions: List<String> = emptyList(),
    val breathingCue: String = "",
    val commonMistakes: List<String> = emptyList(),
    val easierOption: String = "",
    val harderOption: String = "",
    val safetyNote: String = ""
) {
    fun isTimeBased(): Boolean {
        val r = reps.lowercase()
        return r.contains("сек") || r.contains("мин") || r.isBlank()
    }
}

@Keep
@Immutable
@IgnoreExtraProperties
data class WorkoutPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = WorkoutCategory.HOME.name,
    val difficulty: String = WorkoutDifficulty.BEGINNER.name,
    val durationMinutes: Long = 20L,
    val estimatedCalories: Long = 160L,
    val equipment: String = "Без инвентаря",
    val aiRationale: String? = null,
    val safetyNotes: String? = null,
    val source: String = "PRESET", // PRESET, AI, CUSTOM
    val exercises: List<WorkoutExercise> = emptyList(),
    val completedCount: Long = 0L,
    val lastCompletedDateKey: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): WorkoutCategory = WorkoutCategory.fromRaw(category)
    fun resolvedDifficulty(): WorkoutDifficulty = WorkoutDifficulty.fromRaw(difficulty)
    fun isAiGenerated(): Boolean = source == "AI"
    fun isCustom(): Boolean = source == "CUSTOM"
}

@Keep
@Immutable
@IgnoreExtraProperties
data class ScheduledWorkoutSlot(
    val id: String = "",
    val planId: String = "",
    val planTitle: String = "",
    val category: String = WorkoutCategory.HOME.name,
    val dateKey: String = "",
    val dayOfWeek: Long = 0L, // 0 = single date, 1=Mon .. 7=Sun
    val isRecurring: Boolean = false,
    val timeLabel: String = "08:30"
)

@Keep
@Immutable
@IgnoreExtraProperties
data class ExerciseProgressRecord(
    val exerciseId: String = "",
    val exerciseName: String = "",
    val bestWeightKg: Double = 0.0,
    val lastWeightKg: Double = 0.0,
    val bestReps: Long = 0L,
    val lastReps: Long = 0L,
    val bestDurationSeconds: Long = 0L,
    val lastFeeling: Long = 3L,
    val suggestedWeightKg: Double = 0.0,
    val suggestedReps: Long = 0L,
    val lastDateKey: String = ""
)

@Immutable
@Keep
@IgnoreExtraProperties
data class WorkoutSessionExerciseResult(
    val exerciseId: String = "",
    val name: String = "",
    val muscleGroup: String = "",
    val setsCompleted: Long = 0L,
    val weightKg: Double = 0.0,
    val repsCount: Long = 0L,
    val durationSeconds: Long = 0L,
    val isPr: Boolean = false
)

@Immutable
@Keep
@IgnoreExtraProperties
data class WorkoutSessionReview(
    val headline: String = "",
    val summary: String = "",
    val recoveryTip: String = "",
    val nutritionTip: String = "",
    val tomorrowPlanId: String = "",
    val tomorrowPlanTitle: String = "",
    val tomorrowRationale: String = ""
)

@Immutable
@Keep
@IgnoreExtraProperties
data class WorkoutSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = "",
    val planTitle: String = "",
    val category: String = WorkoutCategory.HOME.name,
    val sessionKind: String = "PLAN", // PLAN, TIMER
    val timerMode: String = "",
    val dateKey: String = "",
    val durationMinutes: Long = 0L,
    val caloriesBurned: Long = 0L,
    val completedSets: Long = 0L,
    val totalVolumeKg: Double = 0.0,
    val feelingRating: Long = 4L,
    val muscleZones: List<String> = emptyList(),
    val exerciseResults: List<WorkoutSessionExerciseResult> = emptyList(),
    val prCount: Long = 0L,
    val xpEarned: Long = 0L,
    val note: String? = null,
    val aiReview: WorkoutSessionReview? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): WorkoutCategory = WorkoutCategory.fromRaw(category)
}

@Immutable
@Keep
@IgnoreExtraProperties
data class TrainerUserState(
    @DocumentId val id: String = "state",
    val userId: String = "",
    val favoritePlanIds: List<String> = emptyList(),
    val completedCourseDayKeys: List<String> = emptyList(), // e.g. "course_back_14:1"
    val presetCompletedCounts: Map<String, Long> = emptyMap(),
    val scheduledSlots: List<ScheduledWorkoutSlot> = emptyList(),
    val reminderEnabled: Boolean = false,
    val reminderHour: Long = 8L,
    val reminderMinute: Long = 30L,
    val reminderDays: List<Long> = listOf(1L, 3L, 5L),
    val totalXp: Long = 0L,
    val currentStreak: Long = 0L,
    val bestStreak: Long = 0L,
    val lastWorkoutDateKey: String? = null,
    val unlockedBadgeIds: List<String> = emptyList(),
    val exerciseProgress: Map<String, ExerciseProgressRecord> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class TrainerCourseDay(
    val dayNumber: Int,
    val title: String,
    val planId: String,
    val isRestDay: Boolean = false,
    val focusLabel: String = ""
)

@Immutable
data class TrainerCourse(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: WorkoutCategory,
    val difficulty: WorkoutDifficulty,
    val totalDays: Int,
    val description: String = "",
    val days: List<TrainerCourseDay>
)

@Immutable
data class ExerciseAiBreakdown(
    val exerciseName: String,
    val setupSteps: List<String>,
    val executionSteps: List<String>,
    val breathing: String,
    val targetMuscles: List<String>,
    val commonMistakes: List<String>,
    val easierVariant: String,
    val harderVariant: String,
    val personalizedSafety: String,
    val youtubeSearchQuery: String
)

@Immutable
data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val current: Int,
    val xpReward: Int,
    val isUnlocked: Boolean,
    val categoryHint: String
)

@Immutable
data class TrainerLevelInfo(
    val level: Int,
    val titleRu: String,
    val currentXp: Long,
    val levelStartXp: Long,
    val nextLevelXp: Long,
    val progressFraction: Float
)

@Immutable
data class WorkoutOfTheDayRecommendation(
    val plan: WorkoutPlan,
    val badgeRu: String,
    val reasonRu: String,
    val isFromSchedule: Boolean
)
