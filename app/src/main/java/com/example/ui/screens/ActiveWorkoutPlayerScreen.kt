package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VoiceOverOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.VoiceCoachPrefsStore
import com.example.data.model.ExerciseProgressRecord
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutSessionReview
import com.example.data.trainer.ProgressionEngine
import com.example.ui.components.VoiceCoachSettingsSheet
import com.example.ui.components.WorkoutAudioCoach
import com.example.ui.components.YouTubeVideoPlayer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkoutPhase
import com.example.ui.viewmodel.WorkoutPlayerState
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutPlayerScreen(
    state: WorkoutPlayerState,
    exerciseProgress: Map<String, ExerciseProgressRecord> = emptyMap(),
    postWorkoutReviewState: UiState<WorkoutSessionReview>? = null,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVoice: () -> Unit,
    onToggleVideoExpanded: () -> Unit,
    onAddSeconds: (Int) -> Unit,
    onSkipPhase: () -> Unit,
    onCompleteSet: () -> Unit,
    onPreviousExercise: () -> Unit,
    onNextExercise: () -> Unit,
    onUpdateWeight: (String, String) -> Unit,
    onFinishNow: () -> Unit,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit,
    onOpenSwapSheet: (WorkoutExercise, WorkoutCategory) -> Unit,
    onConsumeCue: () -> Unit,
    onRequestPostWorkoutReview: (durationMinutes: Long, calories: Long, feelingRating: Int, note: String?) -> Unit = { _, _, _, _ -> },
    onScheduleTomorrow: (planId: String, planTitle: String, categoryName: String) -> Unit = { _, _, _ -> },
    onSaveToDiary: (durationMinutes: Long, calories: Long, feelingRating: Int, note: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val audioCoach = remember(context) { WorkoutAudioCoach(context) }
    val voiceSettings by VoiceCoachPrefsStore.settings.collectAsStateWithLifecycle()
    var showVoiceSettings by remember { mutableStateOf(false) }

    DisposableEffect(audioCoach) {
        onDispose {
            audioCoach.release()
        }
    }

    LaunchedEffect(state.plan.id, voiceSettings.voice, voiceSettings.enabled) {
        if (voiceSettings.enabled) {
            audioCoach.prefetchWorkout(state.plan)
        }
    }

    LaunchedEffect(state.lastCueId) {
        val tone = state.pendingTone
        val speech = state.pendingSpeechText
        if (tone != null && state.soundEnabled) {
            audioCoach.playTone(tone)
        }
        if (!speech.isNullOrBlank() && voiceSettings.enabled && state.voiceEnabled) {
            audioCoach.speak(speech)
        }
        if (tone != null || speech != null) {
            onConsumeCue()
        }
    }

    BackHandler(onBack = onDismiss)

    val category = state.plan.resolvedCategory()
    val accent = category.accentColor()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("workout_player_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Закрыть тренировку")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = state.plan.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1
                        )
                        if (state.phase != WorkoutPhase.COMPLETED) {
                            Text(
                                text = "Упражнение ${state.exerciseIndex + 1} из ${state.totalExercises}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_toggle_sound_btn")
                    ) {
                        Icon(
                            imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (state.soundEnabled) "Выключить звуковые сигналы" else "Включить звуковые сигналы",
                            tint = if (state.soundEnabled) accent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val nextEnabled = !voiceSettings.enabled
                            VoiceCoachPrefsStore.setEnabled(context, nextEnabled)
                            if (state.voiceEnabled != nextEnabled) {
                                onToggleVoice()
                            }
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_toggle_voice_btn")
                    ) {
                        Icon(
                            imageVector = if (voiceSettings.enabled) Icons.Filled.RecordVoiceOver else Icons.Filled.VoiceOverOff,
                            contentDescription = if (voiceSettings.enabled) "Выключить голосового тренера" else "Включить голосового тренера",
                            tint = if (voiceSettings.enabled) LavenderTertiary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showVoiceSettings = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("player_voice_settings_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Настройки голоса тренера",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.phase == WorkoutPhase.COMPLETED) {
            WorkoutCompletionView(
                state = state,
                accent = accent,
                postWorkoutReviewState = postWorkoutReviewState,
                onRequestPostWorkoutReview = onRequestPostWorkoutReview,
                onScheduleTomorrow = onScheduleTomorrow,
                onSaveToDiary = onSaveToDiary,
                onClose = onDismiss,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            return@Scaffold
        }

        val ex = state.currentExercise ?: return@Scaffold
        val progressFraction = ((state.exerciseIndex + 1).toFloat() / state.totalExercises.coerceAtLeast(1))
        val phaseColor = when (state.phase) {
            WorkoutPhase.REST -> LavenderTertiary
            WorkoutPhase.WORK -> accent
            else -> MintPrimary
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            LinearProgressIndicator(
                progress = { progressFraction },
                color = accent,
                trackColor = accent.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            // Current phase & exercise header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = phaseColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = when (state.phase) {
                            WorkoutPhase.READY -> "ПОДГОТОВКА"
                            WorkoutPhase.WORK -> "ВЫПОЛНЕНИЕ"
                            WorkoutPhase.REST -> "ОТДЫХ"
                            WorkoutPhase.COMPLETED -> "ГОТОВО"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = phaseColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                Text(
                    text = "Подход ${state.currentSet} из ${ex.sets} • ${ex.reps}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = ex.name,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = ex.muscleGroup,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Collapsible YouTube Video Player
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Видео-инструкция",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            onClick = onToggleVideoExpanded,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (state.videoExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (state.videoExpanded) "Свернуть видео" else "Развернуть видео"
                            )
                        }
                    }
                    AnimatedVisibility(visible = state.videoExpanded) {
                        YouTubeVideoPlayer(
                            videoId = ex.youtubeVideoId,
                            videoTitle = ex.videoTitle.ifBlank { ex.name },
                            searchQuery = ex.youtubeSearchQuery.ifBlank { "${ex.name} техника выполнения" }
                        )
                    }
                }
            }

            // Circular Countdown Timer
            val timerRatio = (state.remainingSeconds.toFloat() / state.totalPhaseSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
            val animatedSweep by animateFloatAsState(
                targetValue = timerRatio * 360f,
                animationSpec = spring(stiffness = 220f),
                label = "timerSweep"
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(188.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 14.dp.toPx()
                        drawArc(
                            color = phaseColor.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = phaseColor,
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatTimer(state.remainingSeconds),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = phaseColor
                        )
                        Text(
                            text = "Всего: ${formatTimer(state.totalElapsedSeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Primary Timer Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onAddSeconds(15) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("player_add_15s_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("15с")
                }

                Button(
                    onClick = onTogglePause,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = phaseColor,
                        contentColor = if (phaseColor == AmberMedication) OnAmberContainer else Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("player_play_pause_btn")
                ) {
                    Icon(
                        imageVector = if (state.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            state.isPaused && state.phase == WorkoutPhase.READY -> "Старт"
                            state.isPaused -> "Продолжить"
                            else -> "Пауза"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onSkipPhase,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("player_skip_phase_btn")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Пропустить", modifier = Modifier.size(20.dp))
                }
            }

            // Quick set done button + gym weight log
            if (state.phase != WorkoutPhase.REST) {
                Button(
                    onClick = onCompleteSet,
                    colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("player_complete_set_btn")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Подход выполнен (${state.currentSet}/${ex.sets})")
                }
            }

            val weightKey = ex.id.ifBlank { ex.name }
            val prevRecord = exerciseProgress[weightKey]
            val progressionHint = remember(prevRecord, ex, category) {
                ProgressionEngine.suggestNextTarget(prevRecord, ex, category)
            }
            val supportsWeight = category in setOf(
                WorkoutCategory.GYM,
                WorkoutCategory.KETTLEBELL,
                WorkoutCategory.BANDS,
                WorkoutCategory.CALISTHENICS
            )
            if (supportsWeight) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = state.recordedWeights[weightKey].orEmpty(),
                        onValueChange = { onUpdateWeight(weightKey, it.take(12)) },
                        label = {
                            Text(
                                if (category == WorkoutCategory.CALISTHENICS) "Доп. вес (кг, необязательно)"
                                else "Рабочий вес (кг), например: 20"
                            )
                        },
                        supportingText = { Text(progressionHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_weight_input")
                    )
                }
            } else if (prevRecord != null) {
                Text(
                    text = progressionHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            // Technique cue card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = LavenderContainer.copy(alpha = 0.55f)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.Air, contentDescription = null, tint = LavenderTertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = ex.breathingCue.ifBlank { "Ровное дыхание без задержки" },
                                style = MaterialTheme.typography.labelMedium,
                                color = LavenderTertiary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    ex.instructions.firstOrNull()?.let { cue ->
                        Text(cue, style = MaterialTheme.typography.bodyMedium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onInspectExercise(ex, category) },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("player_full_technique_btn")
                        ) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Разбор техники", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenSwapSheet(ex, category) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("player_swap_exercise_btn")
                        ) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Заменить", maxLines = 1)
                        }
                    }
                }
            }

            // Previous / Next exercise & Finish early
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onPreviousExercise,
                    enabled = state.exerciseIndex > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.NavigateBefore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Назад")
                }
                OutlinedButton(
                    onClick = onNextExercise,
                    enabled = state.exerciseIndex + 1 < state.totalExercises,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Далее")
                    Icon(Icons.AutoMirrored.Filled.NavigateNext, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            FilledTonalButton(
                onClick = onFinishNow,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = CoralSecondary.copy(alpha = 0.14f),
                    contentColor = CoralSecondary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player_finish_now_btn")
            ) {
                Icon(Icons.Filled.Flag, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Завершить и записать в Дневник")
            }
        }
    }

    if (showVoiceSettings) {
        VoiceCoachSettingsSheet(
            audioCoach = audioCoach,
            onDismiss = { showVoiceSettings = false }
        )
    }
}

@Composable
private fun WorkoutCompletionView(
    state: WorkoutPlayerState,
    accent: Color,
    postWorkoutReviewState: UiState<WorkoutSessionReview>?,
    onRequestPostWorkoutReview: (durationMinutes: Long, calories: Long, feelingRating: Int, note: String?) -> Unit,
    onScheduleTomorrow: (planId: String, planTitle: String, categoryName: String) -> Unit,
    onSaveToDiary: (durationMinutes: Long, calories: Long, feelingRating: Int, note: String?) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val actualMins = (state.totalElapsedSeconds / 60f).roundToLong().coerceAtLeast(
        if (state.completedSetsCount > 0) 5L else 1L
    )
    val scaledCalories = ((actualMins.toFloat() / state.plan.durationMinutes.coerceAtLeast(1L)) *
        state.plan.estimatedCalories).roundToLong().coerceIn(20L, 1500L)

    var feeling by rememberSaveable { mutableIntStateOf(4) }
    var note by rememberSaveable { mutableStateOf("") }
    var tomorrowScheduled by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MintContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MintPrimary,
                modifier = Modifier.size(48.dp)
            )
        }

        Text(
            text = "Тренировка завершена!",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = state.plan.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                CompletionStat("Время", "$actualMins мин", accent)
                CompletionStat("Подходы", "${state.completedSetsCount}", MintPrimary)
                CompletionStat("Калории", "~$scaledCalories", CoralSecondary)
            }
        }

        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Оценка тяжести (1 — легко, 5 — на пределе): $feeling / 5",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = feeling.toFloat(),
                onValueChange = { feeling = it.toInt().coerceIn(1, 5) },
                valueRange = 1f..5f,
                steps = 3
            )
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it.take(160) },
            label = { Text("Заметка (необязательно)") },
            placeholder = { Text("Как самочувствие, какие веса брали...") },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // Post-workout AI review + tomorrow plan
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = LavenderContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LavenderTertiary)
                    Text(
                        text = "AI-разбор и план на завтра",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                when (postWorkoutReviewState) {
                    null -> {
                        Text(
                            text = "ИИ оценит нагрузку, подскажет восстановление, питание и подберёт тренировку на завтра.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = {
                                onRequestPostWorkoutReview(actualMins, scaledCalories, feeling, note.ifBlank { null })
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_ai_review_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Получить AI-разбор")
                        }
                    }
                    is UiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            Text("Анализируем тренировку и восстановление...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = postWorkoutReviewState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = {
                                onRequestPostWorkoutReview(actualMins, scaledCalories, feeling, note.ifBlank { null })
                            }
                        ) {
                            Text("Повторить")
                        }
                    }
                    is UiState.Success -> {
                        val review = postWorkoutReviewState.data
                        Text(
                            text = review.headline,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = LavenderTertiary
                        )
                        Text(review.summary, style = MaterialTheme.typography.bodySmall)
                        if (review.recoveryTip.isNotBlank()) {
                            Text(
                                text = "Восстановление: ${review.recoveryTip}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (review.nutritionTip.isNotBlank()) {
                            Text(
                                text = "Питание: ${review.nutritionTip}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (review.tomorrowPlanTitle.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Завтра: ${review.tomorrowPlanTitle}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (review.tomorrowRationale.isNotBlank()) {
                                        Text(
                                            text = review.tomorrowRationale,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            if (!tomorrowScheduled) {
                                                val resolvedCategory = com.example.data.trainer.WorkoutCatalog.presets
                                                    .firstOrNull { it.id == review.tomorrowPlanId }
                                                    ?.category
                                                    ?: state.plan.category
                                                onScheduleTomorrow(
                                                    review.tomorrowPlanId,
                                                    review.tomorrowPlanTitle,
                                                    resolvedCategory
                                                )
                                                tomorrowScheduled = true
                                            }
                                        },
                                        enabled = !tomorrowScheduled,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("schedule_tomorrow_ai_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (tomorrowScheduled) Icons.Filled.Check else Icons.Filled.CalendarMonth,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (tomorrowScheduled) "Добавлено в календарь" else "Поставить на завтра в календарь")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { onSaveToDiary(actualMins, scaledCalories, feeling, note.ifBlank { null }) },
            colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("save_workout_to_diary_btn")
        ) {
            Icon(Icons.Filled.Check, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Сохранить в Дневник", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = onClose,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Выйти без записи")
        }
    }
}

@Composable
private fun CompletionStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatTimer(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
