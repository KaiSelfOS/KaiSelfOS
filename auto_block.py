# 1. Update KaiAlarmReceiver to auto-activate Focus Lock during study/gym/sleep slots
rec_code = """package com.anurag.kaiselfos.alarm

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
"""

# 2. Update AlarmScheduler with automatic lockdown durations (lockMins)
sched_code = """package com.anurag.kaiselfos.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    fun scheduleExact(context: Context, id: Int, hour: Int, minute: Int, title: String, message: String, dayOfWeek: Int? = null, lockMins: Int = 0) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, KaiAlarmReceiver::class.java).apply {
            putExtra("id", id)
            putExtra("hour", hour)
            putExtra("minute", minute)
            putExtra("title", title)
            putExtra("message", message)
            putExtra("lockMins", lockMins)
            if (dayOfWeek != null) putExtra("dayOfWeek", dayOfWeek)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOfWeek != null) set(Calendar.DAY_OF_WEEK, dayOfWeek)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(if (dayOfWeek != null) Calendar.WEEK_OF_YEAR else Calendar.DAY_OF_YEAR, 1)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pendingIntent)
        }
    }

    fun setupDefaultSchedule(context: Context) {
        // 7:30 AM -> 60 mins Auto-Lock for Diet + BSc Plan A
        scheduleExact(context, 101, 7, 30, "Morning Diet + BSc Auto-Lock", "Anurag uth ja! 4 ande aur kela kha, phir BSc padh. Phone 1 ghante ke liye lock ho gaya hai.", null, 60)
        // 1:30 PM -> 60 mins Auto-Lock for BCA Plan B
        scheduleExact(context, 102, 13, 30, "Lunch + BCA Auto-Lock", "Dopahar ka khana kha aur BCA computer basics padh. Phone 1 ghante ke liye lock hai.", null, 60)
        // Friday 5:00 PM -> Weekly Grocery Alert
        scheduleExact(context, 103, 17, 0, "Friday 5 PM Grocery!", "Shaam 5 baj gaye! Poore hafte ka ration anda, chicken, dal, chawal, oats le aa.", Calendar.FRIDAY, 0)
        // 6:00 PM -> 60 mins Auto-Lock for Gym/Workout
        scheduleExact(context, 104, 18, 0, "6:00 PM GYM Auto-Lock!", "Shaam 6 baj gaye! Phone lock kar diya gaya hai, seedha gym ya workout shuru kar!", null, 60)
        // 7:30 PM -> Call Maa & Friends
        scheduleExact(context, 105, 19, 30, "Call Maa & Friends", "Anurag, Maa ko call karke baat kar le aur doston se haal-chaal le le.", null, 0)
        // 8:30 PM -> Kaivorlo + Daily Test
        scheduleExact(context, 106, 20, 30, "Kaivorlo + Daily Test", "Kaivorlo Gaming ka kaam khatam kar aur raat ka daily test de.", null, 0)
        // 11:00 PM -> 450 mins (7.5 hrs) Overnight Sleep Auto-Lock
        scheduleExact(context, 107, 23, 0, "11:00 PM Sleep Auto-Lock", "Raat 11 baj gaye hain. Subah 6:30 tak social media aur games lock hain, ab so ja.", null, 450)
    }
}
"""

with open("app/src/main/java/com/anurag/kaiselfos/alarm/KaiAlarmReceiver.kt", "w") as f:
    f.write(rec_code.lstrip("\n"))
with open("app/src/main/java/com/anurag/kaiselfos/alarm/AlarmScheduler.kt", "w") as f:
    f.write(sched_code.lstrip("\n"))

print("AUTO-LOCKDOWN SCHEDULED SUCCESSFULLY!")
