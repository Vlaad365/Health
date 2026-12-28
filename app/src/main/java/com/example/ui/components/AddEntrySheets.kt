package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CyclePhase
import com.example.data.model.FlowLevel
import com.example.data.model.MealType
import kotlin.math.roundToInt

data class SleepExtras(
    val deepMinutes: Long? = null,
    val lightMinutes: Long? = null,
    val remMinutes: Long? = null,
    val awakeMinutes: Long? = null,
    val latencyMinutes: Long? = null,
    val awakeningsCount: Long? = null,
    val napMinutes: Long? = null
)

data class MealMicronutrientInput(
    val fiberGrams: Long? = null,
    val sugarGrams: Long? = null,
    val sodiumMg: Long? = null,
    val saturatedFatGrams: Double? = null,
    val omega3Grams: Double? = null,
    val transFatGrams: Double? = null,
    val cholesterolMg: Long? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddActivitySheet(
    onDismiss: () -> Unit,
    onSave: (steps: Long, workoutType: String, duration: Long, calories: Long, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var stepsText by remember { mutableStateOf("3500") }
    var workoutType by remember { mutableStateOf("Ходьба") }
    var durationText by remember { mutableStateOf("35") }
    var caloriesText by remember { mutableStateOf("180") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val presets = listOf("Ходьба", "Бег", "Силовая", "Йога", "Велосипед", "Плавание")

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить активность", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    FilterChip(
                        selected = workoutType == preset,
                        onClick = { workoutType = preset },
                        label = { Text(preset) }
                    )
                }
            }
            OutlinedTextField(
                value = workoutType,
                onValueChange = { workoutType = it },
                label = { Text("Тип тренировки") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { c -> c.isDigit() } },
                    label = { Text("Шаги") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                    label = { Text("Минуты") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it.filter { c -> c.isDigit() } },
                label = { Text("Сожжено ккал") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка (необязательно)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val steps = stepsText.toLongOrNull() ?: 0L
                    val dur = durationText.toLongOrNull() ?: 0L
                    val kcal = caloriesText.toLongOrNull() ?: 0L
                    if (workoutType.isBlank()) {
                        errorMsg = "Укажите тип активности"
                    } else if (steps == 0L && dur == 0L && kcal == 0L) {
                        errorMsg = "Укажите шаги, длительность или калории"
                    } else if (steps > 200000L || dur > 600L || kcal > 10000L) {
                        errorMsg = "Проверьте допустимые границы значений"
                    } else {
                        errorMsg = null
                        onSave(steps, workoutType, dur, kcal, note.ifBlank { null })
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_activity_button")
            ) {
                Text("Сохранить активность")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddSleepSheet(
    onDismiss: () -> Unit,
    onSave: (bedTime: String, wakeTime: String, quality: Long, note: String?, extras: SleepExtras) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var bedTime by remember { mutableStateOf("23:15") }
    var wakeTime by remember { mutableStateOf("07:15") }
    var quality by remember { mutableFloatStateOf(4f) }
    var note by remember { mutableStateOf("") }
    var showPhases by remember { mutableStateOf(false) }
    var deepText by remember { mutableStateOf("") }
    var lightText by remember { mutableStateOf("") }
    var remText by remember { mutableStateOf("") }
    var awakeText by remember { mutableStateOf("") }
    var latencyText by remember { mutableStateOf("") }
    var awakeningsText by remember { mutableStateOf("") }
    var napText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Запись сна", style = MaterialTheme.typography.headlineSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = bedTime,
                    onValueChange = { bedTime = it.take(5) },
                    label = { Text("Отбой (ЧЧ:ММ)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = wakeTime,
                    onValueChange = { wakeTime = it.take(5) },
                    label = { Text("Подъём (ЧЧ:ММ)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Качество сна: ${quality.roundToInt()} из 5",
                style = MaterialTheme.typography.titleSmall
            )
            Slider(
                value = quality,
                onValueChange = { quality = it },
                valueRange = 1f..5f,
                steps = 3
            )
            FilterChip(
                selected = showPhases,
                onClick = { showPhases = !showPhases },
                label = { Text(if (showPhases) "Скрыть фазы сна" else "Подробнее: фазы сна") },
                modifier = Modifier.testTag("toggle_sleep_phases_chip")
            )
            if (showPhases) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deepText,
                        onValueChange = { deepText = it.filter(Char::isDigit) },
                        label = { Text("Глубок. (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = remText,
                        onValueChange = { remText = it.filter(Char::isDigit) },
                        label = { Text("REM (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lightText,
                        onValueChange = { lightText = it.filter(Char::isDigit) },
                        label = { Text("Лёгк. (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = awakeText,
                        onValueChange = { awakeText = it.filter(Char::isDigit) },
                        label = { Text("Бодр. (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = latencyText,
                        onValueChange = { latencyText = it.filter(Char::isDigit) },
                        label = { Text("Засып. (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = awakeningsText,
                        onValueChange = { awakeningsText = it.filter(Char::isDigit) },
                        label = { Text("Пробужд. (шт)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = napText,
                        onValueChange = { napText = it.filter(Char::isDigit) },
                        label = { Text("Дневной (м)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Как спалось? (необязательно)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val timeRegex = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
                    if (!timeRegex.matches(bedTime.trim()) || !timeRegex.matches(wakeTime.trim())) {
                        errorMsg = "Введите корректное время ЧЧ:ММ (00:00–23:59)"
                    } else {
                        errorMsg = null
                        val extras = SleepExtras(
                            deepMinutes = deepText.toLongOrNull(),
                            lightMinutes = lightText.toLongOrNull(),
                            remMinutes = remText.toLongOrNull(),
                            awakeMinutes = awakeText.toLongOrNull(),
                            latencyMinutes = latencyText.toLongOrNull(),
                            awakeningsCount = awakeningsText.toLongOrNull(),
                            napMinutes = napText.toLongOrNull()
                        )
                        onSave(bedTime.trim(), wakeTime.trim(), quality.roundToInt().toLong(), note.ifBlank { null }, extras)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_sleep_button")
            ) {
                Text("Сохранить сон")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMealSheet(
    onDismiss: () -> Unit,
    onSave: (type: MealType, title: String, kcal: Long, p: Long, f: Long, c: Long, micros: MealMicronutrientInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mealType by remember { mutableStateOf(MealType.BREAKFAST) }
    var title by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("420") }
    var pText by remember { mutableStateOf("20") }
    var fText by remember { mutableStateOf("14") }
    var cText by remember { mutableStateOf("48") }
    var showMicros by remember { mutableStateOf(false) }
    var fiberText by remember { mutableStateOf("") }
    var sugarText by remember { mutableStateOf("") }
    var sodiumText by remember { mutableStateOf("") }
    var satFatText by remember { mutableStateOf("") }
    var omega3Text by remember { mutableStateOf("") }
    var transFatText by remember { mutableStateOf("") }
    var cholesterolText by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Добавить приём пищи", style = MaterialTheme.typography.headlineSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = mealType == type,
                        onClick = { mealType = type },
                        label = { Text(type.labelRu) }
                    )
                }
            }
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Блюдо или продукты") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("meal_title_input")
            )
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Калории (ккал)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pText,
                    onValueChange = { pText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Белки (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fText,
                    onValueChange = { fText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Жиры (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cText,
                    onValueChange = { cText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Углев. (г)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            FilterChip(
                selected = showMicros,
                onClick = { showMicros = !showMicros },
                label = { Text(if (showMicros) "Скрыть микронутриенты" else "Подробнее: микронутриенты") },
                modifier = Modifier.testTag("toggle_meal_micros_chip")
            )
            if (showMicros) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fiberText,
                        onValueChange = { fiberText = it.filter(Char::isDigit) },
                        label = { Text("Клетч. (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sugarText,
                        onValueChange = { sugarText = it.filter(Char::isDigit) },
                        label = { Text("Сахар (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sodiumText,
                        onValueChange = { sodiumText = it.filter(Char::isDigit) },
                        label = { Text("Натрий (мг)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = satFatText,
                        onValueChange = { satFatText = it.replace(',', '.') },
                        label = { Text("Нас. жиры (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = omega3Text,
                        onValueChange = { omega3Text = it.replace(',', '.') },
                        label = { Text("Омега-3 (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = transFatText,
                        onValueChange = { transFatText = it.replace(',', '.') },
                        label = { Text("Трансжиры (г)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cholesterolText,
                        onValueChange = { cholesterolText = it.filter(Char::isDigit) },
                        label = { Text("Холест. (мг)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val kcal = kcalText.toLongOrNull() ?: 0L
                    val p = pText.toLongOrNull() ?: 0L
                    val f = fText.toLongOrNull() ?: 0L
                    val c = cText.toLongOrNull() ?: 0L
                    if (title.isBlank()) {
                        errorMsg = "Введите название блюда"
                    } else if (kcal > 6000L) {
                        errorMsg = "Максимум 6000 ккал за один приём"
                    } else if (p > 500L || f > 500L || c > 500L) {
                        errorMsg = "Белки, жиры и углеводы — до 500 г за приём"
                    } else {
                        errorMsg = null
                        val micros = MealMicronutrientInput(
                            fiberGrams = fiberText.toLongOrNull(),
                            sugarGrams = sugarText.toLongOrNull(),
                            sodiumMg = sodiumText.toLongOrNull(),
                            saturatedFatGrams = satFatText.replace(',', '.').toDoubleOrNull(),
                            omega3Grams = omega3Text.replace(',', '.').toDoubleOrNull(),
                            transFatGrams = transFatText.replace(',', '.').toDoubleOrNull(),
                            cholesterolMg = cholesterolText.toLongOrNull()
                        )
                        onSave(mealType, title, kcal, p, f, c, micros)
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_meal_button")
            ) {
                Text("Сохранить приём пищи")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBodyMetricSheet(
    onDismiss: () -> Unit,
    onSave: (hr: Long?, sys: Long?, dia: Long?, weight: Double?, waist: Double?, hips: Double?, chest: Double?, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var heartRateText by remember { mutableStateOf("") }
    var sysText by remember { mutableStateOf("") }
    var diaText by remember { mutableStateOf("") }
    var weightText by remember { mutableStateOf("") }
    var waistText by remember { mutableStateOf("") }
    var hipsText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Замеры тела и показатели", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Заполните те показатели, которые измерили сейчас",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = heartRateText,
                    onValueChange = { heartRateText = it.filter { c -> c.isDigit() } },
                    label = { Text("Пульс (уд/мин)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.replace(',', '.') },
                    label = { Text("Вес (кг)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = sysText,
                    onValueChange = { sysText = it.filter { c -> c.isDigit() } },
                    label = { Text("Верхнее АД") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = diaText,
                    onValueChange = { diaText = it.filter { c -> c.isDigit() } },
                    label = { Text("Нижнее АД") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = chestText,
                    onValueChange = { chestText = it.replace(',', '.') },
                    label = { Text("Грудь (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = waistText,
                    onValueChange = { waistText = it.replace(',', '.') },
                    label = { Text("Талия (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hipsText,
                    onValueChange = { hipsText = it.replace(',', '.') },
                    label = { Text("Бёдра (см)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка (например, утром натощак)") },
                modifier = Modifier.fillMaxWidth()
            )
            if (errorMsg != null) {
                Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Button(
                onClick = {
                    val hr = heartRateText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val sys = sysText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val dia = diaText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val w = weightText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val waist = waistText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val hips = hipsText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val chest = chestText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()

                    val hasInvalidFormat = (heartRateText.isNotBlank() && hr == null) ||
                        (sysText.isNotBlank() && sys == null) ||
                        (diaText.isNotBlank() && dia == null) ||
                        (weightText.isNotBlank() && w == null) ||
                        (waistText.isNotBlank() && waist == null) ||
                        (hipsText.isNotBlank() && hips == null) ||
                        (chestText.isNotBlank() && chest == null)

                    when {
                        hasInvalidFormat -> errorMsg = "Проверьте формат числовых значений"
                        hr == null && sys == null && dia == null && w == null && waist == null && hips == null && chest == null ->
                            errorMsg = "Заполните хотя бы один показатель"
                        (sys == null) != (dia == null) -> errorMsg = "Укажите оба значения давления (верхнее и нижнее)"
                        sys != null && dia != null && dia >= sys -> errorMsg = "Нижнее давление должно быть ниже верхнего"
                        hr != null && hr !in 30L..240L -> errorMsg = "Пульс должен быть от 30 до 240"
                        sys != null && sys !in 60L..260L -> errorMsg = "Верхнее давление от 60 до 260"
                        dia != null && dia !in 40L..160L -> errorMsg = "Нижнее давление от 40 до 160"
                        w != null && w !in 20.0..350.0 -> errorMsg = "Вес должен быть от 20 до 350 кг"
                        waist != null && waist !in 35.0..220.0 -> errorMsg = "Талия должна быть от 35 до 220 см"
                        hips != null && hips !in 45.0..240.0 -> errorMsg = "Бёдра должны быть от 45 до 240 см"
                        chest != null && chest !in 45.0..220.0 -> errorMsg = "Грудь должна быть от 45 до 220 см"
                        else -> {
                            errorMsg = null
                            onSave(hr, sys, dia, w, waist, hips, chest, note.ifBlank { null })
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_metric_button")
            ) {
                Text("Сохранить показатели")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMoodSheet(
    onDismiss: () -> Unit,
    onSave: (mood: Long, stress: Long, tags: List<String>, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var mood by remember { mutableFloatStateOf(4f) }
    var stress by remember { mutableFloatStateOf(2f) }
    var selectedTags by remember { mutableStateOf(setOf("Спокойствие")) }
    var note by remember { mutableStateOf("") }

    val availableTags = listOf(
        "Спокойствие", "Энергия", "Фокус", "Радость",
        "Усталость", "Тревога", "Вдохновение", "Раздражение"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Дневник настроения и стресса", style = MaterialTheme.typography.headlineSmall)
            Text("Настроение: ${mood.roundToInt()} из 5", style = MaterialTheme.typography.titleSmall)
            Slider(value = mood, onValueChange = { mood = it }, valueRange = 1f..5f, steps = 3)
            Text("Уровень стресса: ${stress.roundToInt()} из 5", style = MaterialTheme.typography.titleSmall)
            Slider(value = stress, onValueChange = { stress = it }, valueRange = 1f..5f, steps = 3)
            Text("Эмоции и состояния", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableTags.forEach { tag ->
                    val chosen = tag in selectedTags
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            selectedTags = if (chosen) selectedTags - tag else selectedTags + tag
                        },
                        label = { Text(tag) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Мысли или заметка дня") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    onSave(
                        mood.roundToInt().toLong(),
                        stress.roundToInt().toLong(),
                        selectedTags.toList(),
                        note.ifBlank { null }
                    )
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_mood_button")
            ) {
                Text("Сохранить состояние")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddCycleSheet(
    defaultPhase: CyclePhase,
    onDismiss: () -> Unit,
    onSave: (flow: FlowLevel, phase: CyclePhase, symptoms: List<String>, note: String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var flow by remember { mutableStateOf(FlowLevel.MEDIUM) }
    var phase by remember { mutableStateOf(defaultPhase) }
    var symptoms by remember { mutableStateOf(emptySet<String>()) }
    var note by remember { mutableStateOf("") }

    val symptomOptions = listOf(
        "Спазмы", "Усталость", "Головная боль", "Чувствительность",
        "Отёчность", "Перепады настроения", "Активность", "Чистая кожа"
    )

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Отметка женского цикла", style = MaterialTheme.typography.headlineSmall)
            Text("Выделения", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowLevel.entries.forEach { f ->
                    FilterChip(
                        selected = flow == f,
                        onClick = {
                            flow = f
                            if (f != FlowLevel.NONE) phase = CyclePhase.MENSTRUAL
                        },
                        label = { Text(f.labelRu) }
                    )
                }
            }
            Text("Фаза цикла", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CyclePhase.entries.forEach { p ->
                    FilterChip(
                        selected = phase == p,
                        onClick = { phase = p },
                        label = { Text(p.labelRu) }
                    )
                }
            }
            Text("Симптомы", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                symptomOptions.forEach { s ->
                    val chosen = s in symptoms
                    FilterChip(
                        selected = chosen,
                        onClick = { symptoms = if (chosen) symptoms - s else symptoms + s },
                        label = { Text(s) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Заметка") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    onSave(flow, phase, symptoms.toList(), note.ifBlank { null })
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().testTag("save_cycle_button")
            ) {
                Text("Сохранить отметку")
            }
        }
    }
}
