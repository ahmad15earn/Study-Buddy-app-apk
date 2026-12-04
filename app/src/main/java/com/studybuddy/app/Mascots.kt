package com.studybuddy.app

data class Line(val res: Int, val title: String, val text: String)

/** Each mascot expression gets its own dialogue. */
object Mascots {
    // stern thumbs-up (the logo) → "let's start"
    fun start(title: String) = Line(
        R.drawable.mascot_stern,
        "$title শুরু!",
        "ফোন নামিয়ে রাখো, চলো শুরু করি। আমি পাশেই আছি 👍"
    )

    // smug thumbs-up → well done
    fun done() = listOf(
        Line(R.drawable.mascot_smug, "দারুণ কাজ! 🎉", "ফোকাস সেশন শেষ। আজ তুমি রিলসকে হারিয়ে দিয়েছ।"),
        Line(R.drawable.mascot_smug, "শাবাশ!", "সময়টা কাজে লাগিয়েছ। এবার একটু বিরতি নাও।")
    ).random()

    // praying panda → please put the phone down
    fun alert() = listOf(
        Line(R.drawable.mascot_pray, "প্লিজ, ফোনটা রাখো!", "এখন রিলসের সময় না… আর একটু পড়ে নাও, তারপর ছুটি।"),
        Line(R.drawable.mascot_pray, "আরে আরে!", "ফোন হাতে নিলে কি পড়া হয়? একটু ধৈর্য ধরো।"),
        Line(R.drawable.mascot_pray, "শুধু আর কয়েক মিনিট", "পড়া শেষ হলে রিলস দেখো, আমি কিছু বলব না।")
    ).random()

    // reaching hand → give me the phone
    fun block(app: String) = listOf(
        Line(R.drawable.mascot_reach, "ফোনটা এদিকে দাও তো!", "$app এখন বন্ধ। পড়া শেষ করে ঘুরে এসো।"),
        Line(R.drawable.mascot_reach, "এই যে, থামো!", "$app-এ এখন যাওয়া মানা। বইয়ের দিকে ফেরো।")
    ).random()
}
