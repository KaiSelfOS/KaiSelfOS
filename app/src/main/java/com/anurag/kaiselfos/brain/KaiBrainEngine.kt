package com.anurag.kaiselfos.brain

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
        "IGNOU BCA (BCS-011): Computer Generations, Block Diagram of CPU, Memory Hierarchy & OS Basics",
        "Competitive Reasoning & Maths: Number Series, Percentage Shortcuts & Syllogism",
        "Spoken English & Vocabulary: 5 High-Frequency Words + Real Conversation Practice"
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
        val timeContext = when {
            hour < 12 -> "Morning high-focus session"
            hour < 17 -> "Afternoon revision session"
            hour < 21 -> "Evening power session"
            else -> "Night exam-ready rapid session"
        }

        val prompt = if (!customCommand.isNullOrBlank()) {
            "You are KAI, Anurag's autonomous personal AI mentor and live teacher in Kanpur (BSc 3rd sem CBZ at DAV College, BCA 2nd sem IGNOU, 46kg weight gain, YouTuber Kaivorlo Gaming). Anurag said: $customCommand. Respond directly, take charge immediately, teach clearly in natural spoken Hinglish from zero level with exam-ready points and 1 quick recall question at the end. Keep under 160 words, NO markdown stars or hashtags so Text-to-Speech reads it smoothly."
        } else {
            "You are KAI, Anurag's autonomous AI personal tutor. Current time context: $timeContext. Automatically start teaching Lesson $lessonNum: $topic. Start energetically in Hinglish, explain the core concept from absolute zero, give 3 high-scoring exam points he can write in his paper, and end with 1 short oral question for Anurag to answer out loud. Keep under 170 words, NO markdown symbols so voice output sounds completely natural."
        }
        return GeminiClient.generate(prefs.apiKey, prompt)
    }
}
