package com.anurag.kaiselfos.alarm
import android.app.*
import android.content.*
import android.os.*
import androidx.core.app.NotificationCompat
import com.anurag.kaiselfos.MainActivity

class KaiGuardianService : Service() {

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
    override fun onStartCommand(i: Intent?, fl: Int, id: Int): Int { AlarmScheduler.setupDefaultSchedule(this); initAlwaysOnJarvis()
        return START_STICKY }
    override fun onBind(i: Intent?): IBinder? = null
}