with open("app/src/main/java/com/anurag/kaiselfos/alarm/BootReceiver.kt", "w") as f:
    f.write('''package com.anurag.kaiselfos.alarm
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
}''')

m = open("app/src/main/AndroidManifest.xml").read()
if "FOREGROUND_SERVICE" not in m:
    m = m.replace('<uses-permission android:name="android.permission.WAKE_LOCK" />',
        '<uses-permission android:name="android.permission.WAKE_LOCK" />\n    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />\n    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />\n    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />')
if "KaiGuardianService" not in m:
    m = m.replace("</application>", '        <service android:name=".alarm.KaiGuardianService" android:enabled="true" android:exported="false" android:foregroundServiceType="specialUse" />\n    </application>')
open("app/src/main/AndroidManifest.xml", "w").write(m)

mc = open("app/src/main/java/com/anurag/kaiselfos/MainActivity.kt").read()
if "KaiGuardianService" not in mc:
    mc = mc.replace("AlarmScheduler.setupDefaultSchedule(context)",
        "AlarmScheduler.setupDefaultSchedule(context)\n        val g = Intent(context, com.anurag.kaiselfos.alarm.KaiGuardianService::class.java)\n        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(g) else context.startService(g)")
    open("app/src/main/java/com/anurag/kaiselfos/MainActivity.kt", "w").write(mc)

rc = open("app/src/main/java/com/anurag/kaiselfos/alarm/KaiAlarmReceiver.kt").read()
if "scheduleExact" not in rc:
    rc = rc.replace('val message = intent.getStringExtra("message") ?: "Anurag, uth ja aur apna kaam shuru kar!"',
        'val message = intent.getStringExtra("message") ?: "Anurag, uth ja aur apna kaam shuru kar!"\n        val id = intent.getIntExtra("id", 100); val h = intent.getIntExtra("hour", -1); val m = intent.getIntExtra("minute", -1)\n        val dow = if (intent.hasExtra("dayOfWeek")) intent.getIntExtra("dayOfWeek", -1) else null\n        if (h >= 0 && m >= 0) AlarmScheduler.scheduleExact(context, id, h, m, title, message, dow)')
    open("app/src/main/java/com/anurag/kaiselfos/alarm/KaiAlarmReceiver.kt", "w").write(rc)
print("PART B OK")
