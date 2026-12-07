package com.studybuddy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Full-screen mascot shown when a blocked app is opened during focus time. */
class BlockActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val pkg = intent.getStringExtra("pkg") ?: ""
        val label = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            "এই অ্যাপ"
        }
        Fx.play(applicationContext, R.raw.punch)
        setContent {
            StudyBuddyTheme {
                val line = remember { Mascots.block(applicationContext, label) }
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Cream)
                        .systemBarsPadding()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Mascot(line.res, 230.dp)
                    Spacer(Modifier.height(28.dp))
                    Text(line.title, style = T.display.copy(fontSize = 30.sp), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(line.text, style = T.body.copy(color = Sub), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(36.dp))
                    SbButton("ঠিক আছে, পড়ছি 📚") { finish() }
                }
            }
        }
    }
}
