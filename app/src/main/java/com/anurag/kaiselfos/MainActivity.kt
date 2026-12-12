package com.anurag.kaiselfos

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
