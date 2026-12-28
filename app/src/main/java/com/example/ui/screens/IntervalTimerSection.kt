package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.VoiceCoachPrefsStore
import com.example.data.model.IntervalTimerMode
import com.example.ui.components.VoiceCoachSettingsSheet
import com.example.ui.components.WorkoutAudioCoach
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoDisplayMedium
import com.example.ui.theme.MonoTitleMedium
import com.example.ui.theme.OnAmberContainer
import com.example.ui.viewmodel.WorkoutTone
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

private enum class TimerStage(val labelRu: String) {
    IDLE("Готов"),
    PREP("Подготовка"),
    WORK("РАБОТА"),
    REST("ОТДЫХ"),
    FINISHED("Финиш!")
}

@Composable
fun IntervalTimerSection(
    onSaveSession: (mode: IntervalTimerMode, durationMinutes: Long, roundsCompleted: Int, calories: Long, note: String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioCoach = remember(context) { WorkoutAudioCoach(context) }
    val voiceSettings by VoiceCoachPrefsStore.settings.collectAsStateWithLifecycle()
    var showVoiceSettings by remember { mutableStateOf(false) }

    DisposableEffect(audioCoach) {
        onDispose { audioCoach.release() }
    }

    var mode by rememberSaveable { mutableStateOf(IntervalTimerMode.TABATA) }
    var workSeconds by rememberSaveable { mutableIntStateOf(20) }
    var restSeconds by rememberSaveable { mutableIntStateOf(10) }
    var totalRounds by rememberSaveable { mutableIntStateOf(8) }
    var amrapMinutes by rememberSaveable { mutableIntStateOf(12) }
    var soundEnabled by rememberSaveable { mutableStateOf(true) }

    LaunchedEffect(mode, voiceSettings.voice, voiceSettings.enabled, soundEnabled) {
        if (soundEnabled && voiceSettings.enabled) {
            audioCoach.prefetchPhrases(
                listOf(
                    "Приготовьтесь! 5 секунд",
                    "3",
                    "2",
                    "1",
                    "Работа! Раунд 1",
                    "Отдых $restSeconds секунд",
                    "Минута 1, старт!",
                    "Время вышло! Отличная работа!",
                    "Интервальная тренировка завершена!",
                    "EMOM завершён!"
                )
            )
        }
    }

    var stage by rememberSaveable { mutableStateOf(TimerStage.IDLE) }
    var isRunning by rememberSaveable { mutableStateOf(false) }
    var currentRound by rememberSaveable { mutableIntStateOf(1) }
    var remainingSec by rememberSaveable { mutableIntStateOf(20) }
    var phaseTotalSec by rememberSaveable { mutableIntStateOf(20) }
    var elapsedSec by rememberSaveable { mutableIntStateOf(0) }
    var amrapRoundsDone by rememberSaveable { mutableIntStateOf(0) }

    fun applyModePreset(newMode: IntervalTimerMode) {
        mode = newMode
        isRunning = false
        stage = TimerStage.IDLE
        currentRound = 1
        elapsedSec = 0
        amrapRoundsDone = 0
        when (newMode) {
            IntervalTimerMode.TABATA -> {
                workSeconds = 20; restSeconds = 10; totalRounds = 8; remainingSec = 20; phaseTotalSec = 20
            }
            IntervalTimerMode.EMOM -> {
                workSeconds = 60; restSeconds = 0; totalRounds = 10; remainingSec = 60; phaseTotalSec = 60
            }
            IntervalTimerMode.AMRAP -> {
                amrapMinutes = 12; remainingSec = 12 * 60; phaseTotalSec = 12 * 60
            }
            IntervalTimerMode.CUSTOM -> {
                workSeconds = 40; restSeconds = 20; totalRounds = 6; remainingSec = 40; phaseTotalSec = 40
            }
        }
    }

    fun cue(text: String, tone: WorkoutTone) {
        if (soundEnabled) {
            audioCoach.playTone(tone)
            if (voiceSettings.enabled) {
                audioCoach.speak(text)
            }
        }
    }

    fun advancePhase() {
        when (mode) {
            IntervalTimerMode.AMRAP -> {
                if (stage == TimerStage.PREP) {
                    stage = TimerStage.WORK
                    val s = amrapMinutes * 60
                    remainingSec = s
                    phaseTotalSec = s
                    cue("Начинаем AMRAP $amrapMinutes минут!", WorkoutTone.PHASE_START)
                } else {
                    stage = TimerStage.FINISHED
                    isRunning = false
                    cue("Время вышло! Отличная работа!", WorkoutTone.WORKOUT_DONE)
                }
            }
            IntervalTimerMode.EMOM -> {
                if (stage == TimerStage.PREP) {
                    stage = TimerStage.WORK
                    currentRound = 1
                    remainingSec = 60
                    phaseTotalSec = 60
                    cue("Минута 1, старт!", WorkoutTone.PHASE_START)
                } else if (currentRound < totalRounds) {
                    currentRound += 1
                    remainingSec = 60
                    phaseTotalSec = 60
                    cue("Минута $currentRound!", WorkoutTone.PHASE_START)
                } else {
                    stage = TimerStage.FINISHED
                    isRunning = false
                    cue("EMOM завершён!", WorkoutTone.WORKOUT_DONE)
                }
            }
            IntervalTimerMode.TABATA, IntervalTimerMode.CUSTOM -> {
                when (stage) {
                    TimerStage.PREP -> {
                        stage = TimerStage.WORK
                        currentRound = 1
                        remainingSec = workSeconds
                        phaseTotalSec = workSeconds
                        cue("Работа! Раунд 1", WorkoutTone.PHASE_START)
                    }
                    TimerStage.WORK -> {
                        if (restSeconds > 0 && currentRound < totalRounds) {
                            stage = TimerStage.REST
                            remainingSec = restSeconds
                            phaseTotalSec = restSeconds
                            cue("Отдых $restSeconds секунд", WorkoutTone.REST_START)
                        } else if (currentRound < totalRounds) {
                            currentRound += 1
                            remainingSec = workSeconds
                            phaseTotalSec = workSeconds
                            cue("Раунд $currentRound!", WorkoutTone.PHASE_START)
                        } else {
                            stage = TimerStage.FINISHED
                            isRunning = false
                            cue("Интервальная тренировка завершена!", WorkoutTone.WORKOUT_DONE)
                        }
                    }
                    TimerStage.REST -> {
                        currentRound += 1
                        stage = TimerStage.WORK
                        remainingSec = workSeconds
                        phaseTotalSec = workSeconds
                        cue("Раунд $currentRound, работа!", WorkoutTone.PHASE_START)
                    }
                    else -> Unit
                }
            }
        }
    }

    LaunchedEffect(isRunning, stage) {
        if (!isRunning || stage == TimerStage.FINISHED || stage == TimerStage.IDLE) return@LaunchedEffect
        while (isRunning && stage != TimerStage.FINISHED && stage != TimerStage.IDLE) {
            delay(1000L)
            if (remainingSec > 1) {
                remainingSec -= 1
                if (stage == TimerStage.WORK || stage == TimerStage.REST) {
                    elapsedSec += 1
                }
                if (remainingSec in 1..3 && soundEnabled) {
                    audioCoach.playTone(WorkoutTone.COUNTDOWN_TICK)
                    if (voiceSettings.enabled) {
                        audioCoach.speak("$remainingSec")
                    }
                }
            } else {
                if (stage == TimerStage.WORK || stage == TimerStage.REST) {
                    elapsedSec += 1
                }
                advancePhase()
            }
        }
    }

    val stageColor by animateColorAsState(
        targetValue = when (stage) {
            TimerStage.WORK -> CoralSecondary
            TimerStage.REST -> MintPrimary
            TimerStage.PREP -> AmberMedication
            TimerStage.FINISHED -> LavenderTertiary
            TimerStage.IDLE -> MintPrimary
        },
        label = "timerStageColor"
    )
    val fraction by animateFloatAsState(
        targetValue = (remainingSec.toFloat() / phaseTotalSec.coerceAtLeast(1)).coerceIn(0f, 1f),
        label = "timerRingProgress"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Mode Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IntervalTimerMode.entries.forEach { m ->
                FilterChip(
                    selected = mode == m,
                    onClick = { applyModePreset(m) },
                    label = { Text(m.labelRu) },
                    modifier = Modifier.testTag("timer_mode_${m.name.lowercase()}")
                )
            }
        }

        // Main Timer Face
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(mode.labelRu, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(mode.subtitleRu, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showVoiceSettings = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("timer_voice_settings_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Tune,
                                contentDescription = "Настройки голоса таймера",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { soundEnabled = !soundEnabled },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                contentDescription = if (soundEnabled) "Выключить звук и голос" else "Включить звук и голос",
                                tint = if (soundEnabled) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                    val trackColor = MaterialTheme.colorScheme.surfaceVariant
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .drawWithCache {
                                val ringStroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                onDrawBehind {
                                    drawArc(
                                        color = trackColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = ringStroke
                                    )
                                    drawArc(
                                        color = stageColor,
                                        startAngle = -90f,
                                        sweepAngle = 360f * fraction,
                                        useCenter = false,
                                        style = ringStroke
                                    )
                                }
                            }
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stage.labelRu,
                            style = MaterialTheme.typography.labelLarge,
                            color = stageColor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "%02d:%02d".format(remainingSec / 60, remainingSec % 60),
                            style = MonoDisplayMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (mode == IntervalTimerMode.AMRAP) "Раундов: $amrapRoundsDone"
                            else "Раунд $currentRound / $totalRounds",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (mode == IntervalTimerMode.AMRAP && stage == TimerStage.WORK) {
                    FilledTonalButton(
                        onClick = { amrapRoundsDone += 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("amrap_add_round_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Засчитать раунд (+1)", fontWeight = FontWeight.Bold)
                    }
                }

                // Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { applyModePreset(mode) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Сброс")
                    }
                    Button(
                        onClick = {
                            if (stage == TimerStage.IDLE || stage == TimerStage.FINISHED) {
                                elapsedSec = 0
                                currentRound = 1
                                amrapRoundsDone = 0
                                stage = TimerStage.PREP
                                remainingSec = 5
                                phaseTotalSec = 5
                                isRunning = true
                                cue("Приготовьтесь! 5 секунд", WorkoutTone.COUNTDOWN_TICK)
                            } else {
                                isRunning = !isRunning
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = stageColor,
                            contentColor = if (stageColor == AmberMedication) OnAmberContainer else Color.White
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .weight(1.8f)
                            .height(52.dp)
                            .testTag("timer_start_pause_btn")
                    ) {
                        Icon(if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                isRunning -> "Пауза"
                                stage == TimerStage.IDLE -> "Старт"
                                stage == TimerStage.FINISHED -> "Ещё раз"
                                else -> "Продолжить"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = { if (stage != TimerStage.IDLE && stage != TimerStage.FINISHED) advancePhase() },
                        enabled = stage != TimerStage.IDLE && stage != TimerStage.FINISHED,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(0.8f)
                    ) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Далее")
                    }
                }

                if (elapsedSec >= 10 || stage == TimerStage.FINISHED) {
                    val mins = (elapsedSec / 60f).roundToLong().coerceAtLeast(1L)
                    val rounds = if (mode == IntervalTimerMode.AMRAP) amrapRoundsDone.coerceAtLeast(1) else currentRound
                    val estKcal = (mins * 10L).coerceIn(15L, 800L)
                    Button(
                        onClick = {
                            onSaveSession(mode, mins, rounds, estKcal, "Таймер ${mode.labelRu}")
                            applyModePreset(mode)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timer_save_session_btn")
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Сохранить в Дневник ($mins мин • ~$estKcal ккал)")
                    }
                }
            }
        }

        // Settings Card (only when idle)
        if (stage == TimerStage.IDLE) {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Timer, contentDescription = null, tint = LavenderTertiary)
                        Text("Настройки интервалов", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    when (mode) {
                        IntervalTimerMode.AMRAP -> {
                            TimerStepperRow("Длительность (мин)", amrapMinutes, 3, 45, 1) {
                                amrapMinutes = it
                                remainingSec = it * 60
                                phaseTotalSec = it * 60
                            }
                        }
                        IntervalTimerMode.EMOM -> {
                            TimerStepperRow("Всего минут / раундов", totalRounds, 3, 40, 1) {
                                totalRounds = it
                            }
                        }
                        IntervalTimerMode.TABATA, IntervalTimerMode.CUSTOM -> {
                            TimerStepperRow("Работа (сек)", workSeconds, 10, 180, 5) {
                                workSeconds = it
                                remainingSec = it
                                phaseTotalSec = it
                            }
                            TimerStepperRow("Отдых (сек)", restSeconds, 0, 120, 5) {
                                restSeconds = it
                            }
                            TimerStepperRow("Раундов", totalRounds, 1, 24, 1) {
                                totalRounds = it
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val estSec = when (mode) {
                            IntervalTimerMode.AMRAP -> amrapMinutes * 60
                            IntervalTimerMode.EMOM -> totalRounds * 60
                            else -> totalRounds * (workSeconds + restSeconds)
                        }
                        Text(
                            text = "Общая длительность: ${estSec / 60} мин ${estSec % 60} сек",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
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
private fun TimerStepperRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    onChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            IconButton(
                onClick = { onChange((value - step).coerceIn(min, max)) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Remove, contentDescription = "Уменьшить")
            }
            Text(
                text = "$value",
                style = MonoTitleMedium,
                color = MintPrimary
            )
            IconButton(
                onClick = { onChange((value + step).coerceIn(min, max)) },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Увеличить")
            }
        }
    }
}
