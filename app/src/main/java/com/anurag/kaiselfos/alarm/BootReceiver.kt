package com.anurag.kaiselfos.alarm
import android.content.*
import android.os.Build

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED || i.action == "android.intent.action.QUICKBOOT_POWERON") {
            val s = Intent(c, KaiGuardianService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s) else c.startService(s)
            AlarmScheduler.setupDefaultSchedule(c)
        }
    }
}