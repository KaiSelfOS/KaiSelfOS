gemini_code = """package com.anurag.kaiselfos.ai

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
            return@withContext "API Key missing! Upar Settings icon pe tap karke apni free Gemini API key daal."
        }
        try {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=$apiKey"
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
"""

main_code = """package com.anurag.kaiselfos

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.anurag.kaiselfos.ai.GeminiClient
import com.anurag.kaiselfos.alarm.AlarmScheduler
import com.anurag.kaiselfos.data.AppPrefs
import kotlinx.coroutines.launch

val BgObsidian = Color(0xFF06080F)
val CardGlass = Color(0xFF0F1423)
val CardGlassLight = Color(0xFF161D33)
val NeonCyan = Color(0xFF00F5D4)
val NeonViolet = Color(0xFF9B5DE5)
val NeonPink = Color(0xFFFF2A6D)
val NeonAmber = Color(0xFFFEE440)
val TextMuted = Color(0xFF8E9AAF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val blockedPkg = intent.getStringExtra("blocked_pkg")
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = NeonCyan,
                    secondary = NeonViolet,
                    tertiary = NeonPink,
                    background = BgObsidian,
                    surface = CardGlass
                )
            ) {
                KaiSelfOSApp(blockedPkg)
            }
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color = NeonCyan,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(22.dp), ambientColor = glowColor.copy(alpha = 0.35f), spotColor = glowColor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(CardGlassLight.copy(alpha = 0.92f), CardGlass.copy(alpha = 0.96f))
                )
            )
            .border(
                BorderStroke(
                    1.dp,
                    Brush.linearGradient(
                        colors = listOf(glowColor.copy(alpha = 0.55f), NeonViolet.copy(alpha = 0.25f), Color.Transparent)
                    )
                ),
                RoundedCornerShape(22.dp)
            )
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun NeonButton(
    text: String,
    icon: ImageVector? = null,
    colors: List<Color> = listOf(NeonCyan, NeonViolet),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(16.dp), spotColor = colors.first().copy(alpha = 0.5f))
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color(0xFF05070D), modifier = Modifier.size(18.dp))
            }
            Text(text, color = Color(0xFF05070D), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
        }
    }
}

@Composable
fun KaiSelfOSApp(blockedPkg: String?) {
    val context = LocalContext.current
    val prefs = remember { AppPrefs(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var apiKeyInput by remember { mutableStateOf(prefs.apiKey) }
    var strictMode by remember { mutableStateOf(prefs.strictMode) }

    LaunchedEffect(Unit) {
        AlarmScheduler.setupDefaultSchedule(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0B1021), BgObsidian, Color(0xFF090614))
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan)
                            )
                            Text(
                                "KAI // SELF OS",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Black,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonViolet.copy(alpha = 0.25f))
                                    .border(1.dp, NeonViolet.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("v2.0", color = NeonCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            "ANURAG • 46KG BULK • BSC + BCA + KAIVORLO",
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = TextMuted
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardGlassLight)
                            .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .clickable { showSettings = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = "Settings", tint = NeonCyan)
                    }
                }
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .shadow(16.dp, RoundedCornerShape(26.dp), spotColor = NeonViolet.copy(alpha = 0.4f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(CardGlass.copy(alpha = 0.95f))
                        .border(1.dp, Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.4f), NeonViolet.copy(alpha = 0.4f))), RoundedCornerShape(26.dp))
                        .padding(vertical = 8.dp, horizontal = 6.dp)
                ) {
                    val items = listOf(
                        "Today" to Icons.Default.Bolt,
                        "Health" to Icons.Default.FitnessCenter,
                        "Study" to Icons.Default.AutoAwesome,
                        "English" to Icons.Default.GraphicEq,
                        "Audit" to Icons.Default.Whatshot
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items.forEachIndexed { idx, (label, icon) ->
                            val selected = selectedTab == idx
                            val pillBg by animateColorAsState(if (selected) NeonCyan.copy(alpha = 0.18f) else Color.Transparent, label = "")
                            val tint by animateColorAsState(if (selected) NeonCyan else TextMuted, label = "")
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(pillBg)
                                    .clickable { selectedTab = idx }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 14.dp)
            ) {
                if (blockedPkg != null) {
                    GlassCard(glowColor = NeonPink, modifier = Modifier.padding(bottom = 10.dp)) {
                        Text(
                            "LOCKDOWN SHIELD ENGAGED — $blockedPkg BLOCKED",
                            color = NeonPink,
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                        Text("Focus mode chal raha hai bhai. Pehle aaj ka target khatam kar!", color = Color.White, fontSize = 12.sp)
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
    }

    if (showSettings) {
        AlertDialog(
            containerColor = CardGlassLight,
            onDismissRequest = { showSettings = false },
            title = { Text("SYSTEM CONFIG", color = NeonCyan, fontWeight = FontWeight.Black) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("Gemini API Key (AIzaSy...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = strictMode, onCheckedChange = { strictMode = it })
                        Text("No-Mercy Strict Mentor Mode", color = Color.White, fontSize = 13.sp)
                    }
                    NeonButton(
                        text = "Grant App Blocker Access",
                        icon = Icons.Default.Security,
                        colors = listOf(NeonViolet, NeonPink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }
                }
            },
            confirmButton = {
                NeonButton(text = "Save Config") {
                    prefs.apiKey = apiKeyInput
                    prefs.strictMode = strictMode
                    showSettings = false
                    Toast.makeText(context, "KaiSelfOS Config Saved!", Toast.LENGTH_SHORT).show()
                }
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

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DAILY EXECUTION METER", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = NeonCyan, letterSpacing = 1.sp)
                    Text("$completedCount / ${tasks.size} DONE", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                    color = NeonCyan,
                    trackColor = Color(0xFF1E2742)
                )
            }
        }

        item {
            GlassCard(glowColor = NeonPink) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = NeonPink, modifier = Modifier.size(18.dp))
                    Text("STRICT FOCUS LOCKDOWN", fontWeight = FontWeight.Black, color = NeonPink, fontSize = 13.sp, letterSpacing = 1.sp)
                }
                Text("Insta, YouTube, Games hard-block rahenge jab tak timer khatam na ho.", fontSize = 12.sp, color = TextMuted)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = lockMinutes,
                        onValueChange = { lockMinutes = it.filter { c -> c.isDigit() } },
                        label = { Text("Mins") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.width(95.dp)
                    )
                    NeonButton(
                        text = if (isLocked) "SHIELD ACTIVE" else "LOCK PHONE",
                        icon = Icons.Default.Shield,
                        colors = listOf(NeonPink, NeonViolet),
                        modifier = Modifier.weight(1f)
                    ) {
                        val mins = lockMinutes.toLongOrNull() ?: 60L
                        prefs.focusLockEndMillis = System.currentTimeMillis() + mins * 60_000L
                        prefs.focusLockActive = true
                        isLocked = true
                        Toast.makeText(context, "Phone Locked for $mins mins!", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        item {
            Text("MISSION CHECKLIST", fontWeight = FontWeight.Black, color = Color.White, fontSize = 13.sp, letterSpacing = 1.sp)
        }

        items(tasks.size) { index ->
            val (key, label) = tasks[index]
            var checked by remember { mutableStateOf(prefs.isTaskDone(key)) }
            val borderCol = if (checked) NeonCyan.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.08f)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (checked) NeonCyan.copy(alpha = 0.08f) else CardGlass)
                    .border(1.dp, borderCol, RoundedCornerShape(18.dp))
                    .clickable {
                        checked = !checked
                        prefs.setTaskDone(key, checked)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (checked) NeonCyan else Color(0xFF1E2742)),
                    contentAlignment = Alignment.Center
                ) {
                    if (checked) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = BgObsidian, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    label,
                    color = if (checked) TextMuted else Color.White,
                    fontWeight = if (checked) FontWeight.Normal else FontWeight.Medium,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun HealthAndMealsScreen(prefs: AppPrefs) {
    val scope = rememberCoroutineScope()
    var aiOutput by remember { mutableStateOf("Tap any generator below for your 46kg budget meal plan or Friday 5:00 PM grocery list.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            GlassCard(glowColor = NeonCyan) {
                Text("46 KG MASS PROTOCOL • ZERO SUPPLEMENTS", fontWeight = FontWeight.Black, color = NeonCyan, fontSize = 13.sp)
                Text("• Fuel: Chicken + Veg + Eggs (Kanpur Student Budget)", fontSize = 12.sp, color = Color.White)
                Text("• Arena: Daily 6:00 PM Gym + Home Bodyweight", fontSize = 12.sp, color = Color.White)
                Text("• Auto Alarm: Every Friday 5:00 PM Weekly Ration", fontSize = 12.sp, color = NeonAmber)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NeonButton(text = "Weekly Meal Plan", icon = Icons.Default.Restaurant, modifier = Modifier.weight(1f)) {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(
                            prefs.apiKey,
                            "Create a 7-day student budget weight-gain meal plan for a 19-year-old boy in Kanpur weighing 46kg (height 5'4). No supplements. Include Veg + Eggs + Chicken with exact time-to-time daily meals and 6:00 PM workout routine for a student living alone in a flat."
                        )
                        loading = false
                    }
                }
                NeonButton(
                    text = "Friday 5PM List",
                    icon = Icons.Default.ShoppingCart,
                    colors = listOf(NeonAmber, NeonPink),
                    modifier = Modifier.weight(1f)
                ) {
                    loading = true
                    scope.launch {
                        aiOutput = GeminiClient.generate(
                            prefs.apiKey,
                            "Generate a complete Friday 5:00 PM weekly grocery shopping list with approximate Kanpur local market prices in INR (under ₹1000/week) for a 46kg weight-gain student diet (Eggs, Chicken, Dal, Rice, Oats, Soya chunks, Banana, Peanuts, Seasonal Veggies, Spices). No supplements."
                        )
                        loading = false
                    }
                }
            }
        }
        item {
            GlassCard(glowColor = NeonViolet) {
                Text(if (loading) "Synthesizing nutrition protocol..." else aiOutput, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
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
    var notes by remember { mutableStateOf("Select Plan A (BSc), Plan B (BCA), or Competitive, enter any topic, and generate zero-to-professor notes.") }
    var loading by remember { mutableStateOf(false) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Plan A: BSc (CBZ)", "Plan B: BCA (0-to-Pro)", "Competitive").forEach { item ->
                    val active = track == item
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) NeonCyan.copy(alpha = 0.2f) else CardGlass)
                            .border(1.dp, if (active) NeonCyan else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                            .clickable { track = item }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(item, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (active) NeonCyan else TextMuted)
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Enter Topic (e.g. Flowering Plants / CPU / Ratio)") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NeonButton(text = "Professor Notes", icon = Icons.Default.AutoAwesome, modifier = Modifier.weight(1f)) {
                    if (topic.isBlank()) return@NeonButton
                    loading = true
                    scope.launch {
                        notes = GeminiClient.generate(
                            prefs.apiKey,
                            "Track: $track. Topic: $topic. Teach from absolute ZERO level like a master professor in simple Hinglish. Include: 1) Core concept from scratch, 2) Key exam/practical points, 3) Best YouTube search queries."
                        )
                        loading = false
                    }
                }
                NeonButton(
                    text = "YouTube Research",
                    icon = Icons.Default.PlayArrow,
                    colors = listOf(NeonPink, NeonViolet),
                    modifier = Modifier.weight(1f)
                ) {
                    val q = Uri.encode("$track $topic full lecture")
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=$q")))
                }
            }
        }
        item {
            GlassCard(glowColor = NeonCyan) {
                Text(if (loading) "Researching & compiling professor notes..." else notes, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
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

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NeonButton(text = "5 Words + Speak", icon = Icons.Default.RecordVoiceOver, modifier = Modifier.weight(1f)) {
                    loading = true
                    scope.launch {
                        output = GeminiClient.generate(
                            prefs.apiKey,
                            "Give today's 5 easy-to-intermediate daily-use English words with Hindi meaning, pronunciation tip, and 1 real spoken sentence each. Plus 1 short spoken English topic for Anurag to write/speak 5 sentences on."
                        )
                        loading = false
                    }
                }
                NeonButton(
                    text = "Daily 10-Q Test",
                    icon = Icons.Default.Quiz,
                    colors = listOf(NeonViolet, NeonCyan),
                    modifier = Modifier.weight(1f)
                ) {
                    loading = true
                    scope.launch {
                        output = GeminiClient.generate(
                            prefs.apiKey,
                            "Create a 10-question Daily Mixed Test for Anurag: 3 questions from BSc 3rd Sem Botany/Zoology/Chemistry, 3 from BCA Computer Fundamentals, 2 from Reasoning/Maths, and 2 from English Grammar. List questions first, then answer key at the bottom."
                        )
                        loading = false
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = userAttempt,
                onValueChange = { userAttempt = it },
                label = { Text("Write your English sentences or Test answers here") },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            NeonButton(
                text = "AI Score & Weakness Analysis",
                icon = Icons.Default.Analytics,
                colors = listOf(NeonAmber, NeonCyan),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (userAttempt.isBlank()) return@NeonButton
                loading = true
                scope.launch {
                    output = GeminiClient.generate(
                        prefs.apiKey,
                        "Analyze Anurag's submission strictly and helpfully. Correct grammar/mistakes, give score out of 10, and show weak areas to improve:\\n\\n$userAttempt"
                    )
                    loading = false
                }
            }
        }
        item {
            GlassCard(glowColor = NeonViolet) {
                Text(if (loading) "Analyzing submission..." else output, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}

@Composable
fun CareerAuditScreen(prefs: AppPrefs) {
    val scope = rememberCoroutineScope()
    var auditResult by remember { mutableStateOf("Raat ko 'RUN STRICT CAREER AUDIT' dabao — jo miss kiya hoga us par bina reham reality check milega.") }
    var loading by remember { mutableStateOf(false) }

    val keys = listOf("bsc" to "BSc", "bca" to "BCA", "general" to "Competitive/English", "kaivorlo" to "Kaivorlo Gaming", "gym" to "6PM Gym", "calls" to "Maa/Friends Call", "test" to "Daily Test")

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            NeonButton(
                text = "RUN STRICT CAREER AUDIT",
                icon = Icons.Default.Whatshot,
                colors = listOf(NeonPink, Color(0xFFFF6B00)),
                modifier = Modifier.fillMaxWidth()
            ) {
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
                        "$tone\\nAnurag's Today Report:\\nCompleted: $done\\nMissed: $missed\\nGive a sharp career & discipline verdict and tomorrow's non-negotiable action plan."
                    )
                    loading = false
                }
            }
        }
        item {
            GlassCard(glowColor = NeonPink) {
                Text(if (loading) "Auditing today's execution..." else auditResult, color = Color.White, fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}
"""

with open("app/src/main/java/com/anurag/kaiselfos/ai/GeminiClient.kt", "w", encoding="utf-8") as f:
    f.write(gemini_code.lstrip("\n"))

with open("app/src/main/java/com/anurag/kaiselfos/MainActivity.kt", "w", encoding="utf-8") as f:
    f.write(main_code.lstrip("\n"))

print("KaiSelfOS v2.0 Cyber-Aesthetic UI + Gemini 3.5 Flash Lite READY!")
