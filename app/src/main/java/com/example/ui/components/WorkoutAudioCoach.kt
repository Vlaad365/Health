package com.example.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.audio.CoachVoiceId
import com.example.audio.GeminiTtsSynthesizer
import com.example.audio.GeminiVoiceCache
import com.example.audio.VoiceCoachPrefsStore
import com.example.data.model.WorkoutPlan
import com.example.ui.viewmodel.WorkoutTone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

private const val TAG = "WorkoutAudioCoach"
private const val CHIME_SAMPLE_RATE = 24_000
private const val FAST_FALLBACK_TIMEOUT_MS = 3_200L
private const val PREVIEW_TIMEOUT_MS = 11_000L
private const val PREFETCH_TIMEOUT_MS = 18_000L

private val CORE_SHORT_CUES = listOf("3", "2", "1", "Старт!", "Отдых", "Готово!")

/**
 * Pleasant workout audio coach powered by Gemini natural Russian TTS with persistent
 * disk caching, background prefetching, smooth music ducking, warm soft chimes,
 * and automatic offline/low-latency system voice fallback.
 */
class WorkoutAudioCoach(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val coachScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val utteranceCounter = AtomicLong(0L)
    private var speakJob: Job? = null
    private var prefetchJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null
    private var activeChimeTrack: AudioTrack? = null

    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    @Volatile
    private var lastAppliedVoice: CoachVoiceId? = null
    @Volatile
    private var released = false

    private val _isPreviewLoading = MutableStateFlow(false)
    val isPreviewLoading: StateFlow<Boolean> = _isPreviewLoading.asStateFlow()

    private val _lastStatusHint = MutableStateFlow<String?>(null)
    val lastStatusHint: StateFlow<String?> = _lastStatusHint.asStateFlow()

    private val chimeBuffers: Map<WorkoutTone, ShortArray> by lazy {
        mapOf(
            WorkoutTone.COUNTDOWN_TICK to renderSoftTone(freqHz = 660.0, durationMs = 110, amplitude = 0.24),
            WorkoutTone.PHASE_START to renderDualChime(523.25, 659.25, 220, 0.30),
            WorkoutTone.REST_START to renderDualChime(587.33, 440.0, 240, 0.26),
            WorkoutTone.WORKOUT_DONE to renderTripleChord(523.25, 659.25, 783.99, 440, 0.32)
        )
    }

    init {
        VoiceCoachPrefsStore.ensureInitialized(appContext)
        coachScope.launch(Dispatchers.IO) {
            GeminiVoiceCache.refreshStats(appContext)
        }
        initFallbackTts()
    }

    private fun initFallbackTts() {
        try {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS && !released) {
                    val engine = tts ?: return@TextToSpeech
                    val ruLocale = Locale.forLanguageTag("ru-RU")
                    val res = engine.setLanguage(ruLocale)
                    if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                        Log.w(TAG, "Russian TTS voice not installed; using device default")
                    }
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            abandonAudioFocus()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            abandonAudioFocus()
                        }
                    })
                    ttsReady = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Fallback TextToSpeech init failed", e)
        }
    }

    /**
     * Warm up core countdown cues + first exercises in background so phase transitions
     * sound instantaneously with zero network delay.
     */
    fun prefetchWorkout(plan: WorkoutPlan) {
        val phrases = buildList {
            addAll(CORE_SHORT_CUES)
            plan.exercises.take(2).forEach { ex ->
                add("Следующее упражнение: ${ex.name}")
                if (ex.breathingCue.isNotBlank()) {
                    add(ex.breathingCue)
                }
            }
        }
        prefetchPhrases(phrases)
    }

    fun prefetchPhrases(phrases: List<String>) {
        if (released) return
        val settings = VoiceCoachPrefsStore.ensureInitialized(appContext)
        if (!settings.enabled) return
        val unique = phrases.map { GeminiVoiceCache.normalizePhrase(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
        if (unique.isEmpty()) return

        prefetchJob?.cancel()
        prefetchJob = coachScope.launch(Dispatchers.IO) {
            for (phrase in unique) {
                if (released) break
                val currentVoice = VoiceCoachPrefsStore.ensureInitialized(appContext).voice
                if (GeminiVoiceCache.findCachedFile(appContext, currentVoice, phrase) == null) {
                    GeminiTtsSynthesizer.getOrSynthesize(
                        context = appContext,
                        voice = currentVoice,
                        phrase = phrase,
                        timeoutMs = PREFETCH_TIMEOUT_MS
                    )
                }
            }
        }
    }

    fun playTone(tone: WorkoutTone) {
        if (released) return
        val vol = VoiceCoachPrefsStore.ensureInitialized(appContext).volume.coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        val pcm = chimeBuffers[tone] ?: return
        coachScope.launch(Dispatchers.IO) {
            try {
                releaseChimeTrack()
                val byteLen = pcm.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(CHIME_SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(byteLen)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume((vol * 0.65f).coerceIn(0f, 1f))
                activeChimeTrack = track
                track.play()
            } catch (e: Exception) {
                Log.w(TAG, "Soft chime playback failed for $tone", e)
            }
        }
    }

    fun speak(text: String, isPreview: Boolean = false) {
        if (released) return
        val normalized = GeminiVoiceCache.normalizePhrase(text)
        if (normalized.isBlank()) return

        val settings = VoiceCoachPrefsStore.ensureInitialized(appContext)
        if (!settings.enabled && !isPreview) return
        if (settings.volume <= 0.01f && !isPreview) return

        val token = utteranceCounter.incrementAndGet()
        speakJob?.cancel()
        stopCurrentSpeech()

        val cachedFile = GeminiVoiceCache.findCachedFile(appContext, settings.voice, normalized)
        if (cachedFile != null) {
            _isPreviewLoading.value = false
            if (isPreview) _lastStatusHint.value = "Живой ИИ-голос (из памяти)"
            playFile(cachedFile, settings.volume.coerceAtLeast(if (isPreview) 0.25f else 0f), settings.speed, token)
            return
        }

        val isUrgentCountdown = !isPreview && normalized in setOf("1", "2", "3", "4", "5")
        if (isUrgentCountdown) {
            // Speak immediately on the exact second, while caching natural AI digit for next time.
            speakWithFallback(normalized, settings.voice, settings.volume, settings.speed)
            coachScope.launch(Dispatchers.IO) {
                GeminiTtsSynthesizer.getOrSynthesize(appContext, settings.voice, normalized, PREFETCH_TIMEOUT_MS)
            }
            return
        }

        speakJob = coachScope.launch {
            if (isPreview) {
                _isPreviewLoading.value = true
                _lastStatusHint.value = null
            }
            val result = try {
                GeminiTtsSynthesizer.getOrSynthesize(
                    context = appContext,
                    voice = settings.voice,
                    phrase = normalized,
                    timeoutMs = if (isPreview) PREVIEW_TIMEOUT_MS else FAST_FALLBACK_TIMEOUT_MS
                )
            } catch (e: CancellationException) {
                if (isPreview) _isPreviewLoading.value = false
                throw e
            } catch (_: Exception) {
                null
            } finally {
                if (isPreview && token == utteranceCounter.get()) {
                    _isPreviewLoading.value = false
                }
            }

            if (released || token != utteranceCounter.get()) return@launch

            val freshSettings = VoiceCoachPrefsStore.ensureInitialized(appContext)
            val playbackVol = if (isPreview) freshSettings.volume.coerceAtLeast(0.25f) else freshSettings.volume

            if (result != null) {
                val (file, fromCache) = result
                if (isPreview) {
                    _lastStatusHint.value = if (fromCache) "Живой ИИ-голос (из памяти)" else "Живой ИИ-голос (сохранён в память)"
                }
                playFile(file, playbackVol, freshSettings.speed, token)
            } else {
                if (isPreview) {
                    _lastStatusHint.value = "Нет связи — звучит резервный голос устройства"
                }
                speakWithFallback(normalized, freshSettings.voice, playbackVol, freshSettings.speed)
                // Quietly try caching longer phrase in background for next workout when online
                if (!isPreview) {
                    coachScope.launch(Dispatchers.IO) {
                        GeminiTtsSynthesizer.getOrSynthesize(appContext, freshSettings.voice, normalized, PREFETCH_TIMEOUT_MS)
                    }
                }
            }
        }
    }

    fun previewVoice(voice: CoachVoiceId) {
        speak(voice.samplePhraseRu, isPreview = true)
    }

    fun clearStatusHint() {
        _lastStatusHint.value = null
    }

    private fun playFile(file: File, volume: Float, speed: Float, token: Long) {
        if (released || token != utteranceCounter.get()) return
        try {
            requestAudioFocus()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setVolume(volume.coerceIn(0f, 1f), volume.coerceIn(0f, 1f))
                setOnPreparedListener { mp ->
                    if (released || token != utteranceCounter.get()) {
                        runCatching { mp.release() }
                        return@setOnPreparedListener
                    }
                    try {
                        val safeSpeed = speed.coerceIn(0.75f, 1.35f)
                        mp.playbackParams = PlaybackParams().setSpeed(safeSpeed)
                    } catch (e: Exception) {
                        Log.w(TAG, "PlaybackParams speed unsupported", e)
                    }
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    if (mediaPlayer === mp) mediaPlayer = null
                    runCatching { mp.release() }
                    abandonAudioFocus()
                }
                setOnErrorListener { mp, what, extra ->
                    Log.w(TAG, "MediaPlayer error ($what/$extra)")
                    if (mediaPlayer === mp) mediaPlayer = null
                    runCatching { mp.release() }
                    abandonAudioFocus()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.w(TAG, "Failed to play cached voice file", e)
            abandonAudioFocus()
        }
    }

    private fun speakWithFallback(text: String, voice: CoachVoiceId, volume: Float, speed: Float) {
        val engine = tts ?: return
        if (!ttsReady || released) return
        try {
            if (lastAppliedVoice != voice) {
                selectBestSystemVoice(engine, voice)
                lastAppliedVoice = voice
            }
            engine.setPitch(if (voice.isFemale) 1.04f else 0.94f)
            engine.setSpeechRate(speed.coerceIn(0.75f, 1.35f))
            requestAudioFocus()
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
            }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "fallback_${System.currentTimeMillis()}")
        } catch (e: Exception) {
            Log.w(TAG, "Fallback TTS speak failed", e)
            abandonAudioFocus()
        }
    }

    private fun selectBestSystemVoice(engine: TextToSpeech, preferred: CoachVoiceId) {
        try {
            val ruVoices = engine.voices?.filter { it.locale.language.equals("ru", ignoreCase = true) }.orEmpty()
            if (ruVoices.isEmpty()) return
            val targetFemale = preferred.isFemale
            val scored = ruVoices.sortedByDescending { v ->
                var score = v.quality
                val name = v.name.lowercase()
                if (!v.isNetworkConnectionRequired) score += 200
                if (targetFemale && (name.contains("female") || name.contains("ruc") || name.contains("rud") || name.contains("irina") || name.contains("milena"))) {
                    score += 300
                }
                if (!targetFemale && (name.contains("male") && !name.contains("female") || name.contains("ruf") || name.contains("yuri") || name.contains("pavel"))) {
                    score += 300
                }
                score
            }
            scored.firstOrNull()?.let { engine.voice = it }
        } catch (e: Exception) {
            Log.w(TAG, "Could not select system voice", e)
        }
    }

    private fun requestAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = focusRequest ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                    .also { focusRequest = it }
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {
            // Non-fatal
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
            // Non-fatal
        }
    }

    private fun stopCurrentSpeech() {
        try {
            mediaPlayer?.let { mp ->
                mediaPlayer = null
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
        } catch (_: Exception) {
            mediaPlayer = null
        }
        try {
            if (ttsReady) tts?.stop()
        } catch (_: Exception) {
            // Non-fatal
        }
        abandonAudioFocus()
    }

    private fun releaseChimeTrack() {
        val track = activeChimeTrack ?: return
        activeChimeTrack = null
        runCatching { track.stop() }
        runCatching { track.release() }
    }

    fun release() {
        released = true
        speakJob?.cancel()
        prefetchJob?.cancel()
        stopCurrentSpeech()
        releaseChimeTrack()
        coachScope.cancel()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "TTS shutdown error", e)
        } finally {
            tts = null
            ttsReady = false
        }
    }
}

private fun renderSoftTone(freqHz: Double, durationMs: Int, amplitude: Double): ShortArray {
    val count = (CHIME_SAMPLE_RATE * durationMs / 1000.0).toInt().coerceAtLeast(1)
    return ShortArray(count) { i ->
        val t = i.toDouble() / CHIME_SAMPLE_RATE
        val progress = i.toDouble() / count
        val attack = (progress / 0.08).coerceIn(0.0, 1.0)
        val decay = exp(-4.2 * progress)
        val wave = sin(2.0 * PI * freqHz * t) + 0.2 * sin(2.0 * PI * freqHz * 2.0 * t)
        (wave * attack * decay * amplitude * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}

private fun renderDualChime(f1: Double, f2: Double, totalMs: Int, amplitude: Double): ShortArray {
    val half = totalMs / 2
    val first = renderSoftTone(f1, half + 20, amplitude)
    val second = renderSoftTone(f2, half + 50, amplitude * 1.05)
    val out = ShortArray((CHIME_SAMPLE_RATE * totalMs / 1000.0).toInt().coerceAtLeast(second.size))
    for (i in first.indices) if (i < out.size) out[i] = first[i]
    val offset = (CHIME_SAMPLE_RATE * (half - 15) / 1000.0).toInt().coerceAtLeast(0)
    for (i in second.indices) {
        val idx = offset + i
        if (idx < out.size) {
            out[idx] = (out[idx] + second[i]).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }
    return out
}

private fun renderTripleChord(f1: Double, f2: Double, f3: Double, totalMs: Int, amplitude: Double): ShortArray {
    val count = (CHIME_SAMPLE_RATE * totalMs / 1000.0).toInt().coerceAtLeast(1)
    return ShortArray(count) { i ->
        val t = i.toDouble() / CHIME_SAMPLE_RATE
        val progress = i.toDouble() / count
        val s1 = if (progress >= 0.0) sin(2.0 * PI * f1 * t) * exp(-3.2 * progress) else 0.0
        val s2 = if (progress >= 0.16) sin(2.0 * PI * f2 * t) * exp(-3.0 * (progress - 0.16)) else 0.0
        val s3 = if (progress >= 0.32) sin(2.0 * PI * f3 * t) * exp(-2.8 * (progress - 0.32)) else 0.0
        val attack = (progress / 0.04).coerceIn(0.0, 1.0)
        ((s1 + s2 + s3) / 2.2 * attack * amplitude * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
}
