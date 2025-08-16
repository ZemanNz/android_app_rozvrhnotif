package com.example.rozvrhnotif.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.rozvrhnotif.MainActivity
import com.example.rozvrhnotif.R
import com.example.rozvrhnotif.data.ScheduleEntry
import com.example.rozvrhnotif.data.Settings
import com.example.rozvrhnotif.util.minutesToHm

class ClassReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // --- globální vypínač
        if (!Settings.isNotificationsEnabled(context)) return

        val entryId = intent.getLongExtra("id", -1L)
        val subject = intent.getStringExtra("subject") ?: return
        val location = intent.getStringExtra("location") ?: ""
        val dayOfWeek = intent.getIntExtra("dayOfWeek", 1)
        val startMinutes = intent.getIntExtra("startMinutes", 0)
        val notifyMinutes = intent.getIntExtra("notifyMinutesBefore", 10)

        createChannel(context)

        val content = PendingIntent.getActivity(
            context,
            entryId.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Za $notifyMinutes min: $subject")
            .setContentText("Začátek ${minutesToHm(startMinutes)} • $location")
            .setContentIntent(content)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        NotificationManagerCompat.from(context)
            .notify((entryId % Int.MAX_VALUE).toInt(), notification)

        // přenaplánování za týden (jen pokud je vypínač ON)
        val next = ScheduleEntry(
            id = entryId,
            subject = subject,
            location = location,
            dayOfWeek = dayOfWeek,
            startMinutes = startMinutes,
            endMinutes = startMinutes,
            notifyMinutesBefore = notifyMinutes
        )
        AlarmScheduler.schedule(context, next)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, "Rozvrh – připomínky",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Upozornění před začátkem hodiny" }
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "class_reminders"
    }
}
