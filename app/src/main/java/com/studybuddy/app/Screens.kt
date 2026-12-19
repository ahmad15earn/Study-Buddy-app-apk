package com.studybuddy.app

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.IntentCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ───────────────────────── shared header

@Composable
fun Header(title: String, subtitle: String, logo: Boolean = false, onHelp: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        if (logo) {
            Image(
                painter = painterResource(R.drawable.mascot_logo),
                contentDescription = "StudyBuddy",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(58.dp).clip(CircleShape).background(Cream)
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = T.display, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = T.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onHelp != null) {
            Box(
                Modifier
                    .pressable(onClick = onHelp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(OrangeSoft),
                contentAlignment = Alignment.Center
            ) { Text("?", style = T.title.copy(color = Orange)) }
        }
    }
}

// ───────────────────────── FOCUS

@Composable
fun FocusScreen(vm: AppVm) {
    val ctx = LocalContext.current
    val running = vm.manualRunning
    val remainMs = if (running) (vm.manualEnd - vm.now).coerceAtLeast(0L) else 0L
    val remain = remainMs / 1000
    var minutes by remember { mutableStateOf(25) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { vm.refresh() }
    val progress = if (running) remainMs.toFloat() / vm.manualTotal.coerceAtLeast(1L).toFloat() else 1f

    Header("StudyBuddy", "কম রিলস, বেশি শেখা।", logo = true, onHelp = { vm.showTutorial() })

    val battOk = remember(vm.now / 10000) { Perms.battery(ctx) }
    if (!vm.a11y || !vm.overlay || !vm.notif || !battOk) {
        SbCard {
            Text("একটু সেটআপ বাকি", style = T.title)
            Text("অ্যাপ ব্লক ও মাসকট পপ-আপের জন্য এই অনুমতিগুলো লাগবে।", style = T.sub)
            Spacer(Modifier.height(10.dp))
            PermRow("অ্যাপ ব্লক (Accessibility)", vm.a11y) { Perms.openAccessibility(ctx) }
            PermRow("অন্য অ্যাপের ওপর পপ-আপ দেখানো", vm.overlay) { Perms.openOverlay(ctx) }
            PermRow("ব্যাটারি সীমাহীন (ব্যাকগ্রাউন্ডে চালু রাখতে)", battOk) { Perms.openBattery(ctx) }
            if (Build.VERSION.SDK_INT >= 33) {
                PermRow("নোটিফিকেশন", vm.notif) { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
            if (!vm.a11y) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Accessibility অন করতে না পারলে: App info → ⋮ → \"Allow restricted settings\", তারপর আবার চেষ্টা করো।",
                    style = T.sub
                )
                Spacer(Modifier.height(8.dp))
                SbButton("App info খোলো", filled = false) { Perms.openAppInfo(ctx) }
            }
        }
        Spacer(Modifier.height(14.dp))
    }

    SbCard {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Ring(progress, Modifier.size(250.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Mascot(if (running) R.drawable.mascot_stern else R.drawable.mascot_smug, 100.dp)
                    val shown = if (running) "%02d:%02d".format(remain / 60, remain % 60) else "%02d:00".format(minutes)
                    Text(shown, style = T.timer.copy(fontSize = 46.sp, lineHeight = 54.sp, letterSpacing = (-1).sp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (running) "আমি পাহারায় আছি। তুমি শুধু পড়ো!" else "চলো, আজ একটা সেশন জিতি!",
                style = T.sub, textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            if (!running) {
                Row(
                    Modifier.clip(RoundedCornerShape(24.dp)).background(OrangeSoft).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    listOf(15, 25, 45, 60).forEach { m ->
                        val sel = m == minutes
                        val bg by animateColorAsState(
                            if (sel) Orange else Color.Transparent,
                            spring(dampingRatio = 1f, stiffness = Spring.StiffnessMedium), label = "seg"
                        )
                        Box(
                            Modifier
                                .pressable { minutes = m }
                                .clip(RoundedCornerShape(20.dp))
                                .background(bg)
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) {
                            Text(L(bn("$m মি."), "$m min"), style = T.label.copy(fontSize = 13.sp, color = if (sel) Color.White else Orange))
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                SbButton("ফোকাস শুরু করো") { vm.startManual(minutes) }
            } else {
                SbButton("থামাও", filled = false) { vm.stopManual() }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(L(bn("${vm.todayMin} মি."), "${vm.todayMin} min"), "আজ ফোকাস", Modifier.weight(1f))
        StatTile(bn(vm.todayBlocks), "অ্যাপ আটকানো", Modifier.weight(1f))
        StatTile(bn(vm.todayAlerts), "অ্যালার্ট", Modifier.weight(1f))
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("রুটিন অনুযায়ী অটো ফোকাস", style = T.title)
                Text("রুটিনের সময় হলেই ব্লক ও অ্যালার্ট নিজে থেকে চালু হবে।", style = T.sub)
            }
            Spacer(Modifier.width(12.dp))
            SbSwitch(vm.guardOn) { vm.toggleGuard(it) }
        }
        Spacer(Modifier.height(10.dp))
        Text(vm.statusLine(), style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("এই সপ্তাহ", style = T.title)
        Text("প্রতিদিন কত মিনিট ফোকাস করেছ", style = T.sub)
        Spacer(Modifier.height(14.dp))
        WeekBars(vm.week)
    }
    Spacer(Modifier.height(14.dp))
    LanguageCard()
}

@Composable
fun PermRow(label: String, ok: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Rounded.CheckCircle, null,
            tint = if (ok) Orange else Line, modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(label, style = T.body, modifier = Modifier.weight(1f))
        if (!ok) {
            Box(
                Modifier
                    .pressable(onClick = onClick)
                    .clip(RoundedCornerShape(16.dp))
                    .background(OrangeSoft)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) { Text("চালু করো", style = T.label.copy(fontSize = 13.sp, color = Orange)) }
        }
    }
}

// ───────────────────────── SCHEDULE

@Composable
fun AlertScreen(vm: AppVm) {
    val ctx = LocalContext.current
    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) vm.useUpload(uri)
    }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) vm.startRecording()
    }
    LaunchedEffect(vm.recording) {
        if (vm.recording) {
            delay(15_000)
            if (vm.recording) vm.stopRecording()
        }
    }

    Header("মোশন অ্যালার্ট", "ফোন ধরলেই সতর্ক করবে")

    SbCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("ফোন ধরলে অ্যালার্ট", style = T.title)
                Text(
                    "ফোকাসের সময় ফোন তুললে বা নড়ালে ভয়েস, সাউন্ড আর ভাইব্রেশন। ফোন আবার স্থির রাখলে ৩ সেকেন্ড পরে থামে।",
                    style = T.sub
                )
            }
            Spacer(Modifier.width(12.dp))
            SbSwitch(vm.motionOn) { vm.setMotion(it) }
        }
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("অ্যালার্টের সাউন্ড", style = T.title)
        Spacer(Modifier.height(4.dp))
        Text(L("এখন: ", "Now: ") + Lang.tr(vm.soundName), style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
        Spacer(Modifier.height(12.dp))

        SoundOption(Icons.Rounded.MusicNote, "ফোনের ডিফল্ট রিংটোন", vm.soundMode == "default") {
            vm.stopPreview()
            Store.setSound(ctx, "default", "", "ফোনের ডিফল্ট রিংটোন")
            vm.soundMode = "default"
            vm.soundName = "ফোনের ডিফল্ট রিংটোন"
        }
        SoundOption(Icons.Rounded.MusicNote, "ফোনের ডিফল্ট অ্যালার্ম", vm.soundMode == "alarm") {
            vm.stopPreview()
            Store.setSound(ctx, "alarm", "", "ফোনের ডিফল্ট অ্যালার্ম")
            vm.soundMode = "alarm"
            vm.soundName = "ফোনের ডিফল্ট অ্যালার্ম"
        }
        SoundOption(Icons.Rounded.FileUpload, "নিজের অডিও আপলোড করো", vm.soundMode == "file" && vm.soundName != "আমার রেকর্ডিং") {
            uploadLauncher.launch("audio/*")
        }
        SoundOption(
            if (vm.recording) Icons.Rounded.Stop else Icons.Rounded.Mic,
            if (vm.recording) "রেকর্ড হচ্ছে… থামাতে ট্যাপ করো" else "অ্যাপে রেকর্ড করো (সর্বোচ্চ ১৫ সেকেন্ড)",
            vm.recording || (vm.soundMode == "file" && vm.soundName == "আমার রেকর্ডিং")
        ) {
            if (vm.recording) {
                vm.stopRecording()
            } else if (ctx.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                vm.startRecording()
            } else {
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }

        Spacer(Modifier.height(12.dp))
        SbButton(if (vm.previewing) "থামাও" else "সাউন্ড টেস্ট করো", filled = false) { vm.togglePreview() }
    }
}

@Composable
fun SoundOption(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) OrangeSoft else Bg)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = if (selected) Orange else Sub, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = T.body, modifier = Modifier.weight(1f))
    }
}
