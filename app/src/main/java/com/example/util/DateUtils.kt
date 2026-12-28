package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val ruLocale = Locale.forLanguageTag("ru")
    private val keyFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    }
    private val displayFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("d MMMM, EEEE", ruLocale)
    }
    private val shortDayFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("EE", ruLocale)
    }
    private val shortDateFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("dd.MM", Locale.US)
    }
    private val timeFormatTl = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm", Locale.US)
    }

    private val displayCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val shortDayCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val shortDateCache = java.util.concurrent.ConcurrentHashMap<String, String>()
    @Volatile private var cachedTodayMinute: Long = -1L
    @Volatile private var cachedTodayKey: String = ""
    @Volatile private var cachedYesterdayKey: String = ""

    private fun parseKey(dateKey: String): Date? =
        runCatching { keyFormatTl.get()?.parse(dateKey) }.getOrNull()

    fun todayKey(): String {
        val minuteBucket = System.currentTimeMillis() / 60_000L
        val current = cachedTodayKey
        if (minuteBucket == cachedTodayMinute && current.isNotEmpty()) return current
        val formatted = keyFormatTl.get()!!.format(Date())
        if (formatted != current) {
            cachedTodayKey = formatted
            cachedYesterdayKey = computeShiftDateKey(formatted, -1)
            displayCache.clear()
        }
        cachedTodayMinute = minuteBucket
        return formatted
    }

    fun nowTimeLabel(): String = timeFormatTl.get()!!.format(Date())

    private fun computeShiftDateKey(baseKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance()
        val parsed = parseKey(baseKey)
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return keyFormatTl.get()!!.format(cal.time)
    }

    fun shiftDateKey(baseKey: String, deltaDays: Int): String = computeShiftDateKey(baseKey, deltaDays)

    fun formatDisplayDate(dateKey: String): String {
        val today = todayKey()
        if (dateKey == today) return "Сегодня"
        if (dateKey == cachedYesterdayKey) return "Вчера"
        displayCache[dateKey]?.let { return it }
        if (displayCache.size > 256) displayCache.clear()
        val parsed = parseKey(dateKey) ?: return dateKey
        val formatted = displayFormatTl.get()!!.format(parsed).replaceFirstChar { it.uppercase() }
        displayCache[dateKey] = formatted
        return formatted
    }

    fun lastNDaysKeys(n: Int, anchorKey: String = todayKey()): List<String> {
        if (n <= 0) return emptyList()
        val cal = Calendar.getInstance()
        val parsed = parseKey(anchorKey)
        if (parsed != null) cal.time = parsed
        cal.add(Calendar.DAY_OF_YEAR, -(n - 1))
        val fmt = keyFormatTl.get()!!
        return List(n) { idx ->
            if (idx > 0) cal.add(Calendar.DAY_OF_YEAR, 1)
            fmt.format(cal.time)
        }
    }

    fun shortDayLabel(dateKey: String): String {
        shortDayCache[dateKey]?.let { return it }
        if (shortDayCache.size > 256) shortDayCache.clear()
        val parsed = parseKey(dateKey) ?: return dateKey
        val formatted = shortDayFormatTl.get()!!.format(parsed).take(2).replaceFirstChar { it.uppercase() }
        shortDayCache[dateKey] = formatted
        return formatted
    }

    fun shortDateLabel(dateKey: String): String {
        shortDateCache[dateKey]?.let { return it }
        if (shortDateCache.size > 256) shortDateCache.clear()
        val parsed = parseKey(dateKey) ?: return dateKey
        val formatted = shortDateFormatTl.get()!!.format(parsed)
        shortDateCache[dateKey] = formatted
        return formatted
    }

    fun daysBetween(startDateKey: String, endDateKey: String): Int {
        val d1 = parseKey(startDateKey) ?: return 0
        val d2 = parseKey(endDateKey) ?: return 0
        val diffMs = d2.time - d1.time
        return kotlin.math.round(diffMs.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).toInt()
    }

    fun computeSleepDurationMinutes(bedTime: String, wakeTime: String): Long {
        val bParts = bedTime.split(":")
        val wParts = wakeTime.split(":")
        if (bParts.size != 2 || wParts.size != 2) return 480L
        val bMin = (bParts[0].toIntOrNull() ?: 23) * 60 + (bParts[1].toIntOrNull() ?: 0)
        val wMin = (wParts[0].toIntOrNull() ?: 7) * 60 + (wParts[1].toIntOrNull() ?: 0)
        val diff = if (wMin >= bMin) wMin - bMin else (24 * 60 - bMin) + wMin
        return diff.toLong().coerceIn(15L, 1440L)
    }

    fun formatMinutesAsHours(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return "${h}ч ${m}м"
    }
}
