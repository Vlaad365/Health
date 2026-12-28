package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class BiologicalSex(val labelRu: String) {
    FEMALE("Женский"),
    MALE("Мужской"),
    OTHER("Не указывать");

    companion object {
        fun fromRaw(raw: String?): BiologicalSex =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class GlucoseContext(val labelRu: String) {
    FASTING("Натощак"),
    POST_MEAL("После еды"),
    RANDOM("В течение дня");

    companion object {
        fun fromRaw(raw: String?): GlucoseContext =
            entries.firstOrNull { it.name == raw } ?: FASTING
    }
}

enum class MeasurementTimeSlot(val labelRu: String) {
    MORNING("Утро"),
    DAY("День"),
    EVENING("Вечер");

    companion object {
        fun fromRaw(raw: String?): MeasurementTimeSlot =
            entries.firstOrNull { it.name == raw } ?: MORNING
    }
}

enum class AnalyticsPeriod(val days: Int, val labelRu: String, val shortLabelRu: String) {
    DAYS_7(7, "7 дней", "7 дн."),
    DAYS_30(30, "30 дней", "30 дн."),
    DAYS_90(90, "90 дней", "90 дн.")
}

enum class LabCategory(val labelRu: String, val shortLabelRu: String) {
    CBC("Общий анализ крови", "ОАК"),
    METABOLIC("Углеводный обмен", "Обмен"),
    LIPIDS("Липидный профиль", "Липиды"),
    IRON("Железо и анемия", "Железо"),
    VITAMINS("Витамины и минералы", "Витамины"),
    THYROID("Щитовидная железа", "Щитовидка"),
    ORGANS("Печень, почки и воспаление", "Органы"),
    CUSTOM("Свои показатели", "Свои");

    companion object {
        fun fromRaw(raw: String?): LabCategory =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class LabMarkerStatus(val labelRu: String) {
    LOW("Ниже нормы"),
    NORMAL("В норме"),
    HIGH("Выше нормы"),
    UNKNOWN("Без нормы")
}

@Immutable
@Keep
@IgnoreExtraProperties
data class LabResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val markerKey: String = "",
    val markerName: String = "",
    val category: String = LabCategory.CUSTOM.name,
    val value: Double = 0.0,
    val unit: String = "",
    val refMin: Double? = null,
    val refMax: Double? = null,
    val labName: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCategory(): LabCategory = LabCategory.fromRaw(category)

    fun resolvedStatus(): LabMarkerStatus = classifyLabValue(value, refMin, refMax)

    companion object {
        fun classifyLabValue(value: Double, refMin: Double?, refMax: Double?): LabMarkerStatus {
            if (refMin == null && refMax == null) return LabMarkerStatus.UNKNOWN
            if (refMin != null && value < refMin) return LabMarkerStatus.LOW
            if (refMax != null && value > refMax) return LabMarkerStatus.HIGH
            return LabMarkerStatus.NORMAL
        }
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class WellnessLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val energyLevel: Long = 3L,
    val focusLevel: Long = 3L,
    val fatigueLevel: Long = 2L,
    val painScore: Long = 0L,
    val painLocation: String? = null,
    val digestionScore: Long? = null,
    val caffeineMg: Long? = null,
    val alcoholUnits: Double? = null,
    val nicotineCount: Long? = null,
    val screenTimeMinutes: Long? = null,
    val sunlightMinutes: Long? = null,
    val mindfulnessMinutes: Long? = null,
    val habitTags: List<String> = emptyList(),
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class LabMarkerPreset(
    val key: String,
    val nameRu: String,
    val category: LabCategory,
    val unit: String,
    val defaultRefMin: Double?,
    val defaultRefMax: Double?
)

object LabMarkerCatalog {
    val presets: List<LabMarkerPreset> = listOf(
        // ОАК (6)
        LabMarkerPreset("hemoglobin", "Гемоглобин", LabCategory.CBC, "г/л", 120.0, 160.0),
        LabMarkerPreset("rbc", "Эритроциты", LabCategory.CBC, "10¹²/л", 3.9, 5.5),
        LabMarkerPreset("wbc", "Лейкоциты", LabCategory.CBC, "10⁹/л", 4.0, 9.0),
        LabMarkerPreset("platelets", "Тромбоциты", LabCategory.CBC, "10⁹/л", 150.0, 400.0),
        LabMarkerPreset("hematocrit", "Гематокрит", LabCategory.CBC, "%", 36.0, 48.0),
        LabMarkerPreset("esr", "СОЭ", LabCategory.CBC, "мм/ч", 0.0, 15.0),

        // Углеводный обмен (3)
        LabMarkerPreset("glucose_venous", "Глюкоза (венозная)", LabCategory.METABOLIC, "ммоль/л", 3.9, 5.9),
        LabMarkerPreset("hba1c", "Гликированный гемоглобин (HbA1c)", LabCategory.METABOLIC, "%", 4.0, 5.6),
        LabMarkerPreset("insulin", "Инсулин натощак", LabCategory.METABOLIC, "мкЕд/мл", 2.6, 15.0),

        // Липидный профиль (4)
        LabMarkerPreset("chol_total", "Холестерин общий", LabCategory.LIPIDS, "ммоль/л", 3.0, 5.2),
        LabMarkerPreset("ldl", "ЛПНП (LDL)", LabCategory.LIPIDS, "ммоль/л", 0.0, 3.0),
        LabMarkerPreset("hdl", "ЛПВП (HDL)", LabCategory.LIPIDS, "ммоль/л", 1.0, 2.5),
        LabMarkerPreset("triglycerides", "Триглицериды", LabCategory.LIPIDS, "ммоль/л", 0.0, 1.7),

        // Железо и анемия (3)
        LabMarkerPreset("ferritin", "Ферритин", LabCategory.IRON, "мкг/л", 30.0, 150.0),
        LabMarkerPreset("iron", "Сывороточное железо", LabCategory.IRON, "мкмоль/л", 9.0, 30.0),
        LabMarkerPreset("transferrin", "Трансферрин", LabCategory.IRON, "г/л", 2.0, 3.6),

        // Витамины и минералы (8)
        LabMarkerPreset("vitamin_d", "Витамин D (25-OH)", LabCategory.VITAMINS, "нг/мл", 30.0, 80.0),
        LabMarkerPreset("vitamin_b12", "Витамин B12", LabCategory.VITAMINS, "пг/мл", 200.0, 900.0),
        LabMarkerPreset("folate", "Фолаты (витамин B9)", LabCategory.VITAMINS, "нг/мл", 3.9, 20.0),
        LabMarkerPreset("magnesium", "Магний", LabCategory.VITAMINS, "ммоль/л", 0.7, 1.05),
        LabMarkerPreset("calcium", "Кальций общий", LabCategory.VITAMINS, "ммоль/л", 2.15, 2.55),
        LabMarkerPreset("zinc", "Цинк", LabCategory.VITAMINS, "мкмоль/л", 11.0, 18.0),
        LabMarkerPreset("potassium", "Калий", LabCategory.VITAMINS, "ммоль/л", 3.5, 5.1),
        LabMarkerPreset("sodium_lab", "Натрий", LabCategory.VITAMINS, "ммоль/л", 136.0, 145.0),

        // Щитовидная железа (3)
        LabMarkerPreset("tsh", "ТТГ (TSH)", LabCategory.THYROID, "мМЕ/л", 0.4, 4.0),
        LabMarkerPreset("ft4", "Т4 свободный", LabCategory.THYROID, "пмоль/л", 9.0, 19.0),
        LabMarkerPreset("ft3", "Т3 свободный", LabCategory.THYROID, "пмоль/л", 2.6, 5.7),

        // Печень, почки и воспаление (7)
        LabMarkerPreset("alt", "АЛТ (ALT)", LabCategory.ORGANS, "Ед/л", 0.0, 40.0),
        LabMarkerPreset("ast", "АСТ (AST)", LabCategory.ORGANS, "Ед/л", 0.0, 40.0),
        LabMarkerPreset("bilirubin", "Билирубин общий", LabCategory.ORGANS, "мкмоль/л", 3.4, 20.5),
        LabMarkerPreset("creatinine", "Креатинин", LabCategory.ORGANS, "мкмоль/л", 53.0, 106.0),
        LabMarkerPreset("gfr", "СКФ (eGFR)", LabCategory.ORGANS, "мл/мин", 90.0, 150.0),
        LabMarkerPreset("uric_acid", "Мочевая кислота", LabCategory.ORGANS, "мкмоль/л", 150.0, 420.0),
        LabMarkerPreset("crp", "С-реактивный белок (СРБ)", LabCategory.ORGANS, "мг/л", 0.0, 5.0)
    )

    fun findByKey(key: String): LabMarkerPreset? = presets.firstOrNull { it.key == key }
}

object WellnessCatalog {
    val painLocations = listOf(
        "Голова", "Шея", "Спина", "Поясница", "Колени", "Суставы", "Живот", "Мышцы", "Грудь"
    )
    val habitTags = listOf(
        "Хороший сон", "Без сахара", "Холодный душ", "Прогулка", "Зарядка",
        "Чтение", "Растяжка", "Сауна", "Без кофе после 15:00", "Мало экранов",
        "Поздний ужин", "Перетренированность", "Поездка"
    )
}
