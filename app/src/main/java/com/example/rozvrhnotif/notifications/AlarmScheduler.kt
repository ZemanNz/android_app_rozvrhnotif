package com.example.rozvrhnotif.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.rozvrhnotif.data.ScheduleEntry
import com.example.rozvrhnotif.util.nextNotificationDelayMillis
import java.lang.System.currentTimeMillis

object AlarmScheduler {

    fun schedule(context: Context, entry: ScheduleEntry) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = currentTimeMillis() + nextNotificationDelayMillis(entry)
        val pi = pendingIntent(context, entry)
        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }

    fun cancel(context: Context, entryId: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, id = entryId))
    }

    private fun pendingIntent(
        context: Context,
        entry: ScheduleEntry? = null,
        id: Long = -1L
    ): PendingIntent {
        val realId = entry?.id ?: id
        val intent = Intent(context, ClassReminderReceiver::class.java).apply {
            if (entry != null) {
                putExtra("id", entry.id)
                putExtra("subject", entry.subject)
                putExtra("location", entry.location)
                putExtra("dayOfWeek", entry.dayOfWeek)
                putExtra("startMinutes", entry.startMinutes)
                putExtra("notifyMinutesBefore", entry.notifyMinutesBefore)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            realId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
