package com.example.frein

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class BlockerService : AccessibilityService() {
    private var lastExternalPackage: String? = null
    private var lastActionKey: String? = null
    private val handler = Handler(Looper.getMainLooper())

    private val monitor = object : Runnable {
        override fun run() {
            checkCurrentApp()
            handler.postDelayed(this, 500L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(monitor)
        handler.post(monitor)
    }

    override fun onAccessibilityEvent(e: AccessibilityEvent) {
        if (e.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = e.packageName?.toString() ?: return
        if (pkg != packageName) {
            lastExternalPackage = pkg
            checkCurrentApp()
        }
    }

    private fun checkCurrentApp() {
        val now = System.currentTimeMillis()
        val active = Prefs.rules(this).mapNotNull { rule ->
            val start = rule.activeStartMillis() ?: return@mapNotNull null
            Triple(rule, start, Prefs.warningDeadline(this, rule, start))
        }

        val pkg = lastExternalPackage
        if (pkg == null) {
            lastActionKey = null
            return
        }
        if (Prefs.isSnoozed(this, pkg)) {
            lastActionKey = null
            return
        }

        val match = active.firstOrNull { pkg in it.first.apps }
        if (match == null) {
            lastActionKey = null
            return
        }

        val (rule, start, deadline) = match
        val key = "${rule.id}_$start"
        if (now < deadline) {
            if (lastActionKey == "$key:warning" || lastActionKey == "$key:blocked") return
            lastActionKey = "$key:warning"
            val label = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (_: Exception) { pkg }
            startActivity(
                Intent(this, WarningActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("message", "$label sera bloqué dans ${Prefs.formatDuration(deadline - now)}.")
                    .putExtra("remaining", deadline - now)
            )
        } else {
            if (lastActionKey == "$key:blocked") return
            lastActionKey = "$key:blocked"
            startActivity(
                Intent(this, BlockActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("pkg", pkg)
                    .putExtra("start", rule.start)
                    .putExtra("end", rule.end)
            )
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(monitor)
        super.onDestroy()
    }
}
