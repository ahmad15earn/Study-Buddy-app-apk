package com.studybuddy.app

import android.content.Context

data class Msg(val res: Int, val title: String, val text: String)

/** প্রতিটি মাসকট এক্সপ্রেশনের নিজের সংলাপ (বাংলা ও English)। বেশি দুষ্টুমি করলে রাগী ক্যারেক্টার ও "তুই"। */
object Mascots {

    fun start(c: Context, title: String): Msg = Msg(
        R.drawable.mascot_stern,
        L("$title শুরু! 👍", "$title starts! 👍"),
        L("ফোন নামিয়ে রাখো, চলো শুরু করি। আমি পাশেই আছি।", "Put the phone down, let's begin. I'm right here.")
    )

    fun done(c: Context): Msg = listOf(
        Msg(R.drawable.mascot_cool, L("দারুণ কাজ! 🎉", "Great job! 🎉"), L("সেশন শেষ। আজ রিলসকে হারিয়ে দিয়েছ।", "Session over. You beat the reels today.")),
        Msg(R.drawable.mascot_lol, L("শাবাশ! 👏", "Well done! 👏"), L("সময়টা কাজে লাগিয়েছ। এবার একটু বিরতি নাও।", "You used your time well. Take a little break."))
    ).random()

    fun alert(c: Context): Msg {
        if (Tone.angry(c)) {
            return listOf(
                Msg(R.drawable.mascot_grumpy, L("আবার ফোন ধরলি?! 😤", "Picked up the phone AGAIN?! 😤"), L("তুই কি কথা শুনিস না? ফোন রাখ বলছি, বই খোল!", "Don't you listen? Put the phone down and open your book!")),
                Msg(R.drawable.mascot_grumpy, L("এই! ফোন রাখ!", "Hey! Phone down!"), L("তুই না কথা দিয়েছিলি পড়বি? এখন রিলস কীসের?", "Didn't you promise to study? What's with the reels?")),
                Msg(R.drawable.mascot_facepalm, L("ও ভাই… 😮‍💨", "Oh man… 😮‍💨"), L("ফোন রাখ, নইলে আমি সত্যিই রেগে যাব।", "Put the phone down or I'll really get angry."))
            ).random()
        }
        return listOf(
            Msg(R.drawable.mascot_pray, L("প্লিজ, ফোনটা রাখো! 🙏", "Please, put the phone down! 🙏"), L("এখন রিলসের সময় না… আর একটু পড়ে নাও, তারপর ছুটি।", "It's not reel time… study a bit more, then relax.")),
            Msg(R.drawable.mascot_shock, L("আরে আরে!", "Whoa, whoa!"), L("ফোন হাতে নিলে কি পড়া হয়? একটু ধৈর্য ধরো।", "Can you study with the phone in your hand? Be patient.")),
            Msg(R.drawable.mascot_pray, L("শুধু আর কয়েক মিনিট", "Just a few more minutes"), L("পড়া শেষ হলে রিলস দেখো, আমি কিছু বলব না।", "Watch reels after studying, I won't say a thing."))
        ).random()
    }

    fun block(c: Context, app: String): Msg {
        if (Tone.angry(c)) {
            return listOf(
                Msg(R.drawable.mascot_grumpy, L("আবার $app?! 😠", "$app AGAIN?! 😠"), L("তুই সুধরাবি না! ফোন দে, ফোকাস শেষে পাবি।", "You never learn! Phone down, you can have it after focus.")),
                Msg(R.drawable.mascot_grumpy, L("এই, $app-এ ঢুকিস না!", "Hey, stay out of $app!"), L("ফোকাসে $app বন্ধ রে। বইয়ের দিকে যা!", "$app is closed during focus. Go study!"))
            ).random()
        }
        return listOf(
            Msg(R.drawable.mascot_reach, L("ফোনটা এদিকে দাও তো! ✋", "Hand me that phone! ✋"), L("$app এখন বন্ধ। পড়া শেষ করে ঘুরে এসো।", "$app is closed right now. Come back after studying.")),
            Msg(R.drawable.mascot_scheme, L("এই যে, থামো!", "Hold on there!"), L("$app-এ এখন যাওয়া মানা। বইয়ের দিকে ফেরো।", "No $app right now. Back to your books."))
        ).random()
    }
}
