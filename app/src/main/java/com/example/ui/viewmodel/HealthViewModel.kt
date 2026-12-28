package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.HealthRepository
import com.example.data.model.ActivityLog
import com.example.data.model.BodyMetric
import com.example.data.model.CycleLog
import com.example.data.model.CyclePhase
import com.example.data.model.FlowLevel
import com.example.data.model.IntakeStatus
import com.example.data.model.LabCategory
import com.example.data.model.LabResult
import com.example.data.model.MealLog
import com.example.data.model.MealTiming
import com.example.data.model.MealType
import com.example.data.model.Medication
import com.example.data.model.MedicationForm
import com.example.data.model.MedicationIntake
import com.example.data.model.MedicationScheduleType
import com.example.data.model.MoodLog
import com.example.data.model.ScheduleSlot
import com.example.data.model.SleepLog
import com.example.data.model.TrainerUserState
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WellnessLog
import com.example.data.model.IntervalTimerMode
import com.example.data.model.MuscleZone
import com.example.data.model.ScheduledWorkoutSlot
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutSessionReview
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.trainer.AchievementEngine
import com.example.data.trainer.TrainerAnalyticsEngine
import com.example.data.trainer.WorkoutOfTheDaySelector
import com.example.ui.components.ExtendedBodyMetricInput
import com.example.ui.components.MealMicronutrientInput
import com.example.ui.components.SleepExtras
import com.example.util.DateUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val TAG = "HealthVM"
private const val STOP_TIMEOUT_MS = 5000L

private data class CoreStreams(
    val profile: UserProfile?,
    val activities: List<ActivityLog>,
    val sleeps: List<SleepLog>,
    val waters: List<WaterLog>,
    val meals: List<MealLog>
)

private data class SecondaryStreams(
    val medications: List<Medication>,
    val intakes: List<MedicationIntake>,
    val metrics: List<BodyMetric>,
    val moods: List<MoodLog>,
    val cycles: List<CycleLog>,
    val labResults: List<LabResult> = emptyList(),
    val wellnessLogs: List<WellnessLog> = emptyList(),
    val workoutPlans: List<WorkoutPlan> = emptyList(),
    val workoutSessions: List<WorkoutSession> = emptyList(),
    val trainerState: TrainerUserState = TrainerUserState()
)

class HealthViewModel(
    private val repository: HealthRepository,
    private val currentUserId: String,
    private val initialDisplayName: String,
    hardwareStepsFlow: Flow<Long>
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _hardwareSteps = MutableStateFlow(0L)

    init {
        viewModelScope.launch {
            repository.ensureProfileInitialized(initialDisplayName).onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Не удалось инициализировать профиль")
            }
        }
        viewModelScope.launch {
            hardwareStepsFlow
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Hardware step stream error", e)
                }
                .distinctUntilChanged()
                .collect { steps ->
                    _hardwareSteps.value = steps
                }
        }
    }

    private fun <T> safeStream(flow: Flow<T>, default: T): Flow<Result<T>> =
        flow
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Firestore stream error", rootError)
                throw rootError
            }
            .let { wrapped ->
                kotlinx.coroutines.flow.flow {
                    try {
                        wrapped.collect { emit(Result.success(it)) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        emit(Result.failure(e))
                    }
                }
            }

    private val coreStreamsFlow: Flow<Result<CoreStreams>> = combine(
        safeStream(repository.observeProfile(currentUserId), null),
        safeStream(repository.observeActivityLogs(currentUserId), emptyList()),
        safeStream(repository.observeSleepLogs(currentUserId), emptyList()),
        safeStream(repository.observeWaterLogs(currentUserId), emptyList()),
        safeStream(repository.observeMealLogs(currentUserId), emptyList())
    ) { prof, act, slp, wat, meal ->
        val firstError = listOf(prof, act, slp, wat, meal).firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstError != null) {
            Result.failure(firstError)
        } else {
            Result.success(
                CoreStreams(
                    profile = prof.getOrNull(),
                    activities = act.getOrNull().orEmpty(),
                    sleeps = slp.getOrNull().orEmpty(),
                    waters = wat.getOrNull().orEmpty(),
                    meals = meal.getOrNull().orEmpty()
                )
            )
        }
    }

    private val secondaryStreamsFlow: Flow<Result<SecondaryStreams>> = combine(
        combine(
            safeStream(repository.observeMedications(currentUserId), emptyList()),
            safeStream(repository.observeMedicationIntakes(currentUserId), emptyList()),
            safeStream(repository.observeBodyMetrics(currentUserId), emptyList()),
            safeStream(repository.observeLabResults(currentUserId), emptyList()),
            safeStream(repository.observeWellnessLogs(currentUserId), emptyList())
        ) { meds, intakes, metrics, labs, wellness ->
            listOf(meds, intakes, metrics, labs, wellness)
        },
        combine(
            safeStream(repository.observeMoodLogs(currentUserId), emptyList()),
            safeStream(repository.observeCycleLogs(currentUserId), emptyList()),
            safeStream(repository.observeWorkoutPlans(currentUserId), emptyList()),
            safeStream(repository.observeWorkoutSessions(currentUserId), emptyList()),
            safeStream(repository.observeTrainerState(currentUserId), TrainerUserState(userId = currentUserId))
        ) { moods, cycles, plans, sessions, tState ->
            listOf(moods, cycles, plans, sessions, tState)
        }
    ) { first, second ->
        @Suppress("UNCHECKED_CAST")
        val meds = first[0] as Result<List<Medication>>
        @Suppress("UNCHECKED_CAST")
        val intakes = first[1] as Result<List<MedicationIntake>>
        @Suppress("UNCHECKED_CAST")
        val metrics = first[2] as Result<List<BodyMetric>>
        @Suppress("UNCHECKED_CAST")
        val labs = first[3] as Result<List<LabResult>>
        @Suppress("UNCHECKED_CAST")
        val wellness = first[4] as Result<List<WellnessLog>>
        @Suppress("UNCHECKED_CAST")
        val moods = second[0] as Result<List<MoodLog>>
        @Suppress("UNCHECKED_CAST")
        val cycles = second[1] as Result<List<CycleLog>>
        @Suppress("UNCHECKED_CAST")
        val plans = second[2] as Result<List<WorkoutPlan>>
        @Suppress("UNCHECKED_CAST")
        val sessions = second[3] as Result<List<WorkoutSession>>
        @Suppress("UNCHECKED_CAST")
        val tState = second[4] as Result<TrainerUserState>
        val firstError = listOf(meds, intakes, metrics, labs, wellness, moods, cycles, plans, sessions, tState)
            .firstOrNull { it.isFailure }?.exceptionOrNull()
        if (firstError != null) {
            Result.failure(firstError)
        } else {
            Result.success(
                SecondaryStreams(
                    medications = meds.getOrNull().orEmpty(),
                    intakes = intakes.getOrNull().orEmpty(),
                    metrics = metrics.getOrNull().orEmpty(),
                    moods = moods.getOrNull().orEmpty(),
                    cycles = cycles.getOrNull().orEmpty(),
                    labResults = labs.getOrNull().orEmpty(),
                    wellnessLogs = wellness.getOrNull().orEmpty(),
                    workoutPlans = plans.getOrNull().orEmpty(),
                    workoutSessions = sessions.getOrNull().orEmpty(),
                    trainerState = tState.getOrNull() ?: TrainerUserState(userId = currentUserId)
                )
            )
        }
    }

    private val baseDashboardFlow: Flow<Result<HealthDashboardData>> = combine(
        coreStreamsFlow,
        secondaryStreamsFlow,
        _selectedDateKey
    ) { coreRes, secRes, dateKey ->
        val error = coreRes.exceptionOrNull() ?: secRes.exceptionOrNull()
        if (error != null) {
            Result.failure(error)
        } else {
            val core = coreRes.getOrThrow()
            val sec = secRes.getOrThrow()
            Result.success(buildDashboardData(core, sec, dateKey))
        }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<UiState<HealthDashboardData>> = combine(
        baseDashboardFlow,
        _hardwareSteps
    ) { baseRes, hwSteps ->
        val error = baseRes.exceptionOrNull()
        if (error != null) {
            UiState.Error(error.localizedMessage ?: "Ошибка загрузки данных из облака")
        } else {
            UiState.Success(applyHardwareSteps(baseRes.getOrThrow(), hwSteps))
        }
    }.flowOn(Dispatchers.Default)
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading
    )

    private fun applyHardwareSteps(base: HealthDashboardData, hwSteps: Long): HealthDashboardData {
        val today = DateUtils.todayKey()
        val isToday = base.selectedDateKey == today
        val effectiveHwSteps = if (isToday && base.profile.stepSensorEnabled) hwSteps else 0L
        if (effectiveHwSteps == 0L) return base

        val totalStepsToday = base.totalStepsToday + effectiveHwSteps
        val updatedSteps7Days = base.steps7Days.map { pt ->
            if (pt.dateKey == today) pt.copy(value = pt.value + effectiveHwSteps.toFloat()) else pt
        }
        val stepRatio = (totalStepsToday.toFloat() / base.profile.stepGoal.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val waterRatio = (base.totalWaterTodayMl.toFloat() / base.profile.waterGoalMl.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val sleepRatio = if (base.sleepMinutesToday > 0) {
            (base.sleepMinutesToday.toFloat() / base.profile.sleepGoalMinutes.coerceAtLeast(1L)).coerceIn(0f, 1f)
        } else 0.5f
        val medRatio = if (base.scheduledDosesToday.isEmpty()) 1f else {
            (base.medicationDaySummary.takenCount.toFloat() / base.scheduledDosesToday.size).coerceIn(0f, 1f)
        }
        val moodRatio = ((base.latestMoodToday?.moodScore ?: 4L).toFloat() / 5f).coerceIn(0f, 1f)
        val wellnessScore = ((stepRatio * 28f + waterRatio * 24f + sleepRatio * 24f + medRatio * 12f + moodRatio * 12f))
            .roundToInt()
            .coerceIn(0, 100)

        return base.copy(
            totalStepsToday = totalStepsToday,
            hardwareStepsToday = effectiveHwSteps,
            steps7Days = updatedSteps7Days,
            wellnessScore = wellnessScore
        )
    }

    private fun buildDashboardData(
        core: CoreStreams,
        sec: SecondaryStreams,
        dateKey: String
    ): HealthDashboardData {
        val profile = core.profile ?: UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName
        )
        val effectiveHwSteps = 0L

        val activitiesToday = core.activities.filter { it.dateKey == dateKey }
        val sleepsToday = core.sleeps.filter { it.dateKey == dateKey }
        val watersToday = core.waters.filter { it.dateKey == dateKey }
        val mealsToday = core.meals.filter { it.dateKey == dateKey }

        val loggedSteps = activitiesToday.sumOf { it.steps }
        val totalStepsToday = loggedSteps + effectiveHwSteps
        val caloriesBurnedToday = activitiesToday.sumOf { it.caloriesBurned }
        val workoutMinutesToday = activitiesToday.sumOf { it.durationMinutes }
        val totalWaterTodayMl = watersToday.sumOf { it.amountMl }

        val sleepMinutesToday = sleepsToday.sumOf { it.durationMinutes }
        val sleepQualityToday = sleepsToday.firstOrNull()?.quality?.toInt() ?: 0

        val caloriesInToday = mealsToday.sumOf { it.calories }
        val proteinToday = mealsToday.sumOf { it.proteinGrams }
        val fatToday = mealsToday.sumOf { it.fatGrams }
        val carbsToday = mealsToday.sumOf { it.carbsGrams }

        val allMedications = sec.medications
        val pausedOrCompletedMeds = allMedications.filter { !it.active || it.paused || it.hasCourseCompleted(dateKey) }
        val activeMeds = allMedications.filter { it.active && !it.paused && !it.hasCourseCompleted(dateKey) }
        val scheduledMeds = activeMeds.filter { it.resolvedScheduleType() == MedicationScheduleType.SCHEDULED }
        val asNeededMeds = activeMeds.filter { it.resolvedScheduleType() == MedicationScheduleType.AS_NEEDED }

        val intakesToday = sec.intakes.filter { it.dateKey == dateKey }
        val scheduledDosesToday = scheduledMeds
            .flatMap { med ->
                val times = med.resolvedDoseTimes()
                val progress = med.courseProgress(dateKey)
                times.map { doseTime ->
                    val matchingIntake = intakesToday.firstOrNull { intake ->
                        intake.medicationId == med.id && (
                            intake.doseTime == doseTime ||
                                (times.size == 1 && intake.doseTime.isBlank())
                            )
                    }
                    val status = matchingIntake?.resolvedStatus() ?: IntakeStatus.PENDING
                    ScheduledDoseItem(
                        medication = med,
                        doseTime = doseTime,
                        slot = ScheduleSlot.fromDoseTime(doseTime),
                        intake = matchingIntake,
                        status = status,
                        courseProgress = progress
                    )
                }
            }
            .sortedWith(compareBy<ScheduledDoseItem> { it.doseTime }.thenBy { it.medication.name })

        val takenDosesCount = scheduledDosesToday.count { it.status == IntakeStatus.TAKEN }
        val skippedDosesCount = scheduledDosesToday.count { it.status == IntakeStatus.SKIPPED }
        val pendingDosesCount = scheduledDosesToday.count { it.status == IntakeStatus.PENDING }
        val prnMedIds = asNeededMeds.map { it.id }.toSet()
        val prnTakenTodayCount = intakesToday.count {
            it.medicationId in prnMedIds && it.resolvedStatus() == IntakeStatus.TAKEN
        }

        val last7Keys = DateUtils.lastNDaysKeys(7, dateKey)
        val last7KeySet = last7Keys.toSet()
        val totalPlannedPerDay = scheduledMeds.sumOf { it.resolvedDoseTimes().size }.coerceAtLeast(0)
        val taken7DaysCount = sec.intakes.count {
            it.dateKey in last7KeySet && it.resolvedStatus() == IntakeStatus.TAKEN
        }
        val skipped7DaysCount = sec.intakes.count {
            it.dateKey in last7KeySet && it.resolvedStatus() == IntakeStatus.SKIPPED
        }
        val adherenceDenominator = (taken7DaysCount + skipped7DaysCount).coerceAtLeast(
            if (totalPlannedPerDay > 0) totalPlannedPerDay else 0
        )
        val adherence7DaysPercent = if (adherenceDenominator == 0) {
            100
        } else {
            ((taken7DaysCount.toFloat() / adherenceDenominator.toFloat()) * 100f)
                .roundToInt()
                .coerceIn(0, 100)
        }

        val medDaySummary = MedicationDaySummary(
            totalScheduledDoses = scheduledDosesToday.size,
            takenCount = takenDosesCount,
            skippedCount = skippedDosesCount,
            pendingCount = pendingDosesCount,
            prnTakenTodayCount = prnTakenTodayCount,
            adherence7DaysPercent = adherence7DaysPercent
        )

        val lowStockMedications = activeMeds.filter { it.hasLowStock() }
        val recentMedicationIntakes = sec.intakes
            .filter { it.resolvedStatus() != IntakeStatus.PENDING }
            .sortedWith(compareByDescending<MedicationIntake> { it.dateKey }.thenByDescending { it.takenTimeLabel })
            .take(40)

        val takenIdsToday = scheduledMeds
            .filter { med ->
                val doses = scheduledDosesToday.filter { it.medication.id == med.id }
                doses.isNotEmpty() && doses.all { it.status == IntakeStatus.TAKEN }
            }
            .map { it.id }
            .toSet()

        val latestMetric = sec.metrics.maxWithOrNull(
            compareBy<BodyMetric> { it.dateKey }.thenBy { it.createdAt?.seconds ?: 0L }
        )
        val latestMoodToday = sec.moods.firstOrNull { it.dateKey == dateKey }
        val todayCycleLog = sec.cycles.firstOrNull { it.dateKey == dateKey }

        val activitiesByDate = core.activities.filter { it.dateKey in last7KeySet }.groupBy { it.dateKey }
        val watersByDate = core.waters.filter { it.dateKey in last7KeySet }.groupBy { it.dateKey }
        val sleepsByDate = core.sleeps.filter { it.dateKey in last7KeySet }.groupBy { it.dateKey }
        val mealsByDate = core.meals.filter { it.dateKey in last7KeySet }.groupBy { it.dateKey }

        val steps7Days = last7Keys.map { k ->
            val daySteps = activitiesByDate[k].orEmpty().sumOf { it.steps }
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), daySteps.toFloat())
        }
        val water7Days = last7Keys.map { k ->
            val ml = watersByDate[k].orEmpty().sumOf { it.amountMl }
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), ml.toFloat())
        }
        val sleep7Days = last7Keys.map { k ->
            val hrs = sleepsByDate[k].orEmpty().sumOf { it.durationMinutes } / 60f
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), hrs)
        }
        val calories7Days = last7Keys.map { k ->
            val kcal = mealsByDate[k].orEmpty().sumOf { it.calories }
            DailyTrendPoint(k, DateUtils.shortDayLabel(k), kcal.toFloat())
        }

        val cyclePrediction = computeCyclePrediction(
            cycles = sec.cycles,
            cycleLength = profile.cycleLengthDays.toInt().coerceIn(20, 45),
            periodLength = profile.periodLengthDays.toInt().coerceIn(2, 10),
            todayKey = dateKey
        )

        val stepRatio = (totalStepsToday.toFloat() / profile.stepGoal.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val waterRatio = (totalWaterTodayMl.toFloat() / profile.waterGoalMl.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val sleepRatio = if (sleepMinutesToday > 0) {
            (sleepMinutesToday.toFloat() / profile.sleepGoalMinutes.coerceAtLeast(1L)).coerceIn(0f, 1f)
        } else 0.5f
        val medRatio = if (scheduledDosesToday.isEmpty()) 1f else {
            (takenDosesCount.toFloat() / scheduledDosesToday.size).coerceIn(0f, 1f)
        }
        val moodRatio = ((latestMoodToday?.moodScore ?: 4L).toFloat() / 5f).coerceIn(0f, 1f)
        val wellnessScore = ((stepRatio * 28f + waterRatio * 24f + sleepRatio * 24f + medRatio * 12f + moodRatio * 12f))
            .roundToInt()
            .coerceIn(0, 100)

        val extendedMetrics = MetricsAnalyticsEngine.compute(
            profile = profile,
            dateKey = dateKey,
            bodyMetrics = sec.metrics,
            labResults = sec.labResults,
            wellnessLogs = sec.wellnessLogs,
            sleepLogs = core.sleeps,
            mealsToday = mealsToday
        )

        val vitalBodyMetrics = sec.metrics.filter { it.hasVitals() }.take(25)
        val bodyCompMetrics = sec.metrics.filter { it.hasBodyCompositionOrCircumferences() }.take(25)
        val slotOrder = listOf(
            ScheduleSlot.MORNING,
            ScheduleSlot.AFTERNOON,
            ScheduleSlot.EVENING,
            ScheduleSlot.BEDTIME
        )
        val dosesBySlot = slotOrder.mapNotNull { slot ->
            val items = scheduledDosesToday.filter { it.slot == slot }
            if (items.isEmpty()) null else DoseSlotGroup(
                slot = slot,
                doses = items,
                takenCount = items.count { it.status == IntakeStatus.TAKEN }
            )
        }
        val prnTakenCountByMedId = intakesToday
            .filter { it.resolvedStatus() == IntakeStatus.TAKEN }
            .groupingBy { it.medicationId }
            .eachCount()
        val skippedMedicationIntakes = recentMedicationIntakes.filter { it.resolvedStatus() == IntakeStatus.SKIPPED }
        val takenMedicationIntakes = recentMedicationIntakes.filter { it.resolvedStatus() == IntakeStatus.TAKEN }

        return HealthDashboardData(
            profile = profile,
            selectedDateKey = dateKey,
            totalStepsToday = totalStepsToday,
            hardwareStepsToday = effectiveHwSteps,
            caloriesBurnedToday = caloriesBurnedToday,
            workoutMinutesToday = workoutMinutesToday,
            totalWaterTodayMl = totalWaterTodayMl,
            sleepMinutesToday = sleepMinutesToday,
            sleepQualityToday = sleepQualityToday,
            caloriesInToday = caloriesInToday,
            proteinToday = proteinToday,
            fatToday = fatToday,
            carbsToday = carbsToday,
            allMedications = allMedications,
            activeMedications = activeMeds,
            pausedOrCompletedMedications = pausedOrCompletedMeds,
            asNeededMedications = asNeededMeds,
            scheduledDosesToday = scheduledDosesToday,
            lowStockMedications = lowStockMedications,
            medicationDaySummary = medDaySummary,
            recentMedicationIntakes = recentMedicationIntakes,
            allMedicationIntakesToday = intakesToday,
            takenMedicationIdsToday = takenIdsToday,
            latestBodyMetric = latestMetric,
            latestMoodToday = latestMoodToday,
            todayCycleLog = todayCycleLog,
            cyclePrediction = cyclePrediction,
            activityLogsToday = activitiesToday,
            sleepLogsToday = sleepsToday,
            waterLogsToday = watersToday,
            mealLogsToday = mealsToday,
            allBodyMetrics = sec.metrics,
            allMoodLogs = sec.moods,
            allCycleLogs = sec.cycles,
            allSleepLogs = core.sleeps,
            allMealLogs = core.meals,
            allLabResults = sec.labResults,
            allWellnessLogs = sec.wellnessLogs,
            vitalBodyMetrics = vitalBodyMetrics,
            bodyCompMetrics = bodyCompMetrics,
            dosesBySlot = dosesBySlot,
            prnTakenCountByMedId = prnTakenCountByMedId,
            skippedMedicationIntakes = skippedMedicationIntakes,
            takenMedicationIntakes = takenMedicationIntakes,
            extendedMetrics = extendedMetrics,
            workoutPlans = sec.workoutPlans,
            workoutSessions = sec.workoutSessions,
            trainerState = sec.trainerState,
            effectiveStreak = TrainerAnalyticsEngine.computeEffectiveStreak(sec.trainerState, dateKey),
            workoutOfTheDay = WorkoutOfTheDaySelector.select(
                todayKey = dateKey,
                sleepMinutesToday = sleepMinutesToday,
                stressLevel = latestMoodToday?.stressLevel,
                restingHeartRate = latestMetric?.restingHeartRateBpm ?: latestMetric?.heartRateBpm,
                workoutMinutesToday = workoutMinutesToday,
                savedPlans = sec.workoutPlans,
                trainerState = sec.trainerState,
                sessions = sec.workoutSessions
            ),
            steps7Days = steps7Days,
            water7Days = water7Days,
            sleep7Days = sleep7Days,
            calories7Days = calories7Days,
            wellnessScore = wellnessScore
        )
    }

    private fun computeCyclePrediction(
        cycles: List<CycleLog>,
        cycleLength: Int,
        periodLength: Int,
        todayKey: String
    ): CyclePrediction {
        val periodStart = cycles
            .filter { it.resolvedFlow() != FlowLevel.NONE }
            .sortedByDescending { it.dateKey }
            .firstOrNull()

        if (periodStart == null) {
            return CyclePrediction(
                currentDay = 1,
                currentPhase = CyclePhase.FOLLICULAR,
                daysUntilNextPeriod = cycleLength,
                nextPeriodDateLabel = "Добавьте отметку начала цикла",
                hasHistory = false
            )
        }

        val elapsed = DateUtils.daysBetween(periodStart.dateKey, todayKey).coerceAtLeast(0)
        val dayInCycle = (elapsed % cycleLength) + 1
        val ovulationDay = (cycleLength - 14).coerceAtLeast(periodLength + 2)
        val phase = when {
            dayInCycle <= periodLength -> CyclePhase.MENSTRUAL
            dayInCycle < ovulationDay - 1 -> CyclePhase.FOLLICULAR
            dayInCycle in (ovulationDay - 1)..(ovulationDay + 1) -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
        val daysLeft = (cycleLength - dayInCycle + 1).coerceAtLeast(1)
        val nextKey = DateUtils.shiftDateKey(todayKey, daysLeft)

        return CyclePrediction(
            currentDay = dayInCycle,
            currentPhase = phase,
            daysUntilNextPeriod = daysLeft,
            nextPeriodDateLabel = DateUtils.shortDateLabel(nextKey),
            hasHistory = true
        )
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftSelectedDate(delta: Int) {
        _selectedDateKey.value = DateUtils.shiftDateKey(_selectedDateKey.value, delta)
    }

    fun quickAddWater(amountMl: Long) {
        val dateKey = _selectedDateKey.value
        val time = DateUtils.nowTimeLabel()
        viewModelScope.launch {
            repository.addWaterLog(dateKey, amountMl, time)
                .onSuccess { _events.tryEmit("+$amountMl мл воды добавлено") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения воды") }
        }
    }

    fun addActivity(
        steps: Long,
        workoutType: String,
        durationMinutes: Long,
        caloriesBurned: Long,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addActivityLog(dateKey, steps, workoutType, durationMinutes, caloriesBurned, note)
                .onSuccess { _events.tryEmit("Активность сохранена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения активности") }
        }
    }

    fun addSleep(
        bedTime: String,
        wakeTime: String,
        quality: Long,
        note: String?,
        extras: SleepExtras = SleepExtras()
    ) {
        val dateKey = _selectedDateKey.value
        val duration = DateUtils.computeSleepDurationMinutes(bedTime, wakeTime)
        viewModelScope.launch {
            repository.addSleepLog(
                dateKey = dateKey,
                bedTime = bedTime,
                wakeTime = wakeTime,
                durationMinutes = duration,
                quality = quality,
                note = note,
                deepMinutes = extras.deepMinutes,
                lightMinutes = extras.lightMinutes,
                remMinutes = extras.remMinutes,
                awakeMinutes = extras.awakeMinutes,
                latencyMinutes = extras.latencyMinutes,
                awakeningsCount = extras.awakeningsCount,
                napMinutes = extras.napMinutes
            )
                .onSuccess { _events.tryEmit("Сон (${DateUtils.formatMinutesAsHours(duration)}) сохранён") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения сна") }
        }
    }

    fun addMeal(
        mealType: MealType,
        title: String,
        calories: Long,
        protein: Long,
        fat: Long,
        carbs: Long,
        micros: MealMicronutrientInput = MealMicronutrientInput()
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addMealLog(
                dateKey = dateKey,
                mealType = mealType,
                title = title,
                calories = calories,
                proteinGrams = protein,
                fatGrams = fat,
                carbsGrams = carbs,
                fiberGrams = micros.fiberGrams,
                sugarGrams = micros.sugarGrams,
                sodiumMg = micros.sodiumMg,
                saturatedFatGrams = micros.saturatedFatGrams,
                omega3Grams = micros.omega3Grams,
                transFatGrams = micros.transFatGrams,
                cholesterolMg = micros.cholesterolMg
            )
                .onSuccess { _events.tryEmit("Приём пищи добавлен") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения питания") }
        }
    }

    fun addMedication(
        name: String,
        dosage: String,
        form: MedicationForm,
        mealTiming: MealTiming,
        scheduleType: MedicationScheduleType,
        doseTimes: List<String>,
        doseUnitsPerIntake: Double,
        courseDays: Long?,
        startDateKey: String?,
        stockRemaining: Double?,
        lowStockThreshold: Double?,
        reminderEnabled: Boolean,
        note: String?,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.addMedication(
                name = name,
                dosage = dosage,
                form = form,
                mealTiming = mealTiming,
                scheduleType = scheduleType,
                doseTimes = doseTimes,
                doseUnitsPerIntake = doseUnitsPerIntake,
                courseDays = courseDays,
                startDateKey = startDateKey,
                stockRemaining = stockRemaining,
                lowStockThreshold = lowStockThreshold,
                reminderEnabled = reminderEnabled,
                note = note
            )
                .onSuccess { id ->
                    onCreated(id)
                    _events.tryEmit("Препарат «$name» добавлен")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка добавления препарата") }
        }
    }

    fun updateMedication(
        medicationId: String,
        name: String,
        dosage: String,
        form: MedicationForm,
        mealTiming: MealTiming,
        scheduleType: MedicationScheduleType,
        doseTimes: List<String>,
        doseUnitsPerIntake: Double,
        courseDays: Long?,
        startDateKey: String?,
        stockRemaining: Double?,
        lowStockThreshold: Double?,
        reminderEnabled: Boolean,
        note: String?,
        onUpdated: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateMedication(
                medicationId = medicationId,
                name = name,
                dosage = dosage,
                form = form,
                mealTiming = mealTiming,
                scheduleType = scheduleType,
                doseTimes = doseTimes,
                doseUnitsPerIntake = doseUnitsPerIntake,
                courseDays = courseDays,
                startDateKey = startDateKey,
                stockRemaining = stockRemaining,
                lowStockThreshold = lowStockThreshold,
                reminderEnabled = reminderEnabled,
                note = note
            )
                .onSuccess {
                    onUpdated()
                    _events.tryEmit("Схема «$name» обновлена")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка обновления препарата") }
        }
    }

    fun toggleMedicationReminder(medicationId: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleMedicationReminder(medicationId, enabled)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось обновить напоминание") }
        }
    }

    fun setMedicationPaused(medication: Medication, paused: Boolean) {
        viewModelScope.launch {
            repository.setMedicationPaused(medication.id, paused)
                .onSuccess {
                    _events.tryEmit(
                        if (paused) "Приём «${medication.name}» на паузе"
                        else "Приём «${medication.name}» возобновлён"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось изменить статус паузы") }
        }
    }

    fun restockMedication(medication: Medication, addAmount: Double) {
        viewModelScope.launch {
            repository.restockMedication(medication.id, addAmount)
                .onSuccess { newStock ->
                    val label = Medication.formatQuantity(newStock)
                    _events.tryEmit("Запас «${medication.name}»: $label ${medication.resolvedForm().unitLabelRu}")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось пополнить запас") }
        }
    }

    fun recordDoseStatus(
        doseItem: ScheduledDoseItem,
        targetStatus: IntakeStatus,
        skipReason: String? = null
    ) {
        val dateKey = _selectedDateKey.value
        val nowTime = DateUtils.nowTimeLabel()
        viewModelScope.launch {
            repository.recordMedicationDoseStatus(
                medication = doseItem.medication,
                dateKey = dateKey,
                doseTime = doseItem.doseTime,
                targetStatus = targetStatus,
                actionTimeLabel = if (targetStatus == IntakeStatus.PENDING) "" else nowTime,
                skipReason = skipReason,
                existingIntake = doseItem.intake,
                isPrnExtraDose = false
            )
                .onSuccess {
                    val msg = when (targetStatus) {
                        IntakeStatus.TAKEN -> "Принято: ${doseItem.medication.name} (${doseItem.doseTime})"
                        IntakeStatus.SKIPPED -> "Пропущено: ${doseItem.medication.name} (${doseItem.doseTime})"
                        IntakeStatus.PENDING -> "Отметка дозы сброшена"
                    }
                    _events.tryEmit(msg)
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка обновления приёма") }
        }
    }

    fun recordAsNeededIntake(medication: Medication) {
        val dateKey = _selectedDateKey.value
        val nowTime = DateUtils.nowTimeLabel()
        viewModelScope.launch {
            repository.recordMedicationDoseStatus(
                medication = medication,
                dateKey = dateKey,
                doseTime = "PRN",
                targetStatus = IntakeStatus.TAKEN,
                actionTimeLabel = nowTime,
                skipReason = null,
                existingIntake = null,
                isPrnExtraDose = true
            )
                .onSuccess {
                    _events.tryEmit("Записан приём «${medication.name}» в $nowTime")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка записи приёма") }
        }
    }

    fun addExtendedBodyMetric(input: ExtendedBodyMetricInput) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addBodyMetric(
                dateKey = dateKey,
                heartRateBpm = input.heartRateBpm,
                systolicMmHg = input.systolicMmHg,
                diastolicMmHg = input.diastolicMmHg,
                weightKg = input.weightKg,
                waistCm = input.waistCm,
                hipsCm = input.hipsCm,
                chestCm = input.chestCm,
                note = input.note,
                restingHeartRateBpm = input.restingHeartRateBpm,
                spo2Percent = input.spo2Percent,
                bodyTempC = input.bodyTempC,
                respiratoryRate = input.respiratoryRate,
                glucoseMmolL = input.glucoseMmolL,
                glucoseContext = input.glucoseContext,
                hrvMs = input.hrvMs,
                vo2Max = input.vo2Max,
                measurementTimeSlot = input.measurementTimeSlot,
                ecgNote = input.ecgNote,
                bodyFatPercent = input.bodyFatPercent,
                muscleMassKg = input.muscleMassKg,
                visceralFatRating = input.visceralFatRating,
                bodyWaterPercent = input.bodyWaterPercent,
                boneMassKg = input.boneMassKg,
                bmrKcal = input.bmrKcal,
                metabolicAge = input.metabolicAge,
                neckCm = input.neckCm,
                shouldersCm = input.shouldersCm,
                bicepsLeftCm = input.bicepsLeftCm,
                bicepsRightCm = input.bicepsRightCm,
                forearmCm = input.forearmCm,
                thighLeftCm = input.thighLeftCm,
                thighRightCm = input.thighRightCm,
                calfLeftCm = input.calfLeftCm,
                calfRightCm = input.calfRightCm
            )
                .onSuccess { _events.tryEmit("Замер сохранён в облако") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения замеров") }
        }
    }

    fun addLabResult(
        markerKey: String,
        markerName: String,
        category: LabCategory,
        value: Double,
        unit: String,
        refMin: Double?,
        refMax: Double?,
        labName: String?,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addLabResult(
                dateKey = dateKey,
                markerKey = markerKey,
                markerName = markerName,
                category = category,
                value = value,
                unit = unit,
                refMin = refMin,
                refMax = refMax,
                labName = labName,
                note = note
            )
                .onSuccess { _events.tryEmit("Анализ «$markerName» сохранён") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения анализа") }
        }
    }

    fun addWellnessLog(
        energyLevel: Long,
        focusLevel: Long,
        fatigueLevel: Long,
        painScore: Long,
        painLocation: String?,
        digestionScore: Long?,
        caffeineMg: Long?,
        alcoholUnits: Double?,
        nicotineCount: Long?,
        screenTimeMinutes: Long?,
        sunlightMinutes: Long?,
        mindfulnessMinutes: Long?,
        habitTags: List<String>,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addWellnessLog(
                dateKey = dateKey,
                energyLevel = energyLevel,
                focusLevel = focusLevel,
                fatigueLevel = fatigueLevel,
                painScore = painScore,
                painLocation = painLocation,
                digestionScore = digestionScore,
                caffeineMg = caffeineMg,
                alcoholUnits = alcoholUnits,
                nicotineCount = nicotineCount,
                screenTimeMinutes = screenTimeMinutes,
                sunlightMinutes = sunlightMinutes,
                mindfulnessMinutes = mindfulnessMinutes,
                habitTags = habitTags,
                note = note
            )
                .onSuccess { _events.tryEmit("Запись самочувствия сохранена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения самочувствия") }
        }
    }

    fun addMoodLog(
        moodScore: Long,
        stressLevel: Long,
        emotionTags: List<String>,
        breathingTechnique: String?,
        breathingMinutes: Long?,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addMoodLog(
                dateKey, moodScore, stressLevel, emotionTags, breathingTechnique, breathingMinutes, note
            )
                .onSuccess { _events.tryEmit("Состояние сохранено") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения настроения") }
        }
    }

    fun addCycleLog(
        flowLevel: FlowLevel,
        phase: CyclePhase,
        symptoms: List<String>,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        viewModelScope.launch {
            repository.addCycleLog(dateKey, flowLevel, phase, symptoms, note)
                .onSuccess { _events.tryEmit("Запись цикла сохранена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения цикла") }
        }
    }

    fun saveWorkoutPlan(plan: WorkoutPlan, onSaved: (String) -> Unit = {}) {
        viewModelScope.launch {
            repository.saveWorkoutPlan(plan)
                .onSuccess { id ->
                    _events.tryEmit("План «${plan.title}» сохранён в облако")
                    onSaved(id)
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось сохранить план тренировки")
                }
        }
    }

    fun updateWorkoutPlan(plan: WorkoutPlan, onUpdated: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateWorkoutPlan(plan)
                .onSuccess {
                    _events.tryEmit("Тренировка «${plan.title}» обновлена")
                    onUpdated()
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось обновить тренировку")
                }
        }
    }

    fun toggleFavoritePlan(planId: String) {
        viewModelScope.launch {
            repository.toggleFavoritePlan(planId)
                .onSuccess { added ->
                    _events.tryEmit(if (added) "Добавлено в избранное" else "Убрано из избранного")
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось обновить избранное")
                }
        }
    }

    fun toggleCourseDayCompleted(courseId: String, dayNumber: Int) {
        viewModelScope.launch {
            repository.toggleCourseDayCompleted(courseId, dayNumber)
                .onSuccess { done ->
                    _events.tryEmit(if (done) "День $dayNumber отмечен выполненным!" else "Отметка дня $dayNumber снята")
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось обновить прогресс курса")
                }
        }
    }

    fun completeWorkoutSession(
        plan: WorkoutPlan,
        durationMinutes: Long,
        caloriesBurned: Long,
        completedSets: Int,
        feelingRating: Int,
        note: String?,
        recordedWeights: Map<String, String> = emptyMap(),
        aiReview: WorkoutSessionReview? = null,
        onSaved: (sessionId: String, prNames: List<String>, newBadgesCount: Int, xpEarned: Long) -> Unit = { _, _, _, _ -> }
    ) {
        val dateKey = _selectedDateKey.value
        val currentData = (uiState.value as? UiState.Success)?.data
        val trainerState = currentData?.trainerState ?: TrainerUserState(userId = currentUserId)
        val existingSessions = currentData?.workoutSessions.orEmpty()
        val outcome = TrainerAnalyticsEngine.computeSessionOutcome(
            plan = plan,
            durationMinutes = durationMinutes,
            caloriesBurned = caloriesBurned,
            completedSets = completedSets,
            feelingRating = feelingRating,
            recordedWeights = recordedWeights,
            note = note,
            dateKey = dateKey,
            trainerState = trainerState,
            allSessionsBefore = existingSessions
        )
        val finalSession = if (aiReview != null) outcome.session.copy(aiReview = aiReview) else outcome.session
        val summaryNote = buildString {
            append("AI-Тренер: подходы $completedSets, нагрузка $feelingRating/5, +${finalSession.xpEarned} XP")
            if (outcome.prNames.isNotEmpty()) append(", PR: ${outcome.prNames.size}")
            if (!note.isNullOrBlank()) append(". ${note.trim()}")
        }.take(200)

        viewModelScope.launch {
            repository.addActivityLog(
                dateKey = dateKey,
                steps = 0L,
                workoutType = plan.title.take(60),
                durationMinutes = durationMinutes.coerceIn(1L, 300L),
                caloriesBurned = caloriesBurned.coerceIn(5L, 3000L),
                note = summaryNote
            ).onFailure { Log.w(TAG, "Failed to mirror workout to activity log", it) }
            val prevLastDate = trainerState.lastWorkoutDateKey
            val effectiveLastDate = if (prevLastDate.isNullOrBlank() || dateKey >= prevLastDate) dateKey else prevLastDate
            repository.saveWorkoutSession(finalSession)
                .onSuccess { sessionId ->
                    val mergedBadges = (trainerState.unlockedBadgeIds + outcome.newlyUnlockedBadges.map { it.id }).distinct()
                    repository.applyTrainerProgressUpdate(
                        totalXp = outcome.nextXp,
                        currentStreak = outcome.nextCurrentStreak,
                        bestStreak = outcome.nextBestStreak,
                        lastWorkoutDateKey = effectiveLastDate,
                        unlockedBadgeIds = mergedBadges,
                        exerciseProgress = outcome.updatedProgressMap
                    )
                    if (plan.id.startsWith("preset_")) {
                        repository.incrementPresetCompletedCount(plan.id)
                    } else if (plan.id.isNotBlank()) {
                        repository.markWorkoutPlanCompleted(plan.id, dateKey)
                    }
                    onSaved(sessionId, outcome.prNames, outcome.newlyUnlockedBadges.size, finalSession.xpEarned)
                    val extra = buildString {
                        append("+${finalSession.xpEarned} XP • стрик ${outcome.nextCurrentStreak} дн.")
                        if (outcome.prNames.isNotEmpty()) append(" • Рекордов: ${outcome.prNames.size}!")
                        if (outcome.newlyUnlockedBadges.isNotEmpty()) append(" • Новых наград: ${outcome.newlyUnlockedBadges.size}!")
                    }
                    _events.tryEmit("Записано! $extra")
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось записать тренировку")
                }
        }
    }

    fun attachSessionReview(sessionId: String, review: WorkoutSessionReview) {
        if (sessionId.isBlank()) return
        viewModelScope.launch {
            repository.updateWorkoutSessionReview(sessionId, review)
        }
    }

    fun completeIntervalTimerSession(
        mode: IntervalTimerMode,
        durationMinutes: Long,
        roundsCompleted: Int,
        estimatedCalories: Long,
        note: String?
    ) {
        val dateKey = _selectedDateKey.value
        val currentData = (uiState.value as? UiState.Success)?.data
        val trainerState = currentData?.trainerState ?: TrainerUserState(userId = currentUserId)
        val existingSessions = currentData?.workoutSessions.orEmpty()
        val xpBase = TrainerAnalyticsEngine.computeXpForSession(
            durationMinutes = durationMinutes,
            completedSets = roundsCompleted,
            prCount = 0,
            isTimerSession = true
        )
        val (nextStreak, nextBest) = TrainerAnalyticsEngine.computeNextStreak(
            currentStreak = trainerState.currentStreak,
            bestStreak = trainerState.bestStreak,
            lastWorkoutDateKey = trainerState.lastWorkoutDateKey,
            newDateKey = dateKey
        )
        val title = "${mode.labelRu}: $roundsCompleted раунд."
        val session = WorkoutSession(
            planId = "timer_${mode.name.lowercase()}",
            planTitle = title,
            category = com.example.data.model.WorkoutCategory.CARDIO.name,
            sessionKind = "TIMER",
            timerMode = mode.name,
            dateKey = dateKey,
            durationMinutes = durationMinutes.coerceIn(1L, 180L),
            caloriesBurned = estimatedCalories.coerceIn(10L, 2000L),
            completedSets = roundsCompleted.toLong().coerceAtLeast(1L),
            totalVolumeKg = 0.0,
            feelingRating = 4L,
            muscleZones = listOf(MuscleZone.CORE.name, MuscleZone.QUADS.name, MuscleZone.GLUTES.name),
            exerciseResults = emptyList(),
            prCount = 0L,
            xpEarned = xpBase,
            note = note?.trim()?.take(200)?.ifEmpty { null }
        )
        val prevLastDate = trainerState.lastWorkoutDateKey
        val effectiveLastDate = if (prevLastDate.isNullOrBlank() || dateKey >= prevLastDate) dateKey else prevLastDate
        val allAfter = listOf(session) + existingSessions
        val provisionalState = trainerState.copy(
            totalXp = trainerState.totalXp + xpBase,
            currentStreak = nextStreak,
            bestStreak = nextBest,
            lastWorkoutDateKey = effectiveLastDate
        )
        val prevUnlocked = trainerState.unlockedBadgeIds.toSet()
        val newBadges = AchievementEngine.evaluateAll(allAfter, provisionalState)
            .filter { it.isUnlocked && it.id !in prevUnlocked }
        val totalXpEarned = xpBase + newBadges.sumOf { it.xpReward.toLong() }

        viewModelScope.launch {
            repository.addActivityLog(
                dateKey = dateKey,
                steps = 0L,
                workoutType = title.take(60),
                durationMinutes = durationMinutes.coerceIn(1L, 180L),
                caloriesBurned = estimatedCalories.coerceIn(10L, 2000L),
                note = "Таймер ${mode.labelRu} • +$totalXpEarned XP"
            ).onFailure { Log.w(TAG, "Failed to mirror timer session to activity log", it) }
            repository.saveWorkoutSession(session.copy(xpEarned = totalXpEarned))
                .onSuccess {
                    val mergedBadges = (trainerState.unlockedBadgeIds + newBadges.map { it.id }).distinct()
                    repository.applyTrainerProgressUpdate(
                        totalXp = trainerState.totalXp + totalXpEarned,
                        currentStreak = nextStreak,
                        bestStreak = nextBest,
                        lastWorkoutDateKey = effectiveLastDate,
                        unlockedBadgeIds = mergedBadges,
                        exerciseProgress = trainerState.exerciseProgress
                    )
                    _events.tryEmit("Сессия «$title» сохранена! +$totalXpEarned XP")
                }
                .onFailure {
                    _events.tryEmit(it.localizedMessage ?: "Не удалось сохранить сессию таймера")
                }
        }
    }

    fun addScheduledWorkoutSlot(slot: ScheduledWorkoutSlot) {
        val trainerState = (uiState.value as? UiState.Success)?.data?.trainerState ?: return
        val updated = (trainerState.scheduledSlots + slot).takeLast(60)
        viewModelScope.launch {
            repository.saveScheduledSlots(updated)
                .onSuccess { _events.tryEmit("Запланировано: ${slot.planTitle}") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось сохранить расписание") }
        }
    }

    fun removeScheduledWorkoutSlot(slotId: String) {
        val trainerState = (uiState.value as? UiState.Success)?.data?.trainerState ?: return
        val updated = trainerState.scheduledSlots.filterNot { it.id == slotId }
        viewModelScope.launch {
            repository.saveScheduledSlots(updated)
                .onSuccess { _events.tryEmit("Удалено из календаря") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Не удалось обновить расписание") }
        }
    }

    fun scheduleTomorrowPlan(planId: String, planTitle: String, categoryName: String) {
        val tomorrowKey = DateUtils.shiftDateKey(DateUtils.todayKey(), 1)
        val slot = ScheduledWorkoutSlot(
            id = "slot_${System.currentTimeMillis()}",
            planId = planId,
            planTitle = planTitle,
            category = categoryName,
            dateKey = tomorrowKey,
            dayOfWeek = 0L,
            isRecurring = false,
            timeLabel = "09:00"
        )
        addScheduledWorkoutSlot(slot)
    }

    fun saveWorkoutReminderPrefs(
        enabled: Boolean,
        hour: Long,
        minute: Long,
        daysOfWeek: List<Long>,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.saveWorkoutReminderPrefs(enabled, hour, minute, daysOfWeek)
                .onSuccess {
                    onSaved()
                    _events.tryEmit(
                        if (enabled) "Напоминания о тренировках включены"
                        else "Напоминания о тренировках отключены"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка сохранения напоминаний") }
        }
    }

    fun deleteEntry(collectionName: String, docId: String) {
        viewModelScope.launch {
            repository.deleteDocument(collectionName, docId)
                .onSuccess { _events.tryEmit("Запись удалена") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка удаления") }
        }
    }

    fun updateProfile(
        displayName: String,
        stepGoal: Long,
        waterGoalMl: Long,
        calorieGoal: Long,
        sleepGoalMinutes: Long,
        targetWeightKg: Double,
        cycleLengthDays: Long,
        periodLengthDays: Long,
        cycleTrackingEnabled: Boolean,
        stepSensorEnabled: Boolean,
        heightCm: Double? = null,
        birthYear: Long? = null,
        biologicalSex: String? = null,
        targetBodyFatPct: Double? = null,
        targetRestingHr: Long? = null,
        targetFiberGrams: Long? = null,
        targetSugarGrams: Long? = null,
        maxCaffeineMg: Long? = null
    ) {
        viewModelScope.launch {
            repository.updateProfile(
                displayName = displayName,
                stepGoal = stepGoal,
                waterGoalMl = waterGoalMl,
                calorieGoal = calorieGoal,
                sleepGoalMinutes = sleepGoalMinutes,
                targetWeightKg = targetWeightKg,
                cycleLengthDays = cycleLengthDays,
                periodLengthDays = periodLengthDays,
                cycleTrackingEnabled = cycleTrackingEnabled,
                stepSensorEnabled = stepSensorEnabled,
                heightCm = heightCm,
                birthYear = birthYear,
                biologicalSex = biologicalSex,
                targetBodyFatPct = targetBodyFatPct,
                targetRestingHr = targetRestingHr,
                targetFiberGrams = targetFiberGrams,
                targetSugarGrams = targetSugarGrams,
                maxCaffeineMg = maxCaffeineMg
            )
                .onSuccess { _events.tryEmit("Цели и настройки профиля обновлены") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Ошибка обновления профиля") }
        }
    }

    fun buildAiHealthSnapshot(): String {
        val state = uiState.value
        if (state !is UiState.Success) {
            return "Пользователь только начал вести дневник. Актуальные метрики пока отсутствуют."
        }
        val d = state.data
        val ext = d.extendedMetrics
        val avgSteps = d.steps7Days.map { it.value }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgWater = d.water7Days.map { it.value }.average().takeIf { !it.isNaN() }?.roundToInt() ?: 0
        val avgSleepHrs = d.sleep7Days.filter { it.value > 0f }.map { it.value }.average().takeIf { !it.isNaN() } ?: 0.0
        val metric = d.latestBodyMetric
        val bpText = if (ext.latestBpMetric?.systolicMmHg != null && ext.latestBpMetric.diastolicMmHg != null) {
            "${ext.latestBpMetric.systolicMmHg}/${ext.latestBpMetric.diastolicMmHg} мм рт. ст."
        } else "нет данных"
        val pulseText = metric?.heartRateBpm?.let { "$it уд/мин" } ?: "нет данных"
        val weightText = ext.latestBodyCompMetric?.weightKg?.let { "${String.format("%.1f", it)} кг (цель ${d.profile.targetWeightKg} кг)" }
            ?: metric?.weightKg?.let { "${String.format("%.1f", it)} кг (цель ${d.profile.targetWeightKg} кг)" }
            ?: "нет данных"

        val extendedVitals = buildList {
            d.allBodyMetrics.firstOrNull { it.restingHeartRateBpm != null }?.restingHeartRateBpm?.let { add("пульс покоя $it уд/мин") }
            d.allBodyMetrics.firstOrNull { it.spo2Percent != null }?.spo2Percent?.let { add("SpO2 $it%") }
            d.allBodyMetrics.firstOrNull { it.bodyTempC != null }?.bodyTempC?.let { add("темп. ${MetricsAnalyticsEngine.formatNum(it)}°C") }
            d.allBodyMetrics.firstOrNull { it.respiratoryRate != null }?.respiratoryRate?.let { add("ЧД $it вд/мин") }
            d.allBodyMetrics.firstOrNull { it.glucoseMmolL != null }?.let { g ->
                val gv = g.glucoseMmolL ?: return@let
                val ctx = g.glucoseContext?.let { com.example.data.model.GlucoseContext.fromRaw(it).labelRu } ?: ""
                add("глюкоза ${MetricsAnalyticsEngine.formatNum(gv)} ммоль/л $ctx".trim())
            }
            d.allBodyMetrics.firstOrNull { it.hrvMs != null }?.hrvMs?.let { add("HRV $it мс") }
            d.allBodyMetrics.firstOrNull { it.vo2Max != null }?.vo2Max?.let { add("VO2 max ${MetricsAnalyticsEngine.formatNum(it)}") }
        }.joinToString(", ")

        val bodyCompText = buildList {
            ext.bmi?.let { add("ИМТ ${MetricsAnalyticsEngine.formatNum(it)} (${ext.bmiCategoryRu.orEmpty()})") }
            ext.whr?.let { add("WHR ${String.format("%.2f", it)} (${ext.whrStatusRu.orEmpty()})") }
            d.allBodyMetrics.firstOrNull { it.bodyFatPercent != null }?.bodyFatPercent?.let { add("жир ${MetricsAnalyticsEngine.formatNum(it)}%") }
            d.allBodyMetrics.firstOrNull { it.muscleMassKg != null }?.muscleMassKg?.let { add("мышцы ${MetricsAnalyticsEngine.formatNum(it)} кг") }
            d.allBodyMetrics.firstOrNull { it.bodyWaterPercent != null }?.bodyWaterPercent?.let { add("вода ${MetricsAnalyticsEngine.formatNum(it)}%") }
            d.allBodyMetrics.firstOrNull { it.visceralFatRating != null }?.visceralFatRating?.let { add("висц. жир $it") }
            d.allBodyMetrics.firstOrNull { it.bmrKcal != null }?.bmrKcal?.let { add("BMR $it ккал") }
        }.joinToString(", ")

        val moodText = d.latestMoodToday?.let {
            "настроение ${it.moodScore}/5, стресс ${it.stressLevel}/5, теги: ${it.emotionTags.joinToString()}"
        } ?: "сегодня не отмечено"
        val cycleText = if (d.profile.cycleTrackingEnabled && d.cyclePrediction.hasHistory) {
            "день ${d.cyclePrediction.currentDay}, фаза: ${d.cyclePrediction.currentPhase.labelRu}"
        } else "не отслеживается или нет записей"

        val medLines = if (d.activeMedications.isEmpty()) {
            "нет активных препаратов"
        } else {
            d.activeMedications.joinToString("; ") { m ->
                val times = if (m.resolvedScheduleType() == MedicationScheduleType.AS_NEEDED) {
                    "по необходимости"
                } else {
                    m.resolvedDoseTimes().joinToString(",")
                }
                val stockInfo = m.formatStockLabel()?.let { ", остаток $it" } ?: ""
                val courseInfo = m.courseProgress(d.selectedDateKey)?.let { ", курс день ${it.first}/${it.second}" } ?: ""
                "${m.name} (${m.resolvedForm().labelRu}, ${m.dosage} × ${m.formatUnitsPerIntake()}, ${m.resolvedMealTiming().labelRu}, время: $times$courseInfo$stockInfo)"
            }
        }
        val lowStockNames = d.lowStockMedications.joinToString(", ") { "${it.name} (${it.formatStockLabel()})" }
        val recentSkips = d.recentMedicationIntakes
            .filter { it.resolvedStatus() == IntakeStatus.SKIPPED }
            .take(5)
            .joinToString("; ") { "${it.medicationName} ${it.dateKey} ${it.doseTime}" + (it.skipReason?.let { r -> " ($r)" } ?: "") }

        val abnormalLabs = ext.abnormalLatestLabs.take(8).joinToString("; ") {
            "${it.markerName}: ${MetricsAnalyticsEngine.formatNum(it.value)} ${it.unit} (${it.resolvedStatus().labelRu})"
        }
        val latestLabsSummary = ext.latestLabsByMarker.take(8).joinToString("; ") {
            "${it.markerName}: ${MetricsAnalyticsEngine.formatNum(it.value)} ${it.unit}"
        }
        val wellnessSummary = ext.latestWellnessToday ?: ext.latestWellnessAny
        val sleepPhasesText = ext.latestSleepWithPhases?.let { s ->
            buildList {
                ext.latestSleepEfficiencyPct?.let { add("эффективность $it%") }
                s.deepMinutes?.let { add("глубокий $it мин") }
                s.remMinutes?.let { add("REM $it мин") }
                s.lightMinutes?.let { add("лёгкий $it мин") }
                s.napMinutes?.let { add("дневной $it мин") }
            }.joinToString(", ")
        }.orEmpty()
        val micro = ext.micronutrientsToday

        return buildString {
            appendLine("Имя: ${d.profile.displayName}, дата: ${d.selectedDateKey}, индекс баланса: ${d.wellnessScore}/100")
            appendLine("Шаги сегодня: ${d.totalStepsToday} из цели ${d.profile.stepGoal} (среднее за 7 дней: $avgSteps), тренировки: ${d.workoutMinutesToday} мин, сожжено ${d.caloriesBurnedToday} ккал")
            appendLine("Вода сегодня: ${d.totalWaterTodayMl} из цели ${d.profile.waterGoalMl} мл (среднее за 7 дней: $avgWater мл)")
            append("Сон за день: ${DateUtils.formatMinutesAsHours(d.sleepMinutesToday)} из цели ${DateUtils.formatMinutesAsHours(d.profile.sleepGoalMinutes)}, оценка качества ${d.sleepQualityToday}/5 (среднее за 7 дней: ${String.format("%.1f", avgSleepHrs)} ч)")
            if (sleepPhasesText.isNotEmpty()) appendLine(" | $sleepPhasesText") else appendLine()
            append("Питание сегодня: ${d.caloriesInToday} из цели ${d.profile.calorieGoal} ккал (Б: ${d.proteinToday}г, Ж: ${d.fatToday}г, У: ${d.carbsToday}г)")
            if (micro.hasAny) {
                appendLine(" | клетчатка ${micro.fiberGrams}г, сахар ${micro.sugarGrams}г, натрий ${micro.sodiumMg}мг, нас.жиры ${MetricsAnalyticsEngine.formatNum(micro.saturatedFatGrams)}г, омега-3 ${MetricsAnalyticsEngine.formatNum(micro.omega3Grams)}г")
            } else appendLine()
            appendLine("Таблетница сегодня: принято ${d.medicationDaySummary.takenCount} из ${d.medicationDaySummary.totalScheduledDoses} доз, пропущено ${d.medicationDaySummary.skippedCount}, приверженность 7д: ${d.medicationDaySummary.adherence7DaysPercent}%. Препараты: $medLines")
            if (lowStockNames.isNotEmpty()) appendLine("Заканчиваются лекарства: $lowStockNames")
            if (recentSkips.isNotEmpty()) appendLine("Недавние пропуски приёма: $recentSkips")
            appendLine("Медпоказатели: пульс $pulseText, давление $bpText, вес $weightText")
            if (extendedVitals.isNotEmpty()) appendLine("Расширенная биометрия: $extendedVitals")
            if (bodyCompText.isNotEmpty()) appendLine("Состав тела: $bodyCompText")
            if (abnormalLabs.isNotEmpty()) appendLine("Анализы ВНЕ нормы: $abnormalLabs")
            if (latestLabsSummary.isNotEmpty()) appendLine("Последние анализы крови: $latestLabsSummary")
            if (wellnessSummary != null) {
                val wExtras = buildList {
                    if (wellnessSummary.painScore > 0L) add("боль ${wellnessSummary.painScore}/10 ${wellnessSummary.painLocation.orEmpty()}".trim())
                    wellnessSummary.digestionScore?.let { add("ЖКТ $it/5") }
                    wellnessSummary.caffeineMg?.let { add("кофеин ${it}мг (лимит ${d.profile.maxCaffeineMg ?: 400})") }
                    wellnessSummary.alcoholUnits?.let { add("алкоголь $it порц.") }
                    wellnessSummary.screenTimeMinutes?.let { add("экраны ${it}м") }
                    wellnessSummary.sunlightMinutes?.let { add("улица ${it}м") }
                    wellnessSummary.mindfulnessMinutes?.let { add("практики ${it}м") }
                    if (wellnessSummary.habitTags.isNotEmpty()) add("привычки: ${wellnessSummary.habitTags.joinToString()}")
                }.joinToString(", ")
                appendLine("Самочувствие (${wellnessSummary.dateKey}): энергия ${wellnessSummary.energyLevel}/5, фокус ${wellnessSummary.focusLevel}/5, усталость ${wellnessSummary.fatigueLevel}/5" + if (wExtras.isNotEmpty()) ", $wExtras" else "")
            }
            appendLine("Ментальное состояние: $moodText")
            appendLine("Женский цикл: $cycleText")
        }
    }
}
