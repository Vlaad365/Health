package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ScheduledWorkoutSlot
import com.example.data.model.TrainerUserState
import com.example.data.model.WorkoutPlan
import com.example.data.model.WorkoutSession
import com.example.data.trainer.TrainerAnalyticsEngine
import com.example.data.trainer.WorkoutCatalog
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoTitleMedium
import com.example.ui.theme.MonoTitleSmall
import com.example.ui.theme.OnAmberContainer
import com.example.util.DateUtils

private val weekDayShortLabels = listOf(1 to "Пн", 2 to "Вт", 3 to "Ср", 4 to "Чт", 5 to "Пт", 6 to "Сб", 7 to "Вс")
private val CalCardShape22 = RoundedCornerShape(22.dp)
private val CalDayShape16 = RoundedCornerShape(16.dp)
private val CalBtnShape14 = RoundedCornerShape(14.dp)

@androidx.compose.runtime.Immutable
private data class CalendarDayCell(
    val key: String,
    val dayLabel: String,
    val dayNum: String,
    val hasScheduled: Boolean,
    val isDone: Boolean
)

/**
 * Fully virtualized Trainer Calendar items emitted into the parent LazyColumn.
 */
fun LazyListScope.trainerCalendarItems(
    trainerState: TrainerUserState,
    savedPlans: List<WorkoutPlan>,
    sessions: List<WorkoutSession>,
    todayKey: String,
    selectedDayOffset: Int,
    onSelectDayOffset: (Int) -> Unit,
    calendarDaysRowState: LazyListState,
    onOpenAddSlot: (selectedDateKey: String, selectedDow: Long) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onSaveReminders: (enabled: Boolean, hour: Long, minute: Long, days: List<Long>) -> Unit
) {
    val allPlans = (savedPlans + WorkoutCatalog.presets)
        .distinctBy { it.id.ifBlank { "${it.title}_${it.category}" } }
    val plansById = allPlans.associateBy { it.id }

    val weekDateKeys = (0..13).map { DateUtils.shiftDateKey(todayKey, it) }
    val selectedDateKey = weekDateKeys.getOrElse(selectedDayOffset) { todayKey }
    val selectedDow = TrainerAnalyticsEngine.isoDayOfWeek(selectedDateKey).toLong()
    val completedDateSet = sessions.map { it.dateKey }.toSet()

    val dayCells = weekDateKeys.map { key ->
        val dow = TrainerAnalyticsEngine.isoDayOfWeek(key)
        CalendarDayCell(
            key = key,
            dayLabel = weekDayShortLabels.firstOrNull { it.first == dow }?.second ?: "",
            dayNum = key.takeLast(2),
            hasScheduled = trainerState.scheduledSlots.any {
                (!it.isRecurring && it.dateKey == key) || (it.isRecurring && it.dayOfWeek == dow.toLong())
            },
            isDone = key in completedDateSet
        )
    }
    val slotsForSelectedDay = trainerState.scheduledSlots.filter { slot ->
        (!slot.isRecurring && slot.dateKey == selectedDateKey) ||
            (slot.isRecurring && slot.dayOfWeek == selectedDow)
    }.sortedBy { it.timeLabel }

    item(key = "calendar_planner_header", contentType = "calendar_planner") {
        Card(
            shape = CalCardShape22,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MintPrimary)
                        Text("План на 2 недели", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onOpenAddSlot(selectedDateKey, selectedDow) },
                        shape = CalBtnShape14,
                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("calendar_add_slot_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("План", style = MaterialTheme.typography.labelMedium)
                    }
                }

                LazyRow(
                    state = calendarDaysRowState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        items = dayCells,
                        key = { _, cell -> cell.key },
                        contentType = { _, _ -> "calendar_day_cell" }
                    ) { idx, cell ->
                        val isSelected = idx == selectedDayOffset
                        Surface(
                            shape = CalDayShape16,
                            color = when {
                                isSelected -> MintPrimary
                                cell.isDone -> MintContainer.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CalDayShape16)
                                .clickable { onSelectDayOffset(idx) }
                                .testTag("calendar_day_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = cell.dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = cell.dayNum,
                                    style = MonoTitleSmall,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (cell.hasScheduled) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else AmberMedication)
                                        )
                                    }
                                    if (cell.isDone) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else MintPrimary)
                                        )
                                    }
                                    if (!cell.hasScheduled && !cell.isDone) {
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                Text(
                    text = if (selectedDayOffset == 0) "Сегодня • ${DateUtils.shortDateLabel(selectedDateKey)}"
                    else DateUtils.shortDateLabel(selectedDateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (slotsForSelectedDay.isEmpty()) {
                    Surface(
                        shape = CalDayShape16,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("На этот день тренировок нет", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Нажмите «+ План», чтобы добавить программу на эту дату или повторять её еженедельно.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (slotsForSelectedDay.isNotEmpty()) {
        items(
            items = slotsForSelectedDay,
            key = { "cal_slot_${it.id}" },
            contentType = { "calendar_slot_row" }
        ) { slot ->
            val plan = plansById[slot.planId]
            val isCompletedDay = selectedDateKey in completedDateSet
            Surface(
                shape = CalDayShape16,
                color = if (plan != null) plan.resolvedCategory().containerColor().copy(alpha = 0.45f)
                else MintContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isCompletedDay) Icons.Filled.CheckCircle
                            else if (slot.isRecurring) Icons.Filled.Repeat else Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MintPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slot.planTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = "${slot.timeLabel} • " + if (slot.isRecurring) "Каждую неделю" else "Разовая запись",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (plan != null) {
                        IconButton(
                            onClick = { onStartWorkout(plan) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Начать тренировку", tint = MintPrimary)
                        }
                    }
                    IconButton(
                        onClick = { onRemoveSlot(slot.id) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    item(key = "calendar_reminders_card", contentType = "calendar_reminders") {
        WorkoutReminderCard(
            trainerState = trainerState,
            onSaveReminders = onSaveReminders
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarAddSlotDialogHost(
    savedPlans: List<WorkoutPlan>,
    dateKey: String,
    dayOfWeek: Long,
    onSave: (ScheduledWorkoutSlot) -> Unit,
    onDismiss: () -> Unit
) {
    val allPlans = remember(savedPlans) {
        (savedPlans + WorkoutCatalog.presets).distinctBy { it.id.ifBlank { "${it.title}_${it.category}" } }
    }
    AddScheduleSlotSheet(
        allPlans = allPlans,
        dateKey = dateKey,
        dayOfWeek = dayOfWeek,
        onSave = onSave,
        onDismiss = onDismiss
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrainerCalendarSection(
    trainerState: TrainerUserState,
    savedPlans: List<WorkoutPlan>,
    sessions: List<WorkoutSession>,
    todayKey: String,
    onAddSlot: (ScheduledWorkoutSlot) -> Unit,
    onRemoveSlot: (String) -> Unit,
    onStartWorkout: (WorkoutPlan) -> Unit,
    onSaveReminders: (enabled: Boolean, hour: Long, minute: Long, days: List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val allPlans = remember(savedPlans) {
        (savedPlans + WorkoutCatalog.presets).distinctBy { it.id.ifBlank { "${it.title}_${it.category}" } }
    }
    val plansById = remember(allPlans) { allPlans.associateBy { it.id } }

    var selectedDayOffset by rememberSaveable { mutableIntStateOf(0) }
    val weekDateKeys = remember(todayKey) { (0..13).map { DateUtils.shiftDateKey(todayKey, it) } }
    val selectedDateKey = weekDateKeys.getOrElse(selectedDayOffset) { todayKey }
    val selectedDow = remember(selectedDateKey) { TrainerAnalyticsEngine.isoDayOfWeek(selectedDateKey).toLong() }

    val completedDateSet = remember(sessions) { sessions.map { it.dateKey }.toSet() }
    val dayCells = remember(weekDateKeys, trainerState.scheduledSlots, completedDateSet) {
        weekDateKeys.map { key ->
            val dow = TrainerAnalyticsEngine.isoDayOfWeek(key)
            CalendarDayCell(
                key = key,
                dayLabel = weekDayShortLabels.firstOrNull { it.first == dow }?.second ?: "",
                dayNum = key.takeLast(2),
                hasScheduled = trainerState.scheduledSlots.any {
                    (!it.isRecurring && it.dateKey == key) || (it.isRecurring && it.dayOfWeek == dow.toLong())
                },
                isDone = key in completedDateSet
            )
        }
    }
    val slotsForSelectedDay = remember(trainerState.scheduledSlots, selectedDateKey, selectedDow) {
        trainerState.scheduledSlots.filter { slot ->
            (!slot.isRecurring && slot.dateKey == selectedDateKey) ||
                (slot.isRecurring && slot.dayOfWeek == selectedDow)
        }.sortedBy { it.timeLabel }
    }

    var showAddSlotSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 14-day horizontal planner strip
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MintPrimary)
                        Text("План на 2 недели", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { showAddSlotSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MintPrimary, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("calendar_add_slot_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("План", style = MaterialTheme.typography.labelMedium)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dayCells.forEachIndexed { idx, cell ->
                        val isSelected = idx == selectedDayOffset
                        val dayLabel = cell.dayLabel
                        val dayNum = cell.dayNum
                        val hasScheduled = cell.hasScheduled
                        val isDone = cell.isDone

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                isSelected -> MintPrimary
                                isDone -> MintContainer.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedDayOffset = idx }
                                .testTag("calendar_day_$idx")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = dayNum,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (hasScheduled) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else AmberMedication)
                                        )
                                    }
                                    if (isDone) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else MintPrimary)
                                        )
                                    }
                                    if (!hasScheduled && !isDone) {
                                        Spacer(Modifier.height(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Selected day agenda
                Text(
                    text = if (selectedDayOffset == 0) "Сегодня • ${DateUtils.shortDateLabel(selectedDateKey)}"
                    else DateUtils.shortDateLabel(selectedDateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (slotsForSelectedDay.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("На этот день тренировок нет", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Нажмите «+ План», чтобы добавить программу на эту дату или повторять её еженедельно.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    slotsForSelectedDay.forEach { slot ->
                        val plan = plansById[slot.planId]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (plan != null) plan.resolvedCategory().containerColor().copy(alpha = 0.45f)
                            else MintContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (selectedDateKey in completedDateSet) Icons.Filled.CheckCircle
                                        else if (slot.isRecurring) Icons.Filled.Repeat else Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = MintPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.planTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${slot.timeLabel} • " + if (slot.isRecurring) "Каждую неделю" else "Разовая запись",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (plan != null) {
                                    IconButton(
                                        onClick = { onStartWorkout(plan) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = "Начать тренировку", tint = MintPrimary)
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveSlot(slot.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Smart reminders card
        WorkoutReminderCard(
            trainerState = trainerState,
            onSaveReminders = onSaveReminders
        )
    }

    if (showAddSlotSheet) {
        AddScheduleSlotSheet(
            allPlans = allPlans,
            dateKey = selectedDateKey,
            dayOfWeek = selectedDow,
            onSave = { slot ->
                onAddSlot(slot)
                showAddSlotSheet = false
            },
            onDismiss = { showAddSlotSheet = false }
        )
    }
}

@Composable
private fun WorkoutReminderCard(
    trainerState: TrainerUserState,
    onSaveReminders: (enabled: Boolean, hour: Long, minute: Long, days: List<Long>) -> Unit
) {
    val context = LocalContext.current
    var enabled by remember(trainerState.reminderEnabled) { mutableStateOf(trainerState.reminderEnabled) }
    var hour by remember(trainerState.reminderHour) { mutableIntStateOf(trainerState.reminderHour.toInt().coerceIn(0, 23)) }
    var minute by remember(trainerState.reminderMinute) { mutableIntStateOf(trainerState.reminderMinute.toInt().coerceIn(0, 59)) }
    var selectedDays by remember(trainerState.reminderDays) {
        mutableStateOf(trainerState.reminderDays.toSet().ifEmpty { setOf(1L, 3L, 5L) })
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        enabled = granted
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(AmberContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = OnAmberContainer, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Умные напоминания", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Локальные уведомления в выбранные дни",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { wantEnabled ->
                        if (wantEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                enabled = true
                            } else {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        } else {
                            enabled = wantEnabled
                        }
                    },
                    modifier = Modifier.testTag("workout_reminder_switch")
                )
            }

            if (enabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Время сигнала", style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        IconButton(
                            onClick = {
                                val total = (hour * 60 + minute - 30 + 1440) % 1440
                                hour = total / 60
                                minute = total % 60
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "-30 мин")
                        }
                        Text(
                            text = "%02d:%02d".format(hour, minute),
                            style = MonoTitleMedium,
                            color = MintPrimary
                        )
                        IconButton(
                            onClick = {
                                val total = (hour * 60 + minute + 30) % 1440
                                hour = total / 60
                                minute = total % 60
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "+30 мин")
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDayShortLabels.forEach { (iso, label) ->
                        val active = iso.toLong() in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active && selectedDays.size > 1) {
                                    selectedDays - iso.toLong()
                                } else {
                                    selectedDays + iso.toLong()
                                }
                            },
                            label = { Text(label) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        )
                    }
                }
            }

            Button(
                onClick = {
                    onSaveReminders(enabled, hour.toLong(), minute.toLong(), selectedDays.sorted())
                },
                colors = ButtonDefaults.buttonColors(containerColor = LavenderTertiary, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_workout_reminders_btn")
            ) {
                Text(if (enabled) "Сохранить напоминания" else "Отключить уведомления")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddScheduleSlotSheet(
    allPlans: List<WorkoutPlan>,
    dateKey: String,
    dayOfWeek: Long,
    onSave: (ScheduledWorkoutSlot) -> Unit,
    onDismiss: () -> Unit
) {
    var recurring by remember { mutableStateOf(false) }
    var hour by remember { mutableIntStateOf(9) }
    var minute by remember { mutableIntStateOf(0) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить в календарь", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Дата: ${DateUtils.shortDateLabel(dateKey)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !recurring,
                        onClick = { recurring = false },
                        label = { Text("Один раз") }
                    )
                    FilterChip(
                        selected = recurring,
                        onClick = { recurring = true },
                        label = { Text("Каждую нед.") }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        val t = (hour * 60 + minute - 30 + 1440) % 1440
                        hour = t / 60; minute = t % 60
                    }) { Text("−") }
                    Text(
                        "%02d:%02d".format(hour, minute),
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold)
                    )
                    TextButton(onClick = {
                        val t = (hour * 60 + minute + 30) % 1440
                        hour = t / 60; minute = t % 60
                    }) { Text("+") }
                }
            }

            Text("Выберите тренировку:", style = MaterialTheme.typography.labelLarge)
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(allPlans, key = { it.id.ifBlank { "${it.title}_${it.category}" } }) { plan ->
                    val cat = plan.resolvedCategory()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cat.containerColor().copy(alpha = 0.4f),
                        onClick = {
                            onSave(
                                ScheduledWorkoutSlot(
                                    id = "slot_${System.currentTimeMillis()}",
                                    planId = plan.id,
                                    planTitle = plan.title,
                                    category = plan.category,
                                    dateKey = if (recurring) "" else dateKey,
                                    dayOfWeek = if (recurring) dayOfWeek else 0L,
                                    isRecurring = recurring,
                                    timeLabel = "%02d:%02d".format(hour, minute)
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(cat.iconVector(), contentDescription = null, tint = cat.accentColor(), modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${cat.shortLabelRu} • ${plan.durationMinutes} мин • ${plan.exercises.size} упр.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Filled.Add, contentDescription = "Добавить", tint = MintPrimary)
                        }
                    }
                }
            }
        }
    }
}
