package com.example.audio

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

private const val TAG = "GeminiVoiceCache"
private const val CACHE_DIR_NAME = "workout_voice_cache"
private const val MAX_CACHE_BYTES = 24L * 1024L * 1024L // 24 MB soft cap
private const val MAX_CACHE_FILES = 320

@Immutable
data class VoiceCacheStats(
    val fileCount: Int = 0,
    val totalBytes: Long = 0L
) {
    val sizeMbLabel: String
        get() {
            val mb = totalBytes.toDouble() / (1024.0 * 1024.0)
            return if (mb < 0.1 && totalBytes > 0) {
                "${(totalBytes / 1024L).coerceAtLeast(1L)} КБ"
            } else {
                String.format(java.util.Locale.forLanguageTag("ru-RU"), "%.1f МБ", mb)
            }
        }
}

/**
 * Persistent LRU disk cache for synthesized workout voice clips, keyed by
 * voice API name + normalized phrase text so speed/volume changes reuse clips.
 */
object GeminiVoiceCache {
    private val ioMutex = Mutex()
    private val _stats = MutableStateFlow(VoiceCacheStats())
    val stats: StateFlow<VoiceCacheStats> = _stats.asStateFlow()

    @Volatile
    private var statsLoaded = false

    private fun cacheDir(context: Context): File =
        File(context.applicationContext.cacheDir, CACHE_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun normalizePhrase(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(420)

    fun cacheKey(voice: CoachVoiceId, phrase: String): String {
        val normalized = normalizePhrase(phrase)
        val input = "${voice.apiVoiceName}|$normalized"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun findCachedFile(context: Context, voice: CoachVoiceId, phrase: String): File? {
        val dir = cacheDir(context)
        val key = cacheKey(voice, phrase)
        val candidates = listOf("wav", "mp3", "ogg", "m4a")
        for (ext in candidates) {
            val file = File(dir, "$key.$ext")
            if (file.exists() && file.length() > 128L) {
                // Touch timestamp softly so frequently used cues stay in LRU cache
                runCatching { file.setLastModified(System.currentTimeMillis()) }
                return file
            }
        }
        return null
    }

    suspend fun saveClip(
        context: Context,
        voice: CoachVoiceId,
        phrase: String,
        audioBytes: ByteArray,
        extension: String
    ): File? = withContext(Dispatchers.IO) {
        if (audioBytes.size <= 128) return@withContext null
        ioMutex.withLock {
            try {
                val dir = cacheDir(context)
                val key = cacheKey(voice, phrase)
                val safeExt = extension.lowercase().trimStart('.').ifBlank { "wav" }
                val temp = File(dir, "$key.$safeExt.tmp")
                val target = File(dir, "$key.$safeExt")
                temp.writeBytes(audioBytes)
                if (!temp.renameTo(target)) {
                    target.writeBytes(audioBytes)
                    temp.delete()
                }
                pruneLocked(dir)
                refreshStatsLocked(dir)
                target
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save cached voice clip", e)
                null
            }
        }
    }

    suspend fun refreshStats(context: Context) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            refreshStatsLocked(cacheDir(context))
        }
    }

    fun ensureStatsLoadedAsync() {
        statsLoaded = true
    }

    suspend fun clearAll(context: Context) = withContext(Dispatchers.IO) {
        ioMutex.withLock {
            try {
                val dir = cacheDir(context)
                dir.listFiles()?.forEach { it.delete() }
                refreshStatsLocked(dir)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear voice cache", e)
            }
        }
    }

    private fun pruneLocked(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: return
        var totalSize = files.sumOf { it.length() }
        if (totalSize <= MAX_CACHE_BYTES && files.size <= MAX_CACHE_FILES) return

        val sortedOldestFirst = files.sortedBy { it.lastModified() }
        var remainingCount = files.size
        for (file in sortedOldestFirst) {
            if (totalSize <= MAX_CACHE_BYTES && remainingCount <= MAX_CACHE_FILES) break
            val len = file.length()
            if (file.delete()) {
                totalSize -= len
                remainingCount -= 1
            }
        }
    }

    private fun refreshStatsLocked(dir: File) {
        val files = dir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") } ?: emptyList()
        _stats.value = VoiceCacheStats(
            fileCount = files.size,
            totalBytes = files.sumOf { it.length() }
        )
        statsLoaded = true
    }
}
