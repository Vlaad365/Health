package com.example.data.trainer

import com.example.data.model.AchievementBadge
import com.example.data.model.ExerciseProgressRecord
import com.example.data.model.MuscleZone
import com.example.data.model.TrainerLevelInfo
import com.example.data.model.TrainerUserState
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutOfTheDayRecommendation
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutSessionExerciseResult
import com.example.util.DateUtils
import java.util.Calendar
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

enum class ProgressPeriod(val labelRu: String, val days: Int?) {
    WEEK("7 дней", 7),
    MONTH("30 дней", 30),
    ALL("Всё время", null)
}

data class MuscleReadinessInfo(
    val zone: MuscleZone,
    val fatigueRatio: Float, // 0f = fully fresh, 1f = heavily trained today
    val sessionsLast7Days: Int,
    val lastTrainedDateKey: String?
) {
    val recoveryPercent: Int
        get() = ((1f - fatigueRatio) * 100f).roundToInt().coerceIn(0, 100)

    val statusRu: String
        get() = when {
            fatigueRatio >= 0.7f -> "Восстановление"
            fatigueRatio >= 0.35f -> "Умеренная нагрузка"
            sessionsLast7Days > 0 -> "Почти готова"
            else -> "Свежая"
        }
}

data class TrainerPeriodSummary(
    val sessionsCount: Int,
    val totalMinutes: Long,
    val totalCalories: Long,
    val totalVolumeKg: Double,
    val totalPrs: Int,
    val avgFeeling: Float
)

data class SessionComputeResult(
    val session: WorkoutSession,
    val updatedProgressMap: Map<String, ExerciseProgressRecord>,
    val newlyUnlockedBadges: List<AchievementBadge>,
    val nextXp: Long,
    val nextCurrentStreak: Long,
    val nextBestStreak: Long,
    val prNames: List<String>
)

object ProgressionEngine {
    private val firstNumberRegex = Regex("(\\d+(?:[.,]\\d+)?)")

    fun parseWeightKg(raw: String?): Double {
        if (raw.isNullOrBlank()) return 0.0
        val clean = raw.trim().replace(',', '.')
        return firstNumberRegex.find(clean)?.value?.toDoubleOrNull()?.coerceIn(0.0, 500.0) ?: 0.0
    }

    fun parseTargetReps(repsRaw: String): Long {
        val lower = repsRaw.lowercase()
        if (lower.contains("сек") || lower.contains("мин")) return 0L
        val nums = firstNumberRegex.findAll(repsRaw).mapNotNull {
            it.value.replace(',', '.').toDoubleOrNull()?.roundToLong()
        }.toList()
        return nums.lastOrNull()?.coerceIn(0L, 200L) ?: 10L
    }

    fun formatKg(kg: Double): String {
        if (kg <= 0.0) return "—"
        return if (kg % 1.0 == 0.0) "${kg.roundToInt()} кг" else String.format("%.1f кг", kg)
    }

    fun suggestNextTarget(
        prev: ExerciseProgressRecord?,
        exercise: WorkoutExercise,
        category: WorkoutCategory
    ): String {
        if (prev == null) {
            return if (category in setOf(WorkoutCategory.GYM, WorkoutCategory.KETTLEBELL)) {
                "Подберите комфортный рабочий вес (2 повтора в запасе)"
            } else {
                "Цель: ${exercise.sets} × ${exercise.reps}"
            }
        }
        val parts = mutableListOf<String>()
        if (prev.suggestedWeightKg > 0.0) {
            val delta = prev.suggestedWeightKg - prev.lastWeightKg
            val deltaStr = when {
                delta > 0.1 -> " (+${formatKg(delta).removeSuffix(" кг")})"
                delta < -0.1 -> " (разгрузка)"
                else -> " (удержание)"
            }
            parts.add("вес ${formatKg(prev.suggestedWeightKg)}$deltaStr")
        }
        if (prev.suggestedReps > 0L) {
            parts.add("${prev.suggestedReps} повт.")
        } else if (prev.bestDurationSeconds > 0L && exercise.isTimeBased()) {
            val nextSec = if (prev.lastFeeling <= 3L) prev.bestDurationSeconds + 5L else prev.bestDurationSeconds
            parts.add("$nextSec сек")
        }
        return if (parts.isEmpty()) "Прошлый раз: ${exercise.sets} × ${exercise.reps}" else "Цель авто-прогрессии: ${parts.joinToString(" • ")}"
    }

    fun evaluateExercise(
        previous: ExerciseProgressRecord?,
        exercise: WorkoutExercise,
        setsCompleted: Long,
        weightKg: Double,
        repsDone: Long,
        feelingRating: Long,
        dateKey: String
    ): Pair<WorkoutSessionExerciseResult, ExerciseProgressRecord> {
        val prevBestW = previous?.bestWeightKg ?: 0.0
        val prevBestR = previous?.bestReps ?: 0L
        val prevBestDur = previous?.bestDurationSeconds ?: 0L
        val durationSec = if (exercise.isTimeBased()) exercise.durationSeconds else 0L

        val isWeightPr = weightKg > 0.0 && weightKg > prevBestW
        val isRepsPr = repsDone > 0L && (weightKg == 0.0 || weightKg >= prevBestW) && repsDone > prevBestR && previous != null
        val isFirstWeight = weightKg > 0.0 && previous == null
        val isPr = isWeightPr || isRepsPr || isFirstWeight

        // Auto-progression logic based on RPE / feeling (1..5):
        // <= 2: easy -> +2.5 kg or +2 reps
        // 3: moderate -> +1.0..2.5 kg or +1 rep
        // 4: optimal -> hold weight & consolidate technique
        // 5: very hard -> slight deload (-5%) or hold -1 rep
        val isCompound = listOf("присед", "жим", "тяг", "становая", "махи гир", "выпад")
            .any { exercise.name.lowercase().contains(it) }
        val stepKg = if (isCompound) 2.5 else 1.0

        val suggestedW = when {
            weightKg <= 0.0 -> 0.0
            feelingRating <= 2L -> weightKg + stepKg
            feelingRating == 3L -> weightKg + if (isCompound) 2.5 else 1.0
            feelingRating == 4L -> weightKg
            else -> ((weightKg * 0.95) * 2.0).roundToInt() / 2.0
        }.coerceAtLeast(0.0)

        val suggestedR = when {
            repsDone <= 0L -> 0L
            weightKg > 0.0 && feelingRating <= 3L -> repsDone
            feelingRating <= 2L -> (repsDone + 2L).coerceAtMost(100L)
            feelingRating == 3L -> (repsDone + 1L).coerceAtMost(100L)
            feelingRating == 4L -> repsDone
            else -> (repsDone - 1L).coerceAtLeast(1L)
        }

        val result = WorkoutSessionExerciseResult(
            exerciseId = exercise.id.ifBlank { exercise.name.take(30) },
            name = exercise.name,
            muscleGroup = exercise.muscleGroup,
            setsCompleted = setsCompleted.coerceAtLeast(0L),
            weightKg = weightKg,
            repsCount = repsDone,
            durationSeconds = durationSec,
            isPr = isPr
        )

        val updated = ExerciseProgressRecord(
            exerciseId = result.exerciseId,
            exerciseName = exercise.name,
            bestWeightKg = max(prevBestW, weightKg),
            lastWeightKg = if (weightKg > 0.0) weightKg else (previous?.lastWeightKg ?: 0.0),
            bestReps = max(prevBestR, repsDone),
            lastReps = if (repsDone > 0L) repsDone else (previous?.lastReps ?: 0L),
            bestDurationSeconds = max(prevBestDur, durationSec),
            lastFeeling = feelingRating.coerceIn(1L, 5L),
            suggestedWeightKg = if (suggestedW > 0.0) suggestedW else (previous?.suggestedWeightKg ?: 0.0),
            suggestedReps = if (suggestedR > 0L) suggestedR else (previous?.suggestedReps ?: 0L),
            lastDateKey = dateKey
        )

        return result to updated
    }
}

object TrainerAnalyticsEngine {

    private val levelThresholds = listOf(
        0L to "Новичок",
        200L to "Активный старт",
        500L to "Практик",
        950L to "Уверенный атлет",
        1550L to "Мастер ритма",
        2350L to "Железная воля",
        3400L to "Профи AI-Фитнеса",
        4700L to "Чемпион",
        6300L to "Элита здоровья",
        8200L to "Легенда спорта"
    )

    fun computeLevel(totalXp: Long): TrainerLevelInfo {
        val safeXp = totalXp.coerceAtLeast(0L)
        var currentIdx = 0
        for (i in levelThresholds.indices) {
            if (safeXp >= levelThresholds[i].first) currentIdx = i else break
        }
        val startXp = levelThresholds[currentIdx].first
        val title = levelThresholds[currentIdx].second
        val nextXp = if (currentIdx + 1 < levelThresholds.size) {
            levelThresholds[currentIdx + 1].first
        } else {
            startXp + 2500L
        }
        val progress = ((safeXp - startXp).toFloat() / (nextXp - startXp).coerceAtLeast(1L)).coerceIn(0f, 1f)
        return TrainerLevelInfo(
            level = currentIdx + 1,
            titleRu = title,
            currentXp = safeXp,
            levelStartXp = startXp,
            nextLevelXp = nextXp,
            progressFraction = progress
        )
    }

    fun computeXpForSession(
        durationMinutes: Long,
        completedSets: Int,
        prCount: Int,
        isTimerSession: Boolean
    ): Long {
        val base = 40L
        val timeBonus = (durationMinutes * 3L).coerceAtMost(150L)
        val setBonus = (completedSets * 3L).coerceAtMost(90L)
        val prBonus = prCount * 25L
        val timerBonus = if (isTimerSession) 20L else 0L
        return (base + timeBonus + setBonus + prBonus + timerBonus).coerceAtLeast(30L)
    }

    fun computeNextStreak(
        currentStreak: Long,
        bestStreak: Long,
        lastWorkoutDateKey: String?,
        newDateKey: String
    ): Pair<Long, Long> {
        if (lastWorkoutDateKey.isNullOrBlank()) {
            return 1L to max(1L, bestStreak)
        }
        val diff = DateUtils.daysBetween(lastWorkoutDateKey, newDateKey)
        val nextStreak = when {
            diff <= 0 -> currentStreak.coerceAtLeast(1L)
            diff == 1 -> currentStreak.coerceAtLeast(0L) + 1L
            else -> 1L
        }
        return nextStreak to max(bestStreak, nextStreak)
    }

    fun computeEffectiveStreak(state: TrainerUserState, todayKey: String): Long {
        val last = state.lastWorkoutDateKey ?: return 0L
        val diff = DateUtils.daysBetween(last, todayKey)
        return if (diff in 0..1) state.currentStreak else 0L
    }

    fun summarizePeriod(sessions: List<WorkoutSession>, period: ProgressPeriod, todayKey: String): TrainerPeriodSummary {
        val filtered = if (period.days == null) {
            sessions
        } else {
            val allowed = DateUtils.lastNDaysKeys(period.days, todayKey).toSet()
            sessions.filter { it.dateKey in allowed }
        }
        if (filtered.isEmpty()) {
            return TrainerPeriodSummary(0, 0L, 0L, 0.0, 0, 0f)
        }
        val avgFeeling = filtered.map { it.feelingRating.toFloat() }.average().toFloat()
        return TrainerPeriodSummary(
            sessionsCount = filtered.size,
            totalMinutes = filtered.sumOf { it.durationMinutes },
            totalCalories = filtered.sumOf { it.caloriesBurned },
            totalVolumeKg = filtered.sumOf { it.totalVolumeKg },
            totalPrs = filtered.sumOf { it.prCount.toInt() },
            avgFeeling = avgFeeling
        )
    }

    fun computeMuscleReadiness(sessions: List<WorkoutSession>, todayKey: String): Map<MuscleZone, MuscleReadinessInfo> {
        val recent7 = DateUtils.lastNDaysKeys(7, todayKey).toSet()
        val zoneScores = mutableMapOf<MuscleZone, Float>()
        val zoneCounts = mutableMapOf<MuscleZone, Int>()
        val zoneLastDate = mutableMapOf<MuscleZone, String>()

        sessions.filter { it.dateKey in recent7 }.forEach { s ->
            val daysAgo = DateUtils.daysBetween(s.dateKey, todayKey).coerceAtLeast(0)
            val decay = when (daysAgo) {
                0 -> 1.0f
                1 -> 0.72f
                2 -> 0.45f
                3 -> 0.28f
                else -> 0.14f
            }
            val intensity = (0.35f + (s.feelingRating / 5f) * 0.5f).coerceIn(0.35f, 0.9f)
            val zones = s.muscleZones.mapNotNull { MuscleZone.fromRaw(it) }
                .ifEmpty { MuscleZone.inferFromText(s.resolvedCategory().labelRu, s.planTitle) }
            zones.forEach { z ->
                zoneScores[z] = ((zoneScores[z] ?: 0f) + decay * intensity).coerceIn(0f, 1f)
                zoneCounts[z] = (zoneCounts[z] ?: 0) + 1
                val prev = zoneLastDate[z]
                if (prev == null || s.dateKey > prev) zoneLastDate[z] = s.dateKey
            }
        }

        return MuscleZone.entries.associateWith { zone ->
            MuscleReadinessInfo(
                zone = zone,
                fatigueRatio = zoneScores[zone] ?: 0f,
                sessionsLast7Days = zoneCounts[zone] ?: 0,
                lastTrainedDateKey = zoneLastDate[zone]
            )
        }
    }

    fun computeSessionOutcome(
        plan: WorkoutPlan,
        durationMinutes: Long,
        caloriesBurned: Long,
        completedSets: Int,
        feelingRating: Int,
        recordedWeights: Map<String, String>,
        note: String?,
        dateKey: String,
        trainerState: TrainerUserState,
        allSessionsBefore: List<WorkoutSession>
    ): SessionComputeResult {
        val category = plan.resolvedCategory()
        val updatedProgress = trainerState.exerciseProgress.toMutableMap()
        val results = mutableListOf<WorkoutSessionExerciseResult>()
        val prNames = mutableListOf<String>()
        val inferredZones = linkedSetOf<MuscleZone>()
        var totalVolume = 0.0

        val plannedTotalSets = plan.exercises.sumOf { it.sets.coerceAtLeast(1L) }.coerceAtLeast(1L)
        var remainingCreditSets = completedSets.toLong().coerceIn(0L, plannedTotalSets)

        plan.exercises.forEach { ex ->
            val key = ex.id.ifBlank { ex.name }
            val weightKg = ProgressionEngine.parseWeightKg(recordedWeights[key])
            val reps = ProgressionEngine.parseTargetReps(ex.reps)
            val prev = updatedProgress[key]
            val plannedSets = ex.sets.coerceAtLeast(1L)
            val setsDone = if (completedSets <= 0) {
                0L
            } else {
                minOf(plannedSets, remainingCreditSets).also {
                    remainingCreditSets = (remainingCreditSets - it).coerceAtLeast(0L)
                }
            }

            inferredZones.addAll(MuscleZone.inferFromText(ex.muscleGroup, ex.name))
            if (setsDone <= 0L) return@forEach
            val (exResult, newRec) = ProgressionEngine.evaluateExercise(
                previous = prev,
                exercise = ex,
                setsCompleted = setsDone,
                weightKg = weightKg,
                repsDone = reps,
                feelingRating = feelingRating.toLong(),
                dateKey = dateKey
            )
            results.add(exResult)
            updatedProgress[key] = newRec
            if (exResult.isPr) prNames.add(ex.name)
            if (weightKg > 0.0 && reps > 0L) {
                totalVolume += weightKg * reps * setsDone
            }
        }

        val prCount = prNames.size
        val xpEarned = computeXpForSession(durationMinutes, completedSets, prCount, isTimerSession = false)
        val (nextStreak, nextBestStreak) = computeNextStreak(
            currentStreak = trainerState.currentStreak,
            bestStreak = trainerState.bestStreak,
            lastWorkoutDateKey = trainerState.lastWorkoutDateKey,
            newDateKey = dateKey
        )

        val session = WorkoutSession(
            planId = plan.id,
            planTitle = plan.title,
            category = category.name,
            sessionKind = "PLAN",
            timerMode = "",
            dateKey = dateKey,
            durationMinutes = durationMinutes.coerceIn(1L, 300L),
            caloriesBurned = caloriesBurned.coerceIn(5L, 3000L),
            completedSets = completedSets.toLong().coerceAtLeast(1L),
            totalVolumeKg = totalVolume,
            feelingRating = feelingRating.toLong().coerceIn(1L, 5L),
            muscleZones = inferredZones.map { it.name },
            exerciseResults = results,
            prCount = prCount.toLong(),
            xpEarned = xpEarned,
            note = note?.trim()?.take(200)?.ifEmpty { null }
        )

        val provisionalSessions = listOf(session) + allSessionsBefore
        val effectiveLastDate = if (trainerState.lastWorkoutDateKey.isNullOrBlank() || dateKey >= trainerState.lastWorkoutDateKey) {
            dateKey
        } else {
            trainerState.lastWorkoutDateKey
        }
        val provisionalState = trainerState.copy(
            currentStreak = nextStreak,
            bestStreak = nextBestStreak,
            totalXp = trainerState.totalXp + xpEarned,
            lastWorkoutDateKey = effectiveLastDate,
            exerciseProgress = updatedProgress
        )
        val allBadges = AchievementEngine.evaluateAll(provisionalSessions, provisionalState)
        val prevUnlocked = trainerState.unlockedBadgeIds.toSet()
        val newlyUnlocked = allBadges.filter { it.isUnlocked && it.id !in prevUnlocked }
        val badgeXpBonus = newlyUnlocked.sumOf { it.xpReward.toLong() }

        return SessionComputeResult(
            session = session.copy(xpEarned = xpEarned + badgeXpBonus),
            updatedProgressMap = updatedProgress,
            newlyUnlockedBadges = newlyUnlocked,
            nextXp = trainerState.totalXp + xpEarned + badgeXpBonus,
            nextCurrentStreak = nextStreak,
            nextBestStreak = nextBestStreak,
            prNames = prNames
        )
    }

    fun isoDayOfWeek(dateKey: String): Int {
        val parts = dateKey.split("-")
        if (parts.size != 3) return 1
        val cal = Calendar.getInstance().apply {
            clear()
            set(parts[0].toIntOrNull() ?: 2026, ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11), (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31))
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }
}

object AchievementEngine {

    fun evaluateAll(
        sessions: List<WorkoutSession>,
        state: TrainerUserState
    ): List<AchievementBadge> {
        val totalWorkouts = max(sessions.size, state.presetCompletedCounts.values.sum().toInt())
        val totalMinutes = sessions.sumOf { it.durationMinutes }.toInt()
        val totalPrs = sessions.sumOf { it.prCount.toInt() }
        val timerSessions = sessions.count { it.sessionKind == "TIMER" }
        val tabataSessions = sessions.count { it.timerMode == "TABATA" }
        val bestStreak = state.bestStreak.toInt()
        val uniqueCats = sessions.map { it.category }.toSet().size
        val flexCount = sessions.count {
            it.category in setOf(WorkoutCategory.STRETCH.name, WorkoutCategory.YOGA_PILATES.name, WorkoutCategory.LFK.name)
        }
        val breathCount = sessions.count { it.category == WorkoutCategory.BREATH_ANTI.name }
        val bandCount = sessions.count { it.category == WorkoutCategory.BANDS.name }
        val kbCount = sessions.count { it.category == WorkoutCategory.KETTLEBELL.name }
        val runDanceCount = sessions.count {
            it.category in setOf(WorkoutCategory.RUN_WALK.name, WorkoutCategory.DANCE.name, WorkoutCategory.CARDIO.name)
        }
        val calCount = sessions.count { it.category == WorkoutCategory.CALISTHENICS.name }
        val completedCourseDays = state.completedCourseDayKeys.size

        fun badge(id: String, title: String, desc: String, target: Int, current: Int, xp: Int, hint: String) =
            AchievementBadge(
                id = id,
                title = title,
                description = desc,
                target = target,
                current = current.coerceAtMost(target),
                xpReward = xp,
                isUnlocked = current >= target || id in state.unlockedBadgeIds,
                categoryHint = hint
            )

        return listOf(
            badge("first_step", "Первый шаг", "Завершите первую тренировку", 1, totalWorkouts, 50, "Старт"),
            badge("five_workouts", "Вхожу во вкус", "Завершите 5 тренировок", 5, totalWorkouts, 80, "Регулярность"),
            badge("twenty_workouts", "Железная дисциплина", "Завершите 20 тренировок", 20, totalWorkouts, 200, "Сила привычки"),
            badge("streak_3", "Искра ритма", "Серия 3 дня подряд", 3, bestStreak, 75, "Стрик"),
            badge("streak_7", "Неделя силы", "Серия 7 дней подряд", 7, bestStreak, 150, "Стрик"),
            badge("streak_30", "Марафонец 30 дней", "Серия 30 дней подряд", 30, bestStreak, 400, "Легенда"),
            badge("pr_hunter", "Охотник за рекордами", "Установите 3 личных рекорда (PR)", 3, totalPrs, 120, "Прогресс"),
            badge("tabata_master", "Мастер интервалов", "Завершите 3 сессии в таймере Табата / EMOM / AMRAP", 3, timerSessions, 100, "Таймер"),
            badge("flex_guru", "Гибкое тело", "5 тренировок растяжки, йоги или ЛФК", 5, flexCount, 100, "Восстановление"),
            badge("breath_calm", "Гармония дыхания", "3 практики дыхания и антистресса", 3, breathCount, 90, "Баланс"),
            badge("bands_king", "Мастер резинок", "3 тренировки с фитнес-резинками", 3, bandCount, 90, "Инвентарь"),
            badge("kb_titan", "Укротитель гирь", "3 тренировки с гирями", 3, kbCount, 110, "Мощь"),
            badge("cardio_spark", "Кардио-двигатель", "5 сессий кардио, танцев или бега", 5, runDanceCount, 110, "Выносливость"),
            badge("explorer_5", "Универсальный атлет", "Попробуйте 5 разных направлений", 5, uniqueCats, 140, "Разнообразие"),
            badge("course_step", "Курс на цель", "Отметьте 7 дней многодневных курсов", 7, completedCourseDays, 120, "Курсы"),
            badge("cal_hero", "Хозяин турника", "3 тренировки воркаута", 3, calCount, 110, "Калистеника"),
            badge("time_300", "300 минут движения", "Наберите 300 активных минут", 300, totalMinutes, 180, "Объём")
        )
    }
}

object WorkoutOfTheDaySelector {

    fun select(
        todayKey: String,
        sleepMinutesToday: Long,
        stressLevel: Long?,
        restingHeartRate: Long?,
        workoutMinutesToday: Long,
        savedPlans: List<WorkoutPlan>,
        trainerState: TrainerUserState,
        sessions: List<WorkoutSession>
    ): WorkoutOfTheDayRecommendation {
        val allPlans = WorkoutCatalog.presets + savedPlans
        val byId = allPlans.associateBy { it.id }

        // 1. Check today's scheduled calendar slot first
        val dow = TrainerAnalyticsEngine.isoDayOfWeek(todayKey).toLong()
        val scheduledToday = trainerState.scheduledSlots
            .filter { slot ->
                (!slot.isRecurring && slot.dateKey == todayKey) ||
                    (slot.isRecurring && slot.dayOfWeek == dow)
            }
            .minByOrNull { it.timeLabel }
        if (scheduledToday != null) {
            val matchedPlan = byId[scheduledToday.planId]
            if (matchedPlan != null) {
                return WorkoutOfTheDayRecommendation(
                    plan = matchedPlan,
                    badgeRu = "По расписанию • ${scheduledToday.timeLabel}",
                    reasonRu = "Запланировано в вашем календаре тренировок на сегодня.",
                    isFromSchedule = true
                )
            }
        }

        // 2. Smart biometric & recovery adaptation
        val lowSleep = sleepMinutesToday in 1L..359L
        val highStress = (stressLevel ?: 0L) >= 4L
        val highPulse = (restingHeartRate ?: 0L) >= 85L
        val alreadyTrainedLong = workoutMinutesToday >= 30L

        if (alreadyTrainedLong) {
            val recovery = WorkoutCatalog.findPresetById("preset_run_recovery_cooldown")
                ?: WorkoutCatalog.presets.first()
            return WorkoutOfTheDayRecommendation(
                plan = recovery,
                badgeRu = "Восстановление",
                reasonRu = "Вы уже активно позанимались ($workoutMinutesToday мин) — мягкая заминка ускорит восстановление.",
                isFromSchedule = false
            )
        }

        if (highStress || lowSleep || highPulse) {
            val planId = if (highStress) "preset_breath_stress_reset" else "preset_lfk_desk_warrior"
            val gentle = WorkoutCatalog.findPresetById(planId) ?: WorkoutCatalog.presets.first()
            val why = when {
                highStress -> "Отмечен повышенный стресс ($stressLevel/5) — дыхание и разгрузка помогут перезагрузиться."
                lowSleep -> "Сон сегодня короче обычного — бережная практика поддержит энергию без перегрузки."
                else -> "Повышенный пульс в покое — рекомендуем спокойный восстановительный формат."
            }
            return WorkoutOfTheDayRecommendation(
                plan = gentle,
                badgeRu = "Бережный выбор ИИ",
                reasonRu = why,
                isFromSchedule = false
            )
        }

        // 3. Pick based on freshest muscle zones and weekday rotation
        val readiness = TrainerAnalyticsEngine.computeMuscleReadiness(sessions, todayKey)
        val rotationPool = listOf(
            "preset_home_fullbody_long",
            "preset_bands_glutes_burn",
            "preset_dance_cardio_party",
            "preset_kb_total_power",
            "preset_run_intervals_start",
            "preset_cal_street_base",
            "preset_breath_deep_sleep_ritual"
        )
        val recentPlanIds = sessions.take(3).map { it.planId }.toSet()
        val chosenId = rotationPool
            .drop(dow.toInt() % rotationPool.size)
            .plus(rotationPool)
            .firstOrNull { it !in recentPlanIds && byId[it] != null }
            ?: rotationPool.first()

        val chosen = byId[chosenId] ?: WorkoutCatalog.presets.first()
        val glutesFresh = (readiness[MuscleZone.GLUTES]?.recoveryPercent ?: 100) >= 75
        val reason = if (glutesFresh) {
            "Мышцы хорошо восстановились — отличный день для комплексной тренировки и роста серии!"
        } else {
            "Сбалансированный комплекс дня для поддержания формы и сохранения стрика."
        }
        return WorkoutOfTheDayRecommendation(
            plan = chosen,
            badgeRu = "Выбор AI-Тренера",
            reasonRu = reason,
            isFromSchedule = false
        )
    }
}
