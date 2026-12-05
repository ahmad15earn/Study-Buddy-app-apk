package com.studybuddy.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/** Watches which app comes to the foreground; during focus time, selected apps are closed. */
class BlockerService : AccessibilityService() {
    private var lastShown = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (!Store.focusActive(this)) return
        if (!Store.blocked(this).contains(pkg)) return

        performGlobalAction(GLOBAL_ACTION_HOME)
        val now = System.currentTimeMillis()
        if (now - lastShown > 700) {
            lastShown = now
            Store.incBlocks(this)
            try {
                startActivity(
                    Intent(this, BlockActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                        .putExtra("pkg", pkg)
                )
            } catch (_: Exception) {
            }
        }
    }

    override fun onInterrupt() {}
}
