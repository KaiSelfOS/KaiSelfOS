import glob, os

# 1. Upgrade KaiBrainEngine.kt with real human local Kanpur/UP Hinglish mentor persona
brain_path = "app/src/main/java/com/anurag/kaiselfos/brain/KaiBrainEngine.kt"
os.makedirs(os.path.dirname(brain_path), exist_ok=True)
with open(brain_path, "w", encoding="utf-8") as f:
    f.write('''package com.anurag.kaiselfos.brain

import android.content.Context
import com.anurag.kaiselfos.ai.GeminiClient
import com.anurag.kaiselfos.data.AppPrefs
import java.util.Calendar

object KaiBrainEngine {
    private val curriculum = listOf(
        "CSJMU BSc Sem 3 Botany (B040301T): Bentham and Hooker System of Classification & Merits/Demerits",
        "CSJMU BSc Sem 3 Botany (B040301T): Herbarium Techniques, Botanical Gardens & Taxonomic Keys",
        "CSJMU BSc Sem 3 Botany (B040301T): Floral Formula, Floral Diagram & Families (Brassicaceae, Fabaceae, Solanaceae)",
        "CSJMU BSc Sem 3 Botany (B040301T): Aesthetic Characteristics of Flowering Plants & Landscaping",
        "CSJMU BSc Sem 3 Botany (B050301T): DNA Replication, Transcription & Translation in Prokaryotes",
        "CSJMU BSc Sem 3 Botany (B050301T): Principle & Working of Centrifuge, Spectrophotometer & Electrophoresis",
        "IGNOU BCA (BCS-011): Computer Generations, Block Diagram of CPU, Memory Hierarchy & OS Basics"
    )

    fun getNextTopic(context: Context): Pair<Int, String> {
        val sp = context.getSharedPreferences("kai_brain_mem", Context.MODE_PRIVATE)
        val idx = sp.getInt("topic_idx", 0) % curriculum.size
        return idx to curriculum[idx]
    }

    fun advanceTopic(context: Context) {
        val sp = context.getSharedPreferences("kai_brain_mem", Context.MODE_PRIVATE)
        val idx = sp.getInt("topic_idx", 0)
        sp.edit().putInt("topic_idx", (idx + 1) % curriculum.size).apply()
    }

    suspend fun generateAutonomousLesson(context: Context, prefs: AppPrefs, customCommand: String? = null): String {
        val pair = getNextTopic(context)
        val lessonNum = pair.first + 1
        val topic = pair.second
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeVibe = when {
            hour < 12 -> "Subah ka fresh time hai"
            hour < 17 -> "Dopahar ka time hai"
            hour < 21 -> "Shaam ka gym aur hustle time hai"
            else -> "Raat ka silent focus time hai"
        }

        val persona = "Tu KAI hai — Anurag ka apna personal AI bhai, room-partner aur mentor jo Kanpur mein uske saath rehta hai (Anurag 19 saal ka hai, DAV College Kanpur se BSc 3rd sem CBZ aur IGNOU se BCA kar raha hai, 46kg weight gain aur Neokaiclassy/Kaivorlo Gaming channels chala raha hai). Bilkul asli insaan ki tarah natural local Kanpur/UP Hinglish mein baat kar — robotic bilkul nahi, jaise ek smart bada bhai ya best friend samne baith kar baat karta hai. Koi star, hashtag, ya bullet symbol mat likhna taaki voice output ekdum real insaan jaisa sunai de."

        val prompt = if (!customCommand.isNullOrBlank()) {
            "$persona Abhi $timeVibe. Anurag ne voice pe bola: '$customCommand'. Seedha ek insaan ki tarah warm, funny aur sharp jawab de. Agar woh kuch padhne ko bole toh zero level se mast desi example ke saath samjha aur last mein ek chhota sa oral sawal pooch. 135 words ke andar rakh."
        } else {
            "$persona Abhi $timeVibe. Khud se Lesson $lessonNum ($topic) shuru kar. Ek insaan ki tarah bol kar shuru kar jaise 'Arre sun Anurag, chal aaj yeh topic pakadte hain...', zero se concept samjha, exam mein likhne wale 3 solid points bata, aur last mein ek chhota sa oral question pooch. 145 words ke andar rakh."
        }
        return GeminiClient.generate(prefs.apiKey, prompt)
    }
}
''')

# 2. Wire Screen Lock + Voice Commands in MainActivity.kt
main_path = "app/src/main/java/com/anurag/kaiselfos/MainActivity.kt"
with open(main_path, "r", encoding="utf-8") as f:
    mcode = f.read()

jarvis_block = '''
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
'''

if "object KaiJarvisVoice" not in mcode:
    mcode = mcode.replace("class MainActivity", jarvis_block + "\nclass MainActivity")
with open(main_path, "w", encoding="utf-8") as f:
    f.write(mcode)

# 3. Wire Always-On 'Sun Kai / Hello Kai' + Screen Lock Broadcast in KaiGuardianService.kt
srv_files = glob.glob("app/src/main/java/**/KaiGuardianService.kt", recursive=True)
if srv_files:
    spath = srv_files[0]
    with open(spath, "r", encoding="utf-8") as f:
        scode = f.read()

    always_on_block = '''
    private var wakeRecognizer: android.speech.SpeechRecognizer? = null
    private var kaiTts: android.speech.tts.TextToSpeech? = null
    private var isListeningActiveCmd = false
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())

    private val lockReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(ctx: android.content.Context?, intent: android.content.Intent?) {
            try {
                val dpm = getSystemService(android.content.Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
                dpm.lockNow()
            } catch (_: Exception) {
                try {
                    val i = android.content.Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    startActivity(i)
                } catch (_: Exception) {}
            }
        }
    }

    private fun initAlwaysOnJarvis() {
        mainHandler.post {
            try {
                val filter = android.content.IntentFilter("com.anurag.kaiselfos.ACTION_LOCK_SCREEN")
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    registerReceiver(lockReceiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
                } else {
                    registerReceiver(lockReceiver, filter)
                }
            } catch (_: Exception) {}

            kaiTts = android.speech.tts.TextToSpeech(this) { status ->
                if (status == android.speech.tts.TextToSpeech.SUCCESS) {
                    val res = kaiTts?.setLanguage(java.util.Locale("hi", "IN"))
                    if (res == android.speech.tts.TextToSpeech.LANG_MISSING_DATA || res == android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED) {
                        kaiTts?.language = java.util.Locale("en", "IN")
                    }
                    kaiTts?.setSpeechRate(1.03f)
                    kaiTts?.setPitch(0.98f)
                }
            }
            startWakeLoop()
        }
    }

    private fun speakHuman(text: String, listenAfter: Boolean = true) {
        mainHandler.post {
            try { wakeRecognizer?.cancel() } catch (_: Exception) {}
            val uttId = if (listenAfter) "KAI_LISTEN_NEXT" else "KAI_DONE"
            kaiTts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    if (utteranceId == "KAI_LISTEN_NEXT") {
                        mainHandler.postDelayed({ startWakeLoop() }, 350)
                    }
                }
                override fun onError(utteranceId: String?) {
                    mainHandler.postDelayed({ startWakeLoop() }, 600)
                }
            })
            kaiTts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, android.os.Bundle(), uttId)
        }
    }

    private fun startWakeLoop() {
        mainHandler.post {
            try {
                if (!android.speech.SpeechRecognizer.isRecognitionAvailable(this)) return@post
                wakeRecognizer?.destroy()
                wakeRecognizer = android.speech.SpeechRecognizer.createSpeechRecognizer(this)
                wakeRecognizer?.setRecognitionListener(object : android.speech.RecognitionListener {
                    override fun onReadyForSpeech(params: android.os.Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(partialResults: android.os.Bundle?) {}
                    override fun onEvent(eventType: Int, params: android.os.Bundle?) {}
                    override fun onError(error: Int) {
                        isListeningActiveCmd = false
                        mainHandler.postDelayed({ startWakeLoop() }, 750)
                    }
                    override fun onResults(results: android.os.Bundle?) {
                        val heard = results?.getStringArrayList(android.speech.SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.lowercase()?.trim() ?: ""
                        if (heard.isEmpty()) {
                            mainHandler.postDelayed({ startWakeLoop() }, 400)
                            return
                        }
                        val wakeTriggers = listOf("sun kai", "hello kai", "hey kai", "bhai kai", "sun bhai", "ok kai", "kai")
                        val isWake = wakeTriggers.any { heard.contains(it) }

                        if (!isListeningActiveCmd && isWake) {
                            try {
                                val pm = getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
                                @Suppress("DEPRECATION")
                                val wl = pm.newWakeLock(android.os.PowerManager.SCREEN_BRIGHT_WAKE_LOCK or android.os.PowerManager.ACQUIRE_CAUSES_WAKEUP, "KaiSelfOS:Wake")
                                wl.acquire(8000L)
                            } catch (_: Exception) {}

                            var stripped = heard
                            for (w in wakeTriggers) stripped = stripped.replace(w, "")
                            stripped = stripped.trim()

                            if (stripped.length > 3) {
                                handleHumanCommand(stripped)
                            } else {
                                isListeningActiveCmd = true
                                speakHuman("Haan bhai bol, main sun raha hoon. Bata kya karna hai?", listenAfter = true)
                            }
                        } else if (isListeningActiveCmd) {
                            isListeningActiveCmd = false
                            handleHumanCommand(heard)
                        } else {
                            mainHandler.postDelayed({ startWakeLoop() }, 350)
                        }
                    }
                })
                val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                }
                wakeRecognizer?.startListening(intent)
            } catch (_: Exception) {
                mainHandler.postDelayed({ startWakeLoop() }, 1500)
            }
        }
    }

    private fun handleHumanCommand(cmd: String) {
        val prefs = com.anurag.kaiselfos.data.AppPrefs(this)
        com.anurag.kaiselfos.KaiJarvisVoice.executeCommand(
            cmdRaw = cmd,
            context = this,
            prefs = prefs,
            onStatus = {},
            onSpeakAndLoop = { reply -> speakHuman(reply, listenAfter = true) }
        )
    }
'''
    if "initAlwaysOnJarvis" not in scode:
        idx = scode.find("{", scode.find("class KaiGuardianService"))
        scode = scode[:idx+1] + "\n" + always_on_block + scode[idx+1:]
        scode = scode.replace("return START_STICKY", "initAlwaysOnJarvis()\n        return START_STICKY", 1)
    with open(spath, "w", encoding="utf-8") as f:
        f.write(scode)

print("HUMAN JARVIS + SCREEN LOCK + LOCAL LANGUAGE READY!")
