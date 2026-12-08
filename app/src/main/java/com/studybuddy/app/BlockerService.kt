package com.studybuddy.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent

/**
 * নিয়ন্ত্রিত অ্যাপের ব্যবহার গোনে।
 * - ফোকাস সময়ে: নির্বাচিত অ্যাপ সরাসরি বন্ধ (আগের মতো)।
 * - অন্য সময়: দৈনিক কোটা; শেষ হলে চ্যালেঞ্জ প্রশ্ন। সঠিক উত্তরে আনলক।
 * ব্যবহার মাপা হয় প্রতি ১০ সেকেন্ডে, শুধু যখন নিয়ন্ত্রিত অ্যাপ সামনে এবং স্ক্রিন চালু।
 */
class BlockerService : AccessibilityService() {

    companion object {
        const val TICK_MS = 10_000L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var current: String? = null
    private var lastShown = 0L

    private val ticker = object : Runnable {
        override fun run() {
            try {
                onTick()
            } catch (_: Exception) {
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.removeCallbacks(ticker)
        handler.post(ticker)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        current = pkg
        if (!Store.blocked(this).contains(pkg)) return

        if (Store.focusActive(this)) {
            blockFocus(pkg)
        } else if (Quota.exhausted(this)) {
            gate(pkg)
        }
    }

    private fun onTick() {
        val pkg = current ?: return
        if (!Store.blocked(this).contains(pkg)) return
        if (Store.focusActive(this)) return
        if (ChallengeActivity.visible) return
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isInteractive) return

        if (Quota.exhausted(this)) {
            gate(pkg)
            return
        }
        Quota.addUsage(this, TICK_MS)
        if (Quota.exhausted(this)) gate(pkg)
    }

    private fun blockFocus(pkg: String) {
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

    private fun gate(pkg: String) {
        // পপ-আপ অ্যাপের সামনে ভেসে ওঠে; HOME চাপা হয় না, তাই অ্যাপ ছাড়তে হয় না
        if (ChallengeActivity.visible) return
        val now = System.currentTimeMillis()
        if (now - lastShown < 3000) return
        lastShown = now
        Store.incBlocks(this)
        try {
            startActivity(
                Intent(this, ChallengeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("pkg", pkg)
            )
        } catch (_: Exception) {
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
