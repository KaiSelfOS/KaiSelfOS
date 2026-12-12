package com.anurag.kaiselfos.data

import android.content.Context

class AppPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("kaiselfos_prefs", Context.MODE_PRIVATE)

    var apiKey: String
        get() = prefs.getString("gemini_api_key", "") ?: ""
        set(value) = prefs.edit().putString("gemini_api_key", value.trim()).apply()

    var focusLockActive: Boolean
        get() = prefs.getBoolean("focus_lock_active", false)
        set(value) = prefs.edit().putBoolean("focus_lock_active", value).apply()

    var focusLockEndMillis: Long
        get() = prefs.getLong("focus_lock_end", 0L)
        set(value) = prefs.edit().putLong("focus_lock_end", value).apply()

    var strictMode: Boolean
        get() = prefs.getBoolean("strict_mode", true)
        set(value) = prefs.edit().putBoolean("strict_mode", value).apply()

    fun isTaskDone(key: String): Boolean = prefs.getBoolean("task_$key", false)
    fun setTaskDone(key: String, done: Boolean) = prefs.edit().putBoolean("task_$key", done).apply()

    var streakDays: Int
        get() = prefs.getInt("streak_days", 1)
        set(value) = prefs.edit().putInt("streak_days", value).apply()
}
