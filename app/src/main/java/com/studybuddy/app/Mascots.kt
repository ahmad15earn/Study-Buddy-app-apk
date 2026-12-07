package com.studybuddy.app

import android.content.Context

data class Msg(val res: Int, val title: String, val text: String)

/** প্রতিটি মাসকট এক্সপ্রেশনের নিজের সংলাপ; ভাষা Tone অনুযায়ী (তুমি / আপনি / তুই)। */
object Mascots {

    fun start(c: Context, title: String): Msg = when (Tone.friendly(c)) {
        1 -> Msg(R.drawable.mascot_stern, "$title শুরু হচ্ছে", "অনুগ্রহ করে ফোনটা একপাশে রাখুন। আমি পাশেই আছি 👍")
        2 -> Msg(R.drawable.mascot_stern, "$title শুরু রে! 💪", "ফোনটা রাখ, বই খোল। রিলস তোকে ছাড়া পালিয়ে যাচ্ছে না।")
        else -> Msg(R.drawable.mascot_stern, "$title শুরু! 👍", "ফোন নামিয়ে রাখো, চলো শুরু করি। আমি পাশেই আছি।")
    }

    fun done(c: Context): Msg = when (Tone.friendly(c)) {
        1 -> Msg(R.drawable.mascot_smug, "অভিনন্দন! 🎉", "সেশনটি সফলভাবে শেষ হয়েছে। এবার একটু বিশ্রাম নিন।")
        2 -> listOf(
            Msg(R.drawable.mascot_smug, "আরে বাপরে, পারলি তো! 🎉", "তুই তো দেখি সত্যিই পড়িস! যা, একটু জিরিয়ে নে।"),
            Msg(R.drawable.mascot_smug, "শাবাশ রে! 👏", "রিলস আজ মন খারাপ করে বসে আছে, তুই জিতেছিস।")
        ).random()
        else -> listOf(
            Msg(R.drawable.mascot_smug, "দারুণ কাজ! 🎉", "সেশন শেষ। আজ রিলসকে হারিয়ে দিয়েছ।"),
            Msg(R.drawable.mascot_smug, "শাবাশ! 👏", "সময়টা কাজে লাগিয়েছ। এবার একটু বিরতি নাও।")
        ).random()
    }

    fun alert(c: Context): Msg {
        if (Tone.angry(c)) {
            return listOf(
                Msg(R.drawable.mascot_pray, "আবার ফোন ধরলি?! 😤", "তুই কি কথা শুনিস না? ফোন রাখ বলছি, বই খোল!"),
                Msg(R.drawable.mascot_pray, "এই! ফোন রাখ!", "তুই না কথা দিয়েছিলি পড়বি? এখন রিলস কীসের?"),
                Msg(R.drawable.mascot_pray, "ও ভাই… 😮‍💨", "ফোন রাখ, নইলে আমি সত্যিই রেগে যাব।")
            ).random()
        }
        return if (Tone.friendly(c) == 1) {
            Msg(R.drawable.mascot_pray, "দয়া করে ফোনটি রাখুন 🙏", "পড়ার সময় ফোন হাতে নেওয়া ঠিক হচ্ছে না। আর একটু ধৈর্য ধরুন।")
        } else {
            listOf(
                Msg(R.drawable.mascot_pray, "প্লিজ, ফোনটা রাখো! 🙏", "এখন রিলসের সময় না… আর একটু পড়ে নাও, তারপর ছুটি।"),
                Msg(R.drawable.mascot_pray, "আরে আরে!", "ফোন হাতে নিলে কি পড়া হয়? একটু ধৈর্য ধরো।"),
                Msg(R.drawable.mascot_pray, "শুধু আর কয়েক মিনিট", "পড়া শেষ হলে রিলস দেখো, আমি কিছু বলব না।")
            ).random()
        }
    }

    fun block(c: Context, app: String): Msg {
        if (Tone.angry(c)) {
            return listOf(
                Msg(R.drawable.mascot_reach, "আবার $app?! 😠", "তুই সুধরাবি না! ফোন দে, ফোকাস শেষে পাবি।"),
                Msg(R.drawable.mascot_reach, "এই, $app-এ ঢুকিস না!", "ফোকাসে $app বন্ধ রে। বইয়ের দিকে যা!")
            ).random()
        }
        return if (Tone.friendly(c) == 1) {
            Msg(R.drawable.mascot_reach, "দুঃখিত, $app এখন বন্ধ", "ফোকাস শেষ হলে আবার ব্যবহার করতে পারবেন।")
        } else {
            listOf(
                Msg(R.drawable.mascot_reach, "ফোনটা এদিকে দাও তো! ✋", "$app এখন বন্ধ। পড়া শেষ করে ঘুরে এসো।"),
                Msg(R.drawable.mascot_reach, "এই যে, থামো!", "$app-এ এখন যাওয়া মানা। বইয়ের দিকে ফেরো।")
            ).random()
        }
    }
}
