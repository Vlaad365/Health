package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.model.IntakeStatus
import com.example.data.model.WorkoutPlan
import com.example.ui.components.DateSelectorStrip
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.MetricHighlightCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.WellnessScoreRing
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoTitleMedium
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.ui.viewmodel.ScheduledDoseItem
import com.example.util.DateUtils

enum class QuickSheetTarget {
    ACTIVITY, SLEEP, MEAL, MEDICATION, METRIC, MOOD, CYCLE, LAB, WELLNESS
}

private val DoseRowShape = RoundedCornerShape(18.dp)
private val QuickChipShape = RoundedCornerShape(16.dp)
private val HeroCardShape28 = RoundedCornerShape(28.dp)
private val WotdCardShape24 = RoundedCornerShape(24.dp)
private val HighlightTileShape18 = RoundedCornerShape(18.dp)
private val BtnShape14 = RoundedCornerShape(14.dp)
private val BadgeShape10 = RoundedCornerShape(10.dp)
private val CycleCardShape22 = RoundedCornerShape(22.dp)

@Composable
fun DashboardScreen(
    data: HealthDashboardData,
    onShiftDate: (Int) -> Unit,
    onResetToday: () -> Unit,
    onQuickAddWater: (Long) -> Unit,
    onRecordDoseStatus: (ScheduledDoseItem, IntakeStatus) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onNavigateTab: (Int) -> Unit,
    onOpenMedicalCategory: (Int) -> Unit = { onNavigateTab(2) },
    onStartWorkoutOfTheDay: (WorkoutPlan) -> Unit = {},
    onOpenTrainer: () -> Unit = { onNavigateTab(1) },
    listState: LazyListState = rememberLazyListState(),
    highlightsRowState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "dashboard_date_strip", contentType = "date_strip") {
            DateSelectorStrip(
                selectedDateKey = data.selectedDateKey,
                onPreviousDay = { onShiftDate(-1) },
                onNextDay = { onShiftDate(1) },
                onResetToday = onResetToday
            )
        }

        // Hero Wellness Score Card
        item(key = "hero_wellness", contentType = "hero_wellness") {
            val surfaceColor = MaterialTheme.colorScheme.surface
            val heroBrush = remember(surfaceColor) {
                Brush.linearGradient(
                    colors = listOf(
                        MintContainer.copy(alpha = 0.55f),
                        surfaceColor,
                        CoralContainer.copy(alpha = 0.35f)
                    )
                )
            }
            Surface(
                shape = HeroCardShape28,
                color = surfaceColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        WellnessScoreRing(score = data.wellnessScore)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Привет, ${data.profile.displayName}!",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = when {
                                    data.wellnessScore >= 80 -> "Отличный ритм дня! Все ключевые показатели в балансе."
                                    data.wellnessScore >= 50 -> "Хорошее начало. Добавьте воды или короткую прогулку."
                                    else -> "Фиксируйте привычки в течение дня для точной аналитики."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Button(
                                onClick = { onNavigateTab(4) },
                                shape = BtnShape14,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintPrimary,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("dashboard_ai_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ИИ-разбор дня", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // Quick Log Actions Strip
        item(key = "dashboard_quick_actions", contentType = "quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Быстрая запись",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionChip(
                        label = "+250 мл воды",
                        icon = Icons.Filled.WaterDrop,
                        tint = MintPrimary,
                        onClick = { onQuickAddWater(250L) },
                        testTag = "quick_water_250"
                    )
                    QuickActionChip(
                        label = "Активность",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        tint = MintPrimary,
                        onClick = { onOpenSheet(QuickSheetTarget.ACTIVITY) },
                        testTag = "quick_add_activity"
                    )
                    QuickActionChip(
                        label = "Приём пищи",
                        icon = Icons.Filled.Restaurant,
                        tint = SageNutrition,
                        onClick = { onOpenSheet(QuickSheetTarget.MEAL) },
                        testTag = "quick_add_meal"
                    )
                    QuickActionChip(
                        label = "Сон",
                        icon = Icons.Filled.Bedtime,
                        tint = LavenderTertiary,
                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                        testTag = "quick_add_sleep"
                    )
                    QuickActionChip(
                        label = "Пульс / SpO2",
                        icon = Icons.Filled.Favorite,
                        tint = CoralSecondary,
                        onClick = { onOpenSheet(QuickSheetTarget.METRIC) },
                        testTag = "quick_add_metric"
                    )
                    QuickActionChip(
                        label = "Анализ",
                        icon = Icons.Filled.Biotech,
                        tint = LavenderTertiary,
                        onClick = { onOpenSheet(QuickSheetTarget.LAB) },
                        testTag = "quick_add_lab"
                    )
                    QuickActionChip(
                        label = "Самочувствие",
                        icon = Icons.Filled.Bolt,
                        tint = AmberMedication,
                        onClick = { onOpenSheet(QuickSheetTarget.WELLNESS) },
                        testTag = "quick_add_wellness"
                    )
                    QuickActionChip(
                        label = "Настроение",
                        icon = Icons.Filled.Mood,
                        tint = LavenderTertiary,
                        onClick = { onOpenSheet(QuickSheetTarget.MOOD) },
                        testTag = "quick_add_mood"
                    )
                }
            }
        }

        // Compact highlights & deviation alerts strip
        if (data.extendedMetrics.dashboardHighlights.isNotEmpty()) {
            item(key = "dashboard_extended_highlights", contentType = "extended_highlights") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Показатели и сигналы",
                        actionLabel = "Медкарта",
                        onActionClick = { onOpenMedicalCategory(MetricsAnalyticsEngine.CAT_BIOMETRICS) }
                    )
                    LazyRow(
                        state = highlightsRowState,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = data.extendedMetrics.dashboardHighlights,
                            key = { "hl_${it.id}" },
                            contentType = { "highlight_tile" }
                        ) { tile ->
                            Surface(
                                onClick = { onOpenMedicalCategory(tile.medicalCategoryIndex) },
                                shape = HighlightTileShape18,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .width(156.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_highlight_${tile.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tile.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = tile.valueText,
                                        style = MonoTitleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    StatusBadgePill(label = tile.subtitleText, kind = tile.statusKind)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Workout of the Day (AI-Trainer v3)
        data.workoutOfTheDay?.let { wotd ->
            item(key = "workout_of_the_day", contentType = "wotd_card") {
                val cat = wotd.plan.resolvedCategory()
                val accent = cat.accentColor()
                val container = cat.containerColor()
                val surfaceColor = MaterialTheme.colorScheme.surface
                val wotdBrush = remember(container, surfaceColor) {
                    Brush.linearGradient(
                        colors = listOf(container.copy(alpha = 0.7f), surfaceColor)
                    )
                }
                Card(
                    shape = WotdCardShape24,
                    colors = CardDefaults.cardColors(containerColor = surfaceColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_wotd_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(wotdBrush)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = BadgeShape10,
                                    color = accent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = wotd.badgeRu,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                if (data.effectiveStreak > 0) {
                                    Surface(
                                        shape = BadgeShape10,
                                        color = CoralContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = CoralSecondary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "${data.effectiveStreak} дн.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = CoralSecondary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            TextButton(
                                onClick = onOpenTrainer,
                                modifier = Modifier.testTag("dashboard_open_trainer_btn")
                            ) {
                                Text("Все")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = cat.iconVector(),
                                    contentDescription = cat.labelRu,
                                    tint = accent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Тренировка дня: ${wotd.plan.title}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${wotd.plan.durationMinutes} мин • ~${wotd.plan.estimatedCalories} ккал • ${wotd.plan.exercises.size} упр.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = wotd.reasonRu,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { onStartWorkoutOfTheDay(wotd.plan) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = if (accent == AmberMedication) OnAmberContainer else Color.White
                            ),
                            shape = BtnShape14,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_wotd_start_btn")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Начать тренировку", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Core Metrics Grid (2 columns)
        item(key = "dashboard_metrics_grid", contentType = "metrics_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricHighlightCard(
                        title = "Шаги",
                        value = "${data.totalStepsToday}",
                        subtitle = "Цель: ${data.profile.stepGoal}" + if (data.hardwareStepsToday > 0) " (датчик)" else "",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        accentColor = MintPrimary,
                        containerColor = MintContainer,
                        progress = data.totalStepsToday.toFloat() / data.profile.stepGoal.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_steps"
                    )
                    MetricHighlightCard(
                        title = "Вода",
                        value = "${data.totalWaterTodayMl} мл",
                        subtitle = "Цель: ${data.profile.waterGoalMl} мл",
                        icon = Icons.Filled.WaterDrop,
                        accentColor = MintPrimary,
                        containerColor = MintContainer,
                        progress = data.totalWaterTodayMl.toFloat() / data.profile.waterGoalMl.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_water"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricHighlightCard(
                        title = "Сон",
                        value = if (data.sleepMinutesToday > 0) DateUtils.formatMinutesAsHours(data.sleepMinutesToday) else "—",
                        subtitle = if (data.sleepQualityToday > 0) "Качество: ${data.sleepQualityToday}/5" else "Нажмите для записи",
                        icon = Icons.Filled.Bedtime,
                        accentColor = LavenderTertiary,
                        containerColor = LavenderContainer,
                        progress = data.sleepMinutesToday.toFloat() / data.profile.sleepGoalMinutes.coerceAtLeast(1L),
                        onClick = { onOpenSheet(QuickSheetTarget.SLEEP) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_sleep"
                    )
                    MetricHighlightCard(
                        title = "Питание",
                        value = "${data.caloriesInToday} ккал",
                        subtitle = "Б ${data.proteinToday} • Ж ${data.fatToday} • У ${data.carbsToday}",
                        icon = Icons.Filled.Restaurant,
                        accentColor = SageNutrition,
                        containerColor = SageContainer,
                        progress = data.caloriesInToday.toFloat() / data.profile.calorieGoal.coerceAtLeast(1L),
                        onClick = { onNavigateTab(1) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_nutrition"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val m = data.latestBodyMetric
                    val vitalsText = remember(m) {
                        when {
                            m?.systolicMmHg != null && m.diastolicMmHg != null -> "${m.systolicMmHg}/${m.diastolicMmHg}"
                            m?.heartRateBpm != null -> "${m.heartRateBpm} уд/м"
                            m?.weightKg != null -> "${String.format("%.1f", m.weightKg)} кг"
                            else -> "—"
                        }
                    }
                    val vitalsSub = remember(m) {
                        buildList {
                            m?.heartRateBpm?.let { add("Пульс $it") }
                            m?.weightKg?.let { add("${String.format("%.1f", it)} кг") }
                        }.joinToString(" • ").ifEmpty { "Добавить замеры" }
                    }
                    MetricHighlightCard(
                        title = "Показатели",
                        value = vitalsText,
                        subtitle = vitalsSub,
                        icon = Icons.Filled.Favorite,
                        accentColor = CoralSecondary,
                        containerColor = CoralContainer,
                        onClick = { onOpenMedicalCategory(MetricsAnalyticsEngine.CAT_BIOMETRICS) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_vitals"
                    )

                    val moodVal = data.latestMoodToday?.let { "${it.moodScore}/5" } ?: "—"
                    val moodSub = data.latestMoodToday?.let {
                        "Стресс: ${it.stressLevel}/5"
                    } ?: "Оценить состояние"
                    MetricHighlightCard(
                        title = "Баланс",
                        value = moodVal,
                        subtitle = moodSub,
                        icon = Icons.Filled.Mood,
                        accentColor = LavenderTertiary,
                        containerColor = LavenderContainer,
                        onClick = { onNavigateTab(3) },
                        modifier = Modifier.weight(1f),
                        testTag = "card_mood"
                    )
                }
            }
        }

        // Medications Checklist on Today (virtualized items)
        item(key = "dashboard_meds_header", contentType = "section_header") {
            val summary = data.medicationDaySummary
            val subtitle = buildString {
                append("${summary.takenCount} из ${summary.totalScheduledDoses} доз принято")
                if (summary.skippedCount > 0) append(" • пропущено: ${summary.skippedCount}")
                if (data.lowStockMedications.isNotEmpty()) append(" • пора пополнить запас")
            }
            SectionHeader(
                title = "Лекарства и витамины",
                subtitle = subtitle,
                actionLabel = "+ Добавить",
                onActionClick = { onOpenSheet(QuickSheetTarget.MEDICATION) }
            )
        }

        if (data.scheduledDosesToday.isEmpty() && data.asNeededMedications.isEmpty()) {
            item(key = "dashboard_meds_empty", contentType = "empty_card") {
                EmptyModuleCard(
                    icon = Icons.Filled.Medication,
                    title = "Расписание приёма пусто",
                    description = "Добавьте витамины или препараты, чтобы получать напоминания и отмечать приём в один тап.",
                    accentColor = AmberMedication
                )
            }
        } else {
            items(
                items = data.scheduledDosesToday,
                key = { "dose_${it.medication.id}_${it.doseTime}" },
                contentType = { "dose_row" }
            ) { dose ->
                val med = dose.medication
                val isTaken = dose.status == IntakeStatus.TAKEN
                val isSkipped = dose.status == IntakeStatus.SKIPPED
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(DoseRowShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable {
                            val next = if (isTaken) IntakeStatus.PENDING else IntakeStatus.TAKEN
                            onRecordDoseStatus(dose, next)
                        }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("med_check_${med.id}_${dose.doseTime}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(
                                when {
                                    isTaken -> SageContainer
                                    isSkipped -> CoralContainer
                                    else -> AmberContainer
                                },
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Medication,
                            contentDescription = null,
                            tint = when {
                                isTaken -> SageNutrition
                                isSkipped -> CoralSecondary
                                else -> AmberMedication
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${med.name} • ${dose.doseTime}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${med.dosage} (${med.formatUnitsPerIntake()}) • ${med.resolvedMealTiming().labelRu}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = when {
                            isTaken -> Icons.Filled.CheckCircle
                            isSkipped -> Icons.Filled.Close
                            else -> Icons.Filled.RadioButtonUnchecked
                        },
                        contentDescription = dose.status.labelRu,
                        tint = when {
                            isTaken -> SageNutrition
                            isSkipped -> CoralSecondary
                            else -> MaterialTheme.colorScheme.outline
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            if (data.asNeededMedications.isNotEmpty()) {
                item(key = "dashboard_meds_prn", contentType = "prn_banner") {
                    Surface(
                        onClick = { onOpenMedicalCategory(MetricsAnalyticsEngine.CAT_MEDS) },
                        shape = QuickChipShape,
                        color = AmberContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Препаратов «по необходимости»: ${data.asNeededMedications.size} • открыть в Медкарте",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnAmberContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }

        // Cycle Quick Card (if enabled)
        if (data.profile.cycleTrackingEnabled) {
            item(key = "dashboard_cycle_card", contentType = "cycle_card") {
                Card(
                    onClick = { onOpenMedicalCategory(MetricsAnalyticsEngine.CAT_CYCLE) },
                    shape = CycleCardShape22,
                    colors = CardDefaults.cardColors(containerColor = CoralContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CoralSecondary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CalendarMonth,
                                contentDescription = "Женский цикл",
                                tint = CoralSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (data.cyclePrediction.hasHistory) {
                                    "Цикл: ${data.cyclePrediction.currentDay} день • ${data.cyclePrediction.currentPhase.labelRu}"
                                } else {
                                    "Женский цикл и симптомы"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (data.cyclePrediction.hasHistory) {
                                    "Прогноз следующего: ${data.cyclePrediction.nextPeriodDateLabel} (через ${data.cyclePrediction.daysUntilNextPeriod} дн.)"
                                } else {
                                    "Отметьте день цикла для прогноза фаз и рекомендаций"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Перейти к циклу",
                            tint = CoralSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = QuickChipShape,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
