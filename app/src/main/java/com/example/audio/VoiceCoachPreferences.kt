package com.example.audio

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Curated pleasant Russian voice personas powered by Gemini TTS prebuilt voices.
 */
enum class CoachVoiceId(
    val apiVoiceName: String,
    val displayNameRu: String,
    val characterRu: String,
    val bestForRu: String,
    val samplePhraseRu: String,
    val stylePrompt: String,
    val isFemale: Boolean
) {
    ALISA(
        apiVoiceName = "Sulafat",
        displayNameRu = "Алиса",
        characterRu = "Тёплый и спокойный женский",
        bestForRu = "Для любых тренировок",
        samplePhraseRu = "Привет! Я Алиса. Сделаем сегодня классную тренировку в комфортном темпе.",
        stylePrompt = "Warm, friendly, calm, natural Russian fitness coach voice with gentle encouragement and clear diction.",
        isFemale = true
    ),
    SOFIA(
        apiVoiceName = "Aoede",
        displayNameRu = "София",
        characterRu = "Мягкий и нежный женский",
        bestForRu = "Йога, растяжка, дыхание, ЛФК",
        samplePhraseRu = "Сделайте мягкий вдох и плавно выдохните. Я рядом и помогу держать спокойный ритм.",
        stylePrompt = "Soft, soothing, relaxed, natural Russian wellness instructor voice, gentle pacing and warm breathy tone.",
        isFemale = true
    ),
    VIKTORIA(
        apiVoiceName = "Kore",
        displayNameRu = "Виктория",
        characterRu = "Бодрый и уверенный женский",
        bestForRu = "Кардио, танцы, интервалы",
        samplePhraseRu = "Отличный настрой! Держим спину ровно, двигаемся уверенно и в темпе. Поехали!",
        stylePrompt = "Clear, upbeat, confident, motivating Russian fitness coach voice, crisp energy without shouting.",
        isFemale = true
    ),
    MAXIM(
        apiVoiceName = "Puck",
        displayNameRu = "Максим",
        characterRu = "Энергичный мужской тренер",
        bestForRu = "Зал, гири, Tabata, AMRAP",
        samplePhraseRu = "Включаемся в работу! Один хороший подход за другим, я буду вести отсчёт и отдых.",
        stylePrompt = "Lively, motivating, upbeat, natural Russian personal trainer voice, supportive and energetic.",
        isFemale = false
    ),
    DANIIL(
        apiVoiceName = "Charon",
        displayNameRu = "Даниил",
        characterRu = "Спокойный мягкий мужской",
        bestForRu = "Восстановление и ровный темп",
        samplePhraseRu = "Спокойный темп и чистая техника. Дышите ровно, отдыхаем и готовимся к следующему подходу.",
        stylePrompt = "Calm, grounded, smooth, reassuring Russian male coach voice with clear and measured delivery.",
        isFemale = false
    );

    companion object {
        fun fromName(raw: String?): CoachVoiceId =
            entries.firstOrNull { it.name == raw || it.apiVoiceName.equals(raw, ignoreCase = true) } ?: ALISA
    }
}

@Immutable
data class VoiceCoachSettings(
    val enabled: Boolean = true,
    val voice: CoachVoiceId = CoachVoiceId.ALISA,
    val volume: Float = 0.9f,
    val speed: Float = 1.0f
) {
    val volumePercent: Int
        get() = (volume.coerceIn(0f, 1f) * 100f).roundToInt()

    val speedLabel: String
        get() = String.format(java.util.Locale.forLanguageTag("ru-RU"), "%.2f×", speed.coerceIn(0.75f, 1.35f))
}

/**
 * Shared persistent preferences store for the workout voice coach so changes in
 * Profile, Active Workout Player, and Interval Timer sync immediately.
 */
object VoiceCoachPrefsStore {
    private const val PREFS_NAME = "health_prefs"
    private const val KEY_ENABLED = "voice_coach_enabled"
    private const val KEY_VOICE_ID = "voice_coach_id"
    private const val KEY_VOLUME = "voice_coach_volume"
    private const val KEY_SPEED = "voice_coach_speed"

    @Volatile
    private var initialized = false
    private val _settings = MutableStateFlow(VoiceCoachSettings())
    val settings: StateFlow<VoiceCoachSettings> = _settings.asStateFlow()

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun ensureInitialized(context: Context): VoiceCoachSettings {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    val p = prefs(context)
                    _settings.value = VoiceCoachSettings(
                        enabled = p.getBoolean(KEY_ENABLED, true),
                        voice = CoachVoiceId.fromName(p.getString(KEY_VOICE_ID, null)),
                        volume = p.getFloat(KEY_VOLUME, 0.9f).coerceIn(0f, 1f),
                        speed = p.getFloat(KEY_SPEED, 1.0f).coerceIn(0.75f, 1.35f)
                    )
                    initialized = true
                }
            }
        }
        return _settings.value
    }

    fun update(context: Context, transform: (VoiceCoachSettings) -> VoiceCoachSettings) {
        val current = ensureInitialized(context)
        val updated = transform(current).let {
            it.copy(
                volume = it.volume.coerceIn(0f, 1f),
                speed = ((it.speed.coerceIn(0.75f, 1.35f) * 20f).roundToInt() / 20f)
            )
        }
        _settings.value = updated
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, updated.enabled)
            .putString(KEY_VOICE_ID, updated.voice.name)
            .putFloat(KEY_VOLUME, updated.volume)
            .putFloat(KEY_SPEED, updated.speed)
            .apply()
    }

    fun setEnabled(context: Context, enabled: Boolean) = update(context) { it.copy(enabled = enabled) }
    fun setVoice(context: Context, voice: CoachVoiceId) = update(context) { it.copy(voice = voice) }
    fun setVolume(context: Context, volume: Float) = update(context) { it.copy(volume = volume) }
    fun setSpeed(context: Context, speed: Float) = update(context) { it.copy(speed = speed) }
}
