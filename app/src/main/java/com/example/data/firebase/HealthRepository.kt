package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.ActivityLog
import com.example.data.model.BodyMetric
import com.example.data.model.CycleLog
import com.example.data.model.CyclePhase
import com.example.data.model.FlowLevel
import com.example.data.model.IntakeStatus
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
import com.example.data.model.ExerciseProgressRecord
import com.example.data.model.LabCategory
import com.example.data.model.LabResult
import com.example.data.model.ScheduledWorkoutSlot
import com.example.data.model.TrainerUserState
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WellnessLog
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutSessionReview
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class HealthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Требуется вход через Google для доступа к облачному хранилищу.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        userId: String,
        collectionName: String,
        orderByField: String = "createdAt"
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Пользователь изменился; отказ в доступе к чужой коллекции." }
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .orderBy(orderByField, Query.Direction.DESCENDING)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    snapshot.toObjects(
                        T::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Пользователь изменился" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> =
        observeSubcollection(userId, "activityLogs")

    fun observeSleepLogs(userId: String): Flow<List<SleepLog>> =
        observeSubcollection(userId, "sleepLogs")

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> =
        observeSubcollection(userId, "waterLogs")

    fun observeMealLogs(userId: String): Flow<List<MealLog>> =
        observeSubcollection(userId, "mealLogs")

    fun observeMedications(userId: String): Flow<List<Medication>> =
        observeSubcollection(userId, "medications")

    fun observeMedicationIntakes(userId: String): Flow<List<MedicationIntake>> =
        observeSubcollection(userId, "medicationIntakes")

    fun observeBodyMetrics(userId: String): Flow<List<BodyMetric>> =
        observeSubcollection(userId, "bodyMetrics")

    fun observeMoodLogs(userId: String): Flow<List<MoodLog>> =
        observeSubcollection(userId, "moodLogs")

    fun observeCycleLogs(userId: String): Flow<List<CycleLog>> =
        observeSubcollection(userId, "cycleLogs")

    fun observeLabResults(userId: String): Flow<List<LabResult>> =
        observeSubcollection(userId, "labResults")

    fun observeWellnessLogs(userId: String): Flow<List<WellnessLog>> =
        observeSubcollection(userId, "wellnessLogs")

    suspend fun ensureProfileInitialized(displayNameFallback: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayNameFallback.trim().take(80).ifEmpty { "Пользователь" }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "stepGoal" to 10000L,
                    "waterGoalMl" to 2200L,
                    "calorieGoal" to 2000L,
                    "sleepGoalMinutes" to 480L,
                    "targetWeightKg" to 68.0,
                    "cycleLengthDays" to 28L,
                    "periodLengthDays" to 5L,
                    "cycleTrackingEnabled" to true,
                    "stepSensorEnabled" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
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
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Имя не может быть пустым" }
            require(stepGoal in 1000L..50000L) { "Цель шагов должна быть от 1000 до 50000" }
            require(waterGoalMl in 500L..6000L) { "Цель воды должна быть от 500 до 6000 мл" }
            require(calorieGoal in 800L..6000L) { "Цель калорий должна быть от 800 до 6000" }
            require(sleepGoalMinutes in 240L..720L) { "Цель сна должна быть от 4 до 12 часов" }
            require(targetWeightKg in 25.0..300.0) { "Целевой вес должен быть от 25 до 300 кг" }
            require(cycleLengthDays in 20L..45L) { "Длина цикла от 20 до 45 дней" }
            require(periodLengthDays in 2L..10L) { "Длительность менструации от 2 до 10 дней" }
            if (heightCm != null) require(heightCm in 100.0..250.0) { "Рост от 100 до 250 см" }
            if (birthYear != null) require(birthYear in 1920L..2020L) { "Год рождения 1920–2020" }
            if (biologicalSex != null) require(biologicalSex in setOf("MALE", "FEMALE", "OTHER")) { "Некорректный пол" }
            if (targetBodyFatPct != null) require(targetBodyFatPct in 3.0..60.0) { "Целевой % жира 3–60%" }
            if (targetRestingHr != null) require(targetRestingHr in 35L..130L) { "Целевой пульс покоя 35–130" }
            if (targetFiberGrams != null) require(targetFiberGrams in 5L..150L) { "Цель клетчатки 5–150 г" }
            if (targetSugarGrams != null) require(targetSugarGrams in 0L..250L) { "Лимит сахара 0–250 г" }
            if (maxCaffeineMg != null) require(maxCaffeineMg in 0L..1000L) { "Лимит кофеина 0–1000 мг" }

            val ref = userDoc(uid)
            path = ref.path
            val updates = mapOf<String, Any>(
                "displayName" to cleanName,
                "stepGoal" to stepGoal,
                "waterGoalMl" to waterGoalMl,
                "calorieGoal" to calorieGoal,
                "sleepGoalMinutes" to sleepGoalMinutes,
                "targetWeightKg" to targetWeightKg,
                "cycleLengthDays" to cycleLengthDays,
                "periodLengthDays" to periodLengthDays,
                "cycleTrackingEnabled" to cycleTrackingEnabled,
                "stepSensorEnabled" to stepSensorEnabled,
                "heightCm" to (heightCm ?: FieldValue.delete()),
                "birthYear" to (birthYear ?: FieldValue.delete()),
                "biologicalSex" to (biologicalSex ?: FieldValue.delete()),
                "targetBodyFatPct" to (targetBodyFatPct ?: FieldValue.delete()),
                "targetRestingHr" to (targetRestingHr ?: FieldValue.delete()),
                "targetFiberGrams" to (targetFiberGrams ?: FieldValue.delete()),
                "targetSugarGrams" to (targetSugarGrams ?: FieldValue.delete()),
                "maxCaffeineMg" to (maxCaffeineMg ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addActivityLog(
        dateKey: String,
        steps: Long,
        workoutType: String,
        durationMinutes: Long,
        caloriesBurned: Long,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/activityLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректный формат даты" }
            require(steps in 0L..200000L) { "Шаги должны быть от 0 до 200000" }
            val cleanWorkout = workoutType.trim().take(60)
            require(cleanWorkout.isNotEmpty()) { "Укажите тип активности" }
            require(durationMinutes in 0L..600L) { "Длительность от 0 до 600 минут" }
            require(caloriesBurned in 0L..10000L) { "Калории от 0 до 10000" }

            val ref = userDoc(uid).collection("activityLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "steps" to steps,
                "workoutType" to cleanWorkout,
                "durationMinutes" to durationMinutes,
                "caloriesBurned" to caloriesBurned,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addSleepLog(
        dateKey: String,
        bedTime: String,
        wakeTime: String,
        durationMinutes: Long,
        quality: Long,
        note: String?,
        deepMinutes: Long? = null,
        lightMinutes: Long? = null,
        remMinutes: Long? = null,
        awakeMinutes: Long? = null,
        latencyMinutes: Long? = null,
        awakeningsCount: Long? = null,
        napMinutes: Long? = null
    ): Result<Unit> {
        var path = "users/unknown/sleepLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(bedTime.length in 4..10 && wakeTime.length in 4..10) { "Укажите время сна" }
            require(durationMinutes in 15L..1440L) { "Длительность сна от 15 мин до 24 часов" }
            require(quality in 1L..5L) { "Оценка сна от 1 до 5" }
            if (deepMinutes != null) require(deepMinutes in 0L..720L) { "Глубокий сон 0–720 мин" }
            if (lightMinutes != null) require(lightMinutes in 0L..960L) { "Лёгкий сон 0–960 мин" }
            if (remMinutes != null) require(remMinutes in 0L..600L) { "REM-фаза 0–600 мин" }
            if (awakeMinutes != null) require(awakeMinutes in 0L..600L) { "Бодрствование 0–600 мин" }
            if (latencyMinutes != null) require(latencyMinutes in 0L..360L) { "Засыпание 0–360 мин" }
            if (awakeningsCount != null) require(awakeningsCount in 0L..50L) { "Пробуждения 0–50" }
            if (napMinutes != null) require(napMinutes in 0L..360L) { "Дневной сон 0–360 мин" }

            val ref = userDoc(uid).collection("sleepLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "bedTime" to bedTime.trim().take(10),
                "wakeTime" to wakeTime.trim().take(10),
                "durationMinutes" to durationMinutes,
                "quality" to quality,
                "deepMinutes" to deepMinutes,
                "lightMinutes" to lightMinutes,
                "remMinutes" to remMinutes,
                "awakeMinutes" to awakeMinutes,
                "latencyMinutes" to latencyMinutes,
                "awakeningsCount" to awakeningsCount,
                "napMinutes" to napMinutes,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addWaterLog(
        dateKey: String,
        amountMl: Long,
        timeLabel: String
    ): Result<Unit> {
        var path = "users/unknown/waterLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(amountMl in 20L..3000L) { "Объём воды от 20 до 3000 мл" }
            require(timeLabel.length in 4..10) { "Некорректное время" }

            val ref = userDoc(uid).collection("waterLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "amountMl" to amountMl,
                "timeLabel" to timeLabel.trim().take(10),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMealLog(
        dateKey: String,
        mealType: MealType,
        title: String,
        calories: Long,
        proteinGrams: Long,
        fatGrams: Long,
        carbsGrams: Long,
        fiberGrams: Long? = null,
        sugarGrams: Long? = null,
        sodiumMg: Long? = null,
        saturatedFatGrams: Double? = null,
        omega3Grams: Double? = null,
        transFatGrams: Double? = null,
        cholesterolMg: Long? = null
    ): Result<Unit> {
        var path = "users/unknown/mealLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Введите название блюда" }
            require(calories in 0L..6000L) { "Калории от 0 до 6000" }
            require(proteinGrams in 0L..500L) { "Белки от 0 до 500 г" }
            require(fatGrams in 0L..500L) { "Жиры от 0 до 500 г" }
            require(carbsGrams in 0L..800L) { "Углеводы от 0 до 800 г" }
            if (fiberGrams != null) require(fiberGrams in 0L..200L) { "Клетчатка 0–200 г" }
            if (sugarGrams != null) require(sugarGrams in 0L..400L) { "Сахар 0–400 г" }
            if (sodiumMg != null) require(sodiumMg in 0L..15000L) { "Натрий 0–15000 мг" }
            if (saturatedFatGrams != null) require(saturatedFatGrams in 0.0..200.0) { "Насыщенные жиры 0–200 г" }
            if (omega3Grams != null) require(omega3Grams in 0.0..50.0) { "Омега-3 0–50 г" }
            if (transFatGrams != null) require(transFatGrams in 0.0..50.0) { "Трансжиры 0–50 г" }
            if (cholesterolMg != null) require(cholesterolMg in 0L..5000L) { "Холестерин 0–5000 мг" }

            val ref = userDoc(uid).collection("mealLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "mealType" to mealType.name,
                "title" to cleanTitle,
                "calories" to calories,
                "proteinGrams" to proteinGrams,
                "fatGrams" to fatGrams,
                "carbsGrams" to carbsGrams,
                "fiberGrams" to fiberGrams,
                "sugarGrams" to sugarGrams,
                "sodiumMg" to sodiumMg,
                "saturatedFatGrams" to saturatedFatGrams,
                "omega3Grams" to omega3Grams,
                "transFatGrams" to transFatGrams,
                "cholesterolMg" to cholesterolMg,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMedication(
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
        note: String?
    ): Result<String> {
        var path = "users/unknown/medications"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            val cleanDosage = dosage.trim().take(60)
            require(cleanName.isNotEmpty()) { "Введите название препарата" }
            require(cleanDosage.isNotEmpty()) { "Укажите дозировку" }
            require(doseUnitsPerIntake in 0.25..100.0) { "Количество на приём от 0.25 до 100" }
            if (courseDays != null) require(courseDays in 1L..365L) { "Курс от 1 до 365 дней" }
            if (startDateKey != null) require(startDateKey.length == 10) { "Некорректная дата старта" }
            if (stockRemaining != null) require(stockRemaining in 0.0..5000.0) { "Остаток от 0 до 5000" }
            if (lowStockThreshold != null) require(lowStockThreshold in 0.0..500.0) { "Порог покупки от 0 до 500" }

            val cleanDoseTimes = if (scheduleType == MedicationScheduleType.AS_NEEDED) {
                emptyList()
            } else {
                doseTimes
                    .map { it.trim() }
                    .filter { Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(it) }
                    .distinct()
                    .sorted()
                    .take(8)
                    .ifEmpty { listOf("09:00") }
            }

            val firstTime = cleanDoseTimes.firstOrNull()
            val primaryHour = firstTime?.substringBefore(":")?.toLongOrNull()?.coerceIn(0L, 23L) ?: 9L
            val primaryMinute = firstTime?.substringAfter(":")?.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
            val primarySlot = if (scheduleType == MedicationScheduleType.AS_NEEDED) {
                ScheduleSlot.AS_NEEDED
            } else {
                ScheduleSlot.fromDoseTime(firstTime ?: "09:00")
            }

            val ref = userDoc(uid).collection("medications").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "dosage" to cleanDosage,
                "form" to form.name,
                "mealTiming" to mealTiming.name,
                "scheduleType" to scheduleType.name,
                "scheduleSlot" to primarySlot.name,
                "doseTimes" to cleanDoseTimes,
                "doseUnitsPerIntake" to doseUnitsPerIntake,
                "courseDays" to courseDays,
                "startDateKey" to startDateKey,
                "stockRemaining" to stockRemaining,
                "lowStockThreshold" to lowStockThreshold,
                "reminderHour" to primaryHour,
                "reminderMinute" to primaryMinute,
                "reminderEnabled" to (reminderEnabled && scheduleType == MedicationScheduleType.SCHEDULED),
                "active" to true,
                "paused" to false,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMedication(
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
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/medications/$medicationId"
        return try {
            val uid = requireUserId()
            require(medicationId.isNotBlank())
            val cleanName = name.trim().take(100)
            val cleanDosage = dosage.trim().take(60)
            require(cleanName.isNotEmpty()) { "Введите название препарата" }
            require(cleanDosage.isNotEmpty()) { "Укажите дозировку" }
            require(doseUnitsPerIntake in 0.25..100.0) { "Количество на приём от 0.25 до 100" }
            if (courseDays != null) require(courseDays in 1L..365L) { "Курс от 1 до 365 дней" }
            if (startDateKey != null) require(startDateKey.length == 10) { "Некорректная дата старта" }
            if (stockRemaining != null) require(stockRemaining in 0.0..5000.0) { "Остаток от 0 до 5000" }
            if (lowStockThreshold != null) require(lowStockThreshold in 0.0..500.0) { "Порог покупки от 0 до 500" }

            val cleanDoseTimes = if (scheduleType == MedicationScheduleType.AS_NEEDED) {
                emptyList()
            } else {
                doseTimes
                    .map { it.trim() }
                    .filter { Regex("^([01]\\d|2[0-3]):[0-5]\\d$").matches(it) }
                    .distinct()
                    .sorted()
                    .take(8)
                    .ifEmpty { listOf("09:00") }
            }

            val firstTime = cleanDoseTimes.firstOrNull()
            val primaryHour = firstTime?.substringBefore(":")?.toLongOrNull()?.coerceIn(0L, 23L) ?: 9L
            val primaryMinute = firstTime?.substringAfter(":")?.toLongOrNull()?.coerceIn(0L, 59L) ?: 0L
            val primarySlot = if (scheduleType == MedicationScheduleType.AS_NEEDED) {
                ScheduleSlot.AS_NEEDED
            } else {
                ScheduleSlot.fromDoseTime(firstTime ?: "09:00")
            }

            val ref = userDoc(uid).collection("medications").document(medicationId)
            path = ref.path
            val cleanNote = note?.trim()?.take(200)?.ifEmpty { null }
            val updates = mapOf<String, Any>(
                "name" to cleanName,
                "dosage" to cleanDosage,
                "form" to form.name,
                "mealTiming" to mealTiming.name,
                "scheduleType" to scheduleType.name,
                "scheduleSlot" to primarySlot.name,
                "doseTimes" to cleanDoseTimes,
                "doseUnitsPerIntake" to doseUnitsPerIntake,
                "courseDays" to (courseDays ?: FieldValue.delete()),
                "startDateKey" to (startDateKey ?: FieldValue.delete()),
                "stockRemaining" to (stockRemaining ?: FieldValue.delete()),
                "lowStockThreshold" to (lowStockThreshold ?: FieldValue.delete()),
                "reminderHour" to primaryHour,
                "reminderMinute" to primaryMinute,
                "reminderEnabled" to (reminderEnabled && scheduleType == MedicationScheduleType.SCHEDULED),
                "note" to (cleanNote ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMedicationReminder(medicationId: String, enabled: Boolean): Result<Unit> {
        var path = "users/unknown/medications/$medicationId"
        return try {
            val uid = requireUserId()
            require(medicationId.isNotBlank())
            val ref = userDoc(uid).collection("medications").document(medicationId)
            path = ref.path
            ref.update(
                mapOf(
                    "reminderEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setMedicationPaused(medicationId: String, paused: Boolean): Result<Unit> {
        var path = "users/unknown/medications/$medicationId"
        return try {
            val uid = requireUserId()
            require(medicationId.isNotBlank())
            val ref = userDoc(uid).collection("medications").document(medicationId)
            path = ref.path
            ref.update(
                mapOf(
                    "paused" to paused,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun restockMedication(medicationId: String, addAmount: Double): Result<Double> {
        var path = "users/unknown/medications/$medicationId"
        return try {
            val uid = requireUserId()
            require(medicationId.isNotBlank())
            require(addAmount > 0.0 && addAmount <= 5000.0) { "Некорректное количество пополнения" }
            val ref = userDoc(uid).collection("medications").document(medicationId)
            path = ref.path
            val finalStock = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val current = (snap.get("stockRemaining") as? Number)?.toDouble() ?: 0.0
                val updated = (current + addAmount).coerceIn(0.0, 5000.0)
                tx.update(
                    ref,
                    mapOf(
                        "stockRemaining" to updated,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                updated
            }.await()
            Result.success(finalStock)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMedicationDoseStatus(
        medication: Medication,
        dateKey: String,
        doseTime: String,
        targetStatus: IntakeStatus,
        actionTimeLabel: String,
        skipReason: String?,
        existingIntake: MedicationIntake?,
        isPrnExtraDose: Boolean = false
    ): Result<Unit> {
        val docId = when {
            isPrnExtraDose -> "${medication.id}_${dateKey}_prn_${System.currentTimeMillis()}"
            existingIntake != null && existingIntake.id.isNotBlank() -> existingIntake.id
            else -> "${medication.id}_${dateKey}_${doseTime.replace(":", "")}"
        }
        var path = "users/unknown/medicationIntakes/$docId"
        return try {
            val uid = requireUserId()
            require(medication.id.isNotBlank())
            require(dateKey.length == 10)
            val medRef = userDoc(uid).collection("medications").document(medication.id)
            val intakeRef = userDoc(uid).collection("medicationIntakes").document(docId)
            path = intakeRef.path
            val cleanSkipReason = if (targetStatus == IntakeStatus.SKIPPED) {
                skipReason?.trim()?.take(120)?.ifEmpty { null }
            } else null
            val unitsPerDose = medication.doseUnitsPerIntake.coerceIn(0.25, 100.0)

            db.runTransaction { tx ->
                val medSnap = tx.get(medRef)
                val intakeSnap = if (isPrnExtraDose) null else tx.get(intakeRef)

                val prevStatus = if (intakeSnap != null && intakeSnap.exists()) {
                    val rawStatus = intakeSnap.getString("status").orEmpty()
                    val wasTaken = intakeSnap.getBoolean("taken") ?: false
                    if (rawStatus.isNotBlank()) IntakeStatus.fromRaw(rawStatus)
                    else if (wasTaken) IntakeStatus.TAKEN else IntakeStatus.PENDING
                } else {
                    IntakeStatus.PENDING
                }
                val prevUnits = if (prevStatus == IntakeStatus.TAKEN) {
                    (intakeSnap?.get("unitsTaken") as? Number)?.toDouble() ?: unitsPerDose
                } else {
                    0.0
                }
                val newUnits = if (targetStatus == IntakeStatus.TAKEN) unitsPerDose else 0.0
                val stockDelta = prevUnits - newUnits

                if (medSnap.exists()) {
                    val currentStock = (medSnap.get("stockRemaining") as? Number)?.toDouble()
                    if (currentStock != null && kotlin.math.abs(stockDelta) > 0.001) {
                        val updatedStock = (currentStock + stockDelta).coerceIn(0.0, 5000.0)
                        tx.update(
                            medRef,
                            mapOf(
                                "stockRemaining" to updatedStock,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                if (targetStatus == IntakeStatus.PENDING) {
                    if (intakeSnap != null && intakeSnap.exists()) {
                        tx.delete(intakeRef)
                    }
                } else if (intakeSnap == null || !intakeSnap.exists()) {
                    val payload = mapOf(
                        "userId" to uid,
                        "medicationId" to medication.id,
                        "medicationName" to medication.name.take(100),
                        "dateKey" to dateKey,
                        "doseTime" to doseTime.take(10),
                        "status" to targetStatus.name,
                        "skipReason" to cleanSkipReason,
                        "unitsTaken" to newUnits,
                        "taken" to (targetStatus == IntakeStatus.TAKEN),
                        "takenTimeLabel" to actionTimeLabel.take(10),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { it != null }
                    tx.set(intakeRef, payload)
                } else {
                    val updates = mutableMapOf<String, Any>(
                        "medicationName" to medication.name.take(100),
                        "doseTime" to doseTime.take(10),
                        "status" to targetStatus.name,
                        "skipReason" to (cleanSkipReason ?: FieldValue.delete()),
                        "unitsTaken" to newUnits,
                        "taken" to (targetStatus == IntakeStatus.TAKEN),
                        "takenTimeLabel" to actionTimeLabel.take(10),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    tx.update(intakeRef, updates)
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addBodyMetric(
        dateKey: String,
        heartRateBpm: Long? = null,
        systolicMmHg: Long? = null,
        diastolicMmHg: Long? = null,
        weightKg: Double? = null,
        waistCm: Double? = null,
        hipsCm: Double? = null,
        chestCm: Double? = null,
        note: String? = null,
        restingHeartRateBpm: Long? = null,
        spo2Percent: Long? = null,
        bodyTempC: Double? = null,
        respiratoryRate: Long? = null,
        glucoseMmolL: Double? = null,
        glucoseContext: String? = null,
        hrvMs: Long? = null,
        vo2Max: Double? = null,
        measurementTimeSlot: String? = null,
        ecgNote: String? = null,
        bodyFatPercent: Double? = null,
        muscleMassKg: Double? = null,
        visceralFatRating: Long? = null,
        bodyWaterPercent: Double? = null,
        boneMassKg: Double? = null,
        bmrKcal: Long? = null,
        metabolicAge: Long? = null,
        neckCm: Double? = null,
        shouldersCm: Double? = null,
        bicepsLeftCm: Double? = null,
        bicepsRightCm: Double? = null,
        forearmCm: Double? = null,
        thighLeftCm: Double? = null,
        thighRightCm: Double? = null,
        calfLeftCm: Double? = null,
        calfRightCm: Double? = null
    ): Result<Unit> {
        var path = "users/unknown/bodyMetrics"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            if (heartRateBpm != null) require(heartRateBpm in 30L..240L) { "Пульс 30–240 уд/мин" }
            if (restingHeartRateBpm != null) require(restingHeartRateBpm in 30L..160L) { "Пульс покоя 30–160 уд/мин" }
            if (systolicMmHg != null) require(systolicMmHg in 60L..260L) { "Верхнее давление 60–260" }
            if (diastolicMmHg != null) require(diastolicMmHg in 40L..160L) { "Нижнее давление 40–160" }
            if (spo2Percent != null) require(spo2Percent in 70L..100L) { "SpO2 70–100%" }
            if (bodyTempC != null) require(bodyTempC in 34.0..42.5) { "Температура 34.0–42.5°C" }
            if (respiratoryRate != null) require(respiratoryRate in 6L..60L) { "Частота дыхания 6–60" }
            if (glucoseMmolL != null) require(glucoseMmolL in 1.0..35.0) { "Глюкоза 1.0–35.0 ммоль/л" }
            if (glucoseContext != null) require(glucoseContext in setOf("FASTING", "POST_MEAL", "RANDOM"))
            if (hrvMs != null) require(hrvMs in 5L..250L) { "ВСР (HRV) 5–250 мс" }
            if (vo2Max != null) require(vo2Max in 10.0..95.0) { "VO2 max 10–95" }
            if (measurementTimeSlot != null) require(measurementTimeSlot in setOf("MORNING", "DAY", "EVENING"))
            if (weightKg != null) require(weightKg in 20.0..350.0) { "Вес 20–350 кг" }
            if (bodyFatPercent != null) require(bodyFatPercent in 3.0..70.0) { "% жира 3–70%" }
            if (muscleMassKg != null) require(muscleMassKg in 10.0..150.0) { "Мышечная масса 10–150 кг" }
            if (visceralFatRating != null) require(visceralFatRating in 1L..59L) { "Висцеральный жир 1–59" }
            if (bodyWaterPercent != null) require(bodyWaterPercent in 20.0..85.0) { "% воды 20–85%" }
            if (boneMassKg != null) require(boneMassKg in 0.5..10.0) { "Костная масса 0.5–10 кг" }
            if (bmrKcal != null) require(bmrKcal in 500L..5000L) { "BMR 500–5000 ккал" }
            if (metabolicAge != null) require(metabolicAge in 10L..120L) { "Метаболический возраст 10–120" }
            if (neckCm != null) require(neckCm in 20.0..80.0) { "Шея 20–80 см" }
            if (shouldersCm != null) require(shouldersCm in 50.0..200.0) { "Плечи 50–200 см" }
            if (chestCm != null) require(chestCm in 45.0..220.0) { "Грудь 45–220 см" }
            if (waistCm != null) require(waistCm in 35.0..220.0) { "Талия 35–220 см" }
            if (hipsCm != null) require(hipsCm in 45.0..240.0) { "Бёдра 45–240 см" }
            if (bicepsLeftCm != null) require(bicepsLeftCm in 15.0..80.0) { "Бицепс Л 15–80 см" }
            if (bicepsRightCm != null) require(bicepsRightCm in 15.0..80.0) { "Бицепс П 15–80 см" }
            if (forearmCm != null) require(forearmCm in 12.0..60.0) { "Предплечье 12–60 см" }
            if (thighLeftCm != null) require(thighLeftCm in 25.0..120.0) { "Бедро Л 25–120 см" }
            if (thighRightCm != null) require(thighRightCm in 25.0..120.0) { "Бедро П 25–120 см" }
            if (calfLeftCm != null) require(calfLeftCm in 18.0..80.0) { "Голень Л 18–80 см" }
            if (calfRightCm != null) require(calfRightCm in 18.0..80.0) { "Голень П 18–80 см" }

            val cleanEcg = ecgNote?.trim()?.take(160)?.ifEmpty { null }
            val hasAny = listOf<Any?>(
                heartRateBpm, restingHeartRateBpm, systolicMmHg, diastolicMmHg, spo2Percent,
                bodyTempC, respiratoryRate, glucoseMmolL, hrvMs, vo2Max, cleanEcg,
                weightKg, bodyFatPercent, muscleMassKg, visceralFatRating, bodyWaterPercent,
                boneMassKg, bmrKcal, metabolicAge,
                neckCm, shouldersCm, chestCm, waistCm, hipsCm, bicepsLeftCm, bicepsRightCm,
                forearmCm, thighLeftCm, thighRightCm, calfLeftCm, calfRightCm
            ).any { it != null }
            require(hasAny) { "Заполните хотя бы один показатель" }

            val ref = userDoc(uid).collection("bodyMetrics").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "heartRateBpm" to heartRateBpm,
                "restingHeartRateBpm" to restingHeartRateBpm,
                "systolicMmHg" to systolicMmHg,
                "diastolicMmHg" to diastolicMmHg,
                "spo2Percent" to spo2Percent,
                "bodyTempC" to bodyTempC,
                "respiratoryRate" to respiratoryRate,
                "glucoseMmolL" to glucoseMmolL,
                "glucoseContext" to (if (glucoseMmolL != null) glucoseContext else null),
                "hrvMs" to hrvMs,
                "vo2Max" to vo2Max,
                "measurementTimeSlot" to measurementTimeSlot,
                "ecgNote" to cleanEcg,
                "weightKg" to weightKg,
                "bodyFatPercent" to bodyFatPercent,
                "muscleMassKg" to muscleMassKg,
                "visceralFatRating" to visceralFatRating,
                "bodyWaterPercent" to bodyWaterPercent,
                "boneMassKg" to boneMassKg,
                "bmrKcal" to bmrKcal,
                "metabolicAge" to metabolicAge,
                "neckCm" to neckCm,
                "shouldersCm" to shouldersCm,
                "chestCm" to chestCm,
                "waistCm" to waistCm,
                "hipsCm" to hipsCm,
                "bicepsLeftCm" to bicepsLeftCm,
                "bicepsRightCm" to bicepsRightCm,
                "forearmCm" to forearmCm,
                "thighLeftCm" to thighLeftCm,
                "thighRightCm" to thighRightCm,
                "calfLeftCm" to calfLeftCm,
                "calfRightCm" to calfRightCm,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addLabResult(
        dateKey: String,
        markerKey: String,
        markerName: String,
        category: LabCategory,
        value: Double,
        unit: String,
        refMin: Double?,
        refMax: Double?,
        labName: String?,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/labResults"
        return try {
            val uid = requireUserId()
            require(DATE_KEY_REGEX.matches(dateKey)) { "Некорректная дата" }
            val cleanName = markerName.trim().take(100)
            require(cleanName.isNotEmpty()) { "Укажите название показателя" }
            val cleanUnit = unit.trim().take(30)
            require(cleanUnit.isNotEmpty()) { "Укажите единицы измерения" }
            require(value >= 0.0 && value <= 100000.0) { "Значение должно быть от 0 до 100000" }
            if (refMin != null && refMax != null) {
                require(refMin <= refMax) { "Нижняя граница нормы должна быть не выше верхней" }
            }
            val cleanKey = markerKey.trim().lowercase().replace(Regex("[^a-z0-9_\\-]"), "_").take(60)
                .ifEmpty { "custom_${System.currentTimeMillis()}" }

            val ref = userDoc(uid).collection("labResults").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "markerKey" to cleanKey,
                "markerName" to cleanName,
                "category" to category.name,
                "value" to value,
                "unit" to cleanUnit,
                "refMin" to refMin,
                "refMax" to refMax,
                "labName" to labName?.trim()?.take(80)?.ifEmpty { null },
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addWellnessLog(
        dateKey: String,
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
    ): Result<Unit> {
        var path = "users/unknown/wellnessLogs"
        return try {
            val uid = requireUserId()
            require(DATE_KEY_REGEX.matches(dateKey)) { "Некорректная дата" }
            require(energyLevel in 1L..5L) { "Энергия 1–5" }
            require(focusLevel in 1L..5L) { "Фокус 1–5" }
            require(fatigueLevel in 1L..5L) { "Усталость 1–5" }
            require(painScore in 0L..10L) { "Боль 0–10" }
            if (digestionScore != null) require(digestionScore in 1L..5L) { "ЖКТ 1–5" }
            if (caffeineMg != null) require(caffeineMg in 0L..2000L) { "Кофеин 0–2000 мг" }
            if (alcoholUnits != null) require(alcoholUnits in 0.0..30.0) { "Алкоголь 0–30 порций" }
            if (nicotineCount != null) require(nicotineCount in 0L..100L) { "Никотин 0–100" }
            if (screenTimeMinutes != null) require(screenTimeMinutes in 0L..1440L) { "Экранное время 0–1440 мин" }
            if (sunlightMinutes != null) require(sunlightMinutes in 0L..960L) { "Свет/улица 0–960 мин" }
            if (mindfulnessMinutes != null) require(mindfulnessMinutes in 0L..480L) { "Осознанность 0–480 мин" }
            val cleanTags = habitTags.map { it.trim().take(36) }.filter { it.isNotEmpty() }.distinct().take(15)

            val ref = userDoc(uid).collection("wellnessLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "energyLevel" to energyLevel,
                "focusLevel" to focusLevel,
                "fatigueLevel" to fatigueLevel,
                "painScore" to painScore,
                "painLocation" to (if (painScore > 0L) painLocation?.trim()?.take(60)?.ifEmpty { null } else null),
                "digestionScore" to digestionScore,
                "caffeineMg" to caffeineMg,
                "alcoholUnits" to alcoholUnits,
                "nicotineCount" to nicotineCount,
                "screenTimeMinutes" to screenTimeMinutes,
                "sunlightMinutes" to sunlightMinutes,
                "mindfulnessMinutes" to mindfulnessMinutes,
                "habitTags" to cleanTags,
                "note" to note?.trim()?.take(300)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMoodLog(
        dateKey: String,
        moodScore: Long,
        stressLevel: Long,
        emotionTags: List<String>,
        breathingTechnique: String?,
        breathingMinutes: Long?,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/moodLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            require(moodScore in 1L..5L) { "Оценка настроения от 1 до 5" }
            require(stressLevel in 1L..5L) { "Уровень стресса от 1 до 5" }
            val cleanTags = emotionTags.map { it.trim().take(30) }.filter { it.isNotEmpty() }.take(10)
            if (breathingMinutes != null) require(breathingMinutes in 0L..120L) { "Длительность дыхания 0–120 мин" }

            val ref = userDoc(uid).collection("moodLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "moodScore" to moodScore,
                "stressLevel" to stressLevel,
                "emotionTags" to cleanTags,
                "breathingTechnique" to breathingTechnique?.trim()?.take(80)?.ifEmpty { null },
                "breathingMinutes" to breathingMinutes,
                "note" to note?.trim()?.take(300)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCycleLog(
        dateKey: String,
        flowLevel: FlowLevel,
        phase: CyclePhase,
        symptoms: List<String>,
        note: String?
    ): Result<Unit> {
        var path = "users/unknown/cycleLogs"
        return try {
            val uid = requireUserId()
            require(dateKey.length == 10) { "Некорректная дата" }
            val cleanSymptoms = symptoms.map { it.trim().take(40) }.filter { it.isNotEmpty() }.take(12)

            val ref = userDoc(uid).collection("cycleLogs").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey,
                "flowLevel" to flowLevel.name,
                "phase" to phase.name,
                "symptoms" to cleanSymptoms,
                "note" to note?.trim()?.take(200)?.ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeWorkoutPlans(userId: String): Flow<List<WorkoutPlan>> =
        observeSubcollection(userId, "workoutPlans")

    suspend fun saveWorkoutPlan(plan: WorkoutPlan): Result<String> {
        var path = "users/unknown/workoutPlans"
        return try {
            val uid = requireUserId()
            val cleanTitle = plan.title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Название плана не может быть пустым" }
            require(plan.exercises.isNotEmpty()) { "План должен содержать хотя бы одно упражнение" }

            val cleanExercises = plan.exercises.take(20).mapIndexed { index, ex ->
                mapOf(
                    "id" to (ex.id.ifBlank { "ex_${index + 1}" }).take(60),
                    "name" to ex.name.trim().take(100).ifEmpty { "Упражнение ${index + 1}" },
                    "muscleGroup" to ex.muscleGroup.trim().take(80),
                    "sets" to ex.sets.coerceIn(1L, 12L),
                    "reps" to ex.reps.trim().take(40).ifEmpty { "12" },
                    "durationSeconds" to ex.durationSeconds.coerceIn(10L, 1800L),
                    "restSeconds" to ex.restSeconds.coerceIn(5L, 300L),
                    "youtubeVideoId" to ex.youtubeVideoId.trim().take(20),
                    "youtubeSearchQuery" to ex.youtubeSearchQuery.trim().take(140),
                    "videoTitle" to ex.videoTitle.trim().take(140),
                    "instructions" to ex.instructions.map { it.trim().take(260) }.filter { it.isNotEmpty() }.take(8),
                    "breathingCue" to ex.breathingCue.trim().take(160),
                    "commonMistakes" to ex.commonMistakes.map { it.trim().take(160) }.filter { it.isNotEmpty() }.take(6),
                    "easierOption" to ex.easierOption.trim().take(180),
                    "harderOption" to ex.harderOption.trim().take(180),
                    "safetyNote" to ex.safetyNote.trim().take(220)
                )
            }

            val ref = userDoc(uid).collection("workoutPlans").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to plan.resolvedCategory().name,
                "difficulty" to plan.resolvedDifficulty().name,
                "durationMinutes" to plan.durationMinutes.coerceIn(5L, 240L),
                "estimatedCalories" to plan.estimatedCalories.coerceIn(10L, 3000L),
                "equipment" to plan.equipment.trim().take(120).ifEmpty { "Без инвентаря" },
                "source" to when (plan.source) {
                    "AI" -> "AI"
                    "CUSTOM" -> "CUSTOM"
                    else -> "PRESET"
                },
                "exercises" to cleanExercises,
                "completedCount" to plan.completedCount.coerceIn(0L, 100000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            plan.aiRationale?.trim()?.take(1000)?.takeIf { it.isNotEmpty() }?.let {
                payload["aiRationale"] = it
            }
            plan.safetyNotes?.trim()?.take(600)?.takeIf { it.isNotEmpty() }?.let {
                payload["safetyNotes"] = it
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutPlan(plan: WorkoutPlan): Result<Unit> {
        var path = "users/unknown/workoutPlans/${plan.id}"
        return try {
            val uid = requireUserId()
            require(plan.id.isNotBlank() && !plan.id.startsWith("preset_")) { "Нельзя редактировать встроенную программу" }
            val cleanTitle = plan.title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Название плана не может быть пустым" }
            require(plan.exercises.isNotEmpty()) { "Добавьте хотя бы одно упражнение" }

            val cleanExercises = plan.exercises.take(20).mapIndexed { index, ex ->
                mapOf(
                    "id" to (ex.id.ifBlank { "ex_${index + 1}" }).take(60),
                    "name" to ex.name.trim().take(100).ifEmpty { "Упражнение ${index + 1}" },
                    "muscleGroup" to ex.muscleGroup.trim().take(80),
                    "sets" to ex.sets.coerceIn(1L, 12L),
                    "reps" to ex.reps.trim().take(40).ifEmpty { "12" },
                    "durationSeconds" to ex.durationSeconds.coerceIn(10L, 1800L),
                    "restSeconds" to ex.restSeconds.coerceIn(5L, 300L),
                    "youtubeVideoId" to ex.youtubeVideoId.trim().take(20),
                    "youtubeSearchQuery" to ex.youtubeSearchQuery.trim().take(140),
                    "videoTitle" to ex.videoTitle.trim().take(140),
                    "instructions" to ex.instructions.map { it.trim().take(260) }.filter { it.isNotEmpty() }.take(8),
                    "breathingCue" to ex.breathingCue.trim().take(160),
                    "commonMistakes" to ex.commonMistakes.map { it.trim().take(160) }.filter { it.isNotEmpty() }.take(6),
                    "easierOption" to ex.easierOption.trim().take(180),
                    "harderOption" to ex.harderOption.trim().take(180),
                    "safetyNote" to ex.safetyNote.trim().take(220)
                )
            }

            val ref = userDoc(uid).collection("workoutPlans").document(plan.id)
            path = ref.path
            val cleanRationale = plan.aiRationale?.trim()?.take(1000)?.ifEmpty { null }
            val cleanSafety = plan.safetyNotes?.trim()?.take(600)?.ifEmpty { null }
            val updates = mapOf<String, Any>(
                "title" to cleanTitle,
                "category" to plan.resolvedCategory().name,
                "difficulty" to plan.resolvedDifficulty().name,
                "durationMinutes" to plan.durationMinutes.coerceIn(5L, 240L),
                "estimatedCalories" to plan.estimatedCalories.coerceIn(10L, 3000L),
                "equipment" to plan.equipment.trim().take(120).ifEmpty { "Без инвентаря" },
                "aiRationale" to (cleanRationale ?: FieldValue.delete()),
                "safetyNotes" to (cleanSafety ?: FieldValue.delete()),
                "exercises" to cleanExercises,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeTrainerState(userId: String): Flow<TrainerUserState> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Пользователь изменился" }
        val path = "users/$uid/trainerMeta/state"
        emitAll(
            userDoc(uid).collection("trainerMeta").document("state")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(
                            TrainerUserState::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: TrainerUserState(userId = uid)
                    } else {
                        TrainerUserState(userId = uid)
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun toggleFavoritePlan(planId: String): Result<Boolean> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            require(planId.isNotBlank())
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            val isNowFav = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val currentFavs = (snap.get("favoritePlanIds") as? List<*>)
                    ?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
                val added = if (planId in currentFavs) {
                    currentFavs.remove(planId)
                    false
                } else {
                    if (currentFavs.size < 200) currentFavs.add(planId)
                    true
                }
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "favoritePlanIds" to currentFavs,
                            "completedCourseDayKeys" to emptyList<String>(),
                            "presetCompletedCounts" to emptyMap<String, Long>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "favoritePlanIds" to currentFavs,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                added
            }.await()
            Result.success(isNowFav)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCourseDayCompleted(courseId: String, dayNumber: Int): Result<Boolean> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            val key = "$courseId:$dayNumber"
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            val isDone = db.runTransaction { tx ->
                val snap = tx.get(ref)
                val currentDays = (snap.get("completedCourseDayKeys") as? List<*>)
                    ?.mapNotNull { it as? String }?.toMutableList() ?: mutableListOf()
                val added = if (key in currentDays) {
                    currentDays.remove(key)
                    false
                } else {
                    if (currentDays.size < 400) currentDays.add(key)
                    true
                }
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "favoritePlanIds" to emptyList<String>(),
                            "completedCourseDayKeys" to currentDays,
                            "presetCompletedCounts" to emptyMap<String, Long>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "completedCourseDayKeys" to currentDays,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                added
            }.await()
            Result.success(isDone)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPresetCompletedCount(planId: String): Result<Unit> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            if (planId.isBlank()) return Result.success(Unit)
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                val rawMap = snap.get("presetCompletedCounts") as? Map<*, *>
                val counts = mutableMapOf<String, Long>()
                rawMap?.forEach { (k, v) ->
                    val key = k as? String
                    val num = (v as? Number)?.toLong()
                    if (key != null && num != null) counts[key] = num
                }
                counts[planId] = ((counts[planId] ?: 0L) + 1L).coerceAtMost(100000L)
                if (counts.size > 200) return@runTransaction
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "favoritePlanIds" to emptyList<String>(),
                            "completedCourseDayKeys" to emptyList<String>(),
                            "presetCompletedCounts" to counts,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "presetCompletedCounts" to counts,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun markWorkoutPlanCompleted(planId: String, dateKey: String): Result<Unit> {
        var path = "users/unknown/workoutPlans/$planId"
        return try {
            val uid = requireUserId()
            if (planId.isBlank() || planId.startsWith("preset_")) return Result.success(Unit)
            require(dateKey.length == 10) { "Некорректная дата" }
            val ref = userDoc(uid).collection("workoutPlans").document(planId)
            path = ref.path
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (snap.exists()) {
                    val currentCount = snap.getLong("completedCount") ?: 0L
                    tx.update(
                        ref,
                        mapOf(
                            "completedCount" to (currentCount + 1L).coerceAtMost(100000L),
                            "lastCompletedDateKey" to dateKey,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeWorkoutSessions(userId: String): Flow<List<WorkoutSession>> =
        observeSubcollection(userId, "workoutSessions")

    suspend fun saveWorkoutSession(session: WorkoutSession): Result<String> {
        var path = "users/unknown/workoutSessions"
        return try {
            val uid = requireUserId()
            require(DATE_KEY_REGEX.matches(session.dateKey)) { "Некорректная дата тренировки" }
            val ref = userDoc(uid).collection("workoutSessions").document()
            path = ref.path
            val resultsPayload = session.exerciseResults.take(30).map { r ->
                mapOf(
                    "exerciseId" to r.exerciseId.take(60),
                    "name" to r.name.take(100),
                    "muscleGroup" to r.muscleGroup.take(80),
                    "setsCompleted" to r.setsCompleted.coerceIn(0L, 100L),
                    "weightKg" to r.weightKg.coerceIn(0.0, 500.0),
                    "repsCount" to r.repsCount.coerceIn(0L, 500L),
                    "durationSeconds" to r.durationSeconds.coerceIn(0L, 7200L),
                    "isPr" to r.isPr
                )
            }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "planId" to session.planId.take(128),
                "planTitle" to session.planTitle.trim().take(140).ifEmpty { "Тренировка" },
                "category" to session.resolvedCategory().name,
                "sessionKind" to if (session.sessionKind == "TIMER") "TIMER" else "PLAN",
                "timerMode" to session.timerMode.take(30),
                "dateKey" to session.dateKey,
                "durationMinutes" to session.durationMinutes.coerceIn(1L, 300L),
                "caloriesBurned" to session.caloriesBurned.coerceIn(0L, 4000L),
                "completedSets" to session.completedSets.coerceIn(0L, 500L),
                "totalVolumeKg" to session.totalVolumeKg.coerceIn(0.0, 500000.0),
                "feelingRating" to session.feelingRating.coerceIn(1L, 5L),
                "muscleZones" to session.muscleZones.take(15),
                "exerciseResults" to resultsPayload,
                "prCount" to session.prCount.coerceIn(0L, 50L),
                "xpEarned" to session.xpEarned.coerceIn(0L, 5000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            session.note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }?.let {
                payload["note"] = it
            }
            session.aiReview?.let { rev ->
                payload["aiReview"] = mapOf(
                    "headline" to rev.headline.take(120),
                    "summary" to rev.summary.take(500),
                    "recoveryTip" to rev.recoveryTip.take(300),
                    "nutritionTip" to rev.nutritionTip.take(300),
                    "tomorrowPlanId" to rev.tomorrowPlanId.take(128),
                    "tomorrowPlanTitle" to rev.tomorrowPlanTitle.take(120),
                    "tomorrowRationale" to rev.tomorrowRationale.take(300)
                )
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateWorkoutSessionReview(sessionId: String, review: WorkoutSessionReview): Result<Unit> {
        var path = "users/unknown/workoutSessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(sessionId.isNotBlank())
            val ref = userDoc(uid).collection("workoutSessions").document(sessionId)
            path = ref.path
            ref.update(
                mapOf(
                    "aiReview" to mapOf(
                        "headline" to review.headline.take(120),
                        "summary" to review.summary.take(500),
                        "recoveryTip" to review.recoveryTip.take(300),
                        "nutritionTip" to review.nutritionTip.take(300),
                        "tomorrowPlanId" to review.tomorrowPlanId.take(128),
                        "tomorrowPlanTitle" to review.tomorrowPlanTitle.take(120),
                        "tomorrowRationale" to review.tomorrowRationale.take(300)
                    ),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun baseTrainerMetaPayload(uid: String): MutableMap<String, Any> = mutableMapOf(
        "userId" to uid,
        "favoritePlanIds" to emptyList<String>(),
        "completedCourseDayKeys" to emptyList<String>(),
        "presetCompletedCounts" to emptyMap<String, Long>(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    suspend fun saveScheduledSlots(slots: List<ScheduledWorkoutSlot>): Result<Unit> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            val cleanSlots = slots.take(60).map { s ->
                mapOf(
                    "id" to s.id.ifBlank { "slot_${System.currentTimeMillis()}" }.take(60),
                    "planId" to s.planId.take(128),
                    "planTitle" to s.planTitle.take(120),
                    "category" to s.category.take(30),
                    "dateKey" to s.dateKey.take(10),
                    "dayOfWeek" to s.dayOfWeek.coerceIn(0L, 7L),
                    "isRecurring" to s.isRecurring,
                    "timeLabel" to s.timeLabel.take(10)
                )
            }
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val base = baseTrainerMetaPayload(uid)
                    base["scheduledSlots"] = cleanSlots
                    tx.set(ref, base)
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "scheduledSlots" to cleanSlots,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveWorkoutReminderPrefs(
        enabled: Boolean,
        hour: Long,
        minute: Long,
        daysOfWeek: List<Long>
    ): Result<Unit> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            val cleanDays = daysOfWeek.filter { it in 1L..7L }.distinct().sorted().take(7)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val base = baseTrainerMetaPayload(uid)
                    base["reminderEnabled"] = enabled
                    base["reminderHour"] = hour.coerceIn(0L, 23L)
                    base["reminderMinute"] = minute.coerceIn(0L, 59L)
                    base["reminderDays"] = cleanDays
                    tx.set(ref, base)
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "reminderEnabled" to enabled,
                            "reminderHour" to hour.coerceIn(0L, 23L),
                            "reminderMinute" to minute.coerceIn(0L, 59L),
                            "reminderDays" to cleanDays,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun applyTrainerProgressUpdate(
        totalXp: Long,
        currentStreak: Long,
        bestStreak: Long,
        lastWorkoutDateKey: String,
        unlockedBadgeIds: List<String>,
        exerciseProgress: Map<String, ExerciseProgressRecord>
    ): Result<Unit> {
        var path = "users/unknown/trainerMeta/state"
        return try {
            val uid = requireUserId()
            require(DATE_KEY_REGEX.matches(lastWorkoutDateKey)) { "Некорректная дата прогресса" }
            val ref = userDoc(uid).collection("trainerMeta").document("state")
            path = ref.path
            val progressMap = exerciseProgress.entries.take(180).associate { (k, v) ->
                k.take(60) to mapOf(
                    "exerciseId" to v.exerciseId.take(60),
                    "exerciseName" to v.exerciseName.take(100),
                    "bestWeightKg" to v.bestWeightKg.coerceIn(0.0, 500.0),
                    "lastWeightKg" to v.lastWeightKg.coerceIn(0.0, 500.0),
                    "bestReps" to v.bestReps.coerceIn(0L, 500L),
                    "lastReps" to v.lastReps.coerceIn(0L, 500L),
                    "bestDurationSeconds" to v.bestDurationSeconds.coerceIn(0L, 7200L),
                    "lastFeeling" to v.lastFeeling.coerceIn(1L, 5L),
                    "suggestedWeightKg" to v.suggestedWeightKg.coerceIn(0.0, 500.0),
                    "suggestedReps" to v.suggestedReps.coerceIn(0L, 500L),
                    "lastDateKey" to v.lastDateKey.take(10)
                )
            }
            val cleanBadges = unlockedBadgeIds.distinct().take(50)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val base = baseTrainerMetaPayload(uid)
                    base["totalXp"] = totalXp.coerceIn(0L, 10000000L)
                    base["currentStreak"] = currentStreak.coerceIn(0L, 10000L)
                    base["bestStreak"] = bestStreak.coerceIn(0L, 10000L)
                    base["lastWorkoutDateKey"] = lastWorkoutDateKey.take(10)
                    base["unlockedBadgeIds"] = cleanBadges
                    base["exerciseProgress"] = progressMap
                    tx.set(ref, base)
                } else {
                    val existingXp = snap.getLong("totalXp") ?: 0L
                    val existingBest = snap.getLong("bestStreak") ?: 0L
                    val existingStreak = snap.getLong("currentStreak") ?: 0L
                    val existingLastDate = snap.getString("lastWorkoutDateKey").orEmpty()
                    val existingBadges = (snap.get("unlockedBadgeIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    val mergedBadges = (existingBadges + cleanBadges).distinct().take(50)

                    val isNewerOrEqual = existingLastDate.isBlank() || lastWorkoutDateKey >= existingLastDate
                    val resolvedLastDate = if (isNewerOrEqual) lastWorkoutDateKey.take(10) else existingLastDate.take(10)
                    val resolvedStreak = if (isNewerOrEqual) currentStreak else existingStreak

                    val mergedProgress = mutableMapOf<String, Any>()
                    (snap.get("exerciseProgress") as? Map<*, *>)?.forEach { (k, v) ->
                        val keyStr = k as? String
                        if (keyStr != null && v != null) mergedProgress[keyStr] = v
                    }
                    progressMap.forEach { (k, incoming) ->
                        val existing = mergedProgress[k] as? Map<*, *>
                        val existingDate = (existing?.get("lastDateKey") as? String).orEmpty()
                        val incomingDate = (incoming["lastDateKey"] as? String).orEmpty()
                        val existingBestW = (existing?.get("bestWeightKg") as? Number)?.toDouble() ?: 0.0
                        val incomingBestW = (incoming["bestWeightKg"] as? Number)?.toDouble() ?: 0.0
                        if (existing == null || incomingDate >= existingDate || incomingBestW > existingBestW) {
                            mergedProgress[k] = incoming.toMutableMap().apply {
                                put("bestWeightKg", maxOf(existingBestW, incomingBestW))
                                val existingBestR = (existing?.get("bestReps") as? Number)?.toLong() ?: 0L
                                val incomingBestR = (incoming["bestReps"] as? Number)?.toLong() ?: 0L
                                put("bestReps", maxOf(existingBestR, incomingBestR))
                                val existingBestD = (existing?.get("bestDurationSeconds") as? Number)?.toLong() ?: 0L
                                val incomingBestD = (incoming["bestDurationSeconds"] as? Number)?.toLong() ?: 0L
                                put("bestDurationSeconds", maxOf(existingBestD, incomingBestD))
                            }
                        }
                    }

                    tx.update(
                        ref,
                        mapOf(
                            "totalXp" to maxOf(existingXp, totalXp).coerceIn(0L, 10000000L),
                            "currentStreak" to resolvedStreak.coerceIn(0L, 10000L),
                            "bestStreak" to maxOf(existingBest, bestStreak).coerceIn(0L, 10000L),
                            "lastWorkoutDateKey" to resolvedLastDate,
                            "unlockedBadgeIds" to mergedBadges,
                            "exerciseProgress" to mergedProgress.entries.take(180).associate { it.key to it.value },
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(collectionName: String, documentId: String): Result<Unit> {
        var path = "users/unknown/$collectionName/$documentId"
        return try {
            val uid = requireUserId()
            require(collectionName in DELETABLE_COLLECTIONS) { "Недопустимая коллекция: $collectionName" }
            require(documentId.isNotBlank())
            val ref = userDoc(uid).collection(collectionName).document(documentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val DATE_KEY_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val DELETABLE_COLLECTIONS = setOf(
            "activityLogs",
            "sleepLogs",
            "waterLogs",
            "mealLogs",
            "medications",
            "medicationIntakes",
            "bodyMetrics",
            "moodLogs",
            "cycleLogs",
            "labResults",
            "wellnessLogs",
            "workoutPlans",
            "workoutSessions"
        )
    }
}
