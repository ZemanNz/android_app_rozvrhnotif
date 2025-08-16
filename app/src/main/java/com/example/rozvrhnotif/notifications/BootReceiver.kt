package com.example.rozvrhnotif.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.rozvrhnotif.data.ScheduleStorage
import com.example.rozvrhnotif.data.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Po restartu telefonu znovu naplánuje všechny připomínky.
 * - Respektuje hlavní vypínač (Settings.isNotificationsEnabled).
 * - Načte rozvrh ze storage a pro každou položku zavolá ReminderScheduler.scheduleFor.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            return
        }

        // Když jsou upozornění globálně vypnutá, nic neplánujeme.
        if (!Settings.isNotificationsEnabled(context)) return

        // goAsync() prodlouží životnost receiveru, abychom stihli IO práci v coroutině
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val list = ScheduleStorage.load(context) // suspend – proto v coroutině
                list.forEach { entry ->
                    ReminderScheduler.scheduleFor(context, entry)
                }
                Log.d("BootReceiver", "Re-scheduled ${list.size} entries after boot.")
            } catch (t: Throwable) {
                Log.e("BootReceiver", "Failed to reschedule after boot", t)
            } finally {
                pending.finish()
            }
        }
    }
}
