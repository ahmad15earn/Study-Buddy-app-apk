package com.studybuddy.app

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * মাসকটের ভাষা: তুমি (সাধারণ), আপনি (সম্মানজনক), তুই (মজার-রাগী)।
 * "তুমি" মোডে বেশি দুষ্টুমি করলে (৩+ অ্যালার্ট বা ৪+ ব্লক আজ) মাসকট রেগে "তুই" বলে।
 */
object Tone {
    const val TUMI = 0
    const val APNI = 1
    const val TUI = 2

    private fun p(c: Context) = c.getSharedPreferences("tone", Context.MODE_PRIVATE)

    fun mode(c: Context): Int = p(c).getInt("mode", TUMI)
    fun setMode(c: Context, v: Int) {
        p(c).edit().putInt("mode", v).apply()
    }

    fun fxOn(c: Context): Boolean = p(c).getBoolean("fx", true)
    fun setFx(c: Context, v: Boolean) {
        p(c).edit().putBoolean("fx", v).apply()
    }

    /** শান্ত মুহূর্তের ধরন: 0 তুমি, 1 আপনি, 2 তুই */
    fun friendly(c: Context): Int = when (mode(c)) {
        APNI -> 1
        TUI -> 2
        else -> 0
    }

    fun angry(c: Context): Boolean = when (mode(c)) {
        TUI -> true
        APNI -> false
        else -> Store.todayAlerts(c) >= 3 || Store.todayBlocks(c) >= 4
    }

    private fun lv(c: Context): Int = if (angry(c)) 2 else friendly(c)

    fun quotaTitle(c: Context, app: String): String = when (lv(c)) {
        1 -> "$app-এর নির্ধারিত সময় শেষ"
        2 -> "$app-এর সময় শেষ রে!"
        else -> "$app-এর সময় শেষ!"
    }

    fun quotaIntro(c: Context, mins: Int): String = when (lv(c)) {
        1 -> "একটি প্রশ্নের সঠিক উত্তর দিলে আরও $mins মিনিট পাবেন।"
        2 -> "উত্তর দে, তারপর আরও $mins মিনিট পাবি। এবার কিন্তু ফাঁকি নয়!"
        else -> "একটা প্রশ্নের সঠিক উত্তর দাও, আরও $mins মিনিট পাবে।"
    }

    fun right(c: Context): String = when (lv(c)) {
        1 -> "সঠিক! চমৎকার 🎉"
        2 -> "ঠিক বলেছিস! 🎉"
        else -> "সঠিক উত্তর! 🎉"
    }

    fun wrong(c: Context): String = when (lv(c)) {
        1 -> "মেলেনি। আবার ভেবে দেখুন।"
        2 -> "হয়নি রে! আবার ভাব।"
        else -> "মিলছে না। আবার ভেবে দেখো।"
    }

    fun unlock(c: Context, mins: Int): String = when (lv(c)) {
        1 -> "আনলক হয়েছে। আপনি আরও $mins মিনিট পাবেন।"
        2 -> "যা, $mins মিনিট দিলাম। সময়মতো ফিরিস!"
        else -> "আনলক হয়েছে! আরও $mins মিনিট।"
    }

    fun streak(c: Context, n: Int): String {
        val level = lv(c)
        return when {
            n >= 10 -> when (level) {
                1 -> "অসাধারণ ধারাবাহিকতা! 🔥"
                2 -> "তুই তো আগুন রে! 🔥"
                else -> "তুমি তো আগুন! 🔥"
            }
            n >= 5 -> when (level) {
                1 -> "চমৎকার চলছে! 🔥"
                2 -> "চালিয়ে যা, থামিস না! 🔥"
                else -> "দারুণ ধারা! 🔥"
            }
            n >= 3 -> when (level) {
                1 -> "পরপর তিনটি সঠিক! 💪"
                2 -> "পরপর তিনটা! ভালোই তো পারিস 💪"
                else -> "পরপর তিনটা! 💪"
            }
            else -> ""
        }
    }
}

/** ছোট মজার সাউন্ড ইফেক্ট (res/raw)। সেটিংসে বন্ধ করা যায়। */
object Fx {
    fun play(c: Context, res: Int) {
        if (!Tone.fxOn(c)) return
        try {
            val mp = MediaPlayer.create(c, res) ?: return
            mp.setOnCompletionListener { it.release() }
            mp.start()
        } catch (_: Exception) {
        }
    }
}

/** অ্যালার্ট সাউন্ড হিসেবে বাছা যায়: (res/raw নাম, দেখানো নাম) */
val BuiltinSounds: List<Pair<String, String>> = listOf(
    "metal_gear_alert" to "মেটাল গিয়ার অ্যালার্ট 🚨",
    "shocked" to "শকড! 😱",
    "punch" to "পাঞ্চ 👊",
    "emotional_damage" to "ইমোশনাল ড্যামেজ 💔",
    "among_us_role_reveal" to "অ্যামং আস 🚀"
)

@Composable
fun ToneCard() {
    val ctx = LocalContext.current
    var mode by remember { mutableStateOf(Tone.mode(ctx)) }
    var fx by remember { mutableStateOf(Tone.fxOn(ctx)) }

    SbCard {
        Text("মাসকটের ভাষা", style = T.title)
        Text(
            "তুমি: সাধারণত আদর করে বলে, বেশি দুষ্টুমি করলে রেগে \"তুই\" বলে। আপনি: সবসময় সম্মান করে। তুই: সবসময় মজার-রাগী।",
            style = T.sub
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("তুমি" to Tone.TUMI, "আপনি" to Tone.APNI, "তুই" to Tone.TUI).forEach { (label, m) ->
                Pill(label, modifier = Modifier.weight(1f), filled = mode == m) {
                    mode = m
                    Tone.setMode(ctx, m)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ফানি সাউন্ড ইফেক্ট", style = T.body)
                Text("সঠিক/ভুল উত্তর, ব্লক, সেশন শুরু ও শেষে মজার সাউন্ড", style = T.sub)
            }
            SbSwitch(fx) {
                fx = it
                Tone.setFx(ctx, it)
                if (it) Fx.play(ctx, R.raw.ding)
            }
        }
    }
}
