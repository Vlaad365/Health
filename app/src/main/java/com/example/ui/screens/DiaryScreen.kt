package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.model.DurationFilter
import com.example.data.model.IntervalTimerMode
import com.example.data.model.MuscleZone
import com.example.data.model.ScheduledWorkoutSlot
import com.example.data.model.TrainerTabSection
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.trainer.ProgressPeriod
import com.example.data.trainer.WorkoutCatalog
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.DateSelectorStrip
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.MacroProgressPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeeklyBarChart
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoHeadlineSmall
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiaryScreen(
    data: HealthDashboardData,
    activeTrainerSection: TrainerTabSection,
    selectedTrainerCategory: WorkoutCategory?,
    trainerSearchQuery: String,
    trainerDurationFilter: DurationFilter,
    trainerDifficultyFilter: WorkoutDifficulty?,
    trainerFavoritesOnly: Boolean,
    onSelectTrainerSection: (TrainerTabSection) -> Unit,
    onSelectTrainerCategory: (WorkoutCategory?) -> Unit,
    onTrainerSearchChange: (String) -> Unit,
    onSelectTrainerDurationFilter: (DurationFilter) -> Unit,
    onSelectTrainerDifficultyFilter: (WorkoutDifficulty?) -> Unit,
    onToggleTrainerFavoritesOnly: () -> Unit,
    onResetTrainerFilters: () -> Unit,
    onOpenTrainerGenerator: () -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onEditWorkoutPlan: (WorkoutPlan) -> Unit,
    onDuplicateWorkoutPlan: (WorkoutPlan) -> Unit,
    onToggleFavoritePlan: (String) -> Unit,
    onToggleCourseDay: (courseId: String, dayNumber: Int) -> Unit,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit,
    onAddScheduledSlot: (ScheduledWorkoutSlot) -> Unit,
    onRemoveScheduledSlot: (String) -> Unit,
    onSaveReminders: (enabled: Boolean, hour: Long, minute: Long, days: List<Long>) -> Unit,
    onSaveIntervalTimerSession: (mode: IntervalTimerMode, durationMinutes: Long, roundsCompleted: Int, calories: Long, note: String?) -> Unit,
    openTrainerSignal: Int = 0,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onQuickAddWater: (Long) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onDeleteEntry: (collection: String, docId: String) -> Unit,
    mealsListState: LazyListState = rememberLazyListState(),
    waterListState: LazyListState = rememberLazyListState(),
    sleepListState: LazyListState = rememberLazyListState(),
    activityLogListState: LazyListState = rememberLazyListState(),
    trainerListState: LazyListState = rememberLazyListState(),
    trainerSectionsRowState: LazyListState = rememberLazyListState(),
    trainerCategoriesRowState: LazyListState = rememberLazyListState(),
    trainerExtraFiltersRowState: LazyListState = rememberLazyListState(),
    calendarDaysRowState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var activitySubMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Журнал, 1 = AI-Тренер
    LaunchedEffect(openTrainerSignal) {
        if (openTrainerSignal > 0) {
            selectedSubTab = 3
            activitySubMode = 1
        }
    }

    var selectedCalendarDayOffset by rememberSaveable { mutableIntStateOf(0) }
    var pendingAddSlot by remember { mutableStateOf<Pair<String, Long>?>(null) }
    var progressPeriodName by rememberSaveable { mutableStateOf(ProgressPeriod.WEEK.name) }
    val progressPeriod = remember(progressPeriodName) {
        ProgressPeriod.entries.firstOrNull { it.name == progressPeriodName } ?: ProgressPeriod.WEEK
    }
    var progressBodySide by rememberSaveable { mutableIntStateOf(0) }
    var progressSelectedZoneName by rememberSaveable { mutableStateOf(MuscleZone.CORE.name) }
    val progressSelectedZone = remember(progressSelectedZoneName) {
        MuscleZone.entries.firstOrNull { it.name == progressSelectedZoneName } ?: MuscleZone.CORE
    }

    val currentListState = when {
        selectedSubTab == 0 -> mealsListState
        selectedSubTab == 1 -> waterListState
        selectedSubTab == 2 -> sleepListState
        activitySubMode == 1 -> trainerListState
        else -> activityLogListState
    }

    val favoriteSet = remember(data.trainerState.favoritePlanIds) {
        data.trainerState.favoritePlanIds.toSet()
    }
    val completedCourseKeys = remember(data.trainerState.completedCourseDayKeys) {
        data.trainerState.completedCourseDayKeys.toSet()
    }
    val normalizedQuery = remember(trainerSearchQuery) { trainerSearchQuery.trim().lowercase() }
    val hasActiveFilter = selectedTrainerCategory != null || normalizedQuery.isNotEmpty() ||
        trainerDurationFilter != DurationFilter.ALL || trainerDifficultyFilter != null || trainerFavoritesOnly

    val trainerCatalog = remember(
        selectedSubTab,
        activitySubMode,
        activeTrainerSection,
        data.workoutPlans,
        favoriteSet,
        completedCourseKeys,
        selectedTrainerCategory,
        normalizedQuery,
        trainerDurationFilter,
        trainerDifficultyFilter,
        trainerFavoritesOnly,
        hasActiveFilter
    ) {
        if (selectedSubTab != 3 || activitySubMode != 1) {
            TrainerCatalogSnapshot(
                favoriteSet = favoriteSet,
                completedCourseKeys = completedCourseKeys,
                hasActiveFilter = hasActiveFilter
            )
        } else {
            val q = normalizedQuery
            val presets = if (activeTrainerSection == TrainerTabSection.PROGRAMS) {
                WorkoutCatalog.presets.filter { plan ->
                    (selectedTrainerCategory == null || plan.resolvedCategory() == selectedTrainerCategory) &&
                        (trainerDifficultyFilter == null || plan.resolvedDifficulty() == trainerDifficultyFilter) &&
                        trainerDurationFilter.matches(plan.durationMinutes) &&
                        (!trainerFavoritesOnly || plan.id in favoriteSet) &&
                        (q.isEmpty() || plan.title.lowercase().contains(q) ||
                            plan.equipment.lowercase().contains(q) ||
                            plan.resolvedCategory().labelRu.lowercase().contains(q) ||
                            plan.exercises.any { it.name.lowercase().contains(q) })
                }
            } else emptyList()

            val exercises = if (activeTrainerSection == TrainerTabSection.EXERCISES) {
                com.example.data.trainer.ExerciseLibrary.all.filter { item ->
                    (selectedTrainerCategory == null || item.category == selectedTrainerCategory) &&
                        (q.isEmpty() || item.exercise.name.lowercase().contains(q) ||
                            item.exercise.muscleGroup.lowercase().contains(q) ||
                            item.category.labelRu.lowercase().contains(q))
                }
            } else emptyList()

            val courses = if (activeTrainerSection == TrainerTabSection.COURSES) {
                WorkoutCatalog.courses.filter { course ->
                    (selectedTrainerCategory == null || course.category == selectedTrainerCategory) &&
                        (trainerDifficultyFilter == null || course.difficulty == trainerDifficultyFilter) &&
                        (q.isEmpty() || course.title.lowercase().contains(q) ||
                            course.subtitle.lowercase().contains(q) ||
                            course.description.lowercase().contains(q))
                }
            } else emptyList()

            val saved = if (activeTrainerSection == TrainerTabSection.MINE) {
                data.workoutPlans.filter { plan ->
                    (selectedTrainerCategory == null || plan.resolvedCategory() == selectedTrainerCategory) &&
                        (trainerDifficultyFilter == null || plan.resolvedDifficulty() == trainerDifficultyFilter) &&
                        trainerDurationFilter.matches(plan.durationMinutes) &&
                        (!trainerFavoritesOnly || plan.id in favoriteSet) &&
                        (q.isEmpty() || plan.title.lowercase().contains(q) ||
                            plan.equipment.lowercase().contains(q) ||
                            plan.exercises.any { it.name.lowercase().contains(q) })
                }
            } else emptyList()

            val favPresets = if (activeTrainerSection == TrainerTabSection.MINE) {
                WorkoutCatalog.presets.filter { plan ->
                    plan.id in favoriteSet &&
                        (selectedTrainerCategory == null || plan.resolvedCategory() == selectedTrainerCategory) &&
                        (trainerDifficultyFilter == null || plan.resolvedDifficulty() == trainerDifficultyFilter) &&
                        trainerDurationFilter.matches(plan.durationMinutes) &&
                        (q.isEmpty() || plan.title.lowercase().contains(q) ||
                            plan.equipment.lowercase().contains(q) ||
                            plan.resolvedCategory().labelRu.lowercase().contains(q) ||
                            plan.exercises.any { it.name.lowercase().contains(q) })
                }
            } else emptyList()

            TrainerCatalogSnapshot(
                favoriteSet = favoriteSet,
                completedCourseKeys = completedCourseKeys,
                filteredPresets = presets,
                filteredExercises = exercises,
                filteredCourses = courses,
                filteredSaved = saved,
                favPresets = favPresets,
                hasActiveFilter = hasActiveFilter
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.background,
            edgePadding = 16.dp
        ) {
            DIARY_SUB_TABS.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedSubTab == idx,
                    onClick = { selectedSubTab = idx },
                    text = { Text(title) },
                    modifier = Modifier.testTag("diary_tab_$idx")
                )
            }
        }

        LazyColumn(
            state = currentListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "date_selector_strip", contentType = "date_strip") {
                DateSelectorStrip(
                    selectedDateKey = data.selectedDateKey,
                    onPreviousDay = { onShiftDate(-1) },
                    onNextDay = { onShiftDate(1) },
                    onResetToday = onResetToday
                )
            }

            when (selectedSubTab) {
                0 -> {
                    // Питание
                    item(key = "diary_meals_summary", contentType = "summary_card") {
                        Card(
                            shape = DiaryCardShape24,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Калории за день", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${data.caloriesInToday} / ${data.profile.calorieGoal} ккал",
                                            style = MonoHeadlineSmall
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.MEAL) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SageNutrition,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("diary_add_meal_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Блюдо")
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    MacroProgressPill("Белки", data.proteinToday, MintPrimary, Modifier.weight(1f))
                                    MacroProgressPill("Жиры", data.fatToday, CoralSecondary, Modifier.weight(1f))
                                    MacroProgressPill("Углеводы", data.carbsToday, LavenderTertiary, Modifier.weight(1f))
                                }
                                WeeklyBarChart(
                                    points = data.calories7Days,
                                    goalValue = data.profile.calorieGoal.toFloat(),
                                    barColor = SageNutrition
                                )
                            }
                        }
                    }

                    item(key = "diary_meals_header", contentType = "section_header") { SectionHeader(title = "Приёмы пищи") }
                    if (data.mealLogsToday.isEmpty()) {
                        item(key = "diary_meals_empty", contentType = "empty_card") {
                            EmptyModuleCard(
                                icon = Icons.Filled.Restaurant,
                                title = "Нет записей о питании",
                                description = "Добавьте завтрак, обед, ужин или перекус для контроля БЖУ и калорий.",
                                accentColor = SageNutrition
                            )
                        }
                    } else {
                        items(
                            items = data.mealLogsToday,
                            key = { it.id },
                            contentType = { "meal_row" }
                        ) { meal ->
                            Surface(shape = DiaryRowShape, color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(SageContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(meal.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${meal.resolvedMealType().labelRu} • ${meal.calories} ккал (Б ${meal.proteinGrams} / Ж ${meal.fatGrams} / У ${meal.carbsGrams})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("mealLogs", meal.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Вода
                    item(key = "diary_water_summary", contentType = "summary_card") {
                        Card(
                            shape = DiaryCardShape24,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Водный баланс", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${data.totalWaterTodayMl} / ${data.profile.waterGoalMl} мл",
                                    style = MonoHeadlineSmall,
                                    color = MintPrimary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    WATER_PRESETS.forEach { ml ->
                                        OutlinedButton(
                                            onClick = { onQuickAddWater(ml) },
                                            shape = WaterPresetShape14,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                            modifier = Modifier.weight(1f).testTag("water_preset_$ml")
                                        ) {
                                            Text("+${ml}", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                WeeklyBarChart(
                                    points = data.water7Days,
                                    goalValue = data.profile.waterGoalMl.toFloat(),
                                    barColor = MintPrimary
                                )
                            }
                        }
                    }

                    item(key = "diary_water_header", contentType = "section_header") { SectionHeader(title = "История за день") }
                    if (data.waterLogsToday.isEmpty()) {
                        item(key = "diary_water_empty", contentType = "empty_card") {
                            EmptyModuleCard(
                                icon = Icons.Filled.WaterDrop,
                                title = "Вода ещё не записана",
                                description = "Используйте быстрые кнопки +200/+250/+350/+500 мл выше.",
                                accentColor = MintPrimary
                            )
                        }
                    } else {
                        items(
                            items = data.waterLogsToday,
                            key = { it.id },
                            contentType = { "water_row" }
                        ) { w ->
                            Surface(shape = DiaryRowShape, color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(38.dp).clip(CircleShape).background(MintContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${w.amountMl} мл", style = MaterialTheme.typography.titleSmall)
                                        Text("Время: ${w.timeLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("waterLogs", w.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Сон
                    item(key = "diary_sleep_summary", contentType = "summary_card") {
                        Card(
                            shape = DiaryCardShape24,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Сон за сутки", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (data.sleepMinutesToday > 0) DateUtils.formatMinutesAsHours(data.sleepMinutesToday) else "Нет записи",
                                            style = MonoHeadlineSmall,
                                            color = LavenderTertiary
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = LavenderTertiary,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("diary_add_sleep_btn")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Записать")
                                    }
                                }
                                WeeklyBarChart(
                                    points = data.sleep7Days,
                                    goalValue = data.profile.sleepGoalMinutes / 60f,
                                    barColor = LavenderTertiary
                                )
                            }
                        }
                    }

                    if (data.sleepLogsToday.isEmpty()) {
                        item(key = "diary_sleep_empty", contentType = "empty_card") {
                            EmptyModuleCard(
                                icon = Icons.Filled.Bedtime,
                                title = "Нет данных о сне за выбранный день",
                                description = "Зафиксируйте время отбоя и пробуждения, чтобы отслеживать восстановление.",
                                accentColor = LavenderTertiary
                            )
                        }
                    } else {
                        items(
                            items = data.sleepLogsToday,
                            key = { it.id },
                            contentType = { "sleep_row" }
                        ) { s ->
                            Surface(shape = DiaryRowShape, color = MaterialTheme.colorScheme.surface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(LavenderContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.Bedtime, contentDescription = null, tint = LavenderTertiary, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${DateUtils.formatMinutesAsHours(s.durationMinutes)} (${s.bedTime} – ${s.wakeTime})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Качество: ${s.quality}/5" + (s.note?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteEntry("sleepLogs", s.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Активность: Журнал | AI-Тренер
                    item(key = "activity_mode_switcher", contentType = "mode_switcher") {
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activity_mode_switcher")
                        ) {
                            ACTIVITY_SUB_MODES.forEachIndexed { idx, label ->
                                SegmentedButton(
                                    selected = activitySubMode == idx,
                                    onClick = { activitySubMode = idx },
                                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                                    icon = {
                                        if (idx == 1) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    },
                                    modifier = Modifier.testTag("activity_submode_$idx")
                                ) {
                                    Text(label, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (activitySubMode == 1) {
                        aiTrainerTabItems(
                            catalog = trainerCatalog,
                            savedPlans = data.workoutPlans,
                            trainerState = data.trainerState,
                            workoutSessions = data.workoutSessions,
                            effectiveStreak = data.effectiveStreak,
                            todayKey = data.selectedDateKey,
                            activeSection = activeTrainerSection,
                            selectedCategory = selectedTrainerCategory,
                            searchQuery = trainerSearchQuery,
                            durationFilter = trainerDurationFilter,
                            difficultyFilter = trainerDifficultyFilter,
                            favoritesOnly = trainerFavoritesOnly,
                            onSelectSection = onSelectTrainerSection,
                            onSelectCategory = onSelectTrainerCategory,
                            onSearchQueryChange = onTrainerSearchChange,
                            onSelectDurationFilter = onSelectTrainerDurationFilter,
                            onSelectDifficultyFilter = onSelectTrainerDifficultyFilter,
                            onToggleFavoritesOnly = onToggleTrainerFavoritesOnly,
                            onResetFilters = onResetTrainerFilters,
                            onOpenGenerator = onOpenTrainerGenerator,
                            onOpenCustomBuilder = onOpenCustomBuilder,
                            onEditPlan = onEditWorkoutPlan,
                            onDuplicatePlan = onDuplicateWorkoutPlan,
                            onToggleFavoritePlan = onToggleFavoritePlan,
                            onToggleCourseDay = onToggleCourseDay,
                            onStartWorkout = onStartWorkout,
                            onInspectExercise = onInspectExercise,
                            onDeletePlan = { planId -> onDeleteEntry("workoutPlans", planId) },
                            onAddScheduledSlot = onAddScheduledSlot,
                            onRemoveScheduledSlot = onRemoveScheduledSlot,
                            onSaveReminders = onSaveReminders,
                            onSaveIntervalTimerSession = onSaveIntervalTimerSession,
                            trainerSectionsRowState = trainerSectionsRowState,
                            trainerCategoriesRowState = trainerCategoriesRowState,
                            trainerExtraFiltersRowState = trainerExtraFiltersRowState,
                            calendarDaysRowState = calendarDaysRowState,
                            selectedCalendarDayOffset = selectedCalendarDayOffset,
                            onSelectCalendarDayOffset = { selectedCalendarDayOffset = it },
                            onOpenAddCalendarSlot = { dateKey, dow -> pendingAddSlot = dateKey to dow },
                            progressPeriod = progressPeriod,
                            onSelectProgressPeriod = { progressPeriodName = it.name },
                            progressBodySide = progressBodySide,
                            onSelectProgressBodySide = { progressBodySide = it },
                            progressSelectedZone = progressSelectedZone,
                            onSelectProgressZone = { progressSelectedZoneName = it.name }
                        )
                    } else {
                        item(key = "diary_activity_summary", contentType = "summary_card") {
                            Card(
                                shape = DiaryCardShape24,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Шаги и тренировки", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                text = "${data.totalStepsToday} шагов",
                                                style = MonoHeadlineSmall,
                                                color = MintPrimary
                                            )
                                            Text(
                                                text = "Тренировки: ${data.workoutMinutesToday} мин • ${data.caloriesBurnedToday} ккал",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { onOpenSheet(QuickSheetTarget.ACTIVITY) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MintPrimary,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("diary_add_activity_btn")
                                        ) {
                                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Добавить")
                                        }
                                    }
                                    WeeklyBarChart(
                                        points = data.steps7Days,
                                        goalValue = data.profile.stepGoal.toFloat(),
                                        barColor = MintPrimary
                                    )
                                }
                            }
                        }

                        // Quick CTA to switch to AI-Trainer
                        item(key = "diary_open_trainer_cta", contentType = "cta_banner") {
                            Surface(
                                shape = DiaryBannerShape20,
                                color = MintContainer.copy(alpha = 0.65f),
                                onClick = { activitySubMode = 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("activity_open_trainer_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MintPrimary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(20.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("AI-Тренер Ultimate с видео и таймером", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${WorkoutCategory.entries.size} направлений, ${WorkoutCatalog.presets.size} программ, ${WorkoutCatalog.courses.size} курсов, календарь и карта мышц",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("Открыть", style = MaterialTheme.typography.labelLarge, color = MintPrimary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (data.activityLogsToday.isEmpty()) {
                            item(key = "diary_activity_empty", contentType = "empty_card") {
                                EmptyModuleCard(
                                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                    title = "Тренировки не записаны",
                                    description = "Добавьте пробежку вручную или запустите занятие в AI-Тренере с автозаписью.",
                                    accentColor = MintPrimary
                                )
                            }
                        } else {
                            items(
                                items = data.activityLogsToday,
                                key = { it.id },
                                contentType = { "activity_row" }
                            ) { act ->
                                Surface(shape = DiaryRowShape, color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(CircleShape).background(MintContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = MintPrimary, modifier = Modifier.size(20.dp))
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(act.workoutType, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${act.steps} шагов • ${act.durationMinutes} мин • ${act.caloriesBurned} ккал",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!act.note.isNullOrBlank()) {
                                                Text(
                                                    act.note,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteEntry("activityLogs", act.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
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

    pendingAddSlot?.let { (dateKey, dow) ->
        CalendarAddSlotDialogHost(
            savedPlans = data.workoutPlans,
            dateKey = dateKey,
            dayOfWeek = dow,
            onSave = { slot ->
                onAddScheduledSlot(slot)
                pendingAddSlot = null
            },
            onDismiss = { pendingAddSlot = null }
        )
    }
}

private val DIARY_SUB_TABS = listOf("Питание", "Вода", "Сон", "Активность")
private val ACTIVITY_SUB_MODES = listOf("Журнал", "AI-Тренер")
private val WATER_PRESETS = listOf(200L, 250L, 350L, 500L)
private val DiaryRowShape = RoundedCornerShape(18.dp)
private val DiaryCardShape24 = RoundedCornerShape(24.dp)
private val DiaryBannerShape20 = RoundedCornerShape(20.dp)
private val WaterPresetShape14 = RoundedCornerShape(14.dp)
