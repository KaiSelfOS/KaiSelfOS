path = "app/src/main/java/com/anurag/kaiselfos/brain/KaiBrainEngine.kt"
with open(path, "r", encoding="utf-8") as f:
    code = f.read()

offline_fallback = '''        val res = GeminiClient.generate(prefs.apiKey, prompt)
        return if (res.startsWith("Error") || res.contains("Unable to resolve host") || res.contains("timeout", ignoreCase = true)) {
            "Arre bhai abhi net thoda down hai, par main offline mode mein bhi ready hoon! Aaj ka focus topic hai $topic. Ek kaam kar, 25 minute ka timer laga aur Bentham Hooker classification ke 3 main points revise kar le, baaki video pipeline offline queue mein chal rahi hai."
        } else res'''

if "offline mode mein bhi ready hoon" not in code:
    code = code.replace("return GeminiClient.generate(prefs.apiKey, prompt)", offline_fallback)

with open(path, "w", encoding="utf-8") as f:
    f.write(code)
print("OFFLINE FALLBACK ADDED TO KAISELFOS!")
