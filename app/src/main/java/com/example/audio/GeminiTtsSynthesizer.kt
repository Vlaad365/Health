package com.example.audio

import android.content.Context
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.SpeechMetadata
import com.google.firebase.ai.type.TextPart
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GeminiTtsSynthesizer"
private const val TTS_MODEL_NAME = "gemini-3.1-flash-tts-preview"
private const val DEFAULT_SAMPLE_RATE = 24_000
private val RATE_REGEX = Regex("rate\\s*=\\s*(\\d+)", RegexOption.IGNORE_CASE)

/**
 * Synthesizes natural Russian workout voice clips via Firebase AI Logic (App Check secured,
 * no API key required) using gemini-3.1-flash-tts-preview and stores them in [GeminiVoiceCache].
 */
@OptIn(PublicPreviewAPI::class)
object GeminiTtsSynthesizer {

    private val modelsByVoice = ConcurrentHashMap<CoachVoiceId, GenerativeModel>()
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<File?>>()

    private fun getOrCreateModel(voice: CoachVoiceId): GenerativeModel =
        modelsByVoice.getOrPut(voice) {
            Firebase.ai.generativeModel(
                modelName = TTS_MODEL_NAME,
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.AUDIO)
                    speechConfig = SpeechConfig(
                        voice = Voice(voiceName = voice.apiVoiceName),
                        languageCode = "ru-RU"
                    )
                }
            )
        }

    /**
     * Returns a cached or freshly synthesized audio file for [phrase] in [voice].
     * Deduplicates concurrent requests for the same voice + phrase.
     * Never throws on network/backend errors (returns null so caller can gracefully fall back).
     */
    suspend fun getOrSynthesize(
        context: Context,
        voice: CoachVoiceId,
        phrase: String,
        timeoutMs: Long = 12_000L
    ): Pair<File, Boolean>? {
        val normalized = GeminiVoiceCache.normalizePhrase(phrase)
        if (normalized.isBlank()) return null

        GeminiVoiceCache.findCachedFile(context, voice, normalized)?.let { cached ->
            return cached to true
        }

        val key = GeminiVoiceCache.cacheKey(voice, normalized)
        val existing = inFlight[key]
        if (existing != null) {
            val file = existing.await()
            return file?.let { it to false }
        }

        val deferred = CompletableDeferred<File?>()
        val raced = inFlight.putIfAbsent(key, deferred)
        if (raced != null) {
            val file = raced.await()
            return file?.let { it to false }
        }

        return try {
            val savedFile = withContext(Dispatchers.IO) {
                synthesizeAndCache(context, voice, normalized, timeoutMs)
            }
            deferred.complete(savedFile)
            savedFile?.let { it to false }
        } catch (e: CancellationException) {
            deferred.cancel(e)
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "TTS synthesis failed for voice=${voice.name}: ${e.message}")
            deferred.complete(null)
            null
        } finally {
            inFlight.remove(key, deferred)
        }
    }

    private suspend fun synthesizeAndCache(
        context: Context,
        voice: CoachVoiceId,
        normalizedPhrase: String,
        timeoutMs: Long
    ): File? {
        val model = getOrCreateModel(voice)
        val prompt = Content(
            role = "user",
            parts = listOf(TextPart(normalizedPhrase, SpeechMetadata(style = voice.stylePrompt)))
        )

        val response = withTimeout(timeoutMs) {
            try {
                model.generateContent(prompt)
            } catch (e: Exception) {
                // If speechMetadata isn't accepted by a backend revision, retry once with plain text.
                val msg = e.message.orEmpty().lowercase()
                if ("metadata" in msg || "style" in msg) {
                    model.generateContent(normalizedPhrase)
                } else {
                    throw e
                }
            }
        }

        val audioParts = response.candidates.firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.filter { it.inlineData.isNotEmpty() }
            .orEmpty()

        if (audioParts.isEmpty()) {
            Log.w(TAG, "Gemini TTS returned no InlineDataPart audio for voice=${voice.name}")
            return null
        }

        val mimeType = audioParts.first().mimeType.lowercase()
        val combined = ByteArrayOutputStream()
        audioParts.forEach { combined.write(it.inlineData) }
        val rawBytes = combined.toByteArray()
        if (rawBytes.size <= 64) return null

        val (normalizedBytes, ext) = normalizeAudioFormat(rawBytes, mimeType)
        return GeminiVoiceCache.saveClip(context, voice, normalizedPhrase, normalizedBytes, ext)
    }

    /**
     * Ensures raw PCM output from Gemini TTS is wrapped in a standard RIFF/WAV container
     * so Android MediaPlayer can decode it natively with pitch-preserving PlaybackParams speed.
     */
    private fun normalizeAudioFormat(bytes: ByteArray, mimeType: String): Pair<ByteArray, String> {
        // Already RIFF/WAV
        if (bytes.size >= 12 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) {
            return bytes to "wav"
        }
        // MP3 / ID3 or MPEG sync
        if (mimeType.contains("mpeg") || mimeType.contains("mp3") ||
            (bytes.size >= 3 && bytes[0] == 'I'.code.toByte() && bytes[1] == 'D'.code.toByte() && bytes[2] == '3'.code.toByte())
        ) {
            return bytes to "mp3"
        }
        // OGG
        if (mimeType.contains("ogg") ||
            (bytes.size >= 4 && bytes[0] == 'O'.code.toByte() && bytes[1] == 'g'.code.toByte() && bytes[2] == 'g'.code.toByte() && bytes[3] == 'S'.code.toByte())
        ) {
            return bytes to "ogg"
        }
        // M4A / MP4
        if (mimeType.contains("mp4") || mimeType.contains("m4a") || mimeType.contains("aac")) {
            return bytes to "m4a"
        }
        // Raw PCM (audio/L16;codec=pcm;rate=24000 or audio/pcm) -> wrap into 16-bit mono WAV
        val sampleRate = RATE_REGEX.find(mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?.takeIf { it in 8_000..48_000 } ?: DEFAULT_SAMPLE_RATE
        return wrapPcm16MonoAsWav(bytes, sampleRate) to "wav"
    }

    private fun wrapPcm16MonoAsWav(pcm: ByteArray, sampleRate: Int): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = channels * (bitsPerSample / 8)
        val dataSize = pcm.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1) // AudioFormat = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign.toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return ByteArray(header.size + pcm.size).also { out ->
            System.arraycopy(header, 0, out, 0, header.size)
            System.arraycopy(pcm, 0, out, header.size, pcm.size)
        }
    }
}
