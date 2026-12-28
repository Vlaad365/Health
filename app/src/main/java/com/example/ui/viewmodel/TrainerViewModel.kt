package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiAdvisorRepository
import com.example.data.model.DurationFilter
import com.example.data.model.ExerciseAiBreakdown
import com.example.data.model.TrainerTabSection
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutSessionReview
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TrainerVM"

enum class WorkoutPhase {
    READY,
    WORK,
    REST,
    COMPLETED
}

data class WorkoutPlayerState(
    val plan: WorkoutPlan,
    val exerciseIndex: Int = 0,
    val currentSet: Int = 1,
    val phase: WorkoutPhase = WorkoutPhase.READY,
    val remainingSeconds: Int = 45,
    val totalPhaseSeconds: Int = 45,
    val isPaused: Boolean = true,
    val soundEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val videoExpanded: Boolean = true,
    val totalElapsedSeconds: Int = 0,
    val completedSetsCount: Int = 0,
    val recordedWeights: Map<String, String> = emptyMap(),
    val lastCueId: Long = 0L,
    val pendingSpeechText: String? = null,
    val pendingTone: WorkoutTone? = null
) {
    val currentExercise: WorkoutExercise?
        get() = plan.exercises.getOrNull(exerciseIndex)

    val totalExercises: Int
        get() = plan.exercises.size
}

enum class WorkoutTone {
    COUNTDOWN_TICK,
    PHASE_START,
    REST_START,
    WORKOUT_DONE
}

class TrainerViewModel(
    private val aiRepository: AiAdvisorRepository
) : ViewModel() {

    private val _activeSection = MutableStateFlow(TrainerTabSection.PROGRAMS)
    val activeSection: StateFlow<TrainerTabSection> = _activeSection.asStateFlow()

    private val _selectedCategory = MutableStateFlow<WorkoutCategory?>(null)
    val selectedCategory: StateFlow<WorkoutCategory?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _durationFilter = MutableStateFlow(DurationFilter.ALL)
    val durationFilter: StateFlow<DurationFilter> = _durationFilter.asStateFlow()

    private val _difficultyFilter = MutableStateFlow<WorkoutDifficulty?>(null)
    val difficultyFilter: StateFlow<WorkoutDifficulty?> = _difficultyFilter.asStateFlow()

    private val _favoritesOnly = MutableStateFlow(false)
    val favoritesOnly: StateFlow<Boolean> = _favoritesOnly.asStateFlow()

    private val _planGenerationState = MutableStateFlow<UiState<WorkoutPlan>?>(null)
    val planGenerationState: StateFlow<UiState<WorkoutPlan>?> = _planGenerationState.asStateFlow()

    private val _breakdownCache = MutableStateFlow<Map<String, ExerciseAiBreakdown>>(emptyMap())
    private val _breakdownState = MutableStateFlow<Map<String, UiState<ExerciseAiBreakdown>>>(emptyMap())
    val breakdownState: StateFlow<Map<String, UiState<ExerciseAiBreakdown>>> = _breakdownState.asStateFlow()

    private val _playerState = MutableStateFlow<WorkoutPlayerState?>(null)
    val playerState: StateFlow<WorkoutPlayerState?> = _playerState.asStateFlow()

    private val _postWorkoutReviewState = MutableStateFlow<UiState<WorkoutSessionReview>?>(null)
    val postWorkoutReviewState: StateFlow<UiState<WorkoutSessionReview>?> = _postWorkoutReviewState.asStateFlow()

    private var timerJob: Job? = null
    private var reviewJob: Job? = null

    fun selectSection(section: TrainerTabSection) {
        _activeSection.value = section
    }

    fun selectCategory(category: WorkoutCategory?) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDurationFilter(filter: DurationFilter) {
        _durationFilter.value = filter
    }

    fun selectDifficultyFilter(difficulty: WorkoutDifficulty?) {
        _difficultyFilter.value = difficulty
    }

    fun toggleFavoritesOnly() {
        _favoritesOnly.value = !_favoritesOnly.value
    }

    fun resetFilters() {
        _selectedCategory.value = null
        _searchQuery.value = ""
        _durationFilter.value = DurationFilter.ALL
        _difficultyFilter.value = null
        _favoritesOnly.value = false
    }

    fun clearPlanGenerationState() {
        _planGenerationState.value = null
    }

    fun generateWorkoutPlan(
        category: WorkoutCategory,
        difficulty: WorkoutDifficulty,
        durationMinutes: Int,
        equipment: String,
        wishes: String,
        healthSnapshot: String,
        exerciseCountRange: String = "6–10",
        onSaved: (WorkoutPlan) -> Unit
    ) {
        viewModelScope.launch {
            _planGenerationState.value = UiState.Loading
            try {
                val plan = aiRepository.generateWorkoutPlan(
                    category = category,
                    difficulty = difficulty,
                    durationMinutes = durationMinutes,
                    equipment = equipment,
                    wishes = wishes,
                    healthSnapshotPrompt = healthSnapshot,
                    exerciseCountRange = exerciseCountRange
                )
                _planGenerationState.value = UiState.Success(plan)
                onSaved(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI plan generation timed out", e)
                _planGenerationState.value = UiState.Error(
                    "Превышено время ожидания ответа от ИИ-Тренера. Попробуйте ещё раз."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI plan generation failed", e)
                _planGenerationState.value = UiState.Error(
                    e.localizedMessage ?: "Не удалось сгенерировать план тренировки."
                )
            }
        }
    }

    fun loadExerciseBreakdown(
        exercise: WorkoutExercise,
        categoryLabel: String,
        healthSnapshot: String,
        forceRefresh: Boolean = false
    ) {
        val key = exercise.id.ifBlank { exercise.name }
        val cached = _breakdownCache.value[key]
        if (cached != null && !forceRefresh) {
            _breakdownState.update { it + (key to UiState.Success(cached)) }
            return
        }
        viewModelScope.launch {
            _breakdownState.update { it + (key to UiState.Loading) }
            try {
                val result = aiRepository.generateExerciseBreakdown(
                    exercise = exercise,
                    categoryLabel = categoryLabel,
                    healthSnapshotPrompt = healthSnapshot
                )
                _breakdownCache.update { it + (key to result) }
                _breakdownState.update { it + (key to UiState.Success(result)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Exercise breakdown timed out", e)
                _breakdownState.update {
                    it + (key to UiState.Error("Время ожидания истекло. Повторите запрос."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Exercise breakdown failed", e)
                _breakdownState.update {
                    it + (key to UiState.Error(e.localizedMessage ?: "Не удалось получить разбор от ИИ."))
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Live Guided Workout Player
    // -------------------------------------------------------------------------

    fun startWorkout(plan: WorkoutPlan) {
        timerJob?.cancel()
        reviewJob?.cancel()
        reviewJob = null
        _postWorkoutReviewState.value = null
        val firstEx = plan.exercises.firstOrNull() ?: return
        val firstDur = firstEx.durationSeconds.toInt().coerceAtLeast(15)
        _playerState.value = WorkoutPlayerState(
            plan = plan,
            exerciseIndex = 0,
            currentSet = 1,
            phase = WorkoutPhase.READY,
            remainingSeconds = firstDur,
            totalPhaseSeconds = firstDur,
            isPaused = true,
            soundEnabled = true,
            voiceEnabled = true,
            videoExpanded = true,
            totalElapsedSeconds = 0,
            completedSetsCount = 0,
            lastCueId = System.currentTimeMillis(),
            pendingSpeechText = "Готовимся к тренировке ${plan.title}. Первое упражнение: ${firstEx.name}. ${firstEx.breathingCue}"
        )
    }

    private fun syncTickerState() {
        val st = _playerState.value
        val shouldRun = st != null && !st.isPaused && st.phase != WorkoutPhase.COMPLETED
        if (shouldRun) {
            if (timerJob?.isActive != true) startTicker()
        } else {
            timerJob?.cancel()
            timerJob = null
        }
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val current = _playerState.value ?: break
                if (current.phase == WorkoutPhase.COMPLETED || current.isPaused) break

                if (current.remainingSeconds > 1) {
                    val nextSec = current.remainingSeconds - 1
                    val isCountdown = nextSec in 1..3
                    _playerState.update { st ->
                        st?.copy(
                            remainingSeconds = nextSec,
                            totalElapsedSeconds = st.totalElapsedSeconds + 1,
                            lastCueId = if (isCountdown) System.currentTimeMillis() else st.lastCueId,
                            pendingTone = if (isCountdown) WorkoutTone.COUNTDOWN_TICK else null,
                            pendingSpeechText = if (isCountdown) "$nextSec" else null
                        )
                    }
                } else {
                    advanceAfterTimerEnds()
                }
            }
        }
    }

    fun consumeAudioCue() {
        _playerState.update { st ->
            if (st == null || (st.pendingSpeechText == null && st.pendingTone == null)) st
            else st.copy(pendingSpeechText = null, pendingTone = null)
        }
    }

    fun togglePause() {
        _playerState.update { st ->
            if (st == null || st.phase == WorkoutPhase.COMPLETED) return@update st
            val nextPaused = !st.isPaused
            val nextPhase = if (!nextPaused && st.phase == WorkoutPhase.READY) WorkoutPhase.WORK else st.phase
            val ex = st.currentExercise
            val cueText = if (!nextPaused && st.phase == WorkoutPhase.READY && ex != null) {
                "Начинаем: ${ex.name}, подход ${st.currentSet}. ${ex.instructions.firstOrNull().orEmpty()}"
            } else null
            st.copy(
                phase = nextPhase,
                isPaused = nextPaused,
                lastCueId = if (cueText != null) System.currentTimeMillis() else st.lastCueId,
                pendingTone = if (!nextPaused && st.phase == WorkoutPhase.READY) WorkoutTone.PHASE_START else null,
                pendingSpeechText = cueText
            )
        }
        syncTickerState()
    }

    fun toggleSound() {
        _playerState.update { it?.copy(soundEnabled = !it.soundEnabled) }
    }

    fun toggleVoice() {
        _playerState.update { it?.copy(voiceEnabled = !it.voiceEnabled) }
    }

    fun toggleVideoExpanded() {
        _playerState.update { it?.copy(videoExpanded = !it.videoExpanded) }
    }

    fun addSeconds(delta: Int = 15) {
        _playerState.update { st ->
            if (st == null || st.phase == WorkoutPhase.COMPLETED) return@update st
            val updated = (st.remainingSeconds + delta).coerceAtLeast(5)
            st.copy(
                remainingSeconds = updated,
                totalPhaseSeconds = maxOf(st.totalPhaseSeconds, updated)
            )
        }
    }

    fun updateWeight(exerciseKey: String, weight: String) {
        _playerState.update { st ->
            st?.copy(recordedWeights = st.recordedWeights + (exerciseKey to weight))
        }
    }

    fun completeCurrentSet() {
        advanceAfterTimerEnds(manualComplete = true)
    }

    fun skipPhase() {
        val current = _playerState.value ?: return
        when (current.phase) {
            WorkoutPhase.REST -> {
                val ex = current.currentExercise ?: return
                val dur = ex.durationSeconds.toInt().coerceAtLeast(15)
                _playerState.update {
                    it?.copy(
                        phase = WorkoutPhase.WORK,
                        remainingSeconds = dur,
                        totalPhaseSeconds = dur,
                        isPaused = false,
                        lastCueId = System.currentTimeMillis(),
                        pendingTone = WorkoutTone.PHASE_START,
                        pendingSpeechText = "Подход ${it.currentSet}: ${ex.name}"
                    )
                }
                syncTickerState()
            }
            WorkoutPhase.READY, WorkoutPhase.WORK -> advanceAfterTimerEnds(manualComplete = true)
            WorkoutPhase.COMPLETED -> Unit
        }
    }

    private fun advanceAfterTimerEnds(manualComplete: Boolean = false) {
        val st = _playerState.value ?: return
        val ex = st.currentExercise ?: return

        if (st.phase == WorkoutPhase.REST) {
            val dur = ex.durationSeconds.toInt().coerceAtLeast(15)
            _playerState.value = st.copy(
                phase = WorkoutPhase.WORK,
                remainingSeconds = dur,
                totalPhaseSeconds = dur,
                isPaused = false,
                lastCueId = System.currentTimeMillis(),
                pendingTone = WorkoutTone.PHASE_START,
                pendingSpeechText = "Время! Подход ${st.currentSet}, ${ex.name}. ${ex.breathingCue}"
            )
            syncTickerState()
            return
        }

        // Finishing a WORK (or READY manual complete) set
        val newCompletedSets = st.completedSetsCount + 1
        val totalSetsForExercise = ex.sets.toInt().coerceAtLeast(1)

        if (st.currentSet < totalSetsForExercise) {
            val rest = ex.restSeconds.toInt().coerceAtLeast(10)
            _playerState.value = st.copy(
                currentSet = st.currentSet + 1,
                phase = WorkoutPhase.REST,
                remainingSeconds = rest,
                totalPhaseSeconds = rest,
                isPaused = false,
                totalElapsedSeconds = st.totalElapsedSeconds + if (manualComplete) 0 else 1,
                completedSetsCount = newCompletedSets,
                lastCueId = System.currentTimeMillis(),
                pendingTone = WorkoutTone.REST_START,
                pendingSpeechText = "Отдых $rest секунд. Восстановите дыхание."
            )
        } else if (st.exerciseIndex + 1 < st.plan.exercises.size) {
            val nextIdx = st.exerciseIndex + 1
            val nextEx = st.plan.exercises[nextIdx]
            val rest = ex.restSeconds.toInt().coerceAtLeast(15)
            _playerState.value = st.copy(
                exerciseIndex = nextIdx,
                currentSet = 1,
                phase = WorkoutPhase.REST,
                remainingSeconds = rest,
                totalPhaseSeconds = rest,
                isPaused = false,
                totalElapsedSeconds = st.totalElapsedSeconds + if (manualComplete) 0 else 1,
                completedSetsCount = newCompletedSets,
                lastCueId = System.currentTimeMillis(),
                pendingTone = WorkoutTone.REST_START,
                pendingSpeechText = "Отлично! Отдых $rest секунд. Далее: ${nextEx.name}."
            )
        } else {
            _playerState.value = st.copy(
                phase = WorkoutPhase.COMPLETED,
                remainingSeconds = 0,
                isPaused = true,
                totalElapsedSeconds = st.totalElapsedSeconds + if (manualComplete) 0 else 1,
                completedSetsCount = newCompletedSets,
                lastCueId = System.currentTimeMillis(),
                pendingTone = WorkoutTone.WORKOUT_DONE,
                pendingSpeechText = "Поздравляю! Тренировка завершена. Вы отлично поработали!"
            )
        }
        syncTickerState()
    }

    fun nextExercise() {
        _playerState.update { st ->
            if (st == null || st.exerciseIndex + 1 >= st.plan.exercises.size) return@update st
            val nextIdx = st.exerciseIndex + 1
            val nextEx = st.plan.exercises[nextIdx]
            val dur = nextEx.durationSeconds.toInt().coerceAtLeast(15)
            st.copy(
                exerciseIndex = nextIdx,
                currentSet = 1,
                phase = WorkoutPhase.READY,
                remainingSeconds = dur,
                totalPhaseSeconds = dur,
                isPaused = true,
                lastCueId = System.currentTimeMillis(),
                pendingSpeechText = "Следующее упражнение: ${nextEx.name}"
            )
        }
        syncTickerState()
    }

    fun previousExercise() {
        _playerState.update { st ->
            if (st == null || st.exerciseIndex <= 0) return@update st
            val prevIdx = st.exerciseIndex - 1
            val prevEx = st.plan.exercises[prevIdx]
            val dur = prevEx.durationSeconds.toInt().coerceAtLeast(15)
            st.copy(
                exerciseIndex = prevIdx,
                currentSet = 1,
                phase = WorkoutPhase.READY,
                remainingSeconds = dur,
                totalPhaseSeconds = dur,
                isPaused = true
            )
        }
        syncTickerState()
    }

    fun swapCurrentExercise(replacement: WorkoutExercise) {
        _playerState.update { st ->
            if (st == null || st.exerciseIndex !in st.plan.exercises.indices) return@update st
            val updatedExercises = st.plan.exercises.toMutableList()
            val prev = updatedExercises[st.exerciseIndex]
            updatedExercises[st.exerciseIndex] = replacement.copy(
                sets = prev.sets,
                restSeconds = prev.restSeconds
            )
            val dur = replacement.durationSeconds.toInt().coerceAtLeast(15)
            st.copy(
                plan = st.plan.copy(exercises = updatedExercises),
                currentSet = 1,
                phase = WorkoutPhase.READY,
                remainingSeconds = dur,
                totalPhaseSeconds = dur,
                isPaused = true,
                lastCueId = System.currentTimeMillis(),
                pendingSpeechText = "Упражнение заменено на ${replacement.name}"
            )
        }
        syncTickerState()
    }

    fun finishWorkoutNow() {
        _playerState.update { st ->
            if (st == null) return@update null
            st.copy(
                phase = WorkoutPhase.COMPLETED,
                isPaused = true,
                lastCueId = System.currentTimeMillis(),
                pendingTone = WorkoutTone.WORKOUT_DONE,
                pendingSpeechText = "Тренировка завершена. Сохраните результат в дневник."
            )
        }
        syncTickerState()
    }

    fun requestPostWorkoutReview(
        session: WorkoutSession,
        healthSnapshot: String,
        onGenerated: (WorkoutSessionReview) -> Unit = {}
    ) {
        reviewJob?.cancel()
        reviewJob = viewModelScope.launch {
            _postWorkoutReviewState.value = UiState.Loading
            try {
                val review = aiRepository.generatePostWorkoutReview(session, healthSnapshot)
                _postWorkoutReviewState.value = UiState.Success(review)
                onGenerated(review)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Post-workout review timed out", e)
                _postWorkoutReviewState.value = UiState.Error("Время ожидания AI-разбора истекло. Попробуйте ещё раз.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Post-workout review failed", e)
                _postWorkoutReviewState.value = UiState.Error(e.localizedMessage ?: "Не удалось получить разбор тренировки.")
            }
        }
    }

    fun clearPostWorkoutReview() {
        reviewJob?.cancel()
        reviewJob = null
        _postWorkoutReviewState.value = null
    }

    fun dismissPlayer() {
        timerJob?.cancel()
        reviewJob?.cancel()
        reviewJob = null
        _playerState.value = null
        _postWorkoutReviewState.value = null
    }

    override fun onCleared() {
        timerJob?.cancel()
        reviewJob?.cancel()
        super.onCleared()
    }
}
