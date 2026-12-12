package com.anurag.kaiselfos

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.anurag.kaiselfos.ai.GeminiClient
import com.anurag.kaiselfos.alarm.AlarmScheduler
import com.anurag.kaiselfos.data.AppPrefs
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

val BgObsidian = Color(0xFF06080F)
val CardGlass = Color(0xFF0F1423)
val CardGlassLight = Color(0xFF161D33)
val NeonCyan = Color(0xFF00F5D4)
val NeonViolet = Color(0xFF9B5DE5)
val NeonPink = Color(0xFFFF2A6D)
val NeonAmber = Color(0xFFFEE440)
val TextMuted = Color(0xFF8E9AAF)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingSpeech: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tts = TextToSpeech(this, this)
        val blockedPkg = intent.getStringExtra("blocked_pkg")
        val speakAlert = intent.getStringExtra("speak_alert")
        if (speakAlert != null) pendingSpeech = speakAlert

        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = NeonCyan, secondary = NeonViolet, tertiary = NeonPink,
                    background = BgObsidian, surface = CardGlass
                )
            ) {
                KaiSelfOSApp(blockedPkg, speakAlert, { speakOut(it) }, { tts?.stop() })
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("hi", "IN"))
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale.US)
            }
            tts?.setSpeechRate(1.02f)
            ttsReady = true
            pendingSpeech?.let { speakOut(it); pendingSpeech = null }
        }
    }

    fun speakOut(text: String) {
        val clean = text.replace("*", "").replace("#", "").replace("`", "")
        if (ttsReady) tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "kai_voice")
        else pendingSpeech = clean
    }

    override fun onDestroy() {
        tts?.stop(); tts?.shutdown(); super.onDestroy()
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, glowColor: Color = NeonCyan, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier.fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = glowColor.copy(alpha = 0.35f), spotColor = glowColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(CardGlassLight.copy(alpha = 0.92f), CardGlass.copy(alpha = 0.96f))))
            .border(BorderStroke(1.dp, Brush.linearGradient(listOf(glowColor.copy(alpha = 0.55f), NeonViolet.copy(alpha = 0.25f), Color.Transparent))), RoundedCornerShape(22.dp))
            .padding(16.dp)
    ) { Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content) }
}

@Composable
fun NeonButton(text: String, icon: ImageVector? = null, colors: List<Color> = listOf(NeonCyan, NeonViolet), modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.shadow(10.dp, RoundedCornerShape(16.dp), spotColor = colors.first().copy(alpha = 0.5f))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = Color(0xFF05070D), modifier = Modifier.size(18.dp))
            Text(text, color = Color(0xFF05070D), fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
        }
    }
}

@Composable
fun KaiSelfOSApp(blockedPkg: String?, speakAlert: String?, onSpeak: (String) -> Unit, onStopSpeak: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var apiKeyInput by remember { mutableStateOf(prefs.apiKey) }
    var strictMode by remember { mutableStateOf(prefs.strictMode) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    LaunchedEffect(Unit) {
        AlarmScheduler.setupDefaultSchedule(context)
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = perms.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) permLauncher.launch(missing.toTypedArray())

        if (speakAlert == null && blockedPkg == null) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val briefing = when {
                hour < 12 -> "Good morning Anurag. Subah ka diet aur BSc Plan A complete kar."
                hour < 17 -> "Dopahar ho gayi hai Anurag. Khana kha aur BCA basics padh."
                hour in 17..19 -> "Shaam ho gayi hai Anurag. 6 baje gym ka time hai aur Maa ko call karna mat bhulna."
                else -> "Raat ka audit time Anurag. Kaivorlo ka kaam aur daily test complete kar."
            }
            onSpeak(briefing)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1021), BgObsidian, Color(0xFF090614))))) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(NeonCyan))
                            Text("KAI // SELF OS", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 19.sp, color = Color.White)
                            Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(NeonViolet.copy(alpha = 0.25f)).border(1.dp, NeonViolet.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                Text("VOICE v3", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text("ANURAG • 46KG BULK • BSC + BCA + KAIVORLO", fontSize = 10.sp, letterSpacing = 1.sp, color = TextMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(CardGlassLight).border(1.dp, NeonPink.copy(alpha = 0.4f), RoundedCornerShape(13.dp)).clickable { onStopSpeak() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.VolumeOff, contentDescription = "Mute", tint = NeonPink, modifier = Modifier.size(20.dp))
                        }
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(CardGlassLight).border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(13.dp)).clickable { showSettings = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Tune, contentDescription = "Settings", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
                        .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = NeonViolet.copy(alpha = 0.4f))
                        .clip(RoundedCornerShape(26.dp)).background(CardGlass.copy(alpha = 0.95f))
                        .border(1.dp, Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.4f), NeonViolet.copy(alpha = 0.4f))), RoundedCornerShape(26.dp))
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    val items = listOf("Today" to Icons.Default.Bolt, "KaiTalk" to Icons.Default.Mic, "Health" to Icons.Default.FitnessCenter, "Study" to Icons.Default.AutoAwesome, "Audit" to Icons.Default.Whatshot)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                        items.forEachIndexed { idx, (label, icon) ->
                            val selected = selectedTab == idx
                            val pillBg by animateColorAsState(if (selected) NeonCyan.copy(alpha = 0.18f) else Color.Transparent, label = "")
                            val tint by animateColorAsState(if (selected) NeonCyan else TextMuted, label = "")
                            Column(
                                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(pillBg).clickable { selectedTab = idx }.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = tint)
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 14.dp)) {
                if (speakAlert != null) {
                    GlassCard(glowColor = NeonAmber, modifier = Modifier.padding(bottom = 10.dp)) {
                        Text("AUTO ALARM TRIGGERED", color = NeonAmber, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        Text(speakAlert, color = Color.White, fontSize = 13.sp)
                    }
                }
                if (blockedPkg != null) {
                    GlassCard(glowColor = NeonPink, modifier = Modifier.padding(bottom = 10.dp)) {
                        Text("LOCKDOWN SHIELD — $blockedPkg BLOCKED", color = NeonPink, fontWeight = FontWeight.Black, fontSize = 12.sp)
                        Text("Focus mode active hai. Pehle apna target complete kar!", color = Color.White, fontSize = 12.sp)
                    }
                }
                when (selectedTab) {
                    0 -> TodayAndLockScreen(prefs, onSpeak)
                    1 -> KaiVoiceAssistantScreen(prefs, onSpeak)
                    2 -> HealthAndMealsScreen(prefs, onSpeak)
                    3 -> StudyHubScreen(prefs, onSpeak)
                    4 -> CareerAuditScreen(prefs, onSpeak)
                }
            }
        }
    }

    if (showSettings) {
        AlertDialog(
            containerColor = CardGlassLight,
            onDismissRequest = { showSettings = false },
            title = { Text("SYSTEM & AUTOSTART CONFIG", color = NeonCyan, fontWeight = FontWeight.Black, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = apiKeyInput, onValueChange = { apiKeyInput = it }, label = { Text("Gemini API Key (AIzaSy...)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = strictMode, onCheckedChange = { strictMode = it })
                        Text("No-Mercy Strict Mentor Mode", color = Color.White, fontSize = 13.sp)
                    }
                    NeonButton(text = "1. Enable Phone App Blocker", icon = Icons.Default.Security, colors = listOf(NeonViolet, NeonPink), modifier = Modifier.fillMaxWidth()) {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                    NeonButton(text = "2. Allow Autostart & Battery Unrestricted", icon = Icons.Default.Bolt, colors = listOf(NeonAmber, NeonCyan), modifier = Modifier.fillMaxWidth()) {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply { data = Uri.fromParts("package", context.packageName, null) })
                    }
                }
            },
            confirmButton = {
                NeonButton(text = "Save Config") {
                    prefs.apiKey = apiKeyInput; prefs.strictMode = strictMode; showSettings = false
                    onSpeak("Settings save ho gayi hain Anurag.")
                }
            }
        )
    }
}

@Composable
fun KaiVoiceAssistantScreen(prefs: AppPrefs, onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var spokenText by remember { mutableStateOf("") }
    var kaiReply by remember { mutableStateOf("Mic dabao aur seedha baat karo — English speaking practice, BSc/BCA doubt, diet, ya koi bhi sawaal. Kai awaaz mein jawab dega!") }
    var loading by remember { mutableStateOf(false) }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (heard.isNotBlank()) {
                spokenText = heard; loading = true
                scope.launch {
                    val reply = GeminiClient.generate(prefs.apiKey, "You are KAI, Anurag's personal AI mentor & big brother in Kanpur (19yo, 46kg weight gain, BSc 3rd sem CBZ, BCA 2nd sem, YouTuber Kaivorlo Gaming). Reply in natural spoken Hinglish in 3-5 short sentences without markdown symbols so TTS reads it smoothly. Anurag said: $heard")
                    kaiReply = reply; loading = false; onSpeak(reply)
                }
            }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Text("KAI LIVE VOICE LINK", fontWeight = FontWeight.Black, color = NeonCyan, fontSize = 14.sp)
                Text("Bina type kiye seedha bol ke baat kar — English coach, study mentor, aur accountability partner.", fontSize = 12.sp, color = TextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NeonButton(text = "SPEAK TO KAI (MIC)", icon = Icons.Default.Mic, colors = listOf(NeonCyan, NeonViolet), modifier = Modifier.weight(1f)) {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bol bhai, Kai sun raha hai...")
                        }
                        speechLauncher.launch(intent)
                    }
                    NeonButton(text = "English Coach", icon = Icons.Default.RecordVoiceOver, colors = listOf(NeonAmber, NeonPink), modifier = Modifier.weight(1f)) {
                        loading = true
                        scope.launch {
                            val reply = GeminiClient.generate(prefs.apiKey, "Give Anurag 3 daily-use English words with Hindi meaning and ask him 1 simple question in English to reply by voice. Keep it short for voice output.")
                            kaiReply = reply; loading = false; onSpeak(reply)
                        }
                    }
                }
            }
        }
        if (spokenText.isNotBlank()) {
            item { GlassCard(glowColor = NeonViolet) { Text("TUNE BOLA:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonViolet); Text(spokenText, color = Color.White, fontSize = 13.sp) } }
        }
        item {
            GlassCard(glowColor = NeonCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("KAI VOICE RESPONSE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Icon(Icons.Default.VolumeUp, contentDescription = "Replay", tint = NeonCyan, modifier = Modifier.size(20.dp).clickable { onSpeak(kaiReply) })
                }
                Text(if (loading) "Kai soch raha hai..." else kaiReply, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
fun TodayAndLockScreen(prefs: AppPrefs, onSpeak: (String) -> Unit) {
    var lockMinutes by remember { mutableStateOf("60") }
    var isLocked by remember { mutableStateOf(prefs.focusLockActive && System.currentTimeMillis() < prefs.focusLockEndMillis) }
    val tasks = listOf(
        "bsc" to "Plan A: BSc (CBZ) Zero-to-Professor Topic",
        "bca" to "Plan B: BCA Computer Basics + Practical Skill",
        "general" to "Competitive: Reasoning + Maths + 5 English Words",
        "kaivorlo" to "Kaivorlo Gaming Stream / Content Task",
        "gym" to "6:00 PM Gym / Bodyweight Workout (46kg Gain)",
        "calls" to "Evening Call: Maa & Friends Reminder",
        "test" to "Night Daily Test + Career Audit"
    )
    val completedCount = tasks.count { prefs.isTaskDone(it.first) }
    val progress = completedCount.toFloat() / tasks.size.toFloat()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DAILY EXECUTION METER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Text("$completedCount / ${tasks.size} DONE", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape), color = NeonCyan, trackColor = Color(0xFF1E2742))
            }
        }
        item {
            GlassCard(glowColor = NeonPink) {
                Text("STRICT FOCUS LOCKDOWN", fontWeight = FontWeight.Black, color = NeonPink, fontSize = 13.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = lockMinutes, onValueChange = { lockMinutes = it.filter { c -> c.isDigit() } }, label = { Text("Mins") }, singleLine = true, shape = RoundedCornerShape(14.dp), modifier = Modifier.width(95.dp))
                    NeonButton(text = if (isLocked) "SHIELD ACTIVE" else "LOCK PHONE", icon = Icons.Default.Shield, colors = listOf(NeonPink, NeonViolet), modifier = Modifier.weight(1f)) {
                        val mins = lockMinutes.toLongOrNull() ?: 60L
                        prefs.focusLockEndMillis = System.currentTimeMillis() + mins * 60_000L; prefs.focusLockActive = true; isLocked = true
                        onSpeak("Phone $mins minute ke liye lock kar diya gaya hai. Focus shuru kar!")
                    }
                }
            }
        }
        items(tasks.size) { index ->
            val (key, label) = tasks[index]
            var checked by remember { mutableStateOf(prefs.isTaskDone(key)) }
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                    .background(if (checked) NeonCyan.copy(alpha = 0.08f) else CardGlass)
                    .border(1.dp, if (checked) NeonCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                    .clickable { checked = !checked; prefs.setTaskDone(key, checked); if (checked) onSpeak("Shabash, task complete!") }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(if (checked) NeonCyan else Color(0xFF1E2742)), contentAlignment = Alignment.Center) {
                    if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = BgObsidian, modifier = Modifier.size(16.dp))
                }
                Text(label, color = if (checked) TextMuted else Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun HealthAndMealsScreen(prefs: AppPrefs, onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var aiOutput by remember { mutableStateOf("Tap below for 46kg budget meal timetable or Friday 5:00 PM grocery list.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Text("46 KG MASS PROTOCOL • ZERO SUPPLEMENTS", fontWeight = FontWeight.Black, color = NeonCyan, fontSize = 13.sp)
                Text("• Fuel: Chicken + Veg + Eggs (Kanpur Student Budget)", fontSize = 12.sp, color = Color.White)
                Text("• Arena: Daily 6:00 PM Gym + Home Bodyweight", fontSize = 12.sp, color = Color.White)
                Text("• Auto Voice Alarm: Every Friday 5:00 PM Weekly Ration", fontSize = 12.sp, color = NeonAmber)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NeonButton(text = "Weekly Meal Plan", icon = Icons.Default.Restaurant, modifier = Modifier.weight(1f)) {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(prefs.apiKey, "Create a 7-day student budget weight-gain meal plan for a 19-year-old boy in Kanpur weighing 46kg (height 5'4). No supplements. Include Veg + Eggs + Chicken with exact time-to-time daily meals and 6:00 PM workout routine for a student living alone in a flat.")
                        loading = false; onSpeak("Tera 46 kg weight gain meal plan ready hai.")
                    }
                }
                NeonButton(text = "Friday 5PM List", icon = Icons.Default.ShoppingCart, colors = listOf(NeonAmber, NeonPink), modifier = Modifier.weight(1f)) {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(prefs.apiKey, "Generate a complete Friday 5:00 PM weekly grocery shopping list with approximate Kanpur local market prices in INR (under ₹1000/week) for a 46kg weight-gain student diet (Eggs, Chicken, Dal, Rice, Oats, Soya chunks, Banana, Peanuts, Seasonal Veggies, Spices). No supplements.")
                        loading = false; onSpeak("Friday shaam 5 baje ki grocery list taiyar hai.")
                    }
                }
            }
        }
        item { GlassCard(glowColor = NeonViolet) { Text(if (loading) "Generating nutrition plan..." else aiOutput, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp) } }
    }
}

@Composable
fun StudyHubScreen(prefs: AppPrefs, onSpeak: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var track by remember { mutableStateOf("Plan A: BSc (CBZ)") }
    var topic by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("Select Plan A (BSc), Plan B (BCA), or Competitive, enter a topic, and tap Professor Notes.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Plan A: BSc (CBZ)", "Plan B: BCA (0-to-Pro)", "Competitive").forEach { item ->
                    val active = track == item
                    Box(modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (active) NeonCyan.copy(alpha = 0.2f) else CardGlass).border(1.dp, if (active) NeonCyan else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp)).clickable { track = item }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(item, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) NeonCyan else TextMuted)
                    }
                }
            }
        }
        item { OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Enter Topic (e.g. Flowering Plants / CPU / Ratio)") }, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NeonButton(text = "Professor Notes", icon = Icons.Default.AutoAwesome, modifier = Modifier.weight(1f)) {
                    if (topic.isBlank()) return@NeonButton
                    loading = true
                    scope.launch {
                        notes = GeminiClient.generate(prefs.apiKey, "Track: $track. Topic: $topic. Teach from absolute ZERO level like a master professor in simple Hinglish. Include: 1) Core concept from scratch, 2) Key exam/practical points, 3) Best YouTube search queries.")
                        loading = false; onSpeak("$topic ke professor notes taiyar hain.")
                    }
                }
                NeonButton(text = "YouTube Research", icon = Icons.Default.PlayArrow, colors = listOf(NeonPink, NeonViolet), modifier = Modifier.weight(1f)) {
                    val q = Uri.encode("$track $topic full lecture")
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q")))
                }
            }
        }
        item {
            GlassCard(glowColor = NeonCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("LECTURE NOTES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Icon(Icons.Default.VolumeUp, contentDescription = "Read Aloud", tint = NeonCyan, modifier = Modifier.size(20.dp).clickable { onSpeak(notes) })
                }
                Text(if (loading) "Researching & compiling notes..." else notes, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
fun CareerAuditScreen(prefs: AppPrefs, onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var auditResult by remember { mutableStateOf("Raat ko 'RUN VOICE CAREER AUDIT' dabao — Kai zor se bol ke teri class lagayega!") }
    var loading by remember { mutableStateOf(false) }
    val keys = listOf("bsc" to "BSc", "bca" to "BCA", "general" to "Competitive/English", "kaivorlo" to "Kaivorlo Gaming", "gym" to "6PM Gym", "calls" to "Maa/Friends Call", "test" to "Daily Test")

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            NeonButton(text = "RUN VOICE CAREER AUDIT", icon = Icons.Default.Whatshot, colors = listOf(NeonPink, Color(0xFFFF6B00)), modifier = Modifier.fillMaxWidth()) {
                val done = keys.filter { prefs.isTaskDone(it.first) }.map { it.second }
                val missed = keys.filter { !prefs.isTaskDone(it.first) }.map { it.second }
                loading = true
                scope.launch {
                    val tone = if (prefs.strictMode) "Speak in raw, brutally honest, strict desi big-brother mentor Hinglish (no sugarcoating, scold him harshly for slacking, remind him of his family's expectations and his 46kg/BSc/BCA/YouTube goals, then end with strong fire motivation). Keep under 80 words without markdown symbols so TTS reads it cleanly." else "Speak in firm, motivating mentor Hinglish under 80 words."
                    val res = GeminiClient.generate(prefs.apiKey, "$tone\nAnurag's Today Report:\nCompleted: $done\nMissed: $missed")
                    auditResult = res; loading = false; onSpeak(res)
                }
            }
        }
        item { GlassCard(glowColor = NeonPink) { Text(if (loading) "Auditing today's execution..." else auditResult, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp) } }
    }
}
