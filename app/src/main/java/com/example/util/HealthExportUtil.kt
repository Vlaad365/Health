package com.example.util

import android.content.Context
import android.content.Intent
import com.example.data.metrics.MetricsAnalyticsEngine
import com.example.data.model.AnalyticsPeriod
import com.example.data.model.BodyMetric
import com.example.data.model.LabResult
import com.example.data.model.MealLog
import com.example.data.model.SleepLog
import com.example.data.model.WellnessLog
import com.example.ui.viewmodel.HealthDashboardData
import java.util.Locale

object HealthExportUtil {

    fun buildTextReport(data: HealthDashboardData, period: AnalyticsPeriod): String {
        val keys = DateUtils.lastNDaysKeys(period.days, data.selectedDateKey).toSet()
        val ext = data.extendedMetrics
        val bundle = ext.periodBundles[period]
        val metrics = data.allBodyMetrics.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }
        val labs = data.allLabResults.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }
        val wellness = data.allWellnessLogs.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }
        val meals = data.mealLogsToday

        return buildString {
            appendLine("ОТЧЁТ ПО ЗДОРОВЬЮ — «Здоровье»")
            appendLine("Пациент/пользователь: ${data.profile.displayName}")
            appendLine("Период: ${period.labelRu} (по ${DateUtils.formatDisplayDate(data.selectedDateKey)})")
            appendLine("Индекс баланса сегодня: ${data.wellnessScore}/100")
            appendLine()

            appendLine("— СОСТАВ ТЕЛА И ИНДЕКСЫ —")
            ext.latestBodyCompMetric?.weightKg?.let {
                appendLine("Вес: ${fmt(it)} кг (цель ${fmt(data.profile.targetWeightKg)} кг)")
            }
            data.profile.heightCm?.let { appendLine("Рост: ${fmt(it)} см") }
            ext.bmi?.let { appendLine("ИМТ: ${fmt(it)} (${ext.bmiCategoryRu.orEmpty()})") }
            ext.whr?.let { appendLine("WHR (талия/бёдра): ${String.format(Locale.US, "%.2f", it)} (${ext.whrStatusRu.orEmpty()})") }
            ext.latestBodyCompMetric?.bodyFatPercent?.let { appendLine("Жир: ${fmt(it)}%") }
            ext.latestBodyCompMetric?.muscleMassKg?.let { appendLine("Мышцы: ${fmt(it)} кг") }
            ext.latestBodyCompMetric?.bodyWaterPercent?.let { appendLine("Вода в теле: ${fmt(it)}%") }
            appendLine()

            if (bundle != null) {
                appendLine("— СРАВНЕНИЕ ЗА ${period.labelRu.uppercase(Locale.getDefault())} —")
                (bundle.vitalsComparisons + bundle.bodyComparisons + bundle.wellnessComparisons)
                    .filter { it.currentAvg != null }
                    .forEach { c ->
                        val delta = c.formatDelta()?.let { " ($it к пред. периоду)" } ?: ""
                        appendLine("${c.label}: ср. ${c.formatValue(c.currentAvg)} ${c.unit}$delta • ${c.statusText}")
                    }
                bundle.avgSleepEfficiencyPct?.let { appendLine("Эффективность сна (ср.): $it%") }
                if (bundle.totalCaffeineMg > 0) appendLine("Кофеин (ср.): ${bundle.avgCaffeineMg} мг/запись")
                if (bundle.totalMindfulnessMinutes > 0) appendLine("Осознанность (всего): ${bundle.totalMindfulnessMinutes} мин")
                appendLine()
            }

            if (metrics.isNotEmpty()) {
                appendLine("— ПОСЛЕДНИЕ ИЗМЕРЕНИЯ (${metrics.size}) —")
                metrics.take(25).forEach { m ->
                    val parts = buildList {
                        m.systolicMmHg?.let { s -> m.diastolicMmHg?.let { d -> add("АД $s/$d") } }
                        m.heartRateBpm?.let { add("пульс $it") }
                        m.restingHeartRateBpm?.let { add("пульс покоя $it") }
                        m.spo2Percent?.let { add("SpO2 $it%") }
                        m.bodyTempC?.let { add("t° ${fmt(it)}") }
                        m.respiratoryRate?.let { add("ЧД $it") }
                        m.glucoseMmolL?.let { add("глюкоза ${fmt(it)} ммоль/л") }
                        m.hrvMs?.let { add("HRV $it мс") }
                        m.vo2Max?.let { add("VO2max ${fmt(it)}") }
                        m.weightKg?.let { add("${fmt(it)} кг") }
                        m.waistCm?.let { add("талия ${fmt(it)} см") }
                    }
                    if (parts.isNotEmpty()) appendLine("${m.dateKey}: ${parts.joinToString(", ")}")
                }
                appendLine()
            }

            if (labs.isNotEmpty()) {
                appendLine("— АНАЛИЗЫ КРОВИ (${labs.size}) —")
                labs.forEach { l ->
                    val ref = when {
                        l.refMin != null && l.refMax != null -> " [норма ${fmt(l.refMin)}–${fmt(l.refMax)}]"
                        l.refMin != null -> " [норма ≥${fmt(l.refMin)}]"
                        l.refMax != null -> " [норма ≤${fmt(l.refMax)}]"
                        else -> ""
                    }
                    appendLine("${l.dateKey} • ${l.markerName}: ${fmt(l.value)} ${l.unit}$ref — ${l.resolvedStatus().labelRu}")
                }
                appendLine()
            }

            if (wellness.isNotEmpty()) {
                appendLine("— САМОЧУВСТВИЕ И ПРИВЫЧКИ (${wellness.size}) —")
                wellness.take(15).forEach { w ->
                    val extras = buildList {
                        if (w.painScore > 0L) add("боль ${w.painScore}/10 ${w.painLocation.orEmpty()}".trim())
                        w.caffeineMg?.let { add("кофеин ${it}мг") }
                        w.sunlightMinutes?.let { add("улица ${it}м") }
                        w.mindfulnessMinutes?.let { add("практики ${it}м") }
                    }
                    val tail = if (extras.isNotEmpty()) " | ${extras.joinToString(", ")}" else ""
                    appendLine("${w.dateKey}: энергия ${w.energyLevel}/5, фокус ${w.focusLevel}/5, усталость ${w.fatigueLevel}/5$tail")
                }
                appendLine()
            }

            if (meals.any { it.hasMicronutrients() }) {
                val micro = ext.micronutrientsToday
                appendLine("— МИКРОНУТРИЕНТЫ СЕГОДНЯ —")
                appendLine("Клетчатка: ${micro.fiberGrams} г, сахар: ${micro.sugarGrams} г, натрий: ${micro.sodiumMg} мг, омега-3: ${fmt(micro.omega3Grams)} г")
                appendLine()
            }

            appendLine("Примечание: отчёт носит информационный характер и не заменяет консультацию врача.")
        }
    }

    fun buildCsv(
        bodyMetrics: List<BodyMetric>,
        labResults: List<LabResult>,
        wellnessLogs: List<WellnessLog>,
        sleepLogs: List<SleepLog>,
        mealLogs: List<MealLog>,
        endDateKey: String,
        period: AnalyticsPeriod
    ): String {
        val keys = DateUtils.lastNDaysKeys(period.days, endDateKey).toSet()
        val sb = StringBuilder()
        sb.append('\uFEFF') // UTF-8 BOM for Excel Cyrillic compatibility
        sb.appendLine("Тип;Дата;Показатель;Значение;Единица;НормаМин;НормаМакс;Статус;Комментарий")

        bodyMetrics.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }.forEach { m ->
            fun row(name: String, value: Any?, unit: String) {
                if (value != null) sb.appendLine("Биометрия;${m.dateKey};$name;$value;$unit;;;;${esc(m.note)}")
            }
            row("Пульс", m.heartRateBpm, "уд/мин")
            row("Пульс покоя", m.restingHeartRateBpm, "уд/мин")
            row("АД верхнее", m.systolicMmHg, "мм рт.ст.")
            row("АД нижнее", m.diastolicMmHg, "мм рт.ст.")
            row("SpO2", m.spo2Percent, "%")
            row("Температура", m.bodyTempC, "°C")
            row("Частота дыхания", m.respiratoryRate, "вд/мин")
            row("Глюкоза", m.glucoseMmolL, "ммоль/л")
            row("ВСР (HRV)", m.hrvMs, "мс")
            row("VO2 max", m.vo2Max, "мл/кг/мин")
            row("Вес", m.weightKg, "кг")
            row("Жир", m.bodyFatPercent, "%")
            row("Мышцы", m.muscleMassKg, "кг")
            row("Висцеральный жир", m.visceralFatRating, "уровень")
            row("Вода в теле", m.bodyWaterPercent, "%")
            row("Костная масса", m.boneMassKg, "кг")
            row("BMR", m.bmrKcal, "ккал")
            row("Метаболический возраст", m.metabolicAge, "лет")
            row("Шея", m.neckCm, "см")
            row("Плечи", m.shouldersCm, "см")
            row("Грудь", m.chestCm, "см")
            row("Талия", m.waistCm, "см")
            row("Бёдра", m.hipsCm, "см")
            row("Бицепс Л", m.bicepsLeftCm, "см")
            row("Бицепс П", m.bicepsRightCm, "см")
            row("Предплечье", m.forearmCm, "см")
            row("Бедро Л", m.thighLeftCm, "см")
            row("Бедро П", m.thighRightCm, "см")
            row("Голень Л", m.calfLeftCm, "см")
            row("Голень П", m.calfRightCm, "см")
        }

        labResults.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }.forEach { l ->
            sb.appendLine(
                "Анализ;${l.dateKey};${esc(l.markerName)};${l.value};${esc(l.unit)};${l.refMin ?: ""};${l.refMax ?: ""};${l.resolvedStatus().labelRu};${esc(l.labName ?: l.note)}"
            )
        }

        wellnessLogs.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }.forEach { w ->
            sb.appendLine("Самочувствие;${w.dateKey};Энергия;${w.energyLevel};/5;;;;${esc(w.note)}")
            sb.appendLine("Самочувствие;${w.dateKey};Фокус;${w.focusLevel};/5;;;;")
            sb.appendLine("Самочувствие;${w.dateKey};Усталость;${w.fatigueLevel};/5;;;;")
            sb.appendLine("Самочувствие;${w.dateKey};Боль;${w.painScore};/10;;;;${esc(w.painLocation)}")
            w.caffeineMg?.let { sb.appendLine("Привычка;${w.dateKey};Кофеин;$it;мг;;;;") }
            w.alcoholUnits?.let { sb.appendLine("Привычка;${w.dateKey};Алкоголь;$it;порц.;;;;") }
            w.sunlightMinutes?.let { sb.appendLine("Привычка;${w.dateKey};Улица/свет;$it;мин;;;;") }
            w.screenTimeMinutes?.let { sb.appendLine("Привычка;${w.dateKey};Экраны;$it;мин;;;;") }
            w.mindfulnessMinutes?.let { sb.appendLine("Привычка;${w.dateKey};Осознанность;$it;мин;;;;") }
        }

        sleepLogs.filter { it.dateKey in keys }.sortedByDescending { it.dateKey }.forEach { s ->
            sb.appendLine("Сон;${s.dateKey};Длительность;${s.durationMinutes};мин;;;;${esc(s.note)}")
            s.sleepEfficiencyPercent()?.let { sb.appendLine("Сон;${s.dateKey};Эффективность;$it;%;;;;") }
            s.deepMinutes?.let { sb.appendLine("Сон;${s.dateKey};Глубокий сон;$it;мин;;;;") }
            s.remMinutes?.let { sb.appendLine("Сон;${s.dateKey};REM-сон;$it;мин;;;;") }
            s.lightMinutes?.let { sb.appendLine("Сон;${s.dateKey};Лёгкий сон;$it;мин;;;;") }
            s.napMinutes?.let { sb.appendLine("Сон;${s.dateKey};Дневной сон;$it;мин;;;;") }
        }

        mealLogs.filter { it.dateKey in keys && it.hasMicronutrients() }.sortedByDescending { it.dateKey }.forEach { meal ->
            meal.fiberGrams?.let { sb.appendLine("Питание;${meal.dateKey};Клетчатка;$it;г;;;;${esc(meal.title)}") }
            meal.sugarGrams?.let { sb.appendLine("Питание;${meal.dateKey};Сахар;$it;г;;;;${esc(meal.title)}") }
            meal.sodiumMg?.let { sb.appendLine("Питание;${meal.dateKey};Натрий;$it;мг;;;;${esc(meal.title)}") }
            meal.omega3Grams?.let { sb.appendLine("Питание;${meal.dateKey};Омега-3;$it;г;;;;${esc(meal.title)}") }
        }

        return sb.toString()
    }

    fun shareText(context: Context, subject: String, body: String, mimeType: String = "text/plain") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(sendIntent, "Поделиться отчётом здоровья")
        context.startActivity(chooser)
    }

    private fun esc(raw: String?): String =
        raw.orEmpty().replace(';', ',').replace('\n', ' ').trim()

    private fun fmt(value: Double): String = MetricsAnalyticsEngine.formatNum(value)
}
