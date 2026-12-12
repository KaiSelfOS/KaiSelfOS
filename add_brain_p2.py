with open("app/src/main/java/com/anurag/kaiselfos/MainActivity.kt", "r", encoding="utf-8") as f:
    code = f.read()

if "KaiBrainEngine" not in code:
    code = code.replace(
        "import com.anurag.kaiselfos.ai.GeminiClient",
        "import com.anurag.kaiselfos.ai.GeminiClient\nimport com.anurag.kaiselfos.brain.KaiBrainEngine"
    )

start_marker = "@Composable\nfun KaiVoiceAssistantScreen"
end_marker = "@Composable\nfun TodayAndLockScreen"

s_idx = code.find(start_marker)
e_idx = code.find(end_marker)

new_brain_screen = '''@Composable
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
                runAutoBrain(customCommand = if (isNext) null else heard, moveNext = isNext)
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
                        icon = Icons.Default.Psychology,
                        colors = listOf(NeonCyan, NeonViolet),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        runAutoBrain(customCommand = null, moveNext = false)
                    }
                    NeonButton(
                        text = "AGLA TOPIC ->",
                        icon = Icons.Default.SkipNext,
                        colors = listOf(NeonAmber, NeonPink),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        runAutoBrain(customCommand = null, moveNext = true)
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

'''

if s_idx != -1 and e_idx != -1:
    with open("app/src/main/java/com/anurag/kaiselfos/MainActivity.kt", "w", encoding="utf-8") as f:
        f.write(code[:s_idx] + new_brain_screen + code[e_idx:])
    print("BRAIN ENGINE PART 2 WIRED SUCCESSFULLY!")
else:
    print("Markers not found!")
