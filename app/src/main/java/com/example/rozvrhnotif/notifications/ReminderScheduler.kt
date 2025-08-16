package com.example.rozvrhnotif.notifications

import android.content.Context
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.rozvrhnotif.data.ScheduleEntry
import com.example.rozvrhnotif.data.Settings
import com.example.rozvrhnotif.util.nextNotificationDelayMillis
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    fun scheduleFor(context: Context, entry: ScheduleEntry) {
        // globální vypínač
        if (!Settings.isNotificationsEnabled(context)) return

        if (Build.VERSION.SDK_INT <= 30) {
            AlarmScheduler.schedule(context, entry)
            return
        }

        val delayMs = nextNotificationDelayMillis(entry)
        val data = workDataOf(
            "id" to entry.id,
            "subject" to entry.subject,
            "location" to entry.location,
            "dayOfWeek" to entry.dayOfWeek,
            "startMinutes" to entry.startMinutes,
            "notifyMinutesBefore" to entry.notifyMinutesBefore
        )
        val req = OneTimeWorkRequestBuilder<ClassReminderWorker>()
            .setInputData(data)
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .addTag(tagFor(entry.id))
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueNameFor(entry.id),
            ExistingWorkPolicy.REPLACE,
            req
        )
    }

    fun cancelFor(context: Context, entryId: Long) {
        if (Build.VERSION.SDK_INT <= 30) {
            AlarmScheduler.cancel(context, entryId)
            return
        }
        WorkManager.getInstance(context).cancelAllWorkByTag(tagFor(entryId))
    }

    private fun tagFor(id: Long) = "class-$id"
    private fun uniqueNameFor(id: Long) = "class-unique-$id"
}
