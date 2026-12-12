package com.anurag.kaiselfos.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object AlarmScheduler {
    fun scheduleDaily(context: Context, id: Int, hour: Int, minute: Int, title: String, message: String, dayOfWeek: Int? = null) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, KaiAlarmReceiver::class.java).apply {
            putExtra("title", title)
            putExtra("message", message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            if (dayOfWeek != null) {
                set(Calendar.DAY_OF_WEEK, dayOfWeek)
            }
            if (timeInMillis <= System.currentTimeMillis()) {
                add(if (dayOfWeek != null) Calendar.WEEK_OF_YEAR else Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            if (dayOfWeek != null) AlarmManager.INTERVAL_DAY * 7 else AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun setupDefaultSchedule(context: Context) {
        scheduleDaily(context, 101, 7, 30, "Morning Diet + BSc Plan A", "46kg Weight Gain: 4 Boiled Eggs + Banana/Oats + 45m BSc Revision.")
        scheduleDaily(context, 102, 13, 30, "Afternoon Meal + BCA Plan B", "Dal-Chawal-Sabzi/Chicken + 1 hr BCA Computer Fundamentals.")
        scheduleDaily(context, 103, 17, 0, "Friday Weekly Grocery List!", "Shaam 5 baj gaye! Poore hafte ka budget ration (Eggs, Chicken, Dal, Rice, Oats, Veggies) le aa.", Calendar.FRIDAY)
        scheduleDaily(context, 104, 18, 0, "6:00 PM GYM / WORKOUT TIME!", "46kg se mass gain karna hai. Phone side rakh aur workout shuru kar!")
        scheduleDaily(context, 105, 19, 30, "Call Maa & Friends Reminder", "Maa ko call karke haal-chaal le aur doston se baat kar.")
        scheduleDaily(context, 106, 20, 30, "Kaivorlo Gaming + Daily Test", "Stream / Content kaam khatam karke KaiSelfOS ka Daily Test aur Career Audit de.")
        scheduleDaily(context, 107, 23, 0, "Sleep & Recovery Alarm", "Muscle recovery aur kal ke focus ke liye phone band karke so ja.")
    }
}
