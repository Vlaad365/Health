package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.trainer.ExerciseLibrary
import com.example.ui.theme.MintPrimary
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomWorkoutBuilderSheet(
    initialPlan: WorkoutPlan?,
    isEditingExisting: Boolean,
    onSave: (WorkoutPlan) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by rememberSaveable(initialPlan?.id, isEditingExisting) {
        mutableStateOf(initialPlan?.title.orEmpty())
    }
    var selectedCategory by rememberSaveable(initialPlan?.id, isEditingExisting) {
        mutableStateOf(initialPlan?.resolvedCategory()?.name ?: WorkoutCategory.HOME.name)
    }
    var selectedDifficulty by rememberSaveable(initialPlan?.id, isEditingExisting) {
        mutableStateOf(initialPlan?.resolvedDifficulty()?.name ?: WorkoutDifficulty.BEGINNER.name)
    }
    var equipment by rememberSaveable(initialPlan?.id, isEditingExisting) {
        mutableStateOf(initialPlan?.equipment.orEmpty().ifBlank { "Коврик, без инвентаря" })
    }
    var note by rememberSaveable(initialPlan?.id, isEditingExisting) {
        mutableStateOf(initialPlan?.aiRationale.orEmpty())
    }
    val exercises = remember(initialPlan?.id, isEditingExisting) {
        mutableStateListOf<WorkoutExercise>().apply {
            initialPlan?.exercises?.let { addAll(it) }
        }
    }

    var showLibraryPicker by remember { mutableStateOf(false) }
    var showCustomExerciseDialog by remember { mutableStateOf(false) }
    var editingExerciseIndex by remember { mutableStateOf<Int?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val estimatedDurationMins = remember(exercises.toList()) {
        val totalSec = exercises.sumOf { (it.durationSeconds + it.restSeconds) * it.sets.coerceAtLeast(1L) }
        (totalSec / 60.0).roundToLong().coerceIn(5L, 180L)
    }
    val estimatedCalories = remember(estimatedDurationMins, selectedCategory) {
        val perMin = when (WorkoutCategory.fromRaw(selectedCategory)) {
            WorkoutCategory.CARDIO, WorkoutCategory.KETTLEBELL -> 10
            WorkoutCategory.DANCE, WorkoutCategory.RUN_WALK -> 9
            WorkoutCategory.CALISTHENICS -> 8
            WorkoutCategory.GYM, WorkoutCategory.HOME, WorkoutCategory.SCULPT -> 7
            WorkoutCategory.BANDS, WorkoutCategory.WARMUP -> 6
            WorkoutCategory.YOGA_PILATES -> 4
            WorkoutCategory.STRETCH, WorkoutCategory.LFK -> 3
            WorkoutCategory.BREATH_ANTI -> 2
        }
        (estimatedDurationMins * perMin).coerceIn(20L, 2500L)
    }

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEditingExisting) "Редактировать тренировку" else "Своя тренировка",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Соберите комплекс из базы или добавьте свои упражнения",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Закрыть")
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(100)
                    errorMsg = null
                },
                label = { Text("Название тренировки") },
                placeholder = { Text("Например: Моя вечерняя спина и пресс") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_workout_title_input")
            )

            Text("Направление", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat.name,
                        onClick = { selectedCategory = cat.name },
                        label = { Text(cat.shortLabelRu) },
                        modifier = Modifier.testTag("builder_cat_${cat.name.lowercase()}")
                    )
                }
            }

            Text("Сложность", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkoutDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = selectedDifficulty == diff.name,
                        onClick = { selectedDifficulty = diff.name },
                        label = { Text(diff.labelRu, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            OutlinedTextField(
                value = equipment,
                onValueChange = { equipment = it.take(100) },
                label = { Text("Инвентарь") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(260) },
                label = { Text("Заметка или цель (необязательно)") },
                maxLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Exercises list header + summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Упражнения (${exercises.size}/20)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (exercises.isNotEmpty()) {
                    Text(
                        text = "~$estimatedDurationMins мин • ~$estimatedCalories ккал",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Add buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showLibraryPicker = true },
                    enabled = exercises.size < 20,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("builder_add_from_library_btn")
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Из базы (${ExerciseLibrary.all.size})", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { showCustomExerciseDialog = true },
                    enabled = exercises.size < 20,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("builder_add_custom_ex_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Своё", maxLines = 1)
                }
            }

            if (exercises.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Filled.FitnessCenter,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Добавьте от 1 до 20 упражнений из каталога с готовыми видео или введите свои вручную.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                exercises.forEachIndexed { idx, ex ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${idx + 1}.",
                                style = MaterialTheme.typography.labelLarge,
                                color = MintPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${ex.sets} × ${ex.reps} • ${ex.durationSeconds}с • отдых ${ex.restSeconds}с",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { editingExerciseIndex = idx },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = "Настроить", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx > 0) {
                                        val item = exercises.removeAt(idx)
                                        exercises.add(idx - 1, item)
                                    }
                                },
                                enabled = idx > 0,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Выше", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    if (idx < exercises.lastIndex) {
                                        val item = exercises.removeAt(idx)
                                        exercises.add(idx + 1, item)
                                    }
                                },
                                enabled = idx < exercises.lastIndex,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Ниже", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { exercises.removeAt(idx) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = "Удалить",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            errorMsg?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    when {
                        cleanTitle.isEmpty() -> errorMsg = "Введите название тренировки"
                        exercises.isEmpty() -> errorMsg = "Добавьте хотя бы одно упражнение"
                        else -> {
                            val planToSave = WorkoutPlan(
                                id = if (isEditingExisting) initialPlan?.id.orEmpty() else "",
                                userId = initialPlan?.userId.orEmpty(),
                                title = cleanTitle,
                                category = selectedCategory,
                                difficulty = selectedDifficulty,
                                durationMinutes = estimatedDurationMins,
                                estimatedCalories = estimatedCalories,
                                equipment = equipment.trim().ifEmpty { "Без инвентаря" },
                                aiRationale = note.trim().ifEmpty { null },
                                safetyNotes = initialPlan?.safetyNotes,
                                source = if (isEditingExisting && initialPlan?.source == "AI") "AI" else "CUSTOM",
                                exercises = exercises.toList(),
                                completedCount = if (isEditingExisting) initialPlan?.completedCount ?: 0L else 0L
                            )
                            onSave(planToSave)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_custom_workout_btn")
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isEditingExisting) "Сохранить изменения" else "Создать тренировку",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showLibraryPicker) {
        LibraryExercisePickerDialog(
            onPick = { ex ->
                if (exercises.size < 20) {
                    exercises.add(ex.copy(id = "${ex.id}_${System.currentTimeMillis()}_${exercises.size}"))
                    errorMsg = null
                }
                showLibraryPicker = false
            },
            onDismiss = { showLibraryPicker = false }
        )
    }

    if (showCustomExerciseDialog) {
        CustomExerciseEditDialog(
            initial = null,
            onConfirm = { newEx ->
                if (exercises.size < 20) {
                    exercises.add(newEx)
                    errorMsg = null
                }
                showCustomExerciseDialog = false
            },
            onDismiss = { showCustomExerciseDialog = false }
        )
    }

    editingExerciseIndex?.let { idx ->
        val current = exercises.getOrNull(idx)
        if (current != null) {
            CustomExerciseEditDialog(
                initial = current,
                onConfirm = { updated ->
                    exercises[idx] = updated
                    editingExerciseIndex = null
                },
                onDismiss = { editingExerciseIndex = null }
            )
        } else {
            editingExerciseIndex = null
        }
    }
}

@Composable
private fun LibraryExercisePickerDialog(
    onPick: (WorkoutExercise) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterCat by remember { mutableStateOf<WorkoutCategory?>(null) }
    val filtered = remember(query, filterCat) {
        val q = query.trim().lowercase()
        ExerciseLibrary.all.filter { item ->
            (filterCat == null || item.category == filterCat) &&
                (q.isEmpty() || item.exercise.name.lowercase().contains(q) ||
                    item.exercise.muscleGroup.lowercase().contains(q) ||
                    item.category.labelRu.lowercase().contains(q))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Добавить из базы") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Поиск упражнения или мышц") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterCat == null,
                        onClick = { filterCat = null },
                        label = { Text("Все") }
                    )
                    WorkoutCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = filterCat == cat,
                            onClick = { filterCat = cat },
                            label = { Text(cat.shortLabelRu) }
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.exercise.id }) { item ->
                        Surface(
                            onClick = { onPick(item.exercise) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = item.exercise.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${item.category.shortLabelRu} • ${item.exercise.muscleGroup} • ${item.exercise.sets}×${item.exercise.reps}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        }
    )
}

@Composable
private fun CustomExerciseEditDialog(
    initial: WorkoutExercise?,
    onConfirm: (WorkoutExercise) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var muscle by remember { mutableStateOf(initial?.muscleGroup.orEmpty().ifBlank { "Всё тело" }) }
    var setsText by remember { mutableStateOf((initial?.sets ?: 3L).toString()) }
    var reps by remember { mutableStateOf(initial?.reps.orEmpty().ifBlank { "12" }) }
    var durText by remember { mutableStateOf((initial?.durationSeconds ?: 45L).toString()) }
    var restText by remember { mutableStateOf((initial?.restSeconds ?: 30L).toString()) }
    var cue by remember { mutableStateOf(initial?.breathingCue.orEmpty().ifBlank { "Ровное дыхание без задержки" }) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Своё упражнение" else "Параметры упражнения") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(80) },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = muscle,
                    onValueChange = { muscle = it.take(60) },
                    label = { Text("Группа мышц") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = setsText,
                        onValueChange = { setsText = it.filter(Char::isDigit).take(2) },
                        label = { Text("Подходы") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { reps = it.take(24) },
                        label = { Text("Повторы / время") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = durText,
                        onValueChange = { durText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Таймер (сек)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = restText,
                        onValueChange = { restText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Отдых (сек)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = cue,
                    onValueChange = { cue = it.take(120) },
                    label = { Text("Подсказка по дыханию") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        },
        confirmButton = {
            TextButton(
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val cleanName = name.trim()
                    val ex = (initial ?: WorkoutExercise(
                        id = "custom_ex_${System.currentTimeMillis()}"
                    )).copy(
                        name = cleanName,
                        muscleGroup = muscle.trim().ifBlank { "Всё тело" },
                        sets = (setsText.toLongOrNull() ?: 3L).coerceIn(1L, 12L),
                        reps = reps.trim().ifBlank { "12" },
                        durationSeconds = (durText.toLongOrNull() ?: 45L).coerceIn(10L, 1800L),
                        restSeconds = (restText.toLongOrNull() ?: 30L).coerceIn(5L, 300L),
                        youtubeSearchQuery = initial?.youtubeSearchQuery?.ifBlank { "$cleanName техника выполнения" }
                            ?: "$cleanName техника выполнения",
                        videoTitle = initial?.videoTitle?.ifBlank { cleanName } ?: cleanName,
                        breathingCue = cue.trim().ifBlank { "Ровное дыхание без задержки" }
                    )
                    onConfirm(ex)
                }
            ) {
                Text("Сохранить")
            }
        }
    )
}
