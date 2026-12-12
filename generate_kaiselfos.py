import os

files = {
    ".github/workflows/build_apk.yml": """name: Build KaiSelfOS APK
on:
  push:
    branches: [ main ]
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'
      - name: Setup Gradle
        uses: gradle/actions/setup-gradle@v3
        with:
          gradle-version: '8.7'
      - name: Build Debug APK
        run: gradle assembleDebug --no-daemon
      - name: Upload KaiSelfOS APK
        uses: actions/upload-artifact@v4
        with:
          name: KaiSelfOS-Debug-APK
          path: app/build/outputs/apk/debug/app-debug.apk
""",

    "settings.gradle.kts": """pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "KaiSelfOS"
include(":app")
""",

    "build.gradle.kts": """plugins {
    id("com.android.application") version "8.5.0" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
}
""",

    "gradle.properties": """org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
""",

    "app/build.gradle.kts": """plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.anurag.kaiselfos"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.anurag.kaiselfos"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.json:json:20240303")
}
""",

    "app/src/main/AndroidManifest.xml": """<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
    <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
    <uses-permission android:name="android.permission.VIBRATE" />

    <application
        android:allowBackup="true"
        android:label="KaiSelfOS"
        android:supportsRtl="true"
        android:theme="@android:style/Theme.Material.NoActionBar">

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>

        <receiver
            android:name=".alarm.KaiAlarmReceiver"
            android:exported="false" />

        <service
            android:name=".blocker.FocusLockAccessibilityService"
            android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"
            android:exported="true">
            <intent-filter>
                <action android:name="android.accessibilityservice.AccessibilityService" />
            </intent-filter>
            <meta-data
                android:name="android.accessibilityservice"
                android:resource="@xml/accessibility_service_config" />
        </service>
    </application>
</manifest>
""",

    "app/src/main/res/xml/accessibility_service_config.xml": """<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityEventTypes="typeWindowStateChanged"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:canRetrieveWindowContent="false"
    android:description="@string/accessibility_desc"
    android:notificationTimeout="100" />
""",

    "app/src/main/res/values/strings.xml": """<resources>
    <string name="app_name">KaiSelfOS</string>
    <string name="accessibility_desc">KaiSelfOS Strict Focus Lock: Blocks distracting apps during study and Kaivorlo Gaming work sessions.</string>
</resources>
""",

    "app/src/main/java/com/anurag/kaiselfos/data/AppPrefs.kt": """package com.anurag.kaiselfos.data

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("kaiselfos_prefs", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value.trim()).apply()

    var focusLockActive: Boolean
        get() = prefs.getBoolean("focus_lock_active", false)
        set(value) = prefs.edit().putBoolean("focus_lock_active", value).apply()

    var focusLockEndMillis: Long
        get() = prefs.getLong("focus_lock_end", 0L)
        set(value) = prefs.edit().putLong("focus_lock_end", value).apply()

    var strictMode: Boolean
        get() = prefs.getBoolean("strict_mode", true)
        set(value) = prefs.edit().putBoolean("strict_mode", value).apply()

    fun isTaskDone(key: String): Boolean = prefs.getBoolean("task_$key", false)
    fun setTaskDone(key: String, done: Boolean) = prefs.edit().putBoolean("task_$key", done).apply()

    var streakDays: Int
        get() = prefs.getInt("streak_days", 1)
        set(value) = prefs.edit().putInt("streak_days", value).apply()
}
""",

    "app/src/main/java/com/anurag/kaiselfos/alarm/KaiAlarmReceiver.kt": """package com.anurag.kaiselfos.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat

class KaiAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: "KaiSelfOS Reminder"
        val message = intent.getStringExtra("message") ?: "Time to execute your task, Anurag!"
        val channelId = "kaiselfos_alarms"

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "KaiSelfOS Alarms", NotificationManager.IMPORTANCE_HIGH).apply {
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
            .setSound(soundUri)
            .setAutoCancel(true)
            .build()

        nm.notify(System.currentTimeMillis().toInt(), notification)
    }
}
""",

    "app/src/main/java/com/anurag/kaiselfos/alarm/AlarmScheduler.kt": """package com.anurag.kaiselfos.alarm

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
""",

    "app/src/main/java/com/anurag/kaiselfos/blocker/FocusLockAccessibilityService.kt": """package com.anurag.kaiselfos.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.anurag.kaiselfos.MainActivity
import com.anurag.kaiselfos.data.AppPrefs

class FocusLockAccessibilityService : AccessibilityService() {
    private val blockedPackages = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.facebook.katana",
        "com.twitter.android",
        "com.dts.freefiremax"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val prefs = AppPrefs(this)
        if (!prefs.focusLockActive) return

        if (System.currentTimeMillis() > prefs.focusLockEndMillis) {
            prefs.focusLockActive = false
            return
        }

        if (pkg in blockedPackages) {
            val lockIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("blocked_pkg", pkg)
            }
            startActivity(lockIntent)
        }
    }

    override fun onInterrupt() {}
}
""",

    "app/src/main/java/com/anurag/kaiselfos/ai/GeminiClient.kt": """package com.anurag.kaiselfos.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun generate(apiKey: String, prompt: String): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "API Key missing! Upar Settings icon pe click karke apni free Gemini API key daal."
        }
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
            val bodyJson = JSONObject().apply {
                put("contents", JSONArray().put(JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                }))
            }
            val request = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string() ?: return@withContext "Empty response"
                if (!resp.isSuccessful) return@withContext "API Error (${resp.code}): $raw"
                val json = JSONObject(raw)
                json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
            }
        } catch (e: Exception) {
            "Network Error: ${e.message}"
        }
    }
}
""",

    "app/src/main/java/com/anurag/kaiselfos/MainActivity.kt": """package com.anurag.kaiselfos

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.anurag.kaiselfos.ai.GeminiClient
import com.anurag.kaiselfos.alarm.AlarmScheduler
import com.anurag.kaiselfos.data.AppPrefs
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val blockedPkg = intent.getStringExtra("blocked_pkg")
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF00E5FF),
                secondary = Color(0xFFFF5252),
                background = Color(0xFF0D1117),
                surface = Color(0xFF161B22)
            )) {
                KaiSelfOSApp(blockedPkg)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaiSelfOSApp(blockedPkg: String?) {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var apiKeyInput by remember { mutableStateOf(prefs.apiKey) }
    var strictMode by remember { mutableStateOf(prefs.strictMode) }

    LaunchedEffect(Unit) {
        AlarmScheduler.setupDefaultSchedule(context)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("KaiSelfOS", fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                        Text("Anurag • 46kg Gain • BSc + BCA + Kaivorlo", fontSize = 11.sp, color = Color.Gray)
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Color(0xFF161B22)) {
                val items = listOf(
                    "Today" to Icons.Default.CheckCircle,
                    "Health" to Icons.Default.FitnessCenter,
                    "Study" to Icons.Default.School,
                    "English" to Icons.Default.RecordVoiceOver,
                    "Audit" to Icons.Default.Gavel
                )
                items.forEachIndexed { idx, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0D1117))
                .padding(padding)
                .padding(12.dp)
        ) {
            if (blockedPkg != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF4A1010)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                ) {
                    Text(
                        "LOCKDOWN ACTIVE! Distracting app ($blockedPkg) blocked. Pehle apna target complete kar!",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when (selectedTab) {
                0 -> TodayAndLockScreen(prefs)
                1 -> HealthAndMealsScreen(prefs)
                2 -> StudyHubScreen(prefs)
                3 -> SpokenEnglishAndTestScreen(prefs)
                4 -> CareerAuditScreen(prefs)
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("KaiSelfOS Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Gemini Free API Key") },
                        singleLine = true
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = strictMode, onCheckedChange = { strictMode = it })
                        Text("No-Mercy Strict Mentor Mode")
                    }
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }) {
                        Text("Enable Phone App Blocker Permission")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    prefs.apiKey = apiKeyInput
                    prefs.strictMode = strictMode
                    showSettings = false
                    Toast.makeText(context, "Saved!", Toast.LENGTH_SHORT).show()
                }) { Text("Save") }
            }
        )
    }
}

@Composable
fun TodayAndLockScreen(prefs: AppPrefs) {
    val context = LocalContext.current
    var lockMinutes by remember { mutableStateOf("60") }
    var isLocked by remember { mutableStateOf(prefs.focusLockActive && System.currentTimeMillis() < prefs.focusLockEndMillis) }

    val tasks = listOf(
        "bsc" to "1. Plan A: BSc (CBZ) Zero-to-Professor Topic",
        "bca" to "2. Plan B: BCA Computer Basics + Practical Skill",
        "general" to "3. Competitive: Reasoning + Maths + 5 English Words",
        "kaivorlo" to "4. Kaivorlo Gaming Stream / Content Task",
        "gym" to "5. 6:00 PM Gym / Bodyweight Workout (46kg Gain)",
        "calls" to "6. Evening Call: Maa & Friends",
        "test" to "7. Night Daily Test + Career Audit"
    )

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("STRICT PHONE LOCKDOWN", fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
                    Text("Padhai ya Kaivorlo work ke time Insta, YouTube, Games block rahenge.", fontSize = 12.sp, color = Color.LightGray)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = lockMinutes,
                            onValueChange = { lockMinutes = it.filter { c -> c.isDigit() } },
                            label = { Text("Minutes") },
                            modifier = Modifier.width(100.dp)
                        )
                        Button(
                            onClick = {
                                val mins = lockMinutes.toLongOrNull() ?: 60L
                                prefs.focusLockEndMillis = System.currentTimeMillis() + mins * 60_000L
                                prefs.focusLockActive = true
                                isLocked = true
                                Toast.makeText(context, "Phone Locked for $mins mins!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252))
                        ) {
                            Text(if (isLocked) "LOCKED ACTIVE" else "LOCK PHONE NOW")
                        }
                    }
                }
            }
        }

        item {
            Text("DO IT TODAY CHECKLIST", fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
        }

        items(tasks.size) { index ->
            val (key, label) = tasks[index]
            var checked by remember { mutableStateOf(prefs.isTaskDone(key)) }
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked, onCheckedChange = {
                        checked = it
                        prefs.setTaskDone(key, it)
                    })
                    Text(label, color = if (checked) Color.Gray else Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

@Composable
fun HealthAndMealsScreen(prefs: AppPrefs) {
    val scope = rememberCoroutineScope()
    var aiOutput by remember { mutableStateOf("Tap button below for auto-generated budget meal timetable & Friday 5:00 PM weekly grocery list.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("46 KG WEIGHT GAIN • ZERO SUPPLEMENTS", fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                    Text("• Diet: Chicken + Veg + Eggs (Kanpur Student Budget)", fontSize = 13.sp, color = Color.White)
                    Text("• Workout: Daily 6:00 PM Gym + Home Bodyweight", fontSize = 13.sp, color = Color.White)
                    Text("• Auto Alarm: Every Friday 5:00 PM Weekly Grocery List", fontSize = 13.sp, color = Color(0xFFFFD54F))
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(
                            prefs.apiKey,
                            "Create a 7-day student budget weight-gain meal plan for a 19-year-old boy in Kanpur weighing 46kg (height 5'4). No supplements. Include Veg + Eggs + Chicken with exact time-to-time daily meals (Morning, Lunch, Pre-workout 5:30 PM, Post-workout 7:15 PM, Dinner) and 6:00 PM workout routine. Keep it practical for a student living alone in a flat."
                        )
                        loading = false
                    }
                }) { Text("Generate Weekly Meal Plan") }

                Button(onClick = {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(
                            prefs.apiKey,
                            "Generate a complete Friday 5:00 PM weekly grocery shopping list with approximate Kanpur local market prices in INR (under ₹1000/week) for a 46kg weight-gain student diet (Eggs, Chicken, Dal, Rice, Oats, Soya chunks, Banana, Peanuts, Seasonal Veggies, Spices). No supplements."
                        )
                        loading = false
                    }
                }) { Text("Friday 5PM Grocery List") }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Text(if (loading) "Generating..." else aiOutput, modifier = Modifier.padding(14.dp), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun StudyHubScreen(prefs: AppPrefs) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var track by remember { mutableStateOf("Plan A: BSc (CBZ)") }
    var topic by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("Select Plan A (BSc), Plan B (BCA), or Competitive, enter a topic, and tap Teach Me.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Plan A: BSc (CBZ)", "Plan B: BCA (0-to-Pro)", "Competitive").forEach { item ->
                    FilterChip(
                        selected = track == item,
                        onClick = { track = item },
                        label = { Text(item, fontSize = 11.sp) }
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Topic (e.g. Plant Taxonomy / What is CPU / Percentage)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    if (topic.isBlank()) return@Button
                    loading = true
                    scope.launch {
                        notes = GeminiClient.generate(
                            prefs.apiKey,
                            "Track: $track. Topic: $topic. Teach from absolute ZERO level like a master professor in simple Hinglish. Include: 1) Core concept from scratch, 2) Key exam/practical points, 3) Exact best YouTube search queries to watch."
                        )
                        loading = false
                    }
                }) { Text("Professor Notes") }

                OutlinedButton(onClick = {
                    val q = Uri.encode("$track $topic full lecture")
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q")))
                }) { Text("Search on YouTube") }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Text(if (loading) "Researching & preparing notes..." else notes, modifier = Modifier.padding(14.dp), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun SpokenEnglishAndTestScreen(prefs: AppPrefs) {
    val scope = rememberCoroutineScope()
    var output by remember { mutableStateOf("Tap below for Daily 5 English Words + Speaking Challenge OR Daily 10-Question Test.") }
    var userAttempt by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = {
                    loading = true
                    scope.launch {
                        output = GeminiClient.generate(
                            prefs.apiKey,
                            "Give today's 5 easy-to-intermediate daily-use English words with Hindi meaning, pronunciation tip, and 1 real spoken sentence each. Plus 1 short spoken English topic for Anurag to write/speak 5 sentences on."
                        )
                        loading = false
                    }
                }) { Text("5 English Words + Speaking") }

                Button(onClick = {
                    loading = true
                    scope.launch {
                        output = GeminiClient.generate(
                            prefs.apiKey,
                            "Create a 10-question Daily Mixed Test for Anurag: 3 questions from BSc 3rd Sem Botany/Zoology/Chemistry, 3 from BCA Computer Fundamentals, 2 from Reasoning/Maths, and 2 from English Grammar. List questions first, then answer key at the bottom."
                        )
                        loading = false
                    }
                }) { Text("Daily 10-Q Test") }
            }
        }
        item {
            OutlinedTextField(
                value = userAttempt,
                onValueChange = { userAttempt = it },
                label = { Text("Write your English sentences or Test answers here for AI check") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(onClick = {
                if (userAttempt.isBlank()) return@Button
                loading = true
                scope.launch {
                    output = GeminiClient.generate(
                        prefs.apiKey,
                        "Analyze Anurag's submission strictly and helpfully. Correct grammar/mistakes, give score out of 10, and show weak areas to improve:\n\n$userAttempt"
                    )
                    loading = false
                }
            }) { Text("Analyse My Attempt") }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Text(if (loading) "Analyzing..." else output, modifier = Modifier.padding(14.dp), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun CareerAuditScreen(prefs: AppPrefs) {
    val scope = rememberCoroutineScope()
    var auditResult by remember { mutableStateOf("Raat ko 'Run Strict Career Audit' dabao — jo miss kiya hoga us par bina reham reality check milega.") }
    var loading by remember { mutableStateOf(false) }

    val keys = listOf("bsc" to "BSc", "bca" to "BCA", "general" to "Competitive/English", "kaivorlo" to "Kaivorlo Gaming", "gym" to "6PM Gym", "calls" to "Maa/Friends Call", "test" to "Daily Test")

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5252)),
                onClick = {
                    val done = keys.filter { prefs.isTaskDone(it.first) }.map { it.second }
                    val missed = keys.filter { !prefs.isTaskDone(it.first) }.map { it.second }
                    loading = true
                    scope.launch {
                        val tone = if (prefs.strictMode) {
                            "Speak in raw, brutally honest, strict desi big-brother mentor Hinglish (no sugarcoating, scold him harshly for slacking, remind him of his family's expectations and his 46kg/BSc/BCA/YouTube goals, then end with strong fire motivation)."
                        } else {
                            "Speak in firm, motivating mentor Hinglish."
                        }
                        auditResult = GeminiClient.generate(
                            prefs.apiKey,
                            "$tone\nAnurag's Today Report:\nCompleted: $done\nMissed: $missed\nGive a sharp career & discipline verdict and tomorrow's non-negotiable action plan."
                        )
                        loading = false
                    }
                }
            ) { Text("RUN STRICT CAREER AUDIT") }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF161B22))) {
                Text(if (loading) "Auditing your day..." else auditResult, modifier = Modifier.padding(14.dp), color = Color.White, fontSize = 13.sp)
            }
        }
    }
}
"""
}

for path, content in files.items():
    os.makedirs(os.path.dirname(path) or ".", exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(content.lstrip("\n"))
    print(f"Created: {path}")

print("\nSUCCESS! KaiSelfOS full Android project generated.")
