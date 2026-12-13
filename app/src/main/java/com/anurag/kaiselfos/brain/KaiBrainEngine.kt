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
                val res = GeminiClient.generate(prefs.apiKey, prompt)
        return if (res.startsWith("Error") || res.contains("Unable to resolve host") || res.contains("timeout", ignoreCase = true)) {
            "Arre bhai abhi net thoda down hai, par main offline mode mein bhi ready hoon! Aaj ka focus topic hai $topic. Ek kaam kar, 25 minute ka timer laga aur Bentham Hooker classification ke 3 main points revise kar le, baaki video pipeline offline queue mein chal rahi hai."
        } else res
    }
}
