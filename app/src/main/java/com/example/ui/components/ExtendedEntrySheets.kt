package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.metrics.MetricStatusKind
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.model.GlucoseContext
import com.example.data.model.LabCategory
import com.example.data.model.LabMarkerCatalog
import com.example.data.model.LabMarkerStatus
import com.example.data.model.LabResult
import com.example.data.model.MeasurementTimeSlot
import com.example.data.model.WellnessCatalog
import kotlin.math.roundToInt

data class ExtendedBodyMetricInput(
    val heartRateBpm: Long? = null,
    val restingHeartRateBpm: Long? = null,
    val systolicMmHg: Long? = null,
    val diastolicMmHg: Long? = null,
    val spo2Percent: Long? = null,
    val bodyTempC: Double? = null,
    val respiratoryRate: Long? = null,
    val glucoseMmolL: Double? = null,
    val glucoseContext: String? = null,
    val hrvMs: Long? = null,
    val vo2Max: Double? = null,
    val measurementTimeSlot: String? = null,
    val ecgNote: String? = null,
    val weightKg: Double? = null,
    val bodyFatPercent: Double? = null,
    val muscleMassKg: Double? = null,
    val visceralFatRating: Long? = null,
    val bodyWaterPercent: Double? = null,
    val boneMassKg: Double? = null,
    val bmrKcal: Long? = null,
    val metabolicAge: Long? = null,
    val neckCm: Double? = null,
    val shouldersCm: Double? = null,
    val chestCm: Double? = null,
    val waistCm: Double? = null,
    val hipsCm: Double? = null,
    val bicepsLeftCm: Double? = null,
    val bicepsRightCm: Double? = null,
    val forearmCm: Double? = null,
    val thighLeftCm: Double? = null,
    val thighRightCm: Double? = null,
    val calfLeftCm: Double? = null,
    val calfRightCm: Double? = null,
    val note: String? = null
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddExtendedBodyMetricSheet(
    initialTab: Int = 0,
    heightCm: Double? = null,
    onDismiss: () -> Unit,
    onSave: (ExtendedBodyMetricInput) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    // Vitals
    var heartRateText by remember { mutableStateOf("") }
    var restingHrText by remember { mutableStateOf("") }
    var sysText by remember { mutableStateOf("") }
    var diaText by remember { mutableStateOf("") }
    var spo2Text by remember { mutableStateOf("") }
    var tempText by remember { mutableStateOf("") }
    var respText by remember { mutableStateOf("") }
    var glucoseText by remember { mutableStateOf("") }
    var glucoseCtx by remember { mutableStateOf(GlucoseContext.FASTING) }
    var hrvText by remember { mutableStateOf("") }
    var vo2Text by remember { mutableStateOf("") }
    var slot by remember { mutableStateOf(MeasurementTimeSlot.MORNING) }
    var ecgNote by remember { mutableStateOf("") }

    // Body composition
    var weightText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var muscleText by remember { mutableStateOf("") }
    var visceralText by remember { mutableStateOf("") }
    var waterText by remember { mutableStateOf("") }
    var boneText by remember { mutableStateOf("") }
    var bmrText by remember { mutableStateOf("") }
    var metaAgeText by remember { mutableStateOf("") }

    // Circumferences
    var neckText by remember { mutableStateOf("") }
    var shouldersText by remember { mutableStateOf("") }
    var chestText by remember { mutableStateOf("") }
    var waistText by remember { mutableStateOf("") }
    var hipsText by remember { mutableStateOf("") }
    var bicepsLText by remember { mutableStateOf("") }
    var bicepsRText by remember { mutableStateOf("") }
    var forearmText by remember { mutableStateOf("") }
    var thighLText by remember { mutableStateOf("") }
    var thighRText by remember { mutableStateOf("") }
    var calfLText by remember { mutableStateOf("") }
    var calfRText by remember { mutableStateOf("") }

    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val liveBmi = remember(weightText, heightCm) {
        val w = weightText.replace(',', '.').toDoubleOrNull()
        MetricsAnalyticsEngine.computeBmi(w, heightCm)
    }
    val liveWhr = remember(waistText, hipsText) {
        val w = waistText.replace(',', '.').toDoubleOrNull()
        val h = hipsText.replace(',', '.').toDoubleOrNull()
        if (w != null && h != null && h > 0.0) w / h else null
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Новый замер", style = MaterialTheme.typography.headlineSmall)
            TabRow(selectedTabIndex = tab) {
                listOf("Биометрия", "Состав тела", "Обмеры").forEachIndexed { idx, title ->
                    Tab(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            when (tab) {
                0 -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MeasurementTimeSlot.entries.forEach { s ->
                            FilterChip(
                                selected = slot == s,
                                onClick = { slot = s },
                                label = { Text(s.labelRu) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(sysText, { sysText = it.filter(Char::isDigit) }, "АД верх.", false, Modifier.weight(1f))
                        NumField(diaText, { diaText = it.filter(Char::isDigit) }, "АД ниж.", false, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(heartRateText, { heartRateText = it.filter(Char::isDigit) }, "Пульс", false, Modifier.weight(1f))
                        NumField(restingHrText, { restingHrText = it.filter(Char::isDigit) }, "Пульс покоя", false, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(spo2Text, { spo2Text = it.filter(Char::isDigit) }, "SpO2 (%)", false, Modifier.weight(1f))
                        NumField(tempText, { tempText = it.replace(',', '.') }, "Темп. (°C)", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(respText, { respText = it.filter(Char::isDigit) }, "ЧД (вд/м)", false, Modifier.weight(1f))
                        NumField(hrvText, { hrvText = it.filter(Char::isDigit) }, "HRV (мс)", false, Modifier.weight(1f))
                        NumField(vo2Text, { vo2Text = it.replace(',', '.') }, "VO2 max", true, Modifier.weight(1f))
                    }
                    NumField(glucoseText, { glucoseText = it.replace(',', '.') }, "Глюкоза (ммоль/л)", true, Modifier.fillMaxWidth())
                    if (glucoseText.isNotBlank()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlucoseContext.entries.forEach { ctx ->
                                FilterChip(
                                    selected = glucoseCtx == ctx,
                                    onClick = { glucoseCtx = ctx },
                                    label = { Text(ctx.labelRu) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = ecgNote,
                        onValueChange = { ecgNote = it.take(160) },
                        label = { Text("ЭКГ / самочувствие (напр. синусовый ритм)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                1 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(weightText, { weightText = it.replace(',', '.') }, "Вес (кг)", true, Modifier.weight(1f))
                        NumField(fatText, { fatText = it.replace(',', '.') }, "Жир (%)", true, Modifier.weight(1f))
                    }
                    liveBmi?.let { b ->
                        val (label, kind) = MetricsAnalyticsEngine.bmiCategoryRu(b)
                        StatusBadgePill("Расчётный ИМТ: ${MetricsAnalyticsEngine.formatNum(b)} • $label", kind)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(muscleText, { muscleText = it.replace(',', '.') }, "Мышцы (кг)", true, Modifier.weight(1f))
                        NumField(waterText, { waterText = it.replace(',', '.') }, "Вода (%)", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(visceralText, { visceralText = it.filter(Char::isDigit) }, "Висц. жир", false, Modifier.weight(1f))
                        NumField(boneText, { boneText = it.replace(',', '.') }, "Кость (кг)", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(bmrText, { bmrText = it.filter(Char::isDigit) }, "BMR (ккал)", false, Modifier.weight(1f))
                        NumField(metaAgeText, { metaAgeText = it.filter(Char::isDigit) }, "Метаб. возраст", false, Modifier.weight(1f))
                    }
                }

                2 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(neckText, { neckText = it.replace(',', '.') }, "Шея (см)", true, Modifier.weight(1f))
                        NumField(shouldersText, { shouldersText = it.replace(',', '.') }, "Плечи (см)", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(chestText, { chestText = it.replace(',', '.') }, "Грудь (см)", true, Modifier.weight(1f))
                        NumField(waistText, { waistText = it.replace(',', '.') }, "Талия (см)", true, Modifier.weight(1f))
                        NumField(hipsText, { hipsText = it.replace(',', '.') }, "Бёдра (см)", true, Modifier.weight(1f))
                    }
                    liveWhr?.let { w ->
                        StatusBadgePill("WHR (талия/бёдра): ${String.format(java.util.Locale.US, "%.2f", w)}", MetricStatusKind.NEUTRAL)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(bicepsLText, { bicepsLText = it.replace(',', '.') }, "Бицепс Л", true, Modifier.weight(1f))
                        NumField(bicepsRText, { bicepsRText = it.replace(',', '.') }, "Бицепс П", true, Modifier.weight(1f))
                        NumField(forearmText, { forearmText = it.replace(',', '.') }, "Предпл.", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(thighLText, { thighLText = it.replace(',', '.') }, "Бедро Л", true, Modifier.weight(1f))
                        NumField(thighRText, { thighRText = it.replace(',', '.') }, "Бедро П", true, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumField(calfLText, { calfLText = it.replace(',', '.') }, "Голень Л", true, Modifier.weight(1f))
                        NumField(calfRText, { calfRText = it.replace(',', '.') }, "Голень П", true, Modifier.weight(1f))
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Заметка (необязательно)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = {
                    fun pL(s: String): Long? = s.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    fun pD(s: String): Double? = s.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val sys = pL(sysText)
                    val dia = pL(diaText)
                    val input = ExtendedBodyMetricInput(
                        heartRateBpm = pL(heartRateText),
                        restingHeartRateBpm = pL(restingHrText),
                        systolicMmHg = sys,
                        diastolicMmHg = dia,
                        spo2Percent = pL(spo2Text),
                        bodyTempC = pD(tempText),
                        respiratoryRate = pL(respText),
                        glucoseMmolL = pD(glucoseText),
                        glucoseContext = if (pD(glucoseText) != null) glucoseCtx.name else null,
                        hrvMs = pL(hrvText),
                        vo2Max = pD(vo2Text),
                        measurementTimeSlot = slot.name,
                        ecgNote = ecgNote.trim().ifEmpty { null },
                        weightKg = pD(weightText),
                        bodyFatPercent = pD(fatText),
                        muscleMassKg = pD(muscleText),
                        visceralFatRating = pL(visceralText),
                        bodyWaterPercent = pD(waterText),
                        boneMassKg = pD(boneText),
                        bmrKcal = pL(bmrText),
                        metabolicAge = pL(metaAgeText),
                        neckCm = pD(neckText),
                        shouldersCm = pD(shouldersText),
                        chestCm = pD(chestText),
                        waistCm = pD(waistText),
                        hipsCm = pD(hipsText),
                        bicepsLeftCm = pD(bicepsLText),
                        bicepsRightCm = pD(bicepsRText),
                        forearmCm = pD(forearmText),
                        thighLeftCm = pD(thighLText),
                        thighRightCm = pD(thighRText),
                        calfLeftCm = pD(calfLText),
                        calfRightCm = pD(calfRText),
                        note = note.trim().ifEmpty { null }
                    )
                    val hasAny = listOf<Any?>(
                        input.heartRateBpm, input.restingHeartRateBpm, input.systolicMmHg,
                        input.diastolicMmHg, input.spo2Percent, input.bodyTempC, input.respiratoryRate,
                        input.glucoseMmolL, input.hrvMs, input.vo2Max, input.ecgNote,
                        input.weightKg, input.bodyFatPercent, input.muscleMassKg,
                        input.visceralFatRating, input.bodyWaterPercent, input.boneMassKg,
                        input.bmrKcal, input.metabolicAge, input.neckCm, input.shouldersCm,
                        input.chestCm, input.waistCm, input.hipsCm, input.bicepsLeftCm,
                        input.bicepsRightCm, input.forearmCm, input.thighLeftCm,
                        input.thighRightCm, input.calfLeftCm, input.calfRightCm
                    ).any { it != null }
                    when {
                        !hasAny -> errorMsg = "Заполните хотя бы один показатель"
                        (sys == null) != (dia == null) -> errorMsg = "Укажите оба значения давления"
                        sys != null && dia != null && dia >= sys -> errorMsg = "Нижнее АД должно быть ниже верхнего"
                        input.spo2Percent != null && input.spo2Percent !in 70L..100L -> errorMsg = "SpO2: 70–100%"
                        input.bodyTempC != null && input.bodyTempC !in 34.0..42.5 -> errorMsg = "Температура: 34.0–42.5°C"
                        input.glucoseMmolL != null && input.glucoseMmolL !in 1.0..35.0 -> errorMsg = "Глюкоза: 1.0–35.0 ммоль/л"
                        input.hrvMs != null && input.hrvMs !in 5L..250L -> errorMsg = "HRV: 5–250 мс"
                        input.heartRateBpm != null && input.heartRateBpm !in 30L..240L -> errorMsg = "Пульс: 30–240"
                        input.restingHeartRateBpm != null && input.restingHeartRateBpm !in 30L..160L -> errorMsg = "Пульс покоя: 30–160"
                        input.weightKg != null && input.weightKg !in 20.0..350.0 -> errorMsg = "Вес: 20–350 кг"
                        input.bodyFatPercent != null && input.bodyFatPercent !in 3.0..70.0 -> errorMsg = "% жира: 3–70%"
                        else -> {
                            errorMsg = null
                            onSave(input)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_metric_button")
            ) {
                Text("Сохранить замер")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddLabResultSheet(
    onDismiss: () -> Unit,
    onSave: (
        markerKey: String,
        markerName: String,
        category: LabCategory,
        value: Double,
        unit: String,
        refMin: Double?,
        refMax: Double?,
        labName: String?,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var search by remember { mutableStateOf("") }
    var selectedCat by remember { mutableStateOf<LabCategory?>(null) }
    var markerKey by remember { mutableStateOf("vitamin_d") }
    var markerName by remember { mutableStateOf("Витамин D (25-OH)") }
    var markerCategory by remember { mutableStateOf(LabCategory.VITAMINS) }
    var unit by remember { mutableStateOf("нг/мл") }
    var valueText by remember { mutableStateOf("") }
    var refMinText by remember { mutableStateOf("30.0") }
    var refMaxText by remember { mutableStateOf("80.0") }
    var labName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val filteredPresets = remember(search, selectedCat) {
        LabMarkerCatalog.presets.filter { preset ->
            (selectedCat == null || preset.category == selectedCat) &&
                (search.isBlank() || preset.nameRu.contains(search, ignoreCase = true))
        }.take(12)
    }

    val liveStatus = remember(valueText, refMinText, refMaxText) {
        val v = valueText.replace(',', '.').toDoubleOrNull() ?: return@remember null
        val rMin = refMinText.replace(',', '.').toDoubleOrNull()
        val rMax = refMaxText.replace(',', '.').toDoubleOrNull()
        LabResult.classifyLabValue(v, rMin, rMax)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Добавить анализ крови", style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Поиск биомаркера (Ферритин, ТТГ, D...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text("Все") }
                )
                LabCategory.entries.filter { it != LabCategory.CUSTOM }.forEach { cat ->
                    FilterChip(
                        selected = selectedCat == cat,
                        onClick = { selectedCat = cat },
                        label = { Text(cat.shortLabelRu) }
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                filteredPresets.forEach { preset ->
                    FilterChip(
                        selected = markerKey == preset.key,
                        onClick = {
                            markerKey = preset.key
                            markerName = preset.nameRu
                            markerCategory = preset.category
                            unit = preset.unit
                            refMinText = preset.defaultRefMin?.toString().orEmpty()
                            refMaxText = preset.defaultRefMax?.toString().orEmpty()
                        },
                        label = { Text(preset.nameRu, maxLines = 1) }
                    )
                }
                FilterChip(
                    selected = markerCategory == LabCategory.CUSTOM,
                    onClick = {
                        markerKey = "custom_${System.currentTimeMillis()}"
                        markerCategory = LabCategory.CUSTOM
                        markerName = ""
                        unit = ""
                        refMinText = ""
                        refMaxText = ""
                    },
                    label = { Text("+ Свой показатель") }
                )
            }

            HorizontalDivider()
            OutlinedTextField(
                value = markerName,
                onValueChange = { markerName = it.take(100) },
                label = { Text("Название показателя") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("lab_name_input")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(valueText, { valueText = it.replace(',', '.') }, "Значение", true, Modifier.weight(1f))
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it.take(30) },
                    label = { Text("Единица") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(refMinText, { refMinText = it.replace(',', '.') }, "Норма от", true, Modifier.weight(1f))
                NumField(refMaxText, { refMaxText = it.replace(',', '.') }, "Норма до", true, Modifier.weight(1f))
            }
            liveStatus?.let { st ->
                val kind = when (st) {
                    LabMarkerStatus.NORMAL -> MetricStatusKind.GOOD
                    LabMarkerStatus.LOW, LabMarkerStatus.HIGH -> MetricStatusKind.ALERT
                    LabMarkerStatus.UNKNOWN -> MetricStatusKind.NEUTRAL
                }
                StatusBadgePill(label = st.labelRu, kind = kind)
            }
            OutlinedTextField(
                value = labName,
                onValueChange = { labName = it.take(80) },
                label = { Text("Лаборатория (необязательно)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(200) },
                label = { Text("Заметка (необязательно)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val v = valueText.trim().replace(',', '.').toDoubleOrNull()
                    val rMin = refMinText.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val rMax = refMaxText.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    when {
                        markerName.isBlank() -> errorMsg = "Укажите название показателя"
                        unit.isBlank() -> errorMsg = "Укажите единицы измерения"
                        v == null || v !in 0.0..100000.0 -> errorMsg = "Введите корректное числовое значение"
                        rMin != null && rMax != null && rMin > rMax -> errorMsg = "Нижняя граница выше верхней"
                        else -> {
                            errorMsg = null
                            onSave(
                                markerKey,
                                markerName.trim(),
                                markerCategory,
                                v,
                                unit.trim(),
                                rMin,
                                rMax,
                                labName.trim().ifEmpty { null },
                                note.trim().ifEmpty { null }
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_lab_button")
            ) {
                Text("Сохранить анализ")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddWellnessLogSheet(
    onDismiss: () -> Unit,
    onSave: (
        energy: Long,
        focus: Long,
        fatigue: Long,
        painScore: Long,
        painLocation: String?,
        digestionScore: Long?,
        caffeineMg: Long?,
        alcoholUnits: Double?,
        nicotineCount: Long?,
        screenTimeMin: Long?,
        sunlightMin: Long?,
        mindfulnessMin: Long?,
        tags: List<String>,
        note: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var energy by remember { mutableFloatStateOf(4f) }
    var focus by remember { mutableFloatStateOf(4f) }
    var fatigue by remember { mutableFloatStateOf(2f) }
    var pain by remember { mutableFloatStateOf(0f) }
    var painLocation by remember { mutableStateOf("") }
    var digestion by remember { mutableStateOf<Long?>(null) }
    var caffeineText by remember { mutableStateOf("") }
    var alcoholText by remember { mutableStateOf("") }
    var nicotineText by remember { mutableStateOf("") }
    var screenText by remember { mutableStateOf("") }
    var sunText by remember { mutableStateOf("") }
    var mindfulText by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(emptySet<String>()) }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Самочувствие и привычки", style = MaterialTheme.typography.headlineSmall)
            Text("Энергия: ${energy.roundToInt()} / 5", style = MaterialTheme.typography.titleSmall)
            Slider(energy, { energy = it }, valueRange = 1f..5f, steps = 3)
            Text("Фокус и концентрация: ${focus.roundToInt()} / 5", style = MaterialTheme.typography.titleSmall)
            Slider(focus, { focus = it }, valueRange = 1f..5f, steps = 3)
            Text("Усталость: ${fatigue.roundToInt()} / 5", style = MaterialTheme.typography.titleSmall)
            Slider(fatigue, { fatigue = it }, valueRange = 1f..5f, steps = 3)
            Text("Боль / дискомфорт: ${pain.roundToInt()} / 10", style = MaterialTheme.typography.titleSmall)
            Slider(pain, { pain = it }, valueRange = 0f..10f, steps = 9)
            if (pain.roundToInt() > 0) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WellnessCatalog.painLocations.forEach { loc ->
                        FilterChip(
                            selected = painLocation == loc,
                            onClick = { painLocation = if (painLocation == loc) "" else loc },
                            label = { Text(loc) }
                        )
                    }
                }
            }
            Text("Пищеварение (ЖКТ)", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1L..5L).forEach { s ->
                    FilterChip(
                        selected = digestion == s,
                        onClick = { digestion = if (digestion == s) null else s },
                        label = { Text("$s/5") }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(caffeineText, { caffeineText = it.filter(Char::isDigit) }, "Кофеин (мг)", false, Modifier.weight(1f))
                NumField(alcoholText, { alcoholText = it.replace(',', '.') }, "Алкоголь (порц.)", true, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(nicotineText, { nicotineText = it.filter(Char::isDigit) }, "Никотин (шт)", false, Modifier.weight(1f))
                NumField(sunText, { sunText = it.filter(Char::isDigit) }, "Улица/свет (м)", false, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumField(screenText, { screenText = it.filter(Char::isDigit) }, "Экраны (мин)", false, Modifier.weight(1f))
                NumField(mindfulText, { mindfulText = it.filter(Char::isDigit) }, "Практики (мин)", false, Modifier.weight(1f))
            }

            Text("Теги дня", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                WellnessCatalog.habitTags.forEach { tag ->
                    val chosen = tag in selectedTags
                    FilterChip(
                        selected = chosen,
                        onClick = { selectedTags = if (chosen) selectedTags - tag else selectedTags + tag },
                        label = { Text(tag) }
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(300) },
                label = { Text("Заметка о дне") },
                modifier = Modifier.fillMaxWidth()
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    val caf = caffeineText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val alc = alcoholText.trim().replace(',', '.').takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val nic = nicotineText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val scr = screenText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val sun = sunText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    val mnd = mindfulText.trim().takeIf { it.isNotEmpty() }?.toLongOrNull()
                    when {
                        caf != null && caf > 2000L -> errorMsg = "Кофеин: 0–2000 мг"
                        alc != null && alc > 30.0 -> errorMsg = "Алкоголь: 0–30 порций"
                        scr != null && scr > 1440L -> errorMsg = "Экранное время: до 1440 мин"
                        else -> {
                            errorMsg = null
                            onSave(
                                energy.roundToInt().toLong(),
                                focus.roundToInt().toLong(),
                                fatigue.roundToInt().toLong(),
                                pain.roundToInt().toLong(),
                                painLocation.ifBlank { null },
                                digestion,
                                caf,
                                alc,
                                nic,
                                scr,
                                sun,
                                mnd,
                                selectedTags.toList(),
                                note.trim().ifEmpty { null }
                            )
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("save_wellness_button")
            ) {
                Text("Сохранить день")
            }
        }
    }
}

@Composable
private fun NumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    isDecimal: Boolean,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        singleLine = true,
        modifier = modifier
    )
}
