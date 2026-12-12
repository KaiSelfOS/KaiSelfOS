package com.anurag.kaiselfos.alarm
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
}