package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.MealTiming
import com.example.data.model.Medication
import com.example.data.model.MedicationForm
import com.example.data.model.MedicationScheduleType
import com.example.ui.theme.JetBrainsMonoFontFamily

data class MedicationFormInput(
    val name: String,
    val dosage: String,
    val form: MedicationForm,
    val mealTiming: MealTiming,
    val scheduleType: MedicationScheduleType,
    val doseTimes: List<String>,
    val doseUnitsPerIntake: Double,
    val courseDays: Long?,
    val startDateKey: String?,
    val stockRemaining: Double?,
    val lowStockThreshold: Double?,
    val reminderEnabled: Boolean,
    val note: String?
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMedicationSheet(
    existingMedication: Medication? = null,
    defaultDateKey: String,
    onDismiss: () -> Unit,
    onSave: (MedicationFormInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = existingMedication != null

    var name by remember(existingMedication) { mutableStateOf(existingMedication?.name ?: "") }
    var dosage by remember(existingMedication) { mutableStateOf(existingMedication?.dosage ?: "500 мг") }
    var form by remember(existingMedication) {
        mutableStateOf(existingMedication?.resolvedForm() ?: MedicationForm.TABLET)
    }
    var unitsText by remember(existingMedication) {
        mutableStateOf(
            existingMedication?.let { Medication.formatQuantity(it.doseUnitsPerIntake) } ?: "1"
        )
    }
    var mealTiming by remember(existingMedication) {
        mutableStateOf(existingMedication?.resolvedMealTiming() ?: MealTiming.AFTER_MEAL)
    }
    var scheduleType by remember(existingMedication) {
        mutableStateOf(existingMedication?.resolvedScheduleType() ?: MedicationScheduleType.SCHEDULED)
    }
    var doseTimes by remember(existingMedication) {
        val initial = existingMedication?.resolvedDoseTimes()?.takeIf { it.isNotEmpty() } ?: listOf("08:30")
        mutableStateOf(initial)
    }
    var newHourText by remember { mutableStateOf("20") }
    var newMinuteText by remember { mutableStateOf("00") }

    var courseDaysText by remember(existingMedication) {
        mutableStateOf(existingMedication?.courseDays?.toString() ?: "")
    }
    var stockText by remember(existingMedication) {
        mutableStateOf(existingMedication?.stockRemaining?.let { Medication.formatQuantity(it) } ?: "")
    }
    var lowThresholdText by remember(existingMedication) {
        mutableStateOf(existingMedication?.lowStockThreshold?.let { Medication.formatQuantity(it) } ?: "")
    }
    val context = LocalContext.current
    var reminderEnabled by remember(existingMedication) {
        mutableStateOf(existingMedication?.reminderEnabled ?: true)
    }
    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        reminderEnabled = granted
    }
    var note by remember(existingMedication) { mutableStateOf(existingMedication?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickTimePresets = listOf(
        "08:00" to "Утро 08:00",
        "13:00" to "День 13:00",
        "19:00" to "Вечер 19:00",
        "22:00" to "Сон 22:00"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isEditing) "Редактировать препарат" else "Новый препарат в таблетницу",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Название (напр. Витамин D3, Магний)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("med_name_input")
            )

            // Form factor
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Форма выпуска", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedicationForm.entries.forEach { item ->
                        FilterChip(
                            selected = form == item,
                            onClick = { form = item },
                            label = { Text(item.labelRu) }
                        )
                    }
                }
            }

            // Dosage + Units per intake
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = dosage,
                    onValueChange = { dosage = it },
                    label = { Text("Дозировка (напр. 500 мг)") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f).testTag("med_dosage_input")
                )
                OutlinedTextField(
                    value = unitsText,
                    onValueChange = { unitsText = it.replace(',', '.') },
                    label = { Text("За приём (${form.unitLabelRu})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // Meal timing
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Привязка к приёму пищи", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealTiming.entries.forEach { timing ->
                        FilterChip(
                            selected = mealTiming == timing,
                            onClick = { mealTiming = timing },
                            label = { Text(timing.labelRu) }
                        )
                    }
                }
            }

            // Schedule type
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Режим приёма", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MedicationScheduleType.entries.forEach { type ->
                        FilterChip(
                            selected = scheduleType == type,
                            onClick = { scheduleType = type },
                            label = { Text(type.labelRu) }
                        )
                    }
                }
            }

            // Multi-dose times section
            if (scheduleType == MedicationScheduleType.SCHEDULED) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Приёмы в течение дня (${doseTimes.size}/8)",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            doseTimes.forEach { time ->
                                InputChip(
                                    selected = true,
                                    onClick = {
                                        if (doseTimes.size > 1) {
                                            doseTimes = doseTimes - time
                                        } else {
                                            errorMsg = "Оставьте хотя бы одно время приёма"
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = time,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                        )
                                    },
                                    trailingIcon = if (doseTimes.size > 1) {
                                        { Icon(Icons.Filled.Close, contentDescription = "Убрать $time", modifier = Modifier.size(16.dp)) }
                                    } else null
                                )
                            }
                        }

                        Text("Быстро добавить время:", style = MaterialTheme.typography.labelMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            quickTimePresets.forEach { (time, label) ->
                                FilterChip(
                                    selected = time in doseTimes,
                                    onClick = {
                                        if (time in doseTimes) {
                                            if (doseTimes.size > 1) doseTimes = doseTimes - time
                                        } else if (doseTimes.size < 8) {
                                            doseTimes = (doseTimes + time).distinct().sorted()
                                        }
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newHourText,
                                onValueChange = { newHourText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Час") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = newMinuteText,
                                onValueChange = { newMinuteText = it.filter { c -> c.isDigit() }.take(2) },
                                label = { Text("Мин") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val h = newHourText.toIntOrNull()
                                    val m = newMinuteText.toIntOrNull()
                                    if (h == null || m == null || h !in 0..23 || m !in 0..59) {
                                        errorMsg = "Укажите час (0–23) и минуты (0–59)"
                                    } else if (doseTimes.size >= 8) {
                                        errorMsg = "Максимум 8 приёмов в день"
                                    } else {
                                        val formatted = "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
                                        doseTimes = (doseTimes + formatted).distinct().sorted()
                                        errorMsg = null
                                    }
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Добавить")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Уведомления на каждое время", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = reminderEnabled,
                                onCheckedChange = { enable ->
                                    if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                    ) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        reminderEnabled = enable
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Course & Stock section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Курс и контроль остатка (необязательно)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = courseDaysText,
                        onValueChange = { courseDaysText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Длительность курса (дней, 1–365)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it.replace(',', '.') },
                            label = { Text("Остаток (${form.unitLabelRu})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lowThresholdText,
                            onValueChange = { lowThresholdText = it.replace(',', '.') },
                            label = { Text("Напомнить при ≤") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Комментарий (напр. запить водой)") },
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanDosage = dosage.trim()
                    val units = unitsText.trim().toDoubleOrNull()
                    val courseDays = courseDaysText.trim().toLongOrNull()
                    val stock = stockText.trim().toDoubleOrNull()
                    val lowThreshold = lowThresholdText.trim().toDoubleOrNull()

                    when {
                        cleanName.isEmpty() || cleanDosage.isEmpty() ->
                            errorMsg = "Заполните название и дозировку"
                        units == null || units !in 0.25..100.0 ->
                            errorMsg = "Укажите количество на один приём (от 0.25 до 100)"
                        courseDaysText.isNotBlank() && (courseDays == null || courseDays !in 1L..365L) ->
                            errorMsg = "Длительность курса от 1 до 365 дней"
                        stockText.isNotBlank() && (stock == null || stock !in 0.0..5000.0) ->
                            errorMsg = "Остаток должен быть от 0 до 5000"
                        lowThresholdText.isNotBlank() && (lowThreshold == null || lowThreshold !in 0.0..500.0) ->
                            errorMsg = "Порог покупки от 0 до 500"
                        scheduleType == MedicationScheduleType.SCHEDULED && doseTimes.isEmpty() ->
                            errorMsg = "Добавьте хотя бы одно время приёма"
                        else -> {
                            val startKey = if (courseDays != null) {
                                existingMedication?.startDateKey ?: defaultDateKey
                            } else {
                                null
                            }
                            onSave(
                                MedicationFormInput(
                                    name = cleanName,
                                    dosage = cleanDosage,
                                    form = form,
                                    mealTiming = mealTiming,
                                    scheduleType = scheduleType,
                                    doseTimes = if (scheduleType == MedicationScheduleType.AS_NEEDED) emptyList() else doseTimes,
                                    doseUnitsPerIntake = units,
                                    courseDays = courseDays,
                                    startDateKey = startKey,
                                    stockRemaining = stock,
                                    lowStockThreshold = lowThreshold,
                                    reminderEnabled = reminderEnabled && scheduleType == MedicationScheduleType.SCHEDULED,
                                    note = note.trim().ifBlank { null }
                                )
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("save_medication_button")
            ) {
                Text(if (isEditing) "Сохранить изменения" else "Сохранить в таблетницу")
            }
        }
    }
}
