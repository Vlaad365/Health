package com.example.data.metrics

import androidx.compose.runtime.Immutable
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.BodyMetric
import com.example.data.model.LabMarkerStatus
import com.example.data.model.LabResult
import com.example.data.model.MealLog
import com.example.data.model.SleepLog
import com.example.data.model.UserProfile
import com.example.data.model.WellnessLog
import com.example.ui.viewmodel.DailyTrendPoint
import com.example.util.DateUtils
import java.util.Locale
import kotlin.math.abs

enum class MetricStatusKind {
    GOOD,
    WARN,
    ALERT,
    NEUTRAL
}

@Immutable
data class MetricComparison(
    val key: String,
    val label: String,
    val unit: String,
    val latestValue: Double?,
    val currentAvg: Double?,
    val previousAvg: Double?,
    val deltaPercent: Double?,
    val statusText: String,
    val statusKind: MetricStatusKind,
    val targetValue: Double? = null,
    val refMin: Double? = null,
    val refMax: Double? = null,
    val series: List<DailyTrendPoint> = emptyList(),
    val decimals: Int = 1
) {
    fun formatValue(value: Double?): String {
        if (value == null) return "—"
        return if (decimals == 0) {
            value.toLong().toString()
        } else {
            String.format(Locale.US, "%.${decimals}f", value)
        }
    }

    fun formatDelta(): String? {
        val d = deltaPercent ?: return null
        if (abs(d) < 0.5) return "≈0%"
        val sign = if (d > 0) "+" else ""
        return "$sign${String.format(Locale.US, "%.0f", d)}%"
    }
}

@Immutable
data class MicronutrientTotals(
    val fiberGrams: Long = 0L,
    val sugarGrams: Long = 0L,
    val sodiumMg: Long = 0L,
    val saturatedFatGrams: Double = 0.0,
    val omega3Grams: Double = 0.0,
    val transFatGrams: Double = 0.0,
    val cholesterolMg: Long = 0L,
    val hasAny: Boolean = false
)

@Immutable
data class HighlightMetricTile(
    val id: String,
    val title: String,
    val valueText: String,
    val subtitleText: String,
    val statusKind: MetricStatusKind,
    val medicalCategoryIndex: Int
)

@Immutable
data class PeriodAnalyticsBundle(
    val period: AnalyticsPeriod,
    val vitalsComparisons: List<MetricComparison> = emptyList(),
    val bodyComparisons: List<MetricComparison> = emptyList(),
    val wellnessComparisons: List<MetricComparison> = emptyList(),
    val avgSleepEfficiencyPct: Int? = null,
    val avgDeepMinutes: Long? = null,
    val avgRemMinutes: Long? = null,
    val avgNapMinutes: Long? = null,
    val totalCaffeineMg: Long = 0L,
    val avgCaffeineMg: Long = 0L,
    val totalAlcoholUnits: Double = 0.0,
    val totalMindfulnessMinutes: Long = 0L,
    val avgSunlightMinutes: Long = 0L,
    val avgScreenTimeMinutes: Long = 0L,
    val avgPainScore: Double? = null,
    val labsInPeriodCount: Int = 0,
    val abnormalLabsInPeriodCount: Int = 0
)

@Immutable
data class ExtendedMetricsSummary(
    val latestVitalsMetric: BodyMetric? = null,
    val latestBpMetric: BodyMetric? = null,
    val latestBodyCompMetric: BodyMetric? = null,
    val latestCircumferenceMetric: BodyMetric? = null,
    val latestWellnessToday: WellnessLog? = null,
    val latestWellnessAny: WellnessLog? = null,
    val latestSleepWithPhases: SleepLog? = null,
    val latestSleepEfficiencyPct: Int? = null,
    val bmi: Double? = null,
    val bmiCategoryRu: String? = null,
    val whr: Double? = null,
    val whrStatusRu: String? = null,
    val micronutrientsToday: MicronutrientTotals = MicronutrientTotals(),
    val latestLabsByMarker: List<LabResult> = emptyList(),
    val abnormalLatestLabs: List<LabResult> = emptyList(),
    val dashboardHighlights: List<HighlightMetricTile> = emptyList(),
    val periodBundles: Map<AnalyticsPeriod, PeriodAnalyticsBundle> = emptyMap()
)

object MetricsAnalyticsEngine {

    const val CAT_BIOMETRICS = 0
    const val CAT_BODY_COMP = 1
    const val CAT_LABS = 2
    const val CAT_WELLNESS = 3
    const val CAT_MEDS = 4
    const val CAT_CYCLE = 5

    fun computeBmi(weightKg: Double?, heightCm: Double?): Double? {
        if (weightKg == null || heightCm == null || heightCm <= 50.0) return null
        val hM = heightCm / 100.0
        return weightKg / (hM * hM)
    }

    fun bmiCategoryRu(bmi: Double): Pair<String, MetricStatusKind> = when {
        bmi < 18.5 -> "Дефицит массы" to MetricStatusKind.WARN
        bmi < 25.0 -> "Норма" to MetricStatusKind.GOOD
        bmi < 30.0 -> "Избыточный вес" to MetricStatusKind.WARN
        else -> "Ожирение" to MetricStatusKind.ALERT
    }

    fun whrStatusRu(whr: Double, biologicalSex: String?): Pair<String, MetricStatusKind> {
        val threshold = if (biologicalSex == "MALE") 0.90 else 0.85
        return if (whr <= threshold) "Норма" to MetricStatusKind.GOOD
        else "Повышен" to MetricStatusKind.WARN
    }

    fun compute(
        profile: UserProfile,
        dateKey: String,
        bodyMetrics: List<BodyMetric>,
        labResults: List<LabResult>,
        wellnessLogs: List<WellnessLog>,
        sleepLogs: List<SleepLog>,
        mealsToday: List<MealLog>
    ): ExtendedMetricsSummary {
        val sortedMetrics = bodyMetrics.sortedWith(
            compareByDescending<BodyMetric> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        val sortedWellness = wellnessLogs.sortedWith(
            compareByDescending<WellnessLog> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        val sortedLabs = labResults.sortedWith(
            compareByDescending<LabResult> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L }
        )
        val sortedSleeps = sleepLogs.sortedWith(
            compareByDescending<SleepLog> { it.dateKey }.thenByDescending { it.createdAt?.seconds ?: 0L }
        )

        val latestWeight = sortedMetrics.firstOrNull { it.weightKg != null }?.weightKg
        val latestWaist = sortedMetrics.firstOrNull { it.waistCm != null }?.waistCm
        val latestHips = sortedMetrics.firstOrNull { it.hipsCm != null }?.hipsCm
        val bmi = computeBmi(latestWeight, profile.heightCm)
        val bmiCat = bmi?.let { bmiCategoryRu(it).first }
        val whr = if (latestWaist != null && latestHips != null && latestHips > 0.0) latestWaist / latestHips else null
        val whrStatus = whr?.let { whrStatusRu(it, profile.biologicalSex).first }

        val micronutrientsToday = MicronutrientTotals(
            fiberGrams = mealsToday.sumOf { it.fiberGrams ?: 0L },
            sugarGrams = mealsToday.sumOf { it.sugarGrams ?: 0L },
            sodiumMg = mealsToday.sumOf { it.sodiumMg ?: 0L },
            saturatedFatGrams = mealsToday.sumOf { it.saturatedFatGrams ?: 0.0 },
            omega3Grams = mealsToday.sumOf { it.omega3Grams ?: 0.0 },
            transFatGrams = mealsToday.sumOf { it.transFatGrams ?: 0.0 },
            cholesterolMg = mealsToday.sumOf { it.cholesterolMg ?: 0L },
            hasAny = mealsToday.any { it.hasMicronutrients() }
        )

        val latestLabsByMarker = sortedLabs
            .groupBy { it.markerKey.ifBlank { it.markerName.lowercase() } }
            .values
            .map { it.first() }
            .sortedBy { it.markerName }
        val abnormalLatestLabs = latestLabsByMarker.filter {
            val s = it.resolvedStatus()
            s == LabMarkerStatus.LOW || s == LabMarkerStatus.HIGH
        }

        val latestSleepWithPhases = sortedSleeps.firstOrNull { it.hasPhases() }
        val latestSleepEfficiency = sortedSleeps.firstOrNull { it.sleepEfficiencyPercent() != null }
            ?.sleepEfficiencyPercent()

        val periodBundles = AnalyticsPeriod.entries.associateWith { period ->
            buildPeriodBundle(
                period = period,
                endDateKey = dateKey,
                profile = profile,
                metrics = sortedMetrics,
                wellness = sortedWellness,
                sleeps = sortedSleeps,
                labs = sortedLabs
            )
        }

        val highlights = buildDashboardHighlights(
            profile = profile,
            sortedMetrics = sortedMetrics,
            latestWellness = sortedWellness.firstOrNull { it.dateKey == dateKey } ?: sortedWellness.firstOrNull(),
            bmi = bmi,
            abnormalLabs = abnormalLatestLabs,
            latestSleepEfficiency = latestSleepEfficiency,
            micronutrientsToday = micronutrientsToday
        )

        return ExtendedMetricsSummary(
            latestVitalsMetric = sortedMetrics.firstOrNull { it.hasVitals() },
            latestBpMetric = sortedMetrics.firstOrNull { it.systolicMmHg != null && it.diastolicMmHg != null },
            latestBodyCompMetric = sortedMetrics.firstOrNull { it.weightKg != null || it.bodyFatPercent != null || it.muscleMassKg != null || it.bodyWaterPercent != null },
            latestCircumferenceMetric = sortedMetrics.firstOrNull {
                it.neckCm != null || it.shouldersCm != null || it.chestCm != null || it.waistCm != null ||
                    it.hipsCm != null || it.bicepsLeftCm != null || it.bicepsRightCm != null ||
                    it.forearmCm != null || it.thighLeftCm != null || it.thighRightCm != null ||
                    it.calfLeftCm != null || it.calfRightCm != null
            },
            latestWellnessToday = sortedWellness.firstOrNull { it.dateKey == dateKey },
            latestWellnessAny = sortedWellness.firstOrNull(),
            latestSleepWithPhases = latestSleepWithPhases,
            latestSleepEfficiencyPct = latestSleepEfficiency,
            bmi = bmi,
            bmiCategoryRu = bmiCat,
            whr = whr,
            whrStatusRu = whrStatus,
            micronutrientsToday = micronutrientsToday,
            latestLabsByMarker = latestLabsByMarker,
            abnormalLatestLabs = abnormalLatestLabs,
            dashboardHighlights = highlights,
            periodBundles = periodBundles
        )
    }

    private fun buildPeriodBundle(
        period: AnalyticsPeriod,
        endDateKey: String,
        profile: UserProfile,
        metrics: List<BodyMetric>,
        wellness: List<WellnessLog>,
        sleeps: List<SleepLog>,
        labs: List<LabResult>
    ): PeriodAnalyticsBundle {
        val currentKeys = DateUtils.lastNDaysKeys(period.days, endDateKey)
        val currentSet = currentKeys.toSet()
        val prevEnd = DateUtils.shiftDateKey(endDateKey, -period.days)
        val prevSet = DateUtils.lastNDaysKeys(period.days, prevEnd).toSet()

        val curMetrics = metrics.filter { it.dateKey in currentSet }
        val prevMetrics = metrics.filter { it.dateKey in prevSet }
        val curWellness = wellness.filter { it.dateKey in currentSet }
        val prevWellness = wellness.filter { it.dateKey in prevSet }
        val curSleeps = sleeps.filter { it.dateKey in currentSet }
        val curLabs = labs.filter { it.dateKey in currentSet }

        val vitals = buildList {
            add(
                compareMetric(
                    key = "spo2",
                    label = "SpO2",
                    unit = "%",
                    cur = curMetrics.mapNotNull { it.spo2Percent?.toDouble()?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.spo2Percent?.toDouble() },
                    refMin = 95.0,
                    refMax = 100.0,
                    target = 98.0,
                    decimals = 0,
                    classify = { v ->
                        when {
                            v >= 95.0 -> "В норме" to MetricStatusKind.GOOD
                            v >= 92.0 -> "Понижен" to MetricStatusKind.WARN
                            else -> "Низкий" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "rhr",
                    label = "Пульс покоя",
                    unit = "уд/м",
                    cur = curMetrics.mapNotNull { (it.restingHeartRateBpm ?: it.heartRateBpm)?.toDouble()?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { (it.restingHeartRateBpm ?: it.heartRateBpm)?.toDouble() },
                    refMin = 50.0,
                    refMax = 80.0,
                    target = profile.targetRestingHr?.toDouble(),
                    decimals = 0,
                    classify = { v ->
                        when {
                            v in 48.0..80.0 -> "Норма" to MetricStatusKind.GOOD
                            v <= 95.0 -> "Выше нормы" to MetricStatusKind.WARN
                            else -> "Высокий" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "hrv",
                    label = "ВСР (HRV)",
                    unit = "мс",
                    cur = curMetrics.mapNotNull { it.hrvMs?.toDouble()?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.hrvMs?.toDouble() },
                    refMin = 35.0,
                    refMax = 100.0,
                    decimals = 0,
                    classify = { v ->
                        when {
                            v >= 40.0 -> "Хорошее восст." to MetricStatusKind.GOOD
                            v >= 25.0 -> "Умеренное" to MetricStatusKind.WARN
                            else -> "Усталость" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "glucose",
                    label = "Глюкоза",
                    unit = "ммоль/л",
                    cur = curMetrics.mapNotNull { it.glucoseMmolL?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.glucoseMmolL },
                    refMin = 3.9,
                    refMax = 5.9,
                    decimals = 1,
                    classify = { v ->
                        when {
                            v in 3.9..6.1 -> "В норме" to MetricStatusKind.GOOD
                            v < 3.9 -> "Ниже нормы" to MetricStatusKind.ALERT
                            v <= 7.8 -> "Повышена" to MetricStatusKind.WARN
                            else -> "Высокая" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "temp",
                    label = "Температура",
                    unit = "°C",
                    cur = curMetrics.mapNotNull { it.bodyTempC?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.bodyTempC },
                    refMin = 36.1,
                    refMax = 37.2,
                    decimals = 1,
                    classify = { v ->
                        when {
                            v in 35.8..37.2 -> "Норма" to MetricStatusKind.GOOD
                            v < 35.8 -> "Понижена" to MetricStatusKind.WARN
                            v <= 38.0 -> "Субфебрильная" to MetricStatusKind.WARN
                            else -> "Высокая" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "vo2max",
                    label = "VO2 max",
                    unit = "мл/кг",
                    cur = curMetrics.mapNotNull { it.vo2Max?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.vo2Max },
                    decimals = 1,
                    classify = { v ->
                        when {
                            v >= 42.0 -> "Отлично" to MetricStatusKind.GOOD
                            v >= 32.0 -> "Хорошо" to MetricStatusKind.NEUTRAL
                            else -> "Есть потенциал" to MetricStatusKind.WARN
                        }
                    }
                )
            )
        }

        val body = buildList {
            add(
                compareMetric(
                    key = "weight",
                    label = "Вес",
                    unit = "кг",
                    cur = curMetrics.mapNotNull { it.weightKg?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.weightKg },
                    target = profile.targetWeightKg,
                    decimals = 1,
                    classify = { v ->
                        val diff = abs(v - profile.targetWeightKg)
                        when {
                            diff <= 1.5 -> "Близко к цели" to MetricStatusKind.GOOD
                            diff <= 5.0 -> "В процессе" to MetricStatusKind.NEUTRAL
                            else -> "До цели ${String.format(Locale.US, "%.1f", diff)} кг" to MetricStatusKind.WARN
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "body_fat",
                    label = "Жир в теле",
                    unit = "%",
                    cur = curMetrics.mapNotNull { it.bodyFatPercent?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.bodyFatPercent },
                    target = profile.targetBodyFatPct,
                    decimals = 1,
                    classify = { v ->
                        val maxGood = if (profile.biologicalSex == "MALE") 22.0 else 30.0
                        when {
                            v <= maxGood -> "В норме" to MetricStatusKind.GOOD
                            else -> "Выше оптимума" to MetricStatusKind.WARN
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "muscle",
                    label = "Мышечная масса",
                    unit = "кг",
                    cur = curMetrics.mapNotNull { it.muscleMassKg?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.muscleMassKg },
                    decimals = 1,
                    classify = { _ -> "Зафиксировано" to MetricStatusKind.NEUTRAL }
                )
            )
            add(
                compareMetric(
                    key = "water_pct",
                    label = "Вода в теле",
                    unit = "%",
                    cur = curMetrics.mapNotNull { it.bodyWaterPercent?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.bodyWaterPercent },
                    refMin = 45.0,
                    refMax = 65.0,
                    decimals = 1,
                    classify = { v ->
                        if (v in 45.0..65.0) "В норме" to MetricStatusKind.GOOD
                        else "Вне нормы" to MetricStatusKind.WARN
                    }
                )
            )
            add(
                compareMetric(
                    key = "waist",
                    label = "Талия",
                    unit = "см",
                    cur = curMetrics.mapNotNull { it.waistCm?.let { v -> it.dateKey to v } },
                    prev = prevMetrics.mapNotNull { it.waistCm },
                    decimals = 1,
                    classify = { _ -> "Обмер" to MetricStatusKind.NEUTRAL }
                )
            )
        }

        val well = buildList {
            add(
                compareMetric(
                    key = "energy",
                    label = "Энергия",
                    unit = "/5",
                    cur = curWellness.map { it.dateKey to it.energyLevel.toDouble() },
                    prev = prevWellness.map { it.energyLevel.toDouble() },
                    refMin = 3.0,
                    refMax = 5.0,
                    decimals = 1,
                    classify = { v ->
                        when {
                            v >= 3.8 -> "Высокая" to MetricStatusKind.GOOD
                            v >= 2.8 -> "Средняя" to MetricStatusKind.NEUTRAL
                            else -> "Низкая" to MetricStatusKind.WARN
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "focus",
                    label = "Фокус",
                    unit = "/5",
                    cur = curWellness.map { it.dateKey to it.focusLevel.toDouble() },
                    prev = prevWellness.map { it.focusLevel.toDouble() },
                    refMin = 3.0,
                    refMax = 5.0,
                    decimals = 1,
                    classify = { v ->
                        when {
                            v >= 3.8 -> "Ясный" to MetricStatusKind.GOOD
                            v >= 2.8 -> "Норма" to MetricStatusKind.NEUTRAL
                            else -> "Рассеянный" to MetricStatusKind.WARN
                        }
                    }
                )
            )
            add(
                compareMetric(
                    key = "caffeine",
                    label = "Кофеин",
                    unit = "мг",
                    cur = curWellness.mapNotNull { it.caffeineMg?.toDouble()?.let { v -> it.dateKey to v } },
                    prev = prevWellness.mapNotNull { it.caffeineMg?.toDouble() },
                    target = (profile.maxCaffeineMg ?: 400L).toDouble(),
                    decimals = 0,
                    classify = { v ->
                        val limit = (profile.maxCaffeineMg ?: 400L).toDouble()
                        if (v <= limit) "В лимите" to MetricStatusKind.GOOD
                        else "Выше лимита" to MetricStatusKind.WARN
                    }
                )
            )
            add(
                compareMetric(
                    key = "pain",
                    label = "Боль",
                    unit = "/10",
                    cur = curWellness.map { it.dateKey to it.painScore.toDouble() },
                    prev = prevWellness.map { it.painScore.toDouble() },
                    refMin = 0.0,
                    refMax = 3.0,
                    decimals = 1,
                    classify = { v ->
                        when {
                            v <= 1.0 -> "Нет боли" to MetricStatusKind.GOOD
                            v <= 4.0 -> "Слабая" to MetricStatusKind.WARN
                            else -> "Выраженная" to MetricStatusKind.ALERT
                        }
                    }
                )
            )
        }

        val effList = curSleeps.mapNotNull { it.sleepEfficiencyPercent() }
        val deepList = curSleeps.mapNotNull { it.deepMinutes }
        val remList = curSleeps.mapNotNull { it.remMinutes }
        val napList = curSleeps.mapNotNull { it.napMinutes }
        val caffeineList = curWellness.mapNotNull { it.caffeineMg }
        val screenList = curWellness.mapNotNull { it.screenTimeMinutes }
        val sunList = curWellness.mapNotNull { it.sunlightMinutes }
        val painList = curWellness.map { it.painScore.toDouble() }
        val abnormalInPeriod = curLabs.count {
            val s = it.resolvedStatus()
            s == LabMarkerStatus.LOW || s == LabMarkerStatus.HIGH
        }

        return PeriodAnalyticsBundle(
            period = period,
            vitalsComparisons = vitals,
            bodyComparisons = body,
            wellnessComparisons = well,
            avgSleepEfficiencyPct = effList.takeIf { it.isNotEmpty() }?.average()?.toInt(),
            avgDeepMinutes = deepList.takeIf { it.isNotEmpty() }?.average()?.toLong(),
            avgRemMinutes = remList.takeIf { it.isNotEmpty() }?.average()?.toLong(),
            avgNapMinutes = napList.takeIf { it.isNotEmpty() }?.average()?.toLong(),
            totalCaffeineMg = caffeineList.sum(),
            avgCaffeineMg = caffeineList.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L,
            totalAlcoholUnits = curWellness.sumOf { it.alcoholUnits ?: 0.0 },
            totalMindfulnessMinutes = curWellness.sumOf { it.mindfulnessMinutes ?: 0L },
            avgSunlightMinutes = sunList.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L,
            avgScreenTimeMinutes = screenList.takeIf { it.isNotEmpty() }?.average()?.toLong() ?: 0L,
            avgPainScore = painList.takeIf { it.isNotEmpty() }?.average(),
            labsInPeriodCount = curLabs.size,
            abnormalLabsInPeriodCount = abnormalInPeriod
        )
    }

    private fun compareMetric(
        key: String,
        label: String,
        unit: String,
        cur: List<Pair<String, Double>>,
        prev: List<Double>,
        target: Double? = null,
        refMin: Double? = null,
        refMax: Double? = null,
        decimals: Int = 1,
        classify: (Double) -> Pair<String, MetricStatusKind>
    ): MetricComparison {
        val sortedCur = cur.sortedBy { it.first }
        val latest = sortedCur.lastOrNull()?.second
        val curAvg = sortedCur.map { it.second }.takeIf { it.isNotEmpty() }?.average()
        val prevAvg = prev.takeIf { it.isNotEmpty() }?.average()
        val delta = if (curAvg != null && prevAvg != null && abs(prevAvg) > 0.001) {
            ((curAvg - prevAvg) / prevAvg) * 100.0
        } else null
        val (statusText, statusKind) = latest?.let(classify) ?: ("Нет данных" to MetricStatusKind.NEUTRAL)
        val series = sortedCur.takeLast(14).map { (d, v) ->
            DailyTrendPoint(d, DateUtils.shortDateLabel(d).take(5), v.toFloat())
        }
        return MetricComparison(
            key = key,
            label = label,
            unit = unit,
            latestValue = latest,
            currentAvg = curAvg,
            previousAvg = prevAvg,
            deltaPercent = delta,
            statusText = statusText,
            statusKind = statusKind,
            targetValue = target,
            refMin = refMin,
            refMax = refMax,
            series = series,
            decimals = decimals
        )
    }

    private fun buildDashboardHighlights(
        profile: UserProfile,
        sortedMetrics: List<BodyMetric>,
        latestWellness: WellnessLog?,
        bmi: Double?,
        abnormalLabs: List<LabResult>,
        latestSleepEfficiency: Int?,
        micronutrientsToday: MicronutrientTotals
    ): List<HighlightMetricTile> = buildList {
        val spo2 = sortedMetrics.firstOrNull { it.spo2Percent != null }?.spo2Percent
        val hrv = sortedMetrics.firstOrNull { it.hrvMs != null }?.hrvMs
        val glucose = sortedMetrics.firstOrNull { it.glucoseMmolL != null }?.glucoseMmolL

        if (abnormalLabs.isNotEmpty()) {
            val first = abnormalLabs.first()
            add(
                HighlightMetricTile(
                    id = "hl_labs_alert",
                    title = "Анализы",
                    valueText = "${abnormalLabs.size} вне нормы",
                    subtitleText = "${first.markerName}: ${formatNum(first.value)} ${first.unit}",
                    statusKind = MetricStatusKind.ALERT,
                    medicalCategoryIndex = CAT_LABS
                )
            )
        }
        if (spo2 != null) {
            add(
                HighlightMetricTile(
                    id = "hl_spo2",
                    title = "SpO2",
                    valueText = "$spo2%",
                    subtitleText = if (spo2 >= 95L) "Норма" else "Понижен",
                    statusKind = if (spo2 >= 95L) MetricStatusKind.GOOD else MetricStatusKind.WARN,
                    medicalCategoryIndex = CAT_BIOMETRICS
                )
            )
        }
        if (hrv != null) {
            add(
                HighlightMetricTile(
                    id = "hl_hrv",
                    title = "ВСР (HRV)",
                    valueText = "$hrv мс",
                    subtitleText = if (hrv >= 40L) "Восстановлен" else "Нужен отдых",
                    statusKind = if (hrv >= 40L) MetricStatusKind.GOOD else MetricStatusKind.WARN,
                    medicalCategoryIndex = CAT_BIOMETRICS
                )
            )
        }
        if (glucose != null) {
            val ok = glucose in 3.9..6.1
            add(
                HighlightMetricTile(
                    id = "hl_glucose",
                    title = "Глюкоза",
                    valueText = "${formatNum(glucose)} ммоль/л",
                    subtitleText = if (ok) "В норме" else "Внимание",
                    statusKind = if (ok) MetricStatusKind.GOOD else MetricStatusKind.WARN,
                    medicalCategoryIndex = CAT_BIOMETRICS
                )
            )
        }
        if (bmi != null) {
            val (label, kind) = bmiCategoryRu(bmi)
            add(
                HighlightMetricTile(
                    id = "hl_bmi",
                    title = "ИМТ",
                    valueText = formatNum(bmi),
                    subtitleText = label,
                    statusKind = kind,
                    medicalCategoryIndex = CAT_BODY_COMP
                )
            )
        }
        if (latestWellness != null) {
            val energyKind = when {
                latestWellness.energyLevel >= 4L -> MetricStatusKind.GOOD
                latestWellness.energyLevel == 3L -> MetricStatusKind.NEUTRAL
                else -> MetricStatusKind.WARN
            }
            add(
                HighlightMetricTile(
                    id = "hl_energy",
                    title = "Энергия",
                    valueText = "${latestWellness.energyLevel}/5",
                    subtitleText = latestWellness.caffeineMg?.let { "Кофеин: $it мг" } ?: "Фокус: ${latestWellness.focusLevel}/5",
                    statusKind = energyKind,
                    medicalCategoryIndex = CAT_WELLNESS
                )
            )
        }
        if (latestSleepEfficiency != null) {
            add(
                HighlightMetricTile(
                    id = "hl_sleep_eff",
                    title = "Эфф. сна",
                    valueText = "$latestSleepEfficiency%",
                    subtitleText = if (latestSleepEfficiency >= 85) "Качественный" else "Фрагментированный",
                    statusKind = if (latestSleepEfficiency >= 85) MetricStatusKind.GOOD else MetricStatusKind.WARN,
                    medicalCategoryIndex = CAT_WELLNESS
                )
            )
        }
        if (micronutrientsToday.fiberGrams > 0L) {
            val goal = profile.targetFiberGrams ?: 28L
            add(
                HighlightMetricTile(
                    id = "hl_fiber",
                    title = "Клетчатка",
                    valueText = "${micronutrientsToday.fiberGrams} г",
                    subtitleText = "Цель: $goal г",
                    statusKind = if (micronutrientsToday.fiberGrams >= goal * 0.7) MetricStatusKind.GOOD else MetricStatusKind.NEUTRAL,
                    medicalCategoryIndex = CAT_BODY_COMP
                )
            )
        }
    }.take(6)

    fun formatNum(value: Double): String =
        if (abs(value - value.toLong().toDouble()) < 0.01) value.toLong().toString()
        else String.format(Locale.US, "%.1f", value)
}
