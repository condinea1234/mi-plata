package com.miplata.app.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.miplata.app.data.MoneyMovement
import com.miplata.app.data.TYPE_COLLECTION
import com.miplata.app.data.TYPE_PAYMENT

class MoneyReminderScheduler(
    private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun createChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            "Avisos de Mi Plata",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Avisos de pagos y cobros pendientes"
        }

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    fun schedule(movement: MoneyMovement) {
        val dueAtMillis = movement.dueAtMillis ?: return
        val reminderDays = movement.reminderDaysBefore ?: 0
        val triggerAtMillis = dueAtMillis - reminderDays.daysToMillis()
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, MoneyReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, movement.id)
            putExtra(EXTRA_TITLE, movement.notificationTitle())
            putExtra(EXTRA_MESSAGE, movement.notificationMessage())
        }

        alarmManager.set(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent(movement.id, intent),
        )
    }

    fun cancel(id: Long) {
        alarmManager.cancel(
            pendingIntent(
                id,
                Intent(context, MoneyReminderReceiver::class.java),
            ),
        )
    }

    private fun pendingIntent(id: Long, intent: Intent): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun Int.daysToMillis(): Long = this * 24L * 60L * 60L * 1000L

    private fun MoneyMovement.notificationTitle(): String {
        return when (type) {
            TYPE_PAYMENT -> "Tenes un pago pendiente"
            TYPE_COLLECTION -> "Tenes un cobro pendiente"
            else -> "Recordatorio de Mi Plata"
        }
    }

    private fun MoneyMovement.notificationMessage(): String {
        val action = if (type == TYPE_PAYMENT) "pagar" else "cobrar"
        return "Recordatorio para $action $category."
    }

    companion object {
        const val CHANNEL_ID = "mi_plata_reminders"
        const val EXTRA_ID = "extra_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
    }
}
