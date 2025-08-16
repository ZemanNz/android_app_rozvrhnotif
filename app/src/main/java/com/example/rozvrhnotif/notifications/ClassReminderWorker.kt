package com.example.rozvrhnotif.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.rozvrhnotif.MainActivity
import com.example.rozvrhnotif.R
import com.example.rozvrhnotif.data.ScheduleStorage
import com.example.rozvrhnotif.util.minutesToHm

class ClassReminderWorker(
    ctx: Context,
    params: WorkerParameters
) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result {
        val subject = inputData.getString("subject") ?: return Result.failure()
        val location = inputData.getString("location") ?: ""
        val startMinutes = inputData.getInt("startMinutes", 0)
        val entryId = inputData.getLong("id", -1L)
        val notifyMinutes = inputData.getInt("notifyMinutesBefore", 15)

        createChannel()

        val intent = Intent(applicationContext, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            applicationContext,
            entryId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notificationId = (entryId % Int.MAX_VALUE).toInt()

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Za $notifyMinutes min: $subject")
            .setContentText("Začátek ${minutesToHm(startMinutes)} • $location")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)

        // Po odeslání znovu naplánuj další výskyt stejné hodiny (za týden)
        val current = ScheduleStorage.load(applicationContext)
        val stillExists = current.any { it.id == entryId }
        if (stillExists) {
            val entry = current.first { it.id == entryId }
            ReminderScheduler.scheduleFor(applicationContext, entry)
        }

        return Result.success()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Rozvrh – připomínky",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Upozornění před začátkem hodiny"
            }
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "class_reminders"
    }
}
