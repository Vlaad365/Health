package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object ReminderScheduler {

    fun scheduleMedicationReminders(
        context: Context,
        medicationId: String,
        medicationName: String,
        dosage: String,
        unitsLabel: String,
        mealTimingLabel: String,
        doseTimes: List<String>,
        enabled: Boolean
    ) {
        cancelMedicationReminder(context, medicationId)
        if (!enabled || doseTimes.isEmpty()) return

        HealthReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        doseTimes.take(8).forEachIndexed { idx, timeStr ->
            val hour = timeStr.substringBefore(":").toIntOrNull()?.coerceIn(0, 23) ?: 9
            val minute = timeStr.substringAfter(":").toIntOrNull()?.coerceIn(0, 59) ?: 0
            val requestCode = "${medicationId}_$idx".hashCode() and 0x7FFFFFFF

            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(HealthReminderReceiver.EXTRA_TITLE, "Приём в $timeStr: $medicationName")
                putExtra(
                    HealthReminderReceiver.EXTRA_BODY,
                    "$dosage ($unitsLabel) • $mealTimingLabel. Отметьте приём в приложении «Здоровье»."
                )
                putExtra(HealthReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    fun cancelMedicationReminder(context: Context, medicationId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val codes = buildList {
            add(medicationId.hashCode() and 0x7FFFFFFF)
            for (idx in 0 until 8) {
                add("${medicationId}_$idx".hashCode() and 0x7FFFFFFF)
            }
        }
        codes.forEach { requestCode ->
            val intent = Intent(context, HealthReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    fun scheduleHydrationCheckIn(context: Context, enabled: Boolean) {
        HealthReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val requestCode = 9001
        val intent = Intent(context, HealthReminderReceiver::class.java).apply {
            putExtra(HealthReminderReceiver.EXTRA_TITLE, "Водный баланс")
            putExtra(HealthReminderReceiver.EXTRA_BODY, "Выпейте стакан воды, чтобы поддерживать энергию и концентрацию.")
            putExtra(HealthReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!enabled) {
            alarmManager.cancel(pendingIntent)
            return
        }
        val triggerAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_HALF_DAY,
            pendingIntent
        )
    }

    fun scheduleWorkoutReminders(
        context: Context,
        enabled: Boolean,
        hour: Int,
        minute: Int,
        daysOfWeek: List<Int>, // 1=Mon .. 7=Sun
        titleHint: String = "Время тренировки!"
    ) {
        cancelWorkoutReminders(context)
        if (!enabled || daysOfWeek.isEmpty()) return

        HealthReminderReceiver.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)

        val now = System.currentTimeMillis()
        daysOfWeek.distinct().filter { it in 1..7 }.forEach { isoDay ->
            val requestCode = 8100 + isoDay
            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(HealthReminderReceiver.EXTRA_TITLE, titleHint)
                putExtra(
                    HealthReminderReceiver.EXTRA_BODY,
                    "Откройте AI-Тренера в приложении «Здоровье», чтобы сохранить серию и прогресс."
                )
                putExtra(HealthReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cal = Calendar.getInstance().apply {
                val currentIsoDay = when (get(Calendar.DAY_OF_WEEK)) {
                    Calendar.MONDAY -> 1
                    Calendar.TUESDAY -> 2
                    Calendar.WEDNESDAY -> 3
                    Calendar.THURSDAY -> 4
                    Calendar.FRIDAY -> 5
                    Calendar.SATURDAY -> 6
                    else -> 7
                }
                val daysAhead = (isoDay - currentIsoDay + 7) % 7
                add(Calendar.DAY_OF_YEAR, daysAhead)
                set(Calendar.HOUR_OF_DAY, safeHour)
                set(Calendar.MINUTE, safeMin)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= now) {
                    add(Calendar.DAY_OF_YEAR, 7)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY * 7L,
                pendingIntent
            )
        }
    }

    fun cancelWorkoutReminders(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        for (isoDay in 1..7) {
            val requestCode = 8100 + isoDay
            val intent = Intent(context, HealthReminderReceiver::class.java)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }
}

