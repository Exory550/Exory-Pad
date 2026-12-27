package com.exory550.exorypad.android

import com.exory550.exorypad.data.ExorypadRepository
import com.exory550.exorypad.utils.setReminder
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.exory550.exorypad.R

class ReminderReceiver : BroadcastReceiver(), KoinComponent {
    private val repo: ExorypadRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        // Alarms are cleared by a restart or an update: schedule them again, without notifying.
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            repo.upcomingReminders().forEach { note ->
                note.reminderTime?.let { context.setReminder(note.metadataId, note.title, it) }
            }
            return
        }

        val title = intent.getStringExtra("title") ?: context.getString(R.string.app_name)
        val noteId = intent.getLongExtra("noteId", -1L)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, ExorypadActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("noteId", noteId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context, noteId.toInt(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_note)
            .setContentTitle(context.getString(R.string.reminder_notification_title))
            .setContentText(title)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(noteId.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "exorypad_reminders"
    }
}
