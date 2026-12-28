package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.metrics.MetricStatusKind
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.metrics.PeriodAnalyticsBundle
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.BodyMetric
import com.example.data.model.GlucoseContext
import com.example.data.model.LabCategory
import com.example.data.model.LabMarkerStatus
import com.example.data.model.LabResult
import com.example.ui.components.ComparisonMetricCard
import com.example.ui.components.EmptyModuleCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadgePill
import com.example.ui.components.TagChipWrapRow
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberMedication
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralSecondary
import com.example.ui.theme.LavenderContainer
import com.example.ui.theme.LavenderTertiary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintPrimary
import com.example.ui.theme.MonoTitleMedium
import com.example.ui.theme.MonoTitleSmall
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageNutrition
import com.example.ui.viewmodel.HealthDashboardData
import com.example.util.DateUtils
import java.util.Locale

private val CatCardShape20 = RoundedCornerShape(20.dp)
private val CatRowShape18 = RoundedCornerShape(18.dp)
private val CatTagShape10 = RoundedCornerShape(10.dp)

fun LazyListScope.biometricsCategoryItems(
    data: HealthDashboardData,
    period: AnalyticsPeriod,
    bundle: PeriodAnalyticsBundle?,
    onAddVitals: () -> Unit,
    onDeleteEntry: (String, String) -> Unit
) {
    item(key = "bio_header", contentType = "section_header") {
        SectionHeader(
            title = "Жизненные показатели",
            subtitle = "АД, пульс, SpO2, температура, ЧД, глюкоза, HRV, VO2 max",
            actionLabel = "+ Замер",
            onActionClick = onAddVitals
        )
    }

    item(key = "bio_summary_grid", contentType = "summary_grid") {
        val ext = data.extendedMetrics
        val latestBp = ext.latestBpMetric
        val metrics = data.allBodyMetrics
        val latestHr = remember(metrics) { metrics.firstOrNull { it.heartRateBpm != null || it.restingHeartRateBpm != null } }
        val latestSpo2 = remember(metrics) { metrics.firstOrNull { it.spo2Percent != null }?.spo2Percent }
        val latestTemp = remember(metrics) { metrics.firstOrNull { it.bodyTempC != null }?.bodyTempC }
        val latestResp = remember(metrics) { metrics.firstOrNull { it.respiratoryRate != null }?.respiratoryRate }
        val latestGlucose = remember(metrics) { metrics.firstOrNull { it.glucoseMmolL != null } }
        val latestHrv = remember(metrics) { metrics.firstOrNull { it.hrvMs != null }?.hrvMs }
        val latestVo2 = remember(metrics) { metrics.firstOrNull { it.vo2Max != null }?.vo2Max }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard(
                    "АД",
                    latestBp?.let { "${it.systolicMmHg}/${it.diastolicMmHg}" } ?: "—",
                    "мм рт. ст.",
                    CoralSecondary,
                    Modifier.weight(1f)
                )
                MiniValueCard(
                    "Пульс / покой",
                    latestHr?.let { "${it.restingHeartRateBpm ?: it.heartRateBpm}" } ?: "—",
                    "уд/мин",
                    CoralSecondary,
                    Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard("SpO2", latestSpo2?.let { "$it%" } ?: "—", "сатурация", MintPrimary, Modifier.weight(1f))
                MiniValueCard("Температура", latestTemp?.let { "${MetricsAnalyticsEngine.formatNum(it)}°C" } ?: "—", "тело", AmberMedication, Modifier.weight(1f))
                MiniValueCard("ЧД", latestResp?.let { "$it" } ?: "—", "вд/мин", LavenderTertiary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard(
                    "Глюкоза",
                    latestGlucose?.glucoseMmolL?.let { MetricsAnalyticsEngine.formatNum(it) } ?: "—",
                    latestGlucose?.glucoseContext?.let { GlucoseContext.fromRaw(it).labelRu } ?: "ммоль/л",
                    SageNutrition,
                    Modifier.weight(1f)
                )
                MiniValueCard("HRV (ВСР)", latestHrv?.let { "$it мс" } ?: "—", "восстановление", LavenderTertiary, Modifier.weight(1f))
                MiniValueCard("VO2 max", latestVo2?.let { MetricsAnalyticsEngine.formatNum(it) } ?: "—", "выносливость", MintPrimary, Modifier.weight(1f))
            }
        }
    }

    if (bundle != null) {
        val visibleComps = bundle.vitalsComparisons.filter { it.latestValue != null || it.series.isNotEmpty() }
        if (visibleComps.isNotEmpty()) {
            item(key = "bio_trends_hdr", contentType = "section_header") {
                SectionHeader(title = "Динамика за ${period.labelRu}")
            }
            items(
                items = visibleComps,
                key = { "bio_comp_${it.key}" },
                contentType = { "comp_card" }
            ) { comp ->
                ComparisonMetricCard(
                    comparison = comp,
                    accentColor = CoralSecondary,
                    periodLabel = period.shortLabelRu
                )
            }
        }
    }

    val vitalRows = data.vitalBodyMetrics
    item(key = "bio_journal_hdr", contentType = "section_header") {
        SectionHeader(title = "Журнал биометрии")
    }
    if (vitalRows.isEmpty()) {
        item(key = "bio_empty", contentType = "empty_card") {
            EmptyModuleCard(
                icon = Icons.Filled.Favorite,
                title = "Биометрия пока не записана",
                description = "Добавьте АД, пульс покоя, SpO2, температуру, глюкозу, HRV или VO2 max.",
                accentColor = CoralSecondary
            )
        }
    } else {
        items(items = vitalRows, key = { "bio_${it.id}" }, contentType = { "metric_row" }) { m ->
            BodyMetricHistoryRow(m = m, vitalsMode = true, onDelete = { onDeleteEntry("bodyMetrics", m.id) })
        }
    }
}

fun LazyListScope.bodyCompositionCategoryItems(
    data: HealthDashboardData,
    period: AnalyticsPeriod,
    bundle: PeriodAnalyticsBundle?,
    onAddBodyComp: () -> Unit,
    onAddCircumference: () -> Unit,
    onDeleteEntry: (String, String) -> Unit
) {
    val ext = data.extendedMetrics
    item(key = "body_header", contentType = "section_header") {
        SectionHeader(
            title = "Состав тела и обмеры",
            subtitle = "Вес, ИМТ, % жира, мышцы, вода, висц. жир и 12 обмеров",
            actionLabel = "+ Замер",
            onActionClick = onAddBodyComp
        )
    }

    item(key = "body_summary", contentType = "summary_grid") {
        val bc = ext.latestBodyCompMetric
        val latestWeight = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.weightKg != null }?.weightKg }
        val latestFat = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.bodyFatPercent != null }?.bodyFatPercent }
        val latestMuscle = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.muscleMassKg != null }?.muscleMassKg }
        val latestWater = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.bodyWaterPercent != null }?.bodyWaterPercent }
        val latestVisc = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.visceralFatRating != null }?.visceralFatRating }
        val latestBone = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.boneMassKg != null }?.boneMassKg }
        val latestBmr = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.bmrKcal != null }?.bmrKcal }
        val latestMetaAge = remember(data.allBodyMetrics) { data.allBodyMetrics.firstOrNull { it.metabolicAge != null }?.metabolicAge }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard(
                    "Вес",
                    latestWeight?.let { "${MetricsAnalyticsEngine.formatNum(it)} кг" } ?: "—",
                    "Цель ${MetricsAnalyticsEngine.formatNum(data.profile.targetWeightKg)} кг",
                    MintPrimary,
                    Modifier.weight(1f)
                )
                MiniValueCard(
                    "ИМТ",
                    ext.bmi?.let { MetricsAnalyticsEngine.formatNum(it) } ?: "—",
                    ext.bmiCategoryRu ?: "Укажите рост в профиле",
                    MintPrimary,
                    Modifier.weight(1f)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard("Жир", latestFat?.let { "${MetricsAnalyticsEngine.formatNum(it)}%" } ?: "—", data.profile.targetBodyFatPct?.let { "Цель $it%" } ?: "состав", AmberMedication, Modifier.weight(1f))
                MiniValueCard("Мышцы", latestMuscle?.let { "${MetricsAnalyticsEngine.formatNum(it)} кг" } ?: "—", "масса", MintPrimary, Modifier.weight(1f))
                MiniValueCard("Вода", latestWater?.let { "${MetricsAnalyticsEngine.formatNum(it)}%" } ?: "—", "норма 45–65%", LavenderTertiary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiniValueCard("Висц. жир", latestVisc?.toString() ?: "—", "уровень", CoralSecondary, Modifier.weight(1f))
                MiniValueCard("Кость", latestBone?.let { "${MetricsAnalyticsEngine.formatNum(it)} кг" } ?: "—", "масса", SageNutrition, Modifier.weight(1f))
                MiniValueCard("BMR", latestBmr?.let { "$it" } ?: "—", latestMetaAge?.let { "возр. $it л." } ?: "ккал/д", MintPrimary, Modifier.weight(1f))
            }
            if (bc == null) {
                Text(
                    "Совет: внесите рост в профиле, чтобы ИМТ рассчитывался автоматически.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    item(key = "circumferences_card", contentType = "summary_grid") {
        val c = ext.latestCircumferenceMetric
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, CatCardShape20)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Все обмеры тела", style = MaterialTheme.typography.titleSmall)
                    ext.whr?.let { whr ->
                        Text(
                            "WHR (талия/бёдра): ${String.format(Locale.US, "%.2f", whr)} • ${ext.whrStatusRu.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintPrimary
                        )
                    }
                }
                FilterChip(
                    selected = false,
                    onClick = onAddCircumference,
                    label = { Text("+ Обмеры") }
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CircumCell("Шея", c?.neckCm)
                CircumCell("Плечи", c?.shouldersCm)
                CircumCell("Грудь", c?.chestCm)
                CircumCell("Талия", c?.waistCm)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CircumCell("Бёдра", c?.hipsCm)
                CircumCell("Биц. Л", c?.bicepsLeftCm)
                CircumCell("Биц. П", c?.bicepsRightCm)
                CircumCell("Предпл.", c?.forearmCm)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                CircumCell("Бедро Л", c?.thighLeftCm)
                CircumCell("Бедро П", c?.thighRightCm)
                CircumCell("Голень Л", c?.calfLeftCm)
                CircumCell("Голень П", c?.calfRightCm)
            }
        }
    }

    if (bundle != null) {
        val visibleComps = bundle.bodyComparisons.filter { it.latestValue != null || it.series.isNotEmpty() }
        if (visibleComps.isNotEmpty()) {
            item(key = "body_trends_hdr", contentType = "section_header") {
                SectionHeader(title = "Тренды состава за ${period.labelRu}")
            }
            items(
                items = visibleComps,
                key = { "body_comp_${it.key}" },
                contentType = { "comp_card" }
            ) { comp ->
                ComparisonMetricCard(
                    comparison = comp,
                    accentColor = MintPrimary,
                    periodLabel = period.shortLabelRu
                )
            }
        }
    }

    val compRows = data.bodyCompMetrics
    item(key = "body_journal_hdr", contentType = "section_header") {
        SectionHeader(title = "Журнал веса и обмеров")
    }
    if (compRows.isEmpty()) {
        item(key = "body_empty", contentType = "empty_card") {
            EmptyModuleCard(
                icon = Icons.Filled.MonitorWeight,
                title = "Пока нет замеров тела",
                description = "Фиксируйте вес, % жира, мышечную массу и обхваты для точных трендов.",
                accentColor = MintPrimary
            )
        }
    } else {
        items(items = compRows, key = { "bc_${it.id}" }, contentType = { "metric_row" }) { m ->
            BodyMetricHistoryRow(m = m, vitalsMode = false, onDelete = { onDeleteEntry("bodyMetrics", m.id) })
        }
    }
}

fun LazyListScope.labsCategoryItems(
    data: HealthDashboardData,
    selectedCategory: LabCategory?,
    onSelectCategory: (LabCategory?) -> Unit,
    onAddLab: () -> Unit,
    onDeleteEntry: (String, String) -> Unit,
    labCategoriesRowState: LazyListState
) {
    val ext = data.extendedMetrics
    item(key = "labs_header", contentType = "section_header") {
        SectionHeader(
            title = "Анализы крови и чекапы",
            subtitle = "34 готовых биомаркера и свои показатели",
            actionLabel = "+ Анализ",
            onActionClick = onAddLab
        )
    }

    if (ext.abnormalLatestLabs.isNotEmpty()) {
        item(key = "labs_alert", contentType = "alert_banner") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(CoralContainer.copy(alpha = 0.7f), CatCardShape20)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.Biotech, contentDescription = null, tint = CoralSecondary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Вне референса: ${ext.abnormalLatestLabs.size} показ.",
                        style = MaterialTheme.typography.titleSmall,
                        color = CoralSecondary
                    )
                    Text(
                        ext.abnormalLatestLabs.take(3).joinToString(" • ") {
                            "${it.markerName}: ${MetricsAnalyticsEngine.formatNum(it.value)} ${it.unit}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    item(key = "labs_filter_row", contentType = "filter_row") {
        LazyRow(
            state = labCategoriesRowState,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "lab_cat_all", contentType = "lab_cat_chip") {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Все") }
                )
            }
            items(
                items = LabCategory.entries,
                key = { "lab_cat_${it.name}" },
                contentType = { "lab_cat_chip" }
            ) { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    label = { Text(cat.shortLabelRu) }
                )
            }
        }
    }

    val filtered = data.allLabResults.filter { selectedCategory == null || it.resolvedCategory() == selectedCategory }
    if (filtered.isEmpty()) {
        item(key = "labs_empty", contentType = "empty_card") {
            EmptyModuleCard(
                icon = Icons.Filled.Biotech,
                title = "Анализы ещё не добавлены",
                description = "Добавьте ферритин, витамин D, ТТГ, холестерин, ОАК или собственный маркер с референсом.",
                accentColor = LavenderTertiary
            )
        }
    } else {
        items(items = filtered.take(50), key = { "lab_${it.id}" }, contentType = { "lab_row" }) { lab ->
            LabResultRow(lab = lab, onDelete = { onDeleteEntry("labResults", lab.id) })
        }
    }
}

fun LazyListScope.wellnessCategoryItems(
    data: HealthDashboardData,
    period: AnalyticsPeriod,
    bundle: PeriodAnalyticsBundle?,
    onAddWellness: () -> Unit,
    onAddSleep: () -> Unit,
    onAddMeal: () -> Unit,
    onDeleteEntry: (String, String) -> Unit
) {
    val ext = data.extendedMetrics
    item(key = "well_header", contentType = "section_header") {
        SectionHeader(
            title = "Самочувствие, привычки и сон",
            subtitle = "Энергия, фокус, боль, кофеин, фазы сна и микронутриенты",
            actionLabel = "+ День",
            onActionClick = onAddWellness
        )
    }

    if (bundle != null) {
        item(key = "well_summary_grid", contentType = "summary_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniValueCard("Кофеин ср.", if (bundle.avgCaffeineMg > 0) "${bundle.avgCaffeineMg} мг" else "—", "лимит ${data.profile.maxCaffeineMg ?: 400} мг", AmberMedication, Modifier.weight(1f))
                    MiniValueCard("Осознанность", "${bundle.totalMindfulnessMinutes} м", "за ${period.shortLabelRu}", LavenderTertiary, Modifier.weight(1f))
                    MiniValueCard("Улица/свет", if (bundle.avgSunlightMinutes > 0) "${bundle.avgSunlightMinutes} м" else "—", "в среднем", MintPrimary, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiniValueCard("Экраны ср.", if (bundle.avgScreenTimeMinutes > 0) "${bundle.avgScreenTimeMinutes} м" else "—", "в день", CoralSecondary, Modifier.weight(1f))
                    MiniValueCard("Алкоголь", if (bundle.totalAlcoholUnits > 0.0) MetricsAnalyticsEngine.formatNum(bundle.totalAlcoholUnits) else "0", "порц. за ${period.shortLabelRu}", CoralSecondary, Modifier.weight(1f))
                    MiniValueCard("Боль ср.", bundle.avgPainScore?.let { "${MetricsAnalyticsEngine.formatNum(it)}/10" } ?: "—", "дискомфорт", CoralSecondary, Modifier.weight(1f))
                }
            }
        }
    }

    // Sleep phases & efficiency summary card
    item(key = "well_sleep_phases", contentType = "summary_grid") {
        val sp = ext.latestSleepWithPhases
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(LavenderContainer.copy(alpha = 0.45f), CatCardShape20)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Bedtime, contentDescription = null, tint = LavenderTertiary, modifier = Modifier.size(18.dp))
                    Text("Фазы и эффективность сна", style = MaterialTheme.typography.titleSmall)
                }
                FilterChip(selected = false, onClick = onAddSleep, label = { Text("+ Сон") })
            }
            if (sp == null && bundle?.avgSleepEfficiencyPct == null) {
                Text(
                    "Добавьте фазы в форме записи сна (раздел «Подробнее»), чтобы видеть глубокий/REM сон и эффективность.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextCell("Эффект.", ext.latestSleepEfficiencyPct?.let { "$it%" } ?: "—")
                    TextCell("Глубокий", sp?.deepMinutes?.let { "$it м" } ?: "—")
                    TextCell("REM", sp?.remMinutes?.let { "$it м" } ?: "—")
                    TextCell("Лёгкий", sp?.lightMinutes?.let { "$it м" } ?: "—")
                    TextCell("Дневной", sp?.napMinutes?.let { "$it м" } ?: "—")
                }
            }
        }
    }

    // Nutrition micronutrients summary card
    item(key = "well_micronutrients", contentType = "summary_grid") {
        val micro = ext.micronutrientsToday
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SageContainer.copy(alpha = 0.5f), CatCardShape20)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Restaurant, contentDescription = null, tint = SageNutrition, modifier = Modifier.size(18.dp))
                    Text("Микронутриенты сегодня", style = MaterialTheme.typography.titleSmall)
                }
                FilterChip(selected = false, onClick = onAddMeal, label = { Text("+ Блюдо") })
            }
            if (!micro.hasAny) {
                Text(
                    "Раскройте «Подробнее: микронутриенты» при добавлении еды, чтобы отслеживать клетчатку, сахар, натрий и омега-3.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextCell("Клетч.", "${micro.fiberGrams} г")
                    TextCell("Сахар", "${micro.sugarGrams} г")
                    TextCell("Натрий", "${micro.sodiumMg} мг")
                    TextCell("Омега-3", "${MetricsAnalyticsEngine.formatNum(micro.omega3Grams)} г")
                }
            }
        }
    }

    if (bundle != null) {
        val wellComps = bundle.wellnessComparisons.filter { it.latestValue != null || it.series.isNotEmpty() }
        if (wellComps.isNotEmpty()) {
            item(key = "well_trends_hdr", contentType = "section_header") {
                SectionHeader(title = "Динамика за ${period.labelRu}")
            }
            items(
                items = wellComps,
                key = { "well_comp_${it.key}" },
                contentType = { "comp_card" }
            ) { comp ->
                ComparisonMetricCard(
                    comparison = comp,
                    accentColor = AmberMedication,
                    periodLabel = period.shortLabelRu
                )
            }
        }
    }

    item(key = "well_journal_hdr", contentType = "section_header") {
        SectionHeader(title = "Журнал самочувствия")
    }
    if (data.allWellnessLogs.isEmpty()) {
        item(key = "well_empty", contentType = "empty_card") {
            EmptyModuleCard(
                icon = Icons.Filled.Bolt,
                title = "Записей самочувствия пока нет",
                description = "Отмечайте энергию, фокус, боль, кофеин, экранное время и полезные привычки.",
                accentColor = AmberMedication
            )
        }
    } else {
        items(items = data.allWellnessLogs.take(25), key = { "wl_${it.id}" }, contentType = { "wellness_row" }) { w ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, CatRowShape18)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(38.dp).background(AmberContainer, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = AmberMedication, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        "Энергия ${w.energyLevel}/5 • Фокус ${w.focusLevel}/5 • Усталость ${w.fatigueLevel}/5",
                        style = MaterialTheme.typography.titleSmall
                    )
                    val extras = buildList {
                        if (w.painScore > 0L) add("Боль ${w.painScore}/10 ${w.painLocation.orEmpty()}".trim())
                        w.digestionScore?.let { add("ЖКТ $it/5") }
                        w.caffeineMg?.let { add("Кофеин ${it}мг") }
                        w.sunlightMinutes?.let { add("Улица ${it}м") }
                        w.mindfulnessMinutes?.let { add("Практики ${it}м") }
                    }.joinToString(" • ")
                    Text(
                        DateUtils.formatDisplayDate(w.dateKey) + (if (extras.isNotEmpty()) " • $extras" else ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (w.habitTags.isNotEmpty()) {
                        TagChipWrapRow(horizontalSpacing = 6.dp, verticalSpacing = 4.dp) {
                            w.habitTags.take(5).forEach { tag ->
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnAmberContainer,
                                    modifier = Modifier.background(AmberContainer, CatTagShape10).padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = { onDeleteEntry("wellnessLogs", w.id) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
                }
            }
        }
    }
}

@Composable
private fun BodyMetricHistoryRow(m: BodyMetric, vitalsMode: Boolean, onDelete: () -> Unit) {
    val summary = remember(m, vitalsMode) {
        if (vitalsMode) {
            buildList {
                m.systolicMmHg?.let { s -> m.diastolicMmHg?.let { d -> add("АД $s/$d") } }
                m.restingHeartRateBpm?.let { add("Покой $it") }
                m.heartRateBpm?.let { add("Пульс $it") }
                m.spo2Percent?.let { add("SpO2 $it%") }
                m.bodyTempC?.let { add("${MetricsAnalyticsEngine.formatNum(it)}°C") }
                m.respiratoryRate?.let { add("ЧД $it") }
                m.glucoseMmolL?.let { add("Глюк. ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.hrvMs?.let { add("HRV $it") }
                m.vo2Max?.let { add("VO2 ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.ecgNote?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString(" • ").ifEmpty { "Биометрия" }
        } else {
            buildList {
                m.weightKg?.let { add("${MetricsAnalyticsEngine.formatNum(it)} кг") }
                m.bodyFatPercent?.let { add("Жир ${MetricsAnalyticsEngine.formatNum(it)}%") }
                m.muscleMassKg?.let { add("Мышцы ${MetricsAnalyticsEngine.formatNum(it)} кг") }
                m.bodyWaterPercent?.let { add("Вода ${MetricsAnalyticsEngine.formatNum(it)}%") }
                m.waistCm?.let { add("Талия ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.hipsCm?.let { add("Бёдра ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.chestCm?.let { add("Грудь ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.neckCm?.let { add("Шея ${MetricsAnalyticsEngine.formatNum(it)}") }
                m.bicepsRightCm?.let { add("Биц.П ${MetricsAnalyticsEngine.formatNum(it)}") }
            }.joinToString(" • ").ifEmpty { "Замер тела" }
        }
    }
    val accent = if (vitalsMode) CoralSecondary else MintPrimary
    val bg = if (vitalsMode) CoralContainer else MintContainer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, CatRowShape18)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(38.dp).background(bg, CircleShape), contentAlignment = Alignment.Center) {
            Icon(
                if (vitalsMode) Icons.Filled.Favorite else Icons.Filled.MonitorWeight,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(summary, style = MaterialTheme.typography.titleSmall)
            Text(
                DateUtils.formatDisplayDate(m.dateKey) + (m.note?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
        }
    }
}

@Composable
private fun LabResultRow(lab: LabResult, onDelete: () -> Unit) {
    val status = lab.resolvedStatus()
    val kind = when (status) {
        LabMarkerStatus.NORMAL -> MetricStatusKind.GOOD
        LabMarkerStatus.LOW, LabMarkerStatus.HIGH -> MetricStatusKind.ALERT
        LabMarkerStatus.UNKNOWN -> MetricStatusKind.NEUTRAL
    }
    val refText = remember(lab) {
        when {
            lab.refMin != null && lab.refMax != null -> "Норма: ${MetricsAnalyticsEngine.formatNum(lab.refMin)}–${MetricsAnalyticsEngine.formatNum(lab.refMax)} ${lab.unit}"
            lab.refMin != null -> "Норма: ≥ ${MetricsAnalyticsEngine.formatNum(lab.refMin)} ${lab.unit}"
            lab.refMax != null -> "Норма: ≤ ${MetricsAnalyticsEngine.formatNum(lab.refMax)} ${lab.unit}"
            else -> lab.resolvedCategory().labelRu
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, CatRowShape18)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(lab.markerName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                StatusBadgePill(label = status.labelRu, kind = kind)
            }
            Text(
                "${MetricsAnalyticsEngine.formatNum(lab.value)} ${lab.unit}",
                style = MonoTitleMedium
            )
            Text(
                "$refText • ${DateUtils.formatDisplayDate(lab.dateKey)}" + (lab.labName?.let { " • $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить")
        }
    }
}

@Composable
private fun MiniValueCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surface, CatCardShape20)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent, maxLines = 1)
        Text(
            value,
            style = MonoTitleMedium,
            maxLines = 1
        )
        Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun CircumCell(label: String, value: Double?) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value?.let { MetricsAnalyticsEngine.formatNum(it) } ?: "—",
            style = MonoTitleSmall
        )
    }
}

@Composable
private fun TextCell(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MonoTitleSmall
        )
    }
}
