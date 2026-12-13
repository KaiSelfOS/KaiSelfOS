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
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.anurag.kaiselfos.ai.GeminiClient
import com.anurag.kaiselfos.brain.KaiBrainEngine
import com.anurag.kaiselfos.alarm.AlarmScheduler
import com.anurag.kaiselfos.data.AppPrefs
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

val BgObsidian = Color(0xFF05070E)
val CardGlass = Color(0xFF0D1324)
val CardGlassLight = Color(0xFF151E38)
val NeonCyan = Color(0xFF00F5D4)
val NeonViolet = Color(0xFF9B5DE5)
val NeonPink = Color(0xFFFF2A6D)
val NeonAmber = Color(0xFFFEE440)
val TextMuted = Color(0xFF8B99B5)


object KaiJarvisVoice {
    var active = false

    fun executeCommand(
        cmdRaw: String,
        context: android.content.Context,
        prefs: AppPrefs,
        onStatus: (String) -> Unit,
        onSpeakAndLoop: (String) -> Unit
    ) {
        val cmd = cmdRaw.lowercase().trim()
        when {
            cmd.contains("screen lock") || cmd.contains("phone lock") || cmd.contains("screen band") || cmd.contains("lock kar de") -> {
                onStatus("JARVIS: Locking Screen...")
                try {
                    val intent = android.content.Intent("com.anurag.kaiselfos.ACTION_LOCK_SCREEN").apply {
                        setPackage(context.packageName)
                    }
                    context.sendBroadcast(intent)
                } catch (_: Exception) {}
                onSpeakAndLoop("Theek hai bhai, screen lock kar raha hoon.")
            }
            cmd.contains("focus") || cmd.contains("app lock") || cmd.contains("block kar") -> {
                prefs.manualLock = true
                onSpeakAndLoop("Focus shield on kar diya hai bhai. Ab koi distraction app nahi khulega, padhai pe lag ja.")
            }
            cmd.contains("unlock") || cmd.contains("lock hata") || cmd.contains("lock off") -> {
                prefs.manualLock = false
                onSpeakAndLoop("Lock hata diya hai boss, ab phone free hai.")
            }
            cmd.contains("render") || cmd.contains("cartoon") || cmd.contains("video bana") -> {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    try {
                        val conn = java.net.URL("http://127.0.0.1:8080/api/action").openConnection() as java.net.HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.doOutput = true
                        conn.outputStream.write("""{"action":"render"}""".toByteArray())
                        conn.inputStream.bufferedReader().readText()
                    } catch (_: Exception) {}
                }
                onSpeakAndLoop("Done bhai, Neokaiclassy cartoon video rendering background mein laga di hai.")
            }
            cmd.contains("short") || cmd.contains("clip") -> {
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    try {
                        val conn = java.net.URL("http://127.0.0.1:8080/api/action").openConnection() as java.net.HttpURLConnection
                        conn.requestMethod = "POST"
                        conn.setRequestProperty("Content-Type", "application/json")
                        conn.doOutput = true
                        conn.outputStream.write("""{"action":"shorts"}""".toByteArray())
                        conn.inputStream.bufferedReader().readText()
                    } catch (_: Exception) {}
                }
                onSpeakAndLoop("Teen vertical shorts cut karne ka order bhej diya hai bhai.")
            }
            cmd.contains("stop jarvis") || cmd.contains("so ja") || cmd.contains("band ho ja") -> {
                active = false
                onStatus("JARVIS Standby")
                onSpeakAndLoop("Theek hai bhai, main standby pe ja raha hoon. Jab kaam ho bas Sun Kai bol dena.")
            }
            else -> {
                onStatus("Kai soch raha hai...")
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                    val reply = com.anurag.kaiselfos.brain.KaiBrainEngine.generateAutonomousLesson(context, prefs, cmdRaw)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        onStatus(reply)
                        onSpeakAndLoop(reply)
                    }
                }
            }
        }
    }
}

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
            tts?.setSpeechRate(1.03f)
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
fun CyberAmbientBackground() {
    val infinite = rememberInfiniteTransition(label = "bg_orb")
    val shift by infinite.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shift"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFF0A0F24), BgObsidian, Color(0xFF0D061A))))
        drawCircle(
            brush = Brush.radialGradient(listOf(NeonCyan.copy(alpha = 0.14f), Color.Transparent), radius = size.width * 0.7f),
            center = Offset(size.width * (0.15f + 0.2f * shift), size.height * 0.12f),
            radius = size.width * 0.7f
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(NeonViolet.copy(alpha = 0.16f), Color.Transparent), radius = size.width * 0.8f),
            center = Offset(size.width * (0.85f - 0.2f * shift), size.height * 0.78f),
            radius = size.width * 0.8f
        )
    }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, glowColor: Color = NeonCyan, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier.fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(24.dp), ambientColor = glowColor.copy(alpha = 0.3f), spotColor = glowColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(CardGlassLight.copy(alpha = 0.88f), CardGlass.copy(alpha = 0.94f))))
            .border(BorderStroke(1.dp, Brush.linearGradient(listOf(glowColor.copy(alpha = 0.6f), NeonViolet.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f)))), RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) { Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content) }
}

@Composable
fun NeonButton(text: String, icon: ImageVector? = null, colors: List<Color> = listOf(NeonCyan, NeonViolet), modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.shadow(12.dp, RoundedCornerShape(16.dp), spotColor = colors.first().copy(alpha = 0.55f))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) Icon(icon, contentDescription = null, tint = Color(0xFF04060C), modifier = Modifier.size(18.dp))
            Text(text, color = Color(0xFF04060C), fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 0.3.sp)
        }
    }
}

@Composable
fun ExecutionRing(progress: Float, done: Int, total: Int) {
    val animProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(700, easing = FastOutSlowInEasing), label = "ring")
    Box(modifier = Modifier.size(68.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(Color(0xFF1D2847), 0f, 360f, false, style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            drawArc(
                Brush.sweepGradient(listOf(NeonCyan, NeonViolet, NeonPink, NeonCyan)),
                -90f, 360f * animProgress, false,
                style = Stroke(7.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${(animProgress * 100).toInt()}%", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
            Text("$done/$total", color = NeonCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
        val g = Intent(context, com.anurag.kaiselfos.alarm.KaiGuardianService::class.java)
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(g) else context.startService(g)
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

    Box(modifier = Modifier.fillMaxSize()) {
        CyberAmbientBackground()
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
                            Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.25f), NeonViolet.copy(alpha = 0.25f)))).border(1.dp, NeonCyan.copy(alpha = 0.6f), RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 2.dp)) {
                                Text("PRO v4", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                        Text("ANURAG • 46KG BULK • BSC + BCA + KAIVORLO", fontSize = 10.sp, letterSpacing = 1.sp, color = TextMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(CardGlassLight).border(1.dp, NeonPink.copy(alpha = 0.5f), RoundedCornerShape(14.dp)).clickable { onStopSpeak() }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.VolumeOff, contentDescription = "Mute", tint = NeonPink, modifier = Modifier.size(20.dp))
                        }
                        Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(CardGlassLight).border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp)).clickable { showSettings = true }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Tune, contentDescription = "Settings", tint = NeonCyan, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
                        .shadow(20.dp, RoundedCornerShape(28.dp), spotColor = NeonCyan.copy(alpha = 0.35f))
                        .clip(RoundedCornerShape(28.dp)).background(CardGlass.copy(alpha = 0.94f))
                        .border(1.dp, Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.5f), NeonViolet.copy(alpha = 0.5f), NeonPink.copy(alpha = 0.4f))), RoundedCornerShape(28.dp))
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    val items = listOf("Today" to Icons.Default.Bolt, "KaiTalk" to Icons.Default.Mic, "Health" to Icons.Default.FitnessCenter, "Study" to Icons.Default.AutoAwesome, "Audit" to Icons.Default.Whatshot)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
                        items.forEachIndexed { idx, (label, icon) ->
                            val selected = selectedTab == idx
                            val pillBg by animateColorAsState(if (selected) NeonCyan.copy(alpha = 0.2f) else Color.Transparent, tween(250), label = "")
                            val tint by animateColorAsState(if (selected) NeonCyan else TextMuted, tween(250), label = "")
                            val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.6f), label = "")
                            Column(
                                modifier = Modifier.scale(scale).clip(RoundedCornerShape(18.dp)).background(pillBg).clickable { selectedTab = idx }.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.height(2.dp))
                                Text(label, fontSize = 10.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Normal, color = tint)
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
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { if (targetState > initialState) 70 else -70 })
                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { if (targetState > initialState) -70 else 70 })
                    },
                    label = "tab_transition"
                ) { tab ->
                    when (tab) {
                        0 -> TodayAndLockScreen(prefs, onSpeak)
                        1 -> KaiVoiceAssistantScreen(prefs, onSpeak)
                        2 -> HealthAndMealsScreen(prefs, onSpeak)
                        3 -> StudyHubScreen(prefs, onSpeak)
                        4 -> CareerAuditScreen(prefs, onSpeak)
                    }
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var spokenText by remember { mutableStateOf("") }
    var currentTopic by remember { mutableStateOf(KaiBrainEngine.getNextTopic(context).second) }
    var kaiReply by remember { mutableStateOf("Main tera Autonomous Brain hoon Anurag. 'CHAL PADHAI SHURU KAR' dabao — main khud tera CSJMU Botany, BCA aur Career syllabus line-by-line padhaunga!") }
    var loading by remember { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "orb_pulse")
    val orbScale by pulse.animateFloat(0.95f, 1.07f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "scale")

    fun runAutoBrain(command: String? = null, moveNext: Boolean = false) {
        if (moveNext) {
            KaiBrainEngine.advanceTopic(context)
            currentTopic = KaiBrainEngine.getNextTopic(context).second
        }
        loading = true
        scope.launch {
            val reply = KaiBrainEngine.generateAutonomousLesson(context, prefs, command)
            kaiReply = reply
            loading = false
            onSpeak(reply)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
            if (heard.isNotBlank()) {
                spokenText = heard
                val lower = heard.lowercase()
                if (lower.contains("lock") || lower.contains("block")) {
                    prefs.focusLockEndMillis = System.currentTimeMillis() + (45 * 60_000L)
                    prefs.focusLockActive = true
                }
                val isNext = lower.contains("next") || lower.contains("agla") || lower.contains("aage")
                runAutoBrain(if (isNext) null else heard, moveNext = isNext)
            }
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Text("AUTONOMOUS AI BRAIN • ACTIVE QUEUE", fontSize = 10.sp, fontWeight = FontWeight.Black, color = NeonCyan, letterSpacing = 1.sp)
                Text(currentTopic, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NeonButton(
                        text = "CHAL PADHAI SHURU KAR",
                        icon = Icons.Default.PlayArrow,
                        colors = listOf(NeonCyan, NeonViolet),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        runAutoBrain(null, moveNext = false)
                    }
                    NeonButton(
                        text = "AGLA TOPIC ->",
                        icon = Icons.Default.Bolt,
                        colors = listOf(NeonAmber, NeonPink),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        runAutoBrain(null, moveNext = true)
                    }
                }
            }
        }

        item {
            GlassCard(glowColor = NeonViolet) {
                Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier.size(84.dp).scale(orbScale)
                            .shadow(22.dp, CircleShape, spotColor = NeonCyan)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(NeonCyan, NeonViolet, Color(0xFF1A0B3B))))
                            .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                            .clickable {
                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                    putExtra(RecognizerIntent.EXTRA_PROMPT, "Bol bhai: 'Agla topic padha', 'Phone lock kar', ya apna jawab bol...")
                                }
                                speechLauncher.launch(intent)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak", tint = Color(0xFF04060C), modifier = Modifier.size(34.dp))
                    }
                    Text("BOL KE ORDER DE (ANSWER / NEXT / LOCK PHONE)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                }
            }
        }

        if (spokenText.isNotBlank()) {
            item { GlassCard(glowColor = NeonViolet) { Text("TUNE BOLA:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonViolet); Text(spokenText, color = Color.White, fontSize = 13.sp) } }
        }

        item {
            GlassCard(glowColor = NeonCyan) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("KAI LIVE CLASSROOM", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonCyan)
                    Icon(Icons.Default.VolumeUp, contentDescription = "Replay", tint = NeonCyan, modifier = Modifier.size(20.dp).clickable { onSpeak(kaiReply) })
                }
                Text(if (loading) "Kai Brain lesson taiyar kar raha hai..." else kaiReply, color = Color.White, fontSize = 13.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
fun KaiOpsStudioScreen(prefs: AppPrefs) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusText by remember { mutableStateOf("Checking Kai Ops Engine...") }
    var filesText by remember { mutableStateOf("Tap Refresh to scan Download/KaiCartoon") }
    var serverOnline by remember { mutableStateOf(false) }

    fun checkLocalFiles() {
        val dir = java.io.File("/sdcard/Download/KaiCartoon")
        if (dir.exists()) {
            val mp4s = dir.listFiles()?.filter { it.name.endsWith(".mp4") || it.name.endsWith(".jpg") } ?: emptyList()
            filesText = if (mp4s.isEmpty()) "No videos yet in Download/KaiCartoon"
            else mp4s.joinToString("\n") { "🎬 ${it.name} (${it.length() / (1024 * 1024)} MB)" }
        } else {
            filesText = "Folder /sdcard/Download/KaiCartoon not created yet."
        }
    }

    fun pingOpsServer(action: String? = null) {
        scope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val url = java.net.URL(if (action == null) "http://127.0.0.1:8080/api/status" else "http://127.0.0.1:8080/api/action")
                val conn = url.openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 2500
                conn.readTimeout = 2500
                if (action != null) {
                    conn.requestMethod = "POST"
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.doOutput = true
                    conn.outputStream.write("""{"action":"$action"}""".toByteArray())
                }
                conn.inputStream.bufferedReader().readText()
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    serverOnline = true
                    statusText = if (action != null) "Command '$action' sent! Running in background." else "ENGINE ONLINE • Connected to Ubuntu Ops"
                    checkLocalFiles()
                }
            } catch (e: Exception) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    serverOnline = false
                    statusText = "Background Engine Sleeping • Tap 'Wake Engine' once"
                    checkLocalFiles()
                }
            }
        }
    }

    LaunchedEffect(Unit) { pingOpsServer() }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = if (serverOnline) NeonCyan else NeonPink) {
                Text("NEOKAICLASSY // OPS STUDIO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = NeonCyan, letterSpacing = 1.sp)
                Text(statusText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NeonButton(text = "RENDER VIDEO", icon = Icons.Default.PlayArrow, colors = listOf(NeonCyan, NeonViolet), modifier = Modifier.weight(1f)) { pingOpsServer("render") }
                    NeonButton(text = "CUT SHORTS", icon = Icons.Default.Bolt, colors = listOf(NeonAmber, NeonPink), modifier = Modifier.weight(1f)) { pingOpsServer("shorts") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    NeonButton(text = "SYNC GALLERY", icon = Icons.Default.Check, colors = listOf(NeonViolet, NeonCyan), modifier = Modifier.weight(1f)) { pingOpsServer("sync") }
                    NeonButton(text = "WAKE ENGINE", icon = Icons.Default.Refresh, colors = listOf(NeonPink, NeonAmber), modifier = Modifier.weight(1f)) {
                        try {
                            val i = Intent().apply {
                                setClassName("com.termux", "com.termux.app.RunCommandService")
                                action = "com.termux.RUN_COMMAND"
                                putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/home/.termux/boot/start_kai_ops.sh")
                                putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
                            }
                            context.startService(i)
                            statusText = "Waking background engine silently..."
                        } catch (_: Exception) { pingOpsServer() }
                    }
                }
            }
        }
        item {
            GlassCard(glowColor = NeonViolet) {
                Text("READY VIDEOS IN PHONE STORAGE", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = NeonViolet)
                Text(filesText, color = Color.White, fontSize = 12.sp, lineHeight = 19.sp)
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("DAILY EXECUTION SCORE", fontSize = 11.sp, fontWeight = FontWeight.Black, color = NeonCyan, letterSpacing = 1.sp)
                        Text(if (completedCount == tasks.size) "GOD MODE UNLOCKED!" else "Har task complete kar — zero excuses.", fontSize = 12.sp, color = Color.White)
                    }
                    ExecutionRing(progress, completedCount, tasks.size)
                }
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
                    .background(if (checked) NeonCyan.copy(alpha = 0.09f) else CardGlass)
                    .border(1.dp, if (checked) NeonCyan.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                    .clickable { checked = !checked; prefs.setTaskDone(key, checked); if (checked) onSpeak("Shabash, task complete!") }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(24.dp).clip(RoundedCornerShape(8.dp)).background(if (checked) NeonCyan else Color(0xFF1E2742)), contentAlignment = Alignment.Center) {
                    if (checked) Icon(Icons.Default.Check, contentDescription = null, tint = BgObsidian, modifier = Modifier.size(16.dp))
                }
                Text(label, color = if (checked) TextMuted else Color.White, fontSize = 13.sp, fontWeight = if (checked) FontWeight.Normal else FontWeight.Medium)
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
                    Box(modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(if (active) NeonCyan.copy(alpha = 0.22f) else CardGlass).border(1.dp, if (active) NeonCyan else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp)).clickable { track = item }.padding(horizontal = 12.dp, vertical = 8.dp)) {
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
