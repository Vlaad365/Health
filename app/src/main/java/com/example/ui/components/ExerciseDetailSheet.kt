package com.example.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExerciseAiBreakdown
import com.example.data.model.WorkoutExercise
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.OnMintContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailSheet(
    exercise: WorkoutExercise,
    categoryLabel: String,
    breakdownState: UiState<ExerciseAiBreakdown>?,
    onRequestAiBreakdown: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = categoryLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MintPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = exercise.muscleGroup,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_exercise_detail_btn")
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть")
                }
            }

            // Embedded YouTube player + safe external links
            YouTubeVideoPlayer(
                videoId = exercise.youtubeVideoId,
                videoTitle = exercise.videoTitle.ifBlank { exercise.name },
                searchQuery = exercise.youtubeSearchQuery.ifBlank { "${exercise.name} техника выполнения" }
            )

            // Format pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExerciseStatBadge(Icons.Filled.Repeat, "${exercise.sets} × ${exercise.reps}", Modifier.weight(1f))
                ExerciseStatBadge(Icons.Filled.Timer, "Подход ${exercise.durationSeconds}с", Modifier.weight(1f))
                ExerciseStatBadge(Icons.Filled.FitnessCenter, "Отдых ${exercise.restSeconds}с", Modifier.weight(1f))
            }

            // Built-in step-by-step technique
            if (exercise.instructions.isNotEmpty()) {
                InfoBlockCard(
                    title = "Пошаговая техника",
                    icon = Icons.Filled.CheckCircle,
                    containerColor = MaterialTheme.colorScheme.surface,
                    accentColor = MintPrimary
                ) {
                    exercise.instructions.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Breathing cue
            if (exercise.breathingCue.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LavenderContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Air, contentDescription = null, tint = LavenderTertiary)
                        Column {
                            Text("Дыхание", style = MaterialTheme.typography.labelMedium, color = LavenderTertiary, fontWeight = FontWeight.SemiBold)
                            Text(exercise.breathingCue, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Mistakes & modifications
            if (exercise.commonMistakes.isNotEmpty()) {
                InfoBlockCard(
                    title = "Частые ошибки",
                    icon = Icons.Filled.WarningAmber,
                    containerColor = CoralContainer.copy(alpha = 0.45f),
                    accentColor = CoralSecondary
                ) {
                    exercise.commonMistakes.forEach { mistake ->
                        Text("• $mistake", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            if (exercise.easierOption.isNotBlank() || exercise.harderOption.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (exercise.easierOption.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MintContainer.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Проще", style = MaterialTheme.typography.labelMedium, color = OnMintContainer, fontWeight = FontWeight.Bold)
                                Text(exercise.easierOption, style = MaterialTheme.typography.bodySmall, color = OnMintContainer)
                            }
                        }
                    }
                    if (exercise.harderOption.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Сложнее", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(exercise.harderOption, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (exercise.safetyNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AmberContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = OnAmberContainer)
                        Text(
                            text = exercise.safetyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnAmberContainer
                        )
                    }
                }
            }

            // Deep personalized AI breakdown
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { onRequestAiBreakdown(breakdownState is UiState.Success) },
                enabled = breakdownState !is UiState.Loading,
                colors = ButtonDefaults.buttonColors(containerColor = LavenderTertiary, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_ai_breakdown_btn")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (breakdownState) {
                        is UiState.Loading -> "Gemini анализирует технику..."
                        is UiState.Success -> "Обновить AI-разбор под показатели"
                        else -> "Глубокий разбор от ИИ под мои показатели"
                    }
                )
            }

            when (breakdownState) {
                is UiState.Loading -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = LavenderContainer.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = LavenderTertiary)
                            Text("Готовим персональный разбор биомеханики и безопасности...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                is UiState.Error -> {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.errorContainer
                    ) {
                        Text(
                            text = breakdownState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                is UiState.Success -> {
                    val b = breakdownState.data
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = LavenderContainer.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = LavenderTertiary)
                                Text(
                                    text = "Персональный разбор Gemini",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (b.targetMuscles.isNotEmpty()) {
                                Text(
                                    text = "Целевые мышцы: ${b.targetMuscles.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (b.setupSteps.isNotEmpty()) {
                                Text("Исходное положение", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                b.setupSteps.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            if (b.executionSteps.isNotEmpty()) {
                                Text("Биомеханика движения", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                b.executionSteps.forEachIndexed { idx, s -> Text("${idx + 1}. $s", style = MaterialTheme.typography.bodySmall) }
                            }
                            Text("Дыхание и темп: ${b.breathing}", style = MaterialTheme.typography.bodySmall)
                            if (b.commonMistakes.isNotEmpty()) {
                                Text("Как избежать ошибок", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                b.commonMistakes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
                            }
                            Text("Упростить: ${b.easierVariant}", style = MaterialTheme.typography.bodySmall)
                            Text("Усложнить: ${b.harderVariant}", style = MaterialTheme.typography.bodySmall)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = AmberContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "Безопасность для вас: ${b.personalizedSafety}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnAmberContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                null -> Unit
            }
        }
    }
}

@Composable
private fun ExerciseStatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
private fun InfoBlockCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: androidx.compose.ui.graphics.Color,
    accentColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                }
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            content()
        }
    }
}
