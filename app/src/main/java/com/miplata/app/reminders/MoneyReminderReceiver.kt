package com.miplata.app.reminders

import android.Manifest
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.miplata.app.R
import com.miplata.app.reminders.MoneyReminderScheduler.Companion.CHANNEL_ID
import com.miplata.app.reminders.MoneyReminderScheduler.Companion.EXTRA_ID
import com.miplata.app.reminders.MoneyReminderScheduler.Companion.EXTRA_MESSAGE
import com.miplata.app.reminders.MoneyReminderScheduler.Companion.EXTRA_TITLE

class MoneyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!context.canPostNotifications()) return

        val id = intent.getLongExtra(EXTRA_ID, System.currentTimeMillis()).toInt()
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Recordatorio de Mi Plata"
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: "Tenes un movimiento pendiente."

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(id, notification)
    }

    private fun Context.canPostNotifications(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
    }
}
