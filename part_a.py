with open("app/src/main/java/com/anurag/kaiselfos/alarm/KaiGuardianService.kt", "w") as f:
    f.write('''package com.anurag.kaiselfos.alarm
import android.app.*
import android.content.*
import android.os.*
import androidx.core.app.NotificationCompat
import com.anurag.kaiselfos.MainActivity

class KaiGuardianService : Service() {
    override fun onCreate() {
        super.onCreate()
        val cid = "kai_guardian_24x7"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel(cid, "KaiSelfOS 24/7", NotificationManager.IMPORTANCE_LOW))
        val pi = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notif = NotificationCompat.Builder(this, cid)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("KAI // SELF OS — 24/7 ACTIVE")
            .setContentText("Auto-Voice Alarms & Daily Schedule Monitoring ON")
            .setOngoing(true).setContentIntent(pi).build()
        startForeground(999, notif)
        AlarmScheduler.setupDefaultSchedule(this)
    }
    override fun onStartCommand(i: Intent?, fl: Int, id: Int): Int { AlarmScheduler.setupDefaultSchedule(this); return START_STICKY }
    override fun onBind(i: Intent?): IBinder? = null
}''')

with open("app/src/main/java/com/anurag/kaiselfos/alarm/AlarmScheduler.kt", "w") as f:
    f.write('''package com.anurag.kaiselfos.alarm
import android.app.*
import android.content.*
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    fun scheduleExact(ctx: Context, id: Int, h: Int, m: Int, t: String, msg: String, dow: Int? = null) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val i = Intent(ctx, KaiAlarmReceiver::class.java).apply {
            putExtra("id", id); putExtra("hour", h); putExtra("minute", m); putExtra("title", t); putExtra("message", msg)
            if (dow != null) putExtra("dayOfWeek", dow)
        }
        val pi = PendingIntent.getBroadcast(ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, m); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            if (dow != null) set(Calendar.DAY_OF_WEEK, dow)
            if (timeInMillis <= System.currentTimeMillis()) add(if (dow != null) Calendar.WEEK_OF_YEAR else Calendar.DAY_OF_YEAR, 1)
        }
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }
    fun setupDefaultSchedule(ctx: Context) {
        scheduleExact(ctx, 101, 7, 30, "Morning Diet + BSc", "Anurag uth ja! 4 ande aur kela kha, phir 45 minute BSc padh.")
        scheduleExact(ctx, 102, 13, 30, "Lunch + BCA Plan B", "Dopahar ka khana kha aur 1 ghanta BCA computer basics padh.")
        scheduleExact(ctx, 103, 17, 0, "Friday 5 PM Grocery!", "Shaam 5 baj gaye! Poore hafte ka ration anda, chicken, dal, chawal, oats le aa.", Calendar.FRIDAY)
        scheduleExact(ctx, 104, 18, 0, "6:00 PM GYM TIME!", "Shaam 6 baj gaye! Phone side rakh aur workout shuru kar, 46kg se bulk karna hai!")
        scheduleExact(ctx, 105, 19, 30, "Call Maa & Friends", "Anurag, Maa ko call karke baat kar le aur doston se haal-chaal le le.")
        scheduleExact(ctx, 106, 20, 30, "Kaivorlo + Daily Test", "Kaivorlo Gaming ka kaam khatam kar aur raat ka daily test de.")
        scheduleExact(ctx, 107, 23, 0, "Sleep Alarm", "Raat 11 baj gaye hain. Muscle recovery ke liye phone band karke so ja.")
    }
}''')
print("PART A OK")
