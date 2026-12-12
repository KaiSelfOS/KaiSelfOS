package com.anurag.kaiselfos.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.anurag.kaiselfos.MainActivity
import com.anurag.kaiselfos.data.AppPrefs

class KaiAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "KaiSelfOS Reminder"
        val message = intent.getStringExtra("message") ?: "Anurag, uth ja aur apna kaam shuru kar!"
        val id = intent.getIntExtra("id", 100)
        val hour = intent.getIntExtra("hour", -1)
        val minute = intent.getIntExtra("minute", -1)
        val lockMins = intent.getIntExtra("lockMins", 0)
        val dow = if (intent.hasExtra("dayOfWeek")) intent.getIntExtra("dayOfWeek", -1) else null

        if (hour >= 0 && minute >= 0) {
            AlarmScheduler.scheduleExact(context, id, hour, minute, title, message, dow, lockMins)
        }

        // Auto-activate phone app blocker if this slot has lockMins > 0
        if (lockMins > 0) {
            val prefs = AppPrefs(context)
            prefs.focusLockEndMillis = System.currentTimeMillis() + (lockMins * 60_000L)
            prefs.focusLockActive = true
        }

        val channelId = "kaiselfos_voice_alarms"
        val openIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("speak_alert", "$title. $message")
        }
        val fullScreenPending = PendingIntent.getActivity(
            context, System.currentTimeMillis().toInt(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "KaiSelfOS Speaking Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPending, true)
            .setContentIntent(fullScreenPending)
            .setSound(soundUri)
            .setAutoCancel(true)
            .build()
        nm.notify(System.currentTimeMillis().toInt(), notification)
        try { context.startActivity(openIntent) } catch (_: Exception) {}
    }
}
