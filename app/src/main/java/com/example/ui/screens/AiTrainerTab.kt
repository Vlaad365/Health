package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.SportsGymnastics
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DurationFilter
import com.example.data.model.IntervalTimerMode
import com.example.data.model.ScheduledWorkoutSlot
import com.example.data.model.TrainerTabSection
import com.example.data.model.TrainerUserState
import com.example.data.model.WorkoutCategory
import com.example.data.model.WorkoutDifficulty
import com.example.data.model.WorkoutExercise
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.trainer.CatalogExercise
import com.example.data.trainer.ExerciseLibrary
import com.example.data.trainer.WorkoutCatalog
import androidx.compose.runtime.Immutable
import com.example.data.model.MuscleZone
import com.example.data.model.TrainerCourse
import com.example.data.trainer.ProgressPeriod
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition

@Immutable
data class TrainerCatalogSnapshot(
    val favoriteSet: Set<String> = emptySet(),
    val completedCourseKeys: Set<String> = emptySet(),
    val filteredPresets: List<WorkoutPlan> = emptyList(),
    val filteredExercises: List<CatalogExercise> = emptyList(),
    val filteredCourses: List<TrainerCourse> = emptyList(),
    val filteredSaved: List<WorkoutPlan> = emptyList(),
    val favPresets: List<WorkoutPlan> = emptyList(),
    val hasActiveFilter: Boolean = false
)

private val HeroCardShape = RoundedCornerShape(24.dp)
private val HeroStreakShape = RoundedCornerShape(10.dp)
private val HeroButtonShape = RoundedCornerShape(16.dp)
private val SearchFieldShape = RoundedCornerShape(18.dp)
private val EmptyBoxShape = RoundedCornerShape(20.dp)
private val EmptyFilterShape = RoundedCornerShape(18.dp)
private val HeroButtonBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f))
private val NON_ALL_DURATIONS = DurationFilter.entries.filter { it != DurationFilter.ALL }

fun WorkoutCategory.accentColor(): Color = when (this) {
    WorkoutCategory.HOME -> MintPrimary
    WorkoutCategory.GYM -> SageNutrition
    WorkoutCategory.STRETCH -> LavenderTertiary
    WorkoutCategory.CARDIO -> CoralSecondary
    WorkoutCategory.LFK -> AmberMedication
    WorkoutCategory.YOGA_PILATES -> LavenderTertiary
    WorkoutCategory.WARMUP -> AmberMedication
    WorkoutCategory.SCULPT -> CoralSecondary
    WorkoutCategory.DANCE -> CoralSecondary
    WorkoutCategory.BANDS -> MintPrimary
    WorkoutCategory.KETTLEBELL -> SageNutrition
    WorkoutCategory.CALISTHENICS -> MintDark
    WorkoutCategory.RUN_WALK -> AmberMedication
    WorkoutCategory.BREATH_ANTI -> LavenderTertiary
}

fun WorkoutCategory.containerColor(): Color = when (this) {
    WorkoutCategory.HOME -> MintContainer
    WorkoutCategory.GYM -> SageContainer
    WorkoutCategory.STRETCH -> LavenderContainer
    WorkoutCategory.CARDIO -> CoralContainer
    WorkoutCategory.LFK -> AmberContainer
    WorkoutCategory.YOGA_PILATES -> LavenderContainer
    WorkoutCategory.WARMUP -> AmberContainer
    WorkoutCategory.SCULPT -> CoralContainer
    WorkoutCategory.DANCE -> CoralContainer
    WorkoutCategory.BANDS -> MintContainer
    WorkoutCategory.KETTLEBELL -> SageContainer
    WorkoutCategory.CALISTHENICS -> MintContainer
    WorkoutCategory.RUN_WALK -> AmberContainer
    WorkoutCategory.BREATH_ANTI -> LavenderContainer
}

fun WorkoutCategory.iconVector(): ImageVector = when (this) {
    WorkoutCategory.HOME -> Icons.Filled.Home
    WorkoutCategory.GYM -> Icons.Filled.FitnessCenter
    WorkoutCategory.STRETCH -> Icons.Filled.SelfImprovement
    WorkoutCategory.CARDIO -> Icons.Filled.DirectionsRun
    WorkoutCategory.LFK -> Icons.Filled.Healing
    WorkoutCategory.YOGA_PILATES -> Icons.Filled.Spa
    WorkoutCategory.WARMUP -> Icons.Filled.WbSunny
    WorkoutCategory.SCULPT -> Icons.Filled.Bolt
    WorkoutCategory.DANCE -> Icons.Filled.MusicNote
    WorkoutCategory.BANDS -> Icons.Filled.AccessibilityNew
    WorkoutCategory.KETTLEBELL -> Icons.Filled.FitnessCenter
    WorkoutCategory.CALISTHENICS -> Icons.Filled.SportsGymnastics
    WorkoutCategory.RUN_WALK -> Icons.Filled.DirectionsWalk
    WorkoutCategory.BREATH_ANTI -> Icons.Filled.Air
}

fun LazyListScope.aiTrainerTabItems(
    catalog: TrainerCatalogSnapshot,
    savedPlans: List<WorkoutPlan>,
    trainerState: TrainerUserState,
    workoutSessions: List<WorkoutSession>,
    effectiveStreak: Long,
    todayKey: String,
    activeSection: TrainerTabSection,
    selectedCategory: WorkoutCategory?,
    searchQuery: String,
    durationFilter: DurationFilter,
    difficultyFilter: WorkoutDifficulty?,
    favoritesOnly: Boolean,
    onSelectSection: (TrainerTabSection) -> Unit,
    onSelectCategory: (WorkoutCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectDurationFilter: (DurationFilter) -> Unit,
    onSelectDifficultyFilter: (WorkoutDifficulty?) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onResetFilters: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenCustomBuilder: () -> Unit,
    onEditPlan: (WorkoutPlan) -> Unit,
    onDuplicatePlan: (WorkoutPlan) -> Unit,
    onToggleFavoritePlan: (String) -> Unit,
    onToggleCourseDay: (courseId: String, dayNumber: Int) -> Unit,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onInspectExercise: (WorkoutExercise, WorkoutCategory) -> Unit,
    onDeletePlan: (String) -> Unit,
    onAddScheduledSlot: (ScheduledWorkoutSlot) -> Unit,
    onRemoveScheduledSlot: (String) -> Unit,
    onSaveReminders: (enabled: Boolean, hour: Long, minute: Long, days: List<Long>) -> Unit,
    onSaveIntervalTimerSession: (mode: IntervalTimerMode, durationMinutes: Long, roundsCompleted: Int, calories: Long, note: String?) -> Unit,
    trainerSectionsRowState: LazyListState,
    trainerCategoriesRowState: LazyListState,
    trainerExtraFiltersRowState: LazyListState,
    calendarDaysRowState: LazyListState,
    selectedCalendarDayOffset: Int,
    onSelectCalendarDayOffset: (Int) -> Unit,
    onOpenAddCalendarSlot: (selectedDateKey: String, selectedDow: Long) -> Unit,
    progressPeriod: ProgressPeriod,
    onSelectProgressPeriod: (ProgressPeriod) -> Unit,
    progressBodySide: Int,
    onSelectProgressBodySide: (Int) -> Unit,
    progressSelectedZone: MuscleZone,
    onSelectProgressZone: (MuscleZone) -> Unit
) {
    val favoriteSet = catalog.favoriteSet
    val completedCourseKeys = catalog.completedCourseKeys
    val presetCounts = trainerState.presetCompletedCounts
    val hasActiveFilter = catalog.hasActiveFilter

    // Hero Banner: Stats + AI Generator + Custom Builder CTA
    item(key = "trainer_hero_banner", contentType = "trainer_hero") {
        Card(
            shape = HeroCardShape,
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        remember {
                            Brush.linearGradient(
                                colors = listOf(MintDark, MintPrimary, LavenderTertiary.copy(alpha = 0.92f))
                            )
                        }
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "AI-Тренер Ultimate",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                if (effectiveStreak > 0) {
                                    Surface(
                                        shape = HeroStreakShape,
                                        color = Color.White.copy(alpha = 0.22f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "$effectiveStreak дн.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = "${WorkoutCatalog.presets.size} программ • ${ExerciseLibrary.all.size} упр. • ${WorkoutCatalog.courses.size} курсов • ${WorkoutCategory.entries.size} направл.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Text(
                        text = "Видео YouTube, голос, авто-прогрессия весов, календарь с напоминаниями, таймер Табата/EMOM/AMRAP и карта мышц.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.94f)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenGenerator,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = MintDark
                            ),
                            shape = HeroButtonShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("open_ai_plan_generator_btn")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("AI-план", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCustomBuilder,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            border = HeroButtonBorder,
                            shape = HeroButtonShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("open_custom_builder_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Своя", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // 7-tab scrollable section switcher (LazyRow so offscreen chips aren't eagerly measured)
    item(key = "trainer_section_switcher", contentType = "chip_strip") {
        LazyRow(
            state = trainerSectionsRowState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("trainer_section_switcher"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = TrainerTabSection.entries,
                key = { it.name },
                contentType = { "section_chip" }
            ) { section ->
                val icon = when (section) {
                    TrainerTabSection.PROGRAMS -> Icons.Filled.FitnessCenter
                    TrainerTabSection.EXERCISES -> Icons.Filled.AccessibilityNew
                    TrainerTabSection.COURSES -> Icons.Filled.AutoAwesome
                    TrainerTabSection.CALENDAR -> Icons.Filled.CalendarMonth
                    TrainerTabSection.TIMER -> Icons.Filled.Timer
                    TrainerTabSection.PROGRESS -> Icons.Filled.TrendingUp
                    TrainerTabSection.MINE -> Icons.Filled.Favorite
                }
                FilterChip(
                    selected = activeSection == section,
                    onClick = { onSelectSection(section) },
                    label = { Text(section.labelRu, maxLines = 1) },
                    leadingIcon = {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    modifier = Modifier.testTag("trainer_section_${section.name.lowercase()}")
                )
            }
        }
    }

    val showCatalogControls = activeSection in CATALOG_SECTIONS

    if (showCatalogControls) {
        item(key = "trainer_catalog_controls", contentType = "catalog_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Live search bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Поиск тренировок, мышц или упражнений") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Очистить поиск")
                        }
                    }
                },
                singleLine = true,
                shape = SearchFieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("trainer_search_input")
            )

            // Category chips (All + 14 directions) via LazyRow
            LazyRow(
                state = trainerCategoriesRowState,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "cat_all", contentType = "cat_chip") {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { onSelectCategory(null) },
                        label = { Text("Все") },
                        leadingIcon = {
                            Icon(Icons.Filled.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("trainer_cat_all")
                    )
                }
                items(
                    items = WorkoutCategory.entries,
                    key = { it.name },
                    contentType = { "cat_chip" }
                ) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.shortLabelRu) },
                        leadingIcon = {
                            Icon(cat.iconVector(), contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("trainer_cat_${cat.name.lowercase()}")
                    )
                }
            }

            // Extra filters for Programs / Mine tabs via LazyRow
            if (activeSection == TrainerTabSection.PROGRAMS || activeSection == TrainerTabSection.MINE) {
                LazyRow(
                    state = trainerExtraFiltersRowState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item(key = "filter_fav", contentType = "extra_chip") {
                        FilterChip(
                            selected = favoritesOnly,
                            onClick = onToggleFavoritesOnly,
                            label = { Text("Избранное") },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Favorite,
                                    contentDescription = null,
                                    tint = if (favoritesOnly) CoralSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("trainer_filter_favorites")
                        )
                    }
                    items(
                        items = NON_ALL_DURATIONS,
                        key = { "dur_${it.name}" },
                        contentType = { "extra_chip" }
                    ) { df ->
                        FilterChip(
                            selected = durationFilter == df,
                            onClick = {
                                onSelectDurationFilter(if (durationFilter == df) DurationFilter.ALL else df)
                            },
                            label = { Text(df.labelRu) },
                            modifier = Modifier.testTag("trainer_dur_${df.name.lowercase()}")
                        )
                    }
                    items(
                        items = WorkoutDifficulty.entries,
                        key = { "diff_${it.name}" },
                        contentType = { "extra_chip" }
                    ) { diff ->
                        FilterChip(
                            selected = difficultyFilter == diff,
                            onClick = {
                                onSelectDifficultyFilter(if (difficultyFilter == diff) null else diff)
                            },
                            label = { Text(diff.labelRu) },
                            modifier = Modifier.testTag("trainer_diff_${diff.name.lowercase()}")
                        )
                    }
                }
            }

            if (hasActiveFilter) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onResetFilters) {
                        Text("Сбросить фильтры")
                    }
                }
            }
            }
        }
    }

    when (activeSection) {
        TrainerTabSection.PROGRAMS -> {
            val filteredPresets = catalog.filteredPresets
            item(key = "trainer_programs_header", contentType = "section_header") {
                Text(
                    text = if (selectedCategory == null) {
                        "Программы (${filteredPresets.size})"
                    } else {
                        "${selectedCategory.labelRu} (${filteredPresets.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (filteredPresets.isEmpty()) {
                item(key = "trainer_programs_empty", contentType = "empty_card") {
                    EmptyFilterCard(onResetFilters)
                }
            } else {
                items(
                    items = filteredPresets,
                    key = { "preset_${it.id}" },
                    contentType = { "workout_plan_card" }
                ) { plan ->
                    WorkoutPlanCard(
                        plan = plan,
                        isFavorite = plan.id in favoriteSet,
                        completedCount = presetCounts[plan.id] ?: 0L,
                        onToggleFavorite = { onToggleFavoritePlan(plan.id) },
                        onStart = { onStartWorkout(plan) },
                        onInspectExercise = { ex -> onInspectExercise(ex, plan.resolvedCategory()) },
                        onDuplicate = { onDuplicatePlan(plan) }
                    )
                }
            }
        }

        TrainerTabSection.EXERCISES -> {
            exerciseEncyclopediaItems(
                exercises = catalog.filteredExercises,
                onInspectExercise = onInspectExercise
            )
        }

        TrainerTabSection.COURSES -> {
            trainerCoursesItems(
                courses = catalog.filteredCourses,
                completedCourseDayKeys = completedCourseKeys,
                onStartWorkout = onStartWorkout,
                onToggleCourseDay = onToggleCourseDay
            )
        }

        TrainerTabSection.CALENDAR -> {
            trainerCalendarItems(
                trainerState = trainerState,
                savedPlans = savedPlans,
                sessions = workoutSessions,
                todayKey = todayKey,
                selectedDayOffset = selectedCalendarDayOffset,
                onSelectDayOffset = onSelectCalendarDayOffset,
                calendarDaysRowState = calendarDaysRowState,
                onOpenAddSlot = onOpenAddCalendarSlot,
                onRemoveSlot = onRemoveScheduledSlot,
                onStartWorkout = onStartWorkout,
                onSaveReminders = onSaveReminders
            )
        }

        TrainerTabSection.TIMER -> {
            item(key = "trainer_timer_section", contentType = "trainer_timer") {
                IntervalTimerSection(
                    onSaveSession = onSaveIntervalTimerSession
                )
            }
        }

        TrainerTabSection.PROGRESS -> {
            trainerProgressItems(
                trainerState = trainerState,
                sessions = workoutSessions,
                todayKey = todayKey,
                selectedPeriod = progressPeriod,
                onSelectPeriod = onSelectProgressPeriod,
                bodySide = progressBodySide,
                onSelectBodySide = onSelectProgressBodySide,
                selectedZone = progressSelectedZone,
                onSelectZone = onSelectProgressZone
            )
        }

        TrainerTabSection.MINE -> {
            val filteredSaved = catalog.filteredSaved
            val favPresets = catalog.favPresets

            item(key = "trainer_mine_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Мои AI и ручные планы (${filteredSaved.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenCustomBuilder) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Создать")
                    }
                }
            }

            if (filteredSaved.isEmpty()) {
                item(key = "trainer_mine_empty", contentType = "empty_card") {
                    Surface(
                        shape = EmptyBoxShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Здесь появятся ваши AI-планы и тренировки, собранные вручную.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onOpenCustomBuilder,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MintPrimary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("Собрать свою")
                                }
                                OutlinedButton(onClick = onOpenGenerator) {
                                    Text("AI-подбор")
                                }
                            }
                        }
                    }
                }
            } else {
                items(
                    items = filteredSaved,
                    key = { "saved_${it.id}" },
                    contentType = { "workout_plan_card" }
                ) { plan ->
                    WorkoutPlanCard(
                        plan = plan,
                        isFavorite = plan.id in favoriteSet,
                        completedCount = plan.completedCount,
                        onToggleFavorite = { onToggleFavoritePlan(plan.id) },
                        onStart = { onStartWorkout(plan) },
                        onInspectExercise = { ex -> onInspectExercise(ex, plan.resolvedCategory()) },
                        onDuplicate = { onDuplicatePlan(plan) },
                        onEdit = { onEditPlan(plan) },
                        onDelete = { onDeletePlan(plan.id) }
                    )
                }
            }

            if (favPresets.isNotEmpty()) {
                item(key = "trainer_fav_presets_header", contentType = "section_header") {
                    Text(
                        text = "Избранные программы (${favPresets.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(
                    items = favPresets,
                    key = { "fav_preset_${it.id}" },
                    contentType = { "workout_plan_card" }
                ) { plan ->
                    WorkoutPlanCard(
                        plan = plan,
                        isFavorite = true,
                        completedCount = presetCounts[plan.id] ?: 0L,
                        onToggleFavorite = { onToggleFavoritePlan(plan.id) },
                        onStart = { onStartWorkout(plan) },
                        onInspectExercise = { ex -> onInspectExercise(ex, plan.resolvedCategory()) },
                        onDuplicate = { onDuplicatePlan(plan) }
                    )
                }
            }
        }
    }
}

private val CATALOG_SECTIONS = setOf(
    TrainerTabSection.PROGRAMS,
    TrainerTabSection.EXERCISES,
    TrainerTabSection.COURSES,
    TrainerTabSection.MINE
)

@Composable
private fun EmptyFilterCard(onResetFilters: () -> Unit) {
    Surface(
        shape = EmptyFilterShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Ничего не найдено по текущим фильтрам.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = onResetFilters) {
                Text("Показать все программы")
            }
        }
    }
}
