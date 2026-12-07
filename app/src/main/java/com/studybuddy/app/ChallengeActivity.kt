package com.studybuddy.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** কোটা শেষ হলে সোশ্যাল অ্যাপের বদলে এটা আসে। সঠিক উত্তরে আনলক। */
class ChallengeActivity : ComponentActivity() {

    companion object {
        @Volatile
        var visible = false
    }

    private var label by mutableStateOf("এই অ্যাপ")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        label = labelOf(intent)
        Fx.play(applicationContext, R.raw.what_bottom_text)
        setContent {
            StudyBuddyTheme {
                QuotaChallenge(
                    app = label,
                    onSolved = {
                        Quota.grant(applicationContext)
                        Toast.makeText(
                            applicationContext,
                            Tone.unlock(applicationContext, Quota.allowanceMin(applicationContext)),
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    },
                    onExit = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        label = labelOf(intent)
    }

    override fun onResume() {
        super.onResume()
        visible = true
    }

    override fun onPause() {
        visible = false
        super.onPause()
    }

    private fun labelOf(i: Intent): String {
        val pkg = i.getStringExtra("pkg") ?: return "এই অ্যাপ"
        return try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            "এই অ্যাপ"
        }
    }
}
