package com.studybuddy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private lateinit var vm: AppVm

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm = AppVm(applicationContext)
        setContent {
            StudyBuddyTheme {
                App(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    override fun onPause() {
        vm.stopPreview()
        super.onPause()
    }
}

@Composable
fun App(vm: AppVm) {
    var tab by rememberSaveable { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        var n = 0
        while (true) {
            vm.now = System.currentTimeMillis()
            n++
            if (n % 3 == 0) vm.refreshStats()
            delay(1000)
        }
    }

    if (!vm.onboarded) {
        Onboarding(vm)
        return
    }

    Box(Modifier.fillMaxSize().background(Bg)) {
        Crossfade(targetState = tab, animationSpec = tween(220), label = "tabs") { t ->
            if (t == 2) {
                BlockScreen(vm)
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp)
                ) {
                    when (t) {
                        0 -> FocusScreen(vm)
                        1 -> ScheduleScreen(vm)
                        else -> AlertScreen(vm)
                    }
                }
            }
        }
        NavBar(tab, { tab = it }, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun NavBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val items: List<Pair<String, ImageVector>> = listOf(
        "ফোকাস" to Icons.Rounded.Timer,
        "রুটিন" to Icons.Rounded.CalendarMonth,
        "ব্লক" to Icons.Rounded.Block,
        "অ্যালার্ট" to Icons.Rounded.NotificationsActive
    )
    Surface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(34.dp),
        color = Color.White.copy(alpha = 0.95f),
        shadowElevation = 14.dp,
        border = BorderStroke(1.dp, Line)
    ) {
        Row(Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items.forEachIndexed { i, item ->
                val sel = i == selected
                val bg by animateColorAsState(
                    if (sel) OrangeSoft else Color.Transparent,
                    spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "nbg"
                )
                val tint by animateColorAsState(
                    if (sel) Orange else Sub,
                    spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "ntint"
                )
                Column(
                    Modifier
                        .pressable { onSelect(i) }
                        .clip(RoundedCornerShape(28.dp))
                        .background(bg)
                        .width(78.dp)
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(item.second, contentDescription = item.first, tint = tint, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(item.first, style = T.label.copy(color = tint))
                }
            }
        }
    }
}
