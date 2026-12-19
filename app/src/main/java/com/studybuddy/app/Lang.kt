package com.studybuddy.app

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** ভাষা: "bn" বা "en"। প্রথমবার খুললে বাছাই হয়। */
object Lang {
    var code by mutableStateOf("bn")
    var chosen by mutableStateOf(false)

    val isEn: Boolean get() = code == "en"

    private fun p(c: Context) = c.getSharedPreferences("lang", Context.MODE_PRIVATE)

    fun init(c: Context) {
        code = p(c).getString("code", "bn") ?: "bn"
        chosen = p(c).getBoolean("chosen", false)
    }

    fun set(c: Context, v: String) {
        p(c).edit().putString("code", v).putBoolean("chosen", true).apply()
        code = v
        chosen = true
        StudyWidget.refreshAll(c)
    }

    fun L(bn: String, en: String): String = if (isEn) en else bn

    /** স্থির UI লেখার অনুবাদ (হুবহু মিল হলে) */
    fun tr(s: String): String = if (isEn) (EN_DICT[s] ?: s) else s
}

fun L(bn: String, en: String): String = Lang.L(bn, en)

/** ভাষা-সচেতন Toast */
fun toast(c: Context, msg: String) {
    Toast.makeText(c, Lang.tr(msg), Toast.LENGTH_SHORT).show()
}

@Composable
fun LanguageScreen() {
    val ctx = LocalContext.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Cream, Color.White, Bg)))
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Mascot(R.drawable.mascot_cool, 170.dp)
        Spacer(Modifier.height(18.dp))
        Text("StudyBuddy", style = T.display, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("ভাষা বাছো · Choose your language", style = T.body.copy(color = Sub), textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        LangCard("বাংলা", "আমি বাংলায় ব্যবহার করব") { Lang.set(ctx, "bn") }
        Spacer(Modifier.height(12.dp))
        LangCard("English", "I'll use the app in English") { Lang.set(ctx, "en") }
        Spacer(Modifier.height(18.dp))
        Text("পরে ফোকাস পেজ থেকে বদলানো যাবে · You can change it later", style = T.sub, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LangCard(title: String, sub: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .border(2.dp, Orange, RoundedCornerShape(26.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(title, style = T.title.copy(fontSize = 20.sp, color = Orange))
        Text(sub, style = T.sub)
    }
}

/** ফোকাস পেজের নিচে ভাষা বদলানোর কার্ড */
@Composable
fun LanguageCard() {
    val ctx = LocalContext.current
    SbCard {
        Text(L("ভাষা · Language", "Language"), style = T.title)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("বাংলা", modifier = Modifier.weight(1f), filled = !Lang.isEn) { Lang.set(ctx, "bn") }
            Pill("English", modifier = Modifier.weight(1f), filled = Lang.isEn) { Lang.set(ctx, "en") }
        }
    }
}
