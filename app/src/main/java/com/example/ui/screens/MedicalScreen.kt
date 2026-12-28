package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.IntakeStatus
import com.example.data.model.LabCategory
import com.example.data.model.Medication
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.PeriodSelectorStrip
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagChipWrapRow
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.OnCoralContainer
import com.example.ui.viewmodel.HealthDashboardData
import com.example.ui.viewmodel.ScheduledDoseItem
import com.example.util.DateUtils

private val MedRowShape18 = RoundedCornerShape(18.dp)
private val SymptomTagShape10 = RoundedCornerShape(10.dp)
private val CycleHeroShape24 = RoundedCornerShape(24.dp)

private data class MedicalCategoryTab(
    val index: Int,
    val label: String,
    val icon: ImageVector
)

@Composable
fun MedicalScreen(
    data: HealthDashboardData,
    selectedCategory: Int,
    onSelectCategory: (Int) -> Unit,
    onOpenSheet: (QuickSheetTarget) -> Unit,
    onOpenAddMetric: (initialTab: Int) -> Unit,
    onOpenExport: (AnalyticsPeriod) -> Unit,
    onEditMedication: (Medication) -> Unit,
    onRecordDoseStatus: (ScheduledDoseItem, IntakeStatus, String?) -> Unit,
    onRecordAsNeededIntake: (Medication) -> Unit,
    onToggleMedicationReminder: (Medication, Boolean) -> Unit,
    onSetMedicationPaused: (Medication, Boolean) -> Unit,
    onRestockMedication: (Medication, Double) -> Unit,
    onDeleteEntry: (collection: String, docId: String) -> Unit,
    bioListState: LazyListState = rememberLazyListState(),
    bodyListState: LazyListState = rememberLazyListState(),
    labListState: LazyListState = rememberLazyListState(),
    wellnessListState: LazyListState = rememberLazyListState(),
    medsListState: LazyListState = rememberLazyListState(),
    cycleListState: LazyListState = rememberLazyListState(),
    tabsRowState: LazyListState = rememberLazyListState(),
    labCategoriesRowState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val tabs = remember(data.profile.cycleTrackingEnabled) {
        buildList {
            add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_BIOMETRICS, "Биометрия", Icons.Filled.Favorite))
            add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_BODY_COMP, "Состав тела", Icons.Filled.MonitorWeight))
            add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_LABS, "Анализы", Icons.Filled.Biotech))
            add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_WELLNESS, "Привычки", Icons.Filled.Bolt))
            add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_MEDS, "Таблетница", Icons.Filled.Medication))
            if (data.profile.cycleTrackingEnabled) {
                add(MedicalCategoryTab(MetricsAnalyticsEngine.CAT_CYCLE, "Цикл", Icons.Filled.CalendarMonth))
            }
        }
    }
    val activeCategory = if (tabs.any { it.index == selectedCategory }) selectedCategory else MetricsAnalyticsEngine.CAT_BIOMETRICS

    var periodName by rememberSaveable { mutableStateOf(AnalyticsPeriod.DAYS_30.name) }
    val selectedPeriod = remember(periodName) {
        AnalyticsPeriod.entries.firstOrNull { it.name == periodName } ?: AnalyticsPeriod.DAYS_30
    }
    var labCategoryName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedLabCategory = remember(labCategoryName) {
        labCategoryName?.let { raw -> LabCategory.entries.firstOrNull { it.name == raw } }
    }

    val currentBundle = data.extendedMetrics.periodBundles[selectedPeriod]

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                state = tabsRowState,
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(end = 8.dp)
            ) {
                itemsIndexed(
                    items = tabs,
                    key = { _, tab -> "med_cat_${tab.index}" },
                    contentType = { _, _ -> "med_tab_chip" }
                ) { _, tab ->
                    FilterChip(
                        selected = activeCategory == tab.index,
                        onClick = { onSelectCategory(tab.index) },
                        leadingIcon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(tab.label, maxLines = 1) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("medical_tab_${tab.index}")
                    )
                }
            }
            IconButton(
                onClick = { onOpenExport(selectedPeriod) },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("medical_export_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Share,
                    contentDescription = "Экспорт отчёта",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        when (activeCategory) {
            MetricsAnalyticsEngine.CAT_MEDS -> {
                MedicationPillboxTab(
                    data = data,
                    onAddMedication = { onOpenSheet(QuickSheetTarget.MEDICATION) },
                    onEditMedication = onEditMedication,
                    onRecordDoseStatus = onRecordDoseStatus,
                    onRecordAsNeededIntake = onRecordAsNeededIntake,
                    onToggleMedicationReminder = onToggleMedicationReminder,
                    onSetMedicationPaused = onSetMedicationPaused,
                    onRestockMedication = onRestockMedication,
                    onDeleteMedication = { med -> onDeleteEntry("medications", med.id) },
                    listState = medsListState
                )
            }

            MetricsAnalyticsEngine.CAT_BIOMETRICS -> {
                LazyColumn(
                    state = bioListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "bio_period_strip", contentType = "period_strip") {
                        PeriodSelectorStrip(
                            selected = selectedPeriod,
                            onSelect = { periodName = it.name }
                        )
                    }
                    biometricsCategoryItems(
                        data = data,
                        period = selectedPeriod,
                        bundle = currentBundle,
                        onAddVitals = { onOpenAddMetric(0) },
                        onDeleteEntry = onDeleteEntry
                    )
                }
            }

            MetricsAnalyticsEngine.CAT_BODY_COMP -> {
                LazyColumn(
                    state = bodyListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "body_period_strip", contentType = "period_strip") {
                        PeriodSelectorStrip(
                            selected = selectedPeriod,
                            onSelect = { periodName = it.name }
                        )
                    }
                    bodyCompositionCategoryItems(
                        data = data,
                        period = selectedPeriod,
                        bundle = currentBundle,
                        onAddBodyComp = { onOpenAddMetric(1) },
                        onAddCircumference = { onOpenAddMetric(2) },
                        onDeleteEntry = onDeleteEntry
                    )
                }
            }

            MetricsAnalyticsEngine.CAT_LABS -> {
                LazyColumn(
                    state = labListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    labsCategoryItems(
                        data = data,
                        selectedCategory = selectedLabCategory,
                        onSelectCategory = { labCategoryName = it?.name },
                        onAddLab = { onOpenSheet(QuickSheetTarget.LAB) },
                        onDeleteEntry = onDeleteEntry,
                        labCategoriesRowState = labCategoriesRowState
                    )
                }
            }

            MetricsAnalyticsEngine.CAT_WELLNESS -> {
                LazyColumn(
                    state = wellnessListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "well_period_strip", contentType = "period_strip") {
                        PeriodSelectorStrip(
                            selected = selectedPeriod,
                            onSelect = { periodName = it.name }
                        )
                    }
                    wellnessCategoryItems(
                        data = data,
                        period = selectedPeriod,
                        bundle = currentBundle,
                        onAddWellness = { onOpenSheet(QuickSheetTarget.WELLNESS) },
                        onAddSleep = { onOpenSheet(QuickSheetTarget.SLEEP) },
                        onAddMeal = { onOpenSheet(QuickSheetTarget.MEAL) },
                        onDeleteEntry = onDeleteEntry
                    )
                }
            }

            MetricsAnalyticsEngine.CAT_CYCLE -> {
                LazyColumn(
                    state = cycleListState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "cycle_hero", contentType = "cycle_hero") {
                        Card(
                            shape = CycleHeroShape24,
                            colors = CardDefaults.cardColors(containerColor = CoralContainer.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (data.cyclePrediction.hasHistory) {
                                                "${data.cyclePrediction.currentDay}-й день цикла"
                                            } else {
                                                "Трекер цикла"
                                            },
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = CoralSecondary
                                        )
                                        Text(
                                            text = data.cyclePrediction.currentPhase.labelRu,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                    Button(
                                        onClick = { onOpenSheet(QuickSheetTarget.CYCLE) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CoralSecondary,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("add_cycle_log_button")
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Отметка")
                                    }
                                }
                                Text(
                                    text = data.cyclePrediction.currentPhase.descriptionRu,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (data.cyclePrediction.hasHistory) {
                                    Text(
                                        text = "Прогноз следующего цикла: ${data.cyclePrediction.nextPeriodDateLabel} (через ${data.cyclePrediction.daysUntilNextPeriod} дн.) • длина ${data.profile.cycleLengthDays} дн.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CoralSecondary
                                    )
                                }
                            }
                        }
                    }

                    item(key = "cycle_hdr", contentType = "section_header") {
                        SectionHeader(title = "История отметок и симптомов")
                    }
                    if (data.allCycleLogs.isEmpty()) {
                        item(key = "cycle_empty", contentType = "empty_card") {
                            EmptyModuleCard(
                                icon = Icons.Filled.CalendarMonth,
                                title = "Нет записей цикла",
                                description = "Отмечайте интенсивность, фазу и симптомы для точного прогноза.",
                                accentColor = CoralSecondary
                            )
                        }
                    } else {
                        items(
                            items = data.allCycleLogs.take(25),
                            key = { it.id },
                            contentType = { "cycle_row" }
                        ) { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface, MedRowShape18)
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        "${DateUtils.formatDisplayDate(log.dateKey)} • ${log.resolvedPhase().labelRu}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        "Выделения: ${log.resolvedFlow().labelRu}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (log.symptoms.isNotEmpty()) {
                                        TagChipWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                                            log.symptoms.forEach { s ->
                                                Text(
                                                    s,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OnCoralContainer,
                                                    modifier = Modifier
                                                        .background(CoralContainer, SymptomTagShape10)
                                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteEntry("cycleLogs", log.id) },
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
