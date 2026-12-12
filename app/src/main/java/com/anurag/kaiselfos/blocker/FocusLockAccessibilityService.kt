package com.anurag.kaiselfos.blocker

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.anurag.kaiselfos.MainActivity
import com.anurag.kaiselfos.data.AppPrefs

class FocusLockAccessibilityService : AccessibilityService() {
    private val blockedPackages = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.snapchat.android",
        "com.facebook.katana",
        "com.twitter.android",
        "com.dts.freefiremax"
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        val prefs = AppPrefs(this)
        if (!prefs.focusLockActive) return

        if (System.currentTimeMillis() > prefs.focusLockEndMillis) {
            prefs.focusLockActive = false
            return
        }

        if (pkg in blockedPackages) {
            val lockIntent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                putExtra("blocked_pkg", pkg)
            }
            startActivity(lockIntent)
        }
    }

    override fun onInterrupt() {}
}
