package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.TrainerCourse
import com.example.data.model.TrainerUserState
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.trainer.CatalogExercise
import com.example.data.trainer.WorkoutCatalog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.OnAmberContainer

private val CardShape22 = RoundedCornerShape(22.dp)
private val CardShape18 = RoundedCornerShape(18.dp)
private val IconBoxShape14 = RoundedCornerShape(14.dp)
private val IconBoxShape12 = RoundedCornerShape(12.dp)
private val RowShape12 = RoundedCornerShape(12.dp)
private val PillShape8 = RoundedCornerShape(8.dp)
private val ButtonShape16 = RoundedCornerShape(16.dp)
private val ButtonShape14 = RoundedCornerShape(14.dp)
private val ProgressShape3 = RoundedCornerShape(3.dp)

@Composable
fun WorkoutPlanCard(
    plan: WorkoutPlan,
    isFavorite: Boolean,
    completedCount: Long,
    onToggleFavorite: () -> Unit,
    onStart: () -> Unit,
    onInspectExercise: (WorkoutExercise) -> Unit,
    onDuplicate: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val category = remember(plan.category) { plan.resolvedCategory() }
    val difficulty = remember(plan.difficulty) { plan.resolvedDifficulty() }
    val accent = category.accentColor()
    val container = category.containerColor()
    var expanded by remember(plan.id) { mutableStateOf(false) }
    var menuOpen by remember(plan.id) { mutableStateOf(false) }

    val badgeText = remember(plan.source, category) {
        when {
            plan.isAiGenerated() -> "AI • ${category.shortLabelRu}"
            plan.isCustom() -> "Моя • ${category.shortLabelRu}"
            else -> category.shortLabelRu
        }
    }

    Card(
        shape = CardShape22,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workout_plan_card_${plan.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(IconBoxShape14)
                        .background(container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.iconVector(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(container, PillShape8)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                        Text(
                            text = difficulty.labelRu,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = plan.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = plan.equipment,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("fav_btn_${plan.id}")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isFavorite) "Убрать из избранного" else "В избранное",
                        tint = if (isFavorite) CoralSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "Действия",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (menuOpen) {
                        DropdownMenu(expanded = true, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Дублировать в Мои") },
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    onDuplicate()
                                }
                            )
                            if (onEdit != null) {
                                DropdownMenuItem(
                                    text = { Text("Редактировать") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                    onClick = {
                                        menuOpen = false
                                        onEdit()
                                    }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("Удалить") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        menuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Metrics strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PlanMetricChip(Icons.Filled.Schedule, "${plan.durationMinutes} мин")
                PlanMetricChip(Icons.Filled.LocalFireDepartment, "~${plan.estimatedCalories} ккал")
                PlanMetricChip(Icons.Filled.OndemandVideo, "${plan.exercises.size} упр.")
                if (completedCount > 0) {
                    PlanMetricChip(Icons.Filled.CheckCircle, "×$completedCount")
                }
            }

            if (!plan.aiRationale.isNullOrBlank()) {
                Text(
                    text = plan.aiRationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) 8 else 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!plan.safetyNotes.isNullOrBlank()) {
                Text(
                    text = plan.safetyNotes,
                    style = MaterialTheme.typography.labelSmall,
                    color = OnAmberContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AmberContainer.copy(alpha = 0.6f), RowShape12)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Collapsible exercise list (shows 3 by default when long)
            val previewLimit = 3
            val visibleExercises = remember(plan.exercises, expanded) {
                if (expanded || plan.exercises.size <= previewLimit) {
                    plan.exercises
                } else {
                    plan.exercises.take(previewLimit)
                }
            }
            val rowBgColor = MaterialTheme.colorScheme.surfaceContainer

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                visibleExercises.forEach { ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RowShape12)
                            .background(rowBgColor)
                            .clickable { onInspectExercise(ex) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("exercise_preview_${ex.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.OndemandVideo,
                            contentDescription = "Видео-инструкция",
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${ex.sets} × ${ex.reps} • отдых ${ex.restSeconds}с",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Видео",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (plan.exercises.size > previewLimit) {
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (expanded) "Свернуть список"
                        else "Показать все ${plan.exercises.size} упр."
                    )
                }
            }

            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = if (accent == AmberMedication) OnAmberContainer else Color.White
                ),
                shape = ButtonShape16,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_workout_btn_${plan.id}")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Начать с таймером и голосом", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

fun LazyListScope.exerciseEncyclopediaItems(
    exercises: List<CatalogExercise>,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit
) {
    if (exercises.isEmpty()) {
        item(key = "trainer_exercises_empty") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Упражнения по вашему фильтру не найдены. Попробуйте сбросить поиск.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
        return
    }

    item(key = "trainer_exercises_header") {
        Text(
            text = "Энциклопедия упражнений (${exercises.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }

    items(
        items = exercises,
        key = { "ex_${it.exercise.id}" },
        contentType = { "exercise_card" }
    ) { item ->
        val ex = item.exercise
        val accent = item.category.accentColor()
        val container = item.category.containerColor()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape18)
                .background(MaterialTheme.colorScheme.surface)
                .clickable { onInspectExercise(ex, item.category) }
                .padding(14.dp)
                .testTag("encyclopedia_ex_${ex.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(container, IconBoxShape12),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.category.iconVector(),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = ex.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.category.shortLabelRu} • ${ex.muscleGroup}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${ex.sets} × ${ex.reps} • ${ex.durationSeconds}с • отдых ${ex.restSeconds}с",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            Icon(
                imageVector = Icons.Filled.OndemandVideo,
                contentDescription = "Открыть видео и разбор",
                tint = accent,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

fun LazyListScope.trainerCoursesItems(
    courses: List<TrainerCourse>,
    completedCourseDayKeys: Set<String>,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onToggleCourseDay: (courseId: String, dayNumber: Int) -> Unit
) {
    item(key = "trainer_courses_header") {
        Text(
            text = "Курсы и челленджи (${courses.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }

    items(
        items = courses,
        key = { "course_${it.id}" },
        contentType = { "course_card" }
    ) { course ->
        TrainerCourseCard(
            course = course,
            completedKeys = completedCourseDayKeys,
            onStartWorkout = onStartWorkout,
            onToggleCourseDay = onToggleCourseDay
        )
    }
}

@Composable
private fun TrainerCourseCard(
    course: TrainerCourse,
    completedKeys: Set<String>,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onToggleCourseDay: (courseId: String, dayNumber: Int) -> Unit
) {
        val accent = course.category.accentColor()
        val container = course.category.containerColor()
        val doneCount = remember(course, completedKeys) {
            course.days.count { "${course.id}:${it.dayNumber}" in completedKeys }
        }
        val progress = (doneCount.toFloat() / course.totalDays.coerceAtLeast(1)).coerceIn(0f, 1f)
        var expanded by remember(course.id) { mutableStateOf(false) }

        Card(
            shape = CardShape22,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("course_card_${course.id}")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(container, IconBoxShape14),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = course.category.iconVector(),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${course.totalDays} дней • ${course.difficulty.labelRu}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = course.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = course.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Прогресс", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$doneCount / ${course.totalDays}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = accent,
                        trackColor = accent.copy(alpha = 0.16f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(ProgressShape3)
                    )
                }

                val nextDay = remember(course, completedKeys) {
                    course.days.firstOrNull { "${course.id}:${it.dayNumber}" !in completedKeys }
                        ?: course.days.firstOrNull()
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (nextDay != null) {
                        Button(
                            onClick = {
                                WorkoutCatalog.findPresetById(nextDay.planId)?.let(onStartWorkout)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == AmberMedication) OnAmberContainer else Color.White
                            ),
                            shape = ButtonShape14,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("День ${nextDay.dayNumber}", fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(
                        onClick = { expanded = !expanded },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (expanded) "Скрыть дни" else "Все дни")
                    }
                }

                if (expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val defaultRowBg = MaterialTheme.colorScheme.surfaceContainer
                        course.days.forEach { day ->
                            val isDone = "${course.id}:${day.dayNumber}" in completedKeys
                            val plan = WorkoutCatalog.findPresetById(day.planId)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (isDone) container.copy(alpha = 0.45f) else defaultRowBg, RowShape12)
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                    IconButton(
                                        onClick = { onToggleCourseDay(course.id, day.dayNumber) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(
                                            imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                            contentDescription = if (isDone) "Снять отметку" else "Отметить выполненным",
                                            tint = if (isDone) MintPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable(enabled = plan != null) {
                                                if (plan != null) onStartWorkout(plan)
                                            }
                                    ) {
                                        Text(
                                            text = day.title,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${day.focusLabel}" + (plan?.let { " • ${it.durationMinutes} мин" } ?: ""),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (plan != null) {
                                        IconButton(
                                            onClick = { onStartWorkout(plan) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .background(accent.copy(alpha = 0.14f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.PlayArrow,
                                                    contentDescription = "Начать день",
                                                    tint = accent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        }
}

@Composable
private fun PlanMetricChip(icon: ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}
