package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.IntakeStatus
import com.example.data.model.Medication
import com.example.data.model.ScheduleSlot
import com.example.notifications.ReminderScheduler
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TagChipWrapRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoLabelMedium
import com.example.ui.theme.MonoTitleSmall
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.ui.viewmodel.ScheduledDoseItem
import com.example.util.DateUtils

private val HISTORY_FILTER_LABELS = listOf("Все", "Пропуски", "Принято")
private val MedCardShape24 = RoundedCornerShape(24.dp)
private val MedCardShape20 = RoundedCornerShape(20.dp)
private val MedBannerShape18 = RoundedCornerShape(18.dp)
private val MedRowShape16 = RoundedCornerShape(16.dp)
private val MedBadgeShape12 = RoundedCornerShape(12.dp)
private val MedPillShape10 = RoundedCornerShape(10.dp)
private val MedProgressShape8 = RoundedCornerShape(8.dp)

@Composable
fun MedicationPillboxTab(
    data: HealthDashboardData,
    onAddMedication: () -> Unit,
    onEditMedication: (Medication) -> Unit,
    onRecordDoseStatus: (ScheduledDoseItem, IntakeStatus, String?) -> Unit,
    onRecordAsNeededIntake: (Medication) -> Unit,
    onToggleMedicationReminder: (Medication, Boolean) -> Unit,
    onSetMedicationPaused: (Medication, Boolean) -> Unit,
    onRestockMedication: (Medication, Double) -> Unit,
    onDeleteMedication: (Medication) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    var skipTargetDose by remember { mutableStateOf<ScheduledDoseItem?>(null) }
    var restockTargetMed by remember { mutableStateOf<Medication?>(null) }
    var deleteTargetMed by remember { mutableStateOf<Medication?>(null) }
    var historyFilterIndex by remember { mutableIntStateOf(0) } // 0 = Все, 1 = Пропуски, 2 = Принято

    val dosesBySlot = data.dosesBySlot

    val filteredHistory = when (historyFilterIndex) {
        1 -> data.skippedMedicationIntakes
        2 -> data.takenMedicationIntakes
        else -> data.recentMedicationIntakes
    }

    val summary = data.medicationDaySummary

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Daily Pillbox Progress Header
        item(key = "pillbox_progress_header", contentType = "pillbox_hero") {
            Card(
                shape = MedCardShape24,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Таблетница • ${DateUtils.formatDisplayDate(data.selectedDateKey)}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (summary.totalScheduledDoses > 0) {
                                    "Принято ${summary.takenCount} из ${summary.totalScheduledDoses} доз"
                                } else {
                                    "Добавьте препараты с точным временем приёма"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onAddMedication,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberMedication,
                                contentColor = OnAmberContainer
                            ),
                            modifier = Modifier.testTag("add_medication_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Препарат")
                        }
                    }

                    if (summary.totalScheduledDoses > 0) {
                        val progress = (summary.takenCount.toFloat() / summary.totalScheduledDoses.toFloat())
                            .coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(MedProgressShape8),
                            color = SageNutrition,
                            trackColor = AmberContainer
                        )
                    }

                    TagChipWrapRow(
                        horizontalSpacing = 8.dp,
                        verticalSpacing = 6.dp
                    ) {
                        SummaryStatPill(
                            label = "Принято: ${summary.takenCount}",
                            containerColor = SageContainer,
                            contentColor = SageNutrition
                        )
                        SummaryStatPill(
                            label = "Ожидает: ${summary.pendingCount}",
                            containerColor = AmberContainer,
                            contentColor = OnAmberContainer
                        )
                        if (summary.skippedCount > 0) {
                            SummaryStatPill(
                                label = "Пропущено: ${summary.skippedCount}",
                                containerColor = CoralContainer,
                                contentColor = CoralSecondary
                            )
                        }
                        SummaryStatPill(
                            label = "Режим 7д: ${summary.adherence7DaysPercent}%",
                            containerColor = MintContainer,
                            contentColor = MintPrimary
                        )
                    }
                }
            }
        }

        // 2. Low-Stock Refill Warning Banner
        if (data.lowStockMedications.isNotEmpty()) {
            item(key = "pillbox_low_stock", contentType = "alert_banner") {
                Card(
                    shape = MedCardShape20,
                    colors = CardDefaults.cardColors(containerColor = CoralContainer.copy(alpha = 0.65f)),
                    border = BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = "Низкий остаток",
                                tint = CoralSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Пора пополнить запас",
                                style = MaterialTheme.typography.titleSmall,
                                color = CoralSecondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        data.lowStockMedications.forEach { med ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(med.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Осталось: ${med.formatStockLabel() ?: "0"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                TextButton(
                                    onClick = { restockTargetMed = med },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("Пополнить", color = CoralSecondary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Empty State (when no active meds at all)
        if (data.activeMedications.isEmpty()) {
            item(key = "pillbox_empty", contentType = "empty_card") {
                EmptyModuleCard(
                    icon = Icons.Filled.Medication,
                    title = "Таблетница пока пуста",
                    description = "Добавьте лекарства или витамины: укажите форму выпуска, привязку к еде, несколько приёмов в день, курс и остаток в упаковке.",
                    accentColor = AmberMedication
                )
            }
        }

        // 4. Time-of-Day Grouped Doses (Утро, День, Вечер, Перед сном)
        dosesBySlot.forEach { slotGroup ->
            val slot = slotGroup.slot
            val slotDoses = slotGroup.doses
            val doneCount = slotGroup.takenCount
            item(key = "slot_header_${slot.name}", contentType = "slot_header") {
                val slotIcon = slotIcon(slot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AmberContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(slotIcon, contentDescription = null, tint = AmberMedication, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = slot.labelRu,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = MedBadgeShape12,
                        color = if (doneCount == slotDoses.size) SageContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "$doneCount/${slotDoses.size}",
                            style = MonoLabelMedium,
                            color = if (doneCount == slotDoses.size) SageNutrition else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            items(
                items = slotDoses,
                key = { "${it.medication.id}_${it.doseTime}" },
                contentType = { "dose_schedule_card" }
            ) { doseItem ->
                DoseScheduleCard(
                    doseItem = doseItem,
                    onMarkTaken = { onRecordDoseStatus(doseItem, IntakeStatus.TAKEN, null) },
                    onResetPending = { onRecordDoseStatus(doseItem, IntakeStatus.PENDING, null) },
                    onOpenSkipDialog = { skipTargetDose = doseItem },
                    onEditMedication = { onEditMedication(doseItem.medication) },
                    onRestockMedication = { restockTargetMed = doseItem.medication },
                    onToggleReminder = {
                        val med = doseItem.medication
                        val nextState = !med.reminderEnabled
                        if (nextState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        ReminderScheduler.scheduleMedicationReminders(
                            context = context,
                            medicationId = med.id,
                            medicationName = med.name,
                            dosage = med.dosage,
                            unitsLabel = med.formatUnitsPerIntake(),
                            mealTimingLabel = med.resolvedMealTiming().labelRu,
                            doseTimes = med.resolvedDoseTimes(),
                            enabled = nextState && !med.paused
                        )
                        onToggleMedicationReminder(med, nextState)
                    },
                    onPauseMedication = {
                        val med = doseItem.medication
                        ReminderScheduler.cancelMedicationReminder(context, med.id)
                        onSetMedicationPaused(med, true)
                    },
                    onDeleteMedication = { deleteTargetMed = doseItem.medication }
                )
            }
        }

        // 5. As Needed (По необходимости / PRN)
        if (data.asNeededMedications.isNotEmpty()) {
            item(key = "pillbox_prn_header", contentType = "section_header") {
                SectionHeader(
                    title = "По необходимости",
                    subtitle = "Препараты без фиксированного времени приёма"
                )
            }
            items(
                items = data.asNeededMedications,
                key = { "prn_${it.id}" },
                contentType = { "prn_card" }
            ) { med ->
                val prnCountToday = data.prnTakenCountByMedId[med.id] ?: 0
                AsNeededMedicationCard(
                    medication = med,
                    takenTodayCount = prnCountToday,
                    onLogIntake = { onRecordAsNeededIntake(med) },
                    onEdit = { onEditMedication(med) },
                    onRestock = { restockTargetMed = med },
                    onPause = { onSetMedicationPaused(med, true) },
                    onDelete = { deleteTargetMed = med }
                )
            }
        }

        // 6. Adherence & Skip History Log
        if (data.allMedications.isNotEmpty() || data.recentMedicationIntakes.isNotEmpty()) {
            item(key = "pillbox_history_header", contentType = "history_filter_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Журнал приёмов и пропусков",
                        subtitle = "История последних отметок и причин пропусков"
                    )
                    TagChipWrapRow(horizontalSpacing = 8.dp, verticalSpacing = 4.dp) {
                        HISTORY_FILTER_LABELS.forEachIndexed { idx, label ->
                            FilterChip(
                                selected = historyFilterIndex == idx,
                                onClick = { historyFilterIndex = idx },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            if (filteredHistory.isEmpty()) {
                item(key = "pillbox_history_empty", contentType = "empty_card") {
                    Surface(
                        shape = MedBannerShape18,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = if (historyFilterIndex == 1) "Пропусков приёма не зафиксировано" else "История отметок пока пуста",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = filteredHistory.take(15),
                    key = { "hist_${it.id}" },
                    contentType = { "history_row" }
                ) { intake ->
                    val status = intake.resolvedStatus()
                    val isSkipped = status == IntakeStatus.SKIPPED
                    Surface(
                        shape = MedRowShape16,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (isSkipped) CoralContainer else SageContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isSkipped) Icons.Filled.Close else Icons.Filled.Check,
                                    contentDescription = status.labelRu,
                                    tint = if (isSkipped) CoralSecondary else SageNutrition,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = intake.medicationName,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                val slotLabel = intake.doseTime.takeIf { it.isNotBlank() }?.let { " • доза $it" } ?: ""
                                val actionLabel = if (isSkipped) {
                                    "Пропущено" + (intake.skipReason?.let { " ($it)" } ?: "")
                                } else {
                                    "Принято в ${intake.takenTimeLabel.ifBlank { "—" }}"
                                }
                                Text(
                                    text = "${DateUtils.formatDisplayDate(intake.dateKey)}$slotLabel • $actionLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSkipped) CoralSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Paused or Completed Courses
        if (data.pausedOrCompletedMedications.isNotEmpty()) {
            item(key = "pillbox_paused_header", contentType = "section_header") {
                SectionHeader(
                    title = "На паузе и завершённые",
                    subtitle = "Сохраняются настройки курса и история"
                )
            }
            items(
                items = data.pausedOrCompletedMedications,
                key = { "paused_${it.id}" },
                contentType = { "paused_row" }
            ) { med ->
                val completed = med.hasCourseCompleted(data.selectedDateKey)
                Surface(
                    shape = MedBannerShape18,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(med.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = buildString {
                                    append("${med.dosage} • ${med.resolvedForm().labelRu}")
                                    append(if (completed) " • Курс завершён" else " • На паузе")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!completed) {
                            IconButton(
                                onClick = {
                                    if (med.reminderEnabled) {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                        ) {
                                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                        ReminderScheduler.scheduleMedicationReminders(
                                            context = context,
                                            medicationId = med.id,
                                            medicationName = med.name,
                                            dosage = med.dosage,
                                            unitsLabel = med.formatUnitsPerIntake(),
                                            mealTimingLabel = med.resolvedMealTiming().labelRu,
                                            doseTimes = med.resolvedDoseTimes(),
                                            enabled = true
                                        )
                                    }
                                    onSetMedicationPaused(med, false)
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    Icons.Filled.PlayCircleOutline,
                                    contentDescription = "Возобновить приём",
                                    tint = MintPrimary
                                )
                            }
                        }
                        IconButton(
                            onClick = { onEditMedication(med) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Редактировать")
                        }
                        IconButton(
                            onClick = { deleteTargetMed = med },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = CoralSecondary)
                        }
                    }
                }
            }
        }
    }

    // Dialog: Skip Reason
    skipTargetDose?.let { dose ->
        SkipDoseDialog(
            doseItem = dose,
            onDismiss = { skipTargetDose = null },
            onConfirmSkip = { reason ->
                onRecordDoseStatus(dose, IntakeStatus.SKIPPED, reason)
                skipTargetDose = null
            }
        )
    }

    // Dialog: Restock Medication
    restockTargetMed?.let { med ->
        RestockMedicationDialog(
            medication = med,
            onDismiss = { restockTargetMed = null },
            onConfirmRestock = { amount ->
                onRestockMedication(med, amount)
                restockTargetMed = null
            }
        )
    }

    // Dialog: Delete Confirmation
    deleteTargetMed?.let { med ->
        AlertDialog(
            onDismissRequest = { deleteTargetMed = null },
            title = { Text("Удалить препарат?") },
            text = { Text("«${med.name}» будет удалён из расписания, а системные напоминания отключены.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        ReminderScheduler.cancelMedicationReminder(context, med.id)
                        onDeleteMedication(med)
                        deleteTargetMed = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Удалить", color = CoralSecondary)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTargetMed = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun DoseScheduleCard(
    doseItem: ScheduledDoseItem,
    onMarkTaken: () -> Unit,
    onResetPending: () -> Unit,
    onOpenSkipDialog: () -> Unit,
    onEditMedication: () -> Unit,
    onRestockMedication: () -> Unit,
    onToggleReminder: () -> Unit,
    onPauseMedication: () -> Unit,
    onDeleteMedication: () -> Unit
) {
    val med = doseItem.medication
    val status = doseItem.status
    var menuExpanded by remember { mutableStateOf(false) }

    val cardColor = when (status) {
        IntakeStatus.TAKEN -> SageContainer.copy(alpha = 0.42f)
        IntakeStatus.SKIPPED -> CoralContainer.copy(alpha = 0.35f)
        IntakeStatus.PENDING -> MaterialTheme.colorScheme.surface
    }
    val borderStroke = when (status) {
        IntakeStatus.TAKEN -> BorderStroke(1.dp, SageNutrition.copy(alpha = 0.35f))
        IntakeStatus.SKIPPED -> BorderStroke(1.dp, CoralSecondary.copy(alpha = 0.35f))
        IntakeStatus.PENDING -> null
    }

    Card(
        shape = MedCardShape20,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        border = borderStroke,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dose_card_${med.id}_${doseItem.doseTime}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = MedBadgeShape12,
                    color = when (status) {
                        IntakeStatus.TAKEN -> SageContainer
                        IntakeStatus.SKIPPED -> CoralContainer
                        IntakeStatus.PENDING -> AmberContainer
                    }
                ) {
                    Text(
                        text = doseItem.doseTime,
                        style = MonoTitleSmall,
                        color = when (status) {
                            IntakeStatus.TAKEN -> SageNutrition
                            IntakeStatus.SKIPPED -> CoralSecondary
                            IntakeStatus.PENDING -> OnAmberContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = med.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${med.dosage} • ${med.formatUnitsPerIntake()} (${med.resolvedForm().labelRu})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleReminder,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (med.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                        contentDescription = "Напоминания",
                        tint = if (med.reminderEnabled) MintPrimary else MaterialTheme.colorScheme.outline
                    )
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("med_menu_${med.id}_${doseItem.doseTime}")
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Управление препаратом")
                    }
                    if (menuExpanded) {
                        DropdownMenu(
                            expanded = true,
                            onDismissRequest = { menuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Редактировать") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onEditMedication()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Пополнить запас") },
                                leadingIcon = { Icon(Icons.Filled.Inventory2, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onRestockMedication()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Поставить на паузу") },
                                leadingIcon = { Icon(Icons.Filled.PauseCircleOutline, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onPauseMedication()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Удалить", color = CoralSecondary) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CoralSecondary) },
                                onClick = {
                                    menuExpanded = false
                                    onDeleteMedication()
                                }
                            )
                        }
                    }
                }
            }

            // Metadata Badges: Meal timing, Course Day, Stock Remaining
            TagChipWrapRow(
                horizontalSpacing = 6.dp,
                verticalSpacing = 6.dp
            ) {
                MetaPill(
                    icon = Icons.Filled.Restaurant,
                    text = med.resolvedMealTiming().labelRu,
                    containerColor = MintContainer.copy(alpha = 0.7f),
                    contentColor = MintPrimary
                )
                doseItem.courseProgress?.let { (day, total) ->
                    MetaPill(
                        icon = Icons.Filled.Schedule,
                        text = "Курс: день $day/$total",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                med.formatStockLabel()?.let { stockLabel ->
                    val low = med.hasLowStock()
                    MetaPill(
                        icon = Icons.Filled.Inventory2,
                        text = if (low) "Мало: $stockLabel" else "Запас: $stockLabel",
                        containerColor = if (low) CoralContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (low) CoralSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            med.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Action Controls
            when (status) {
                IntakeStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onMarkTaken,
                            colors = ButtonDefaults.buttonColors(containerColor = SageNutrition),
                            modifier = Modifier
                                .weight(1.3f)
                                .minimumInteractiveComponentSize()
                                .testTag("take_dose_${med.id}_${doseItem.doseTime}")
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Принять")
                        }
                        OutlinedButton(
                            onClick = onOpenSkipDialog,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("skip_dose_${med.id}_${doseItem.doseTime}")
                        ) {
                            Text("Пропуск")
                        }
                    }
                }
                IntakeStatus.TAKEN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Принято в ${doseItem.intake?.takenTimeLabel?.ifBlank { "—" } ?: "—"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SageNutrition
                            )
                        }
                        TextButton(
                            onClick = onResetPending,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Отменить")
                        }
                    }
                }
                IntakeStatus.SKIPPED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Пропущено",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralSecondary
                            )
                            doseItem.intake?.skipReason?.takeIf { it.isNotBlank() }?.let { reason ->
                                Text(
                                    text = reason,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = onMarkTaken,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Принять", color = SageNutrition)
                            }
                            TextButton(
                                onClick = onResetPending,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Сбросить")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AsNeededMedicationCard(
    medication: Medication,
    takenTodayCount: Int,
    onLogIntake: () -> Unit,
    onEdit: () -> Unit,
    onRestock: () -> Unit,
    onPause: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = MedCardShape20,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AmberContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Medication, contentDescription = null, tint = AmberMedication)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(medication.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${medication.dosage} • ${medication.formatUnitsPerIntake()} • Сегодня приёмов: $takenTodayCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Меню препарата")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Редактировать") },
                            onClick = { menuExpanded = false; onEdit() }
                        )
                        DropdownMenuItem(
                            text = { Text("Пополнить запас") },
                            onClick = { menuExpanded = false; onRestock() }
                        )
                        DropdownMenuItem(
                            text = { Text("Поставить на паузу") },
                            onClick = { menuExpanded = false; onPause() }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить", color = CoralSecondary) },
                            onClick = { menuExpanded = false; onDelete() }
                        )
                    }
                }
            }
            TagChipWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 6.dp) {
                MetaPill(
                    icon = Icons.Filled.Restaurant,
                    text = medication.resolvedMealTiming().labelRu,
                    containerColor = MintContainer.copy(alpha = 0.7f),
                    contentColor = MintPrimary
                )
                medication.formatStockLabel()?.let { stockLabel ->
                    val low = medication.hasLowStock()
                    MetaPill(
                        icon = Icons.Filled.Inventory2,
                        text = if (low) "Мало: $stockLabel" else "Запас: $stockLabel",
                        containerColor = if (low) CoralContainer else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (low) CoralSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onLogIntake,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AmberMedication,
                    contentColor = OnAmberContainer
                ),
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Записать приём сейчас")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkipDoseDialog(
    doseItem: ScheduledDoseItem,
    onDismiss: () -> Unit,
    onConfirmSkip: (String?) -> Unit
) {
    val quickReasons = listOf(
        "Забыл(а)",
        "Не было с собой",
        "Пропустил(а) приём пищи",
        "Плохое самочувствие",
        "По назначению врача"
    )
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Пропуск: ${doseItem.medication.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Доза на ${doseItem.doseTime}. Выберите или укажите причину для журнала:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickReasons.forEach { preset ->
                        FilterChip(
                            selected = reason == preset,
                            onClick = { reason = if (reason == preset) "" else preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(120) },
                    label = { Text("Свой комментарий (необязательно)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSkip(reason.ifBlank { null }) },
                colors = ButtonDefaults.buttonColors(containerColor = CoralSecondary),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Подтвердить пропуск")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("Отмена")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestockMedicationDialog(
    medication: Medication,
    onDismiss: () -> Unit,
    onConfirmRestock: (Double) -> Unit
) {
    var addText by remember { mutableStateOf("30") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val presets = listOf(10, 20, 30, 60)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Пополнить запас") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${medication.name} • сейчас: ${medication.formatStockLabel() ?: "не задано"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { count ->
                        FilterChip(
                            selected = addText == count.toString(),
                            onClick = {
                                addText = count.toString()
                                errorMsg = null
                            },
                            label = { Text("+$count ${medication.resolvedForm().unitLabelRu}") }
                        )
                    }
                }
                OutlinedTextField(
                    value = addText,
                    onValueChange = {
                        addText = it.replace(',', '.')
                        errorMsg = null
                    },
                    label = { Text("Добавить (${medication.resolvedForm().unitLabelRu})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = errorMsg != null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = addText.trim().toDoubleOrNull()
                    if (amount == null || amount !in 0.25..5000.0) {
                        errorMsg = "Введите количество от 0.25 до 5000"
                    } else {
                        errorMsg = null
                        onConfirmRestock(amount)
                    }
                },
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("Добавить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("Отмена")
            }
        }
    )
}

@Composable
private fun SummaryStatPill(
    label: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(shape = MedBadgeShape12, color = containerColor) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun MetaPill(
    icon: ImageVector,
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(shape = MedPillShape10, color = containerColor) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, color = contentColor)
        }
    }
}

private fun slotIcon(slot: ScheduleSlot): ImageVector = when (slot) {
    ScheduleSlot.MORNING -> Icons.Filled.WbTwilight
    ScheduleSlot.AFTERNOON -> Icons.Filled.WbSunny
    ScheduleSlot.EVENING -> Icons.Filled.NightsStay
    ScheduleSlot.BEDTIME -> Icons.Filled.Bedtime
    ScheduleSlot.AS_NEEDED -> Icons.Filled.Medication
}
