package com.studybuddy.app

import android.content.Context

/**
 * মাসকটের ভাষা: সাধারণত "তুমি"; আজ বেশি দুষ্টুমি করলে (৩+ অ্যালার্ট বা ৪+ ব্লক) রেগে "তুই"।
 * ব্যবহারকারী এটা বদলাতে পারে না। ইংরেজিতে একই ভাব।
 */
object Tone {
    fun angry(c: Context): Boolean = Store.todayAlerts(c) >= 3 || Store.todayBlocks(c) >= 4

    fun fxOn(c: Context): Boolean = true

    fun quotaTitle(c: Context, app: String): String =
        if (angry(c)) L("$app-এর সময় শেষ রে!", "$app time's up, again!")
        else L("$app-এর সময় শেষ!", "$app time's up!")

    fun quotaIntro(c: Context, mins: Int): String =
        if (angry(c)) L(
            "উত্তর দে, তারপর আরও $mins মিনিট পাবি। এবার কিন্তু ফাঁকি নয়!",
            "Answer first, then you get $mins more minutes. No cheating this time!"
        ) else L(
            "একটা প্রশ্নের সঠিক উত্তর দাও, আরও $mins মিনিট পাবে।",
            "Answer one question correctly to get $mins more minutes."
        )

    fun right(c: Context): String =
        if (angry(c)) L("ঠিক বলেছিস! 🎉", "Well done, finally! 🎉") else L("সঠিক উত্তর! 🎉", "Correct! 🎉")

    fun wrong(c: Context): String =
        if (angry(c)) L("হয়নি রে! আবার ভাব।", "Nope! Think again.") else L("মিলছে না। আবার ভেবে দেখো।", "Not quite. Think again.")

    fun unlock(c: Context, mins: Int): String =
        if (angry(c)) L("যা, $mins মিনিট দিলাম। সময়মতো ফিরিস!", "Fine, here are $mins minutes. Be back on time!")
        else L("আনলক হয়েছে! আরও $mins মিনিট।", "Unlocked! $mins more minutes.")

    fun streak(c: Context, n: Int): String {
        val a = angry(c)
        return when {
            n >= 10 -> if (a) L("তুই তো আগুন রে! 🔥", "You're on fire! 🔥") else L("তুমি তো আগুন! 🔥", "You're on fire! 🔥")
            n >= 5 -> if (a) L("চালিয়ে যা, থামিস না! 🔥", "Keep going, don't stop! 🔥") else L("দারুণ ধারা! 🔥", "Great streak! 🔥")
            n >= 3 -> if (a) L("পরপর তিনটা! ভালোই তো পারিস 💪", "Three in a row! Not bad 💪") else L("পরপর তিনটা! 💪", "Three in a row! 💪")
            else -> ""
        }
    }
}
