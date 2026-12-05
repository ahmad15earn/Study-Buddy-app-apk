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
import androidx.compose.material3.Text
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
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 18.dp)) {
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
            Text(title, style = T.display)
            Text(subtitle, style = T.sub)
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

    if (!vm.a11y || !vm.overlay || !vm.notif) {
        SbCard {
            Text("একটু সেটআপ বাকি", style = T.title)
            Text("অ্যাপ ব্লক ও মাসকট পপ-আপের জন্য এই অনুমতিগুলো লাগবে।", style = T.sub)
            Spacer(Modifier.height(10.dp))
            PermRow("অ্যাপ ব্লক (Accessibility)", vm.a11y) { Perms.openAccessibility(ctx) }
            PermRow("অন্য অ্যাপের ওপর মাসকট দেখানো", vm.overlay) { Perms.openOverlay(ctx) }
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
                            Text("$m মি.", style = T.label.copy(fontSize = 13.sp, color = if (sel) Color.White else Orange))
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
        StatTile("${vm.todayMin} মি.", "আজ ফোকাস", Modifier.weight(1f))
        StatTile("${vm.todayBlocks}", "অ্যাপ আটকানো", Modifier.weight(1f))
        StatTile("${vm.todayAlerts}", "অ্যালার্ট", Modifier.weight(1f))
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

private val dayOrder = listOf(6, 0, 1, 2, 3, 4, 5) // Sat, Sun, Mon ... Fri  (bit = Calendar.DAY_OF_WEEK-1)
private val dayLabels = mapOf(6 to "শনি", 0 to "রবি", 1 to "সোম", 2 to "মঙ্গ", 3 to "বুধ", 4 to "বৃহ", 5 to "শুক্র")

private fun daysSummary(mask: Int): String =
    if (mask == 127) "প্রতিদিন" else dayOrder.filter { mask and (1 shl it) != 0 }.joinToString(" · ") { dayLabels[it] ?: "" }

@Composable
fun ScheduleScreen(vm: AppVm) {
    var showAdd by remember { mutableStateOf(false) }
    Header("রুটিন", "ক্লাস বা পড়ার সময় ঠিক করো")
    SbButton("＋ নতুন রুটিন") { showAdd = true }
    Spacer(Modifier.height(16.dp))

    if (vm.schedules.isEmpty()) {
        SbCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Mascot(R.drawable.mascot_pray, 120.dp)
                Spacer(Modifier.height(8.dp))
                Text("এখনো কোনো রুটিন নেই", style = T.title)
                Text("একটা রুটিন বানাও, সময় হলে আমি মনে করিয়ে দেব।", style = T.sub, textAlign = TextAlign.Center)
            }
        }
    }
    vm.schedules.forEach { s ->
        SbCard(Modifier.padding(bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (Store.isActive(s, vm.now)) {
                        Chip("● এখন চলছে")
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(s.title, style = T.title)
                    Text("${fmtTime(s.startMin)} – ${fmtTime(s.endMin)}", style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
                    Text(daysSummary(s.days), style = T.sub)
                }
                Column(horizontalAlignment = Alignment.End) {
                    SbSwitch(s.enabled) { vm.toggleSchedule(s.id, it) }
                    Box(Modifier.pressable { vm.deleteSchedule(s.id) }.padding(8.dp)) {
                        Icon(Icons.Rounded.Delete, "মুছো", tint = Sub, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddScheduleDialog(
            onDismiss = { showAdd = false },
            onSave = { t, s, e, d -> vm.addSchedule(t, s, e, d); showAdd = false }
        )
    }
}

@Composable
fun AddScheduleDialog(onDismiss: () -> Unit, onSave: (String, Int, Int, Int) -> Unit) {
    var title by remember { mutableStateOf("ক্লাস") }
    var start by remember { mutableStateOf(10 * 60) }
    var end by remember { mutableStateOf(12 * 60) }
    var days by remember { mutableStateOf(95) } // Sat–Thu
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = Color.White,
        title = { Text("নতুন রুটিন", style = T.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = title, onValueChange = { title = it }, singleLine = true,
                    label = { Text("নাম") }, shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ক্লাস", "পড়াশোনা", "কোচিং").forEach { t ->
                        Box(
                            Modifier
                                .pressable { title = t }
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (title == t) Orange else OrangeSoft)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(t, style = T.label.copy(fontSize = 12.sp, color = if (title == t) Color.White else Orange))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimeBox("শুরু", start, Modifier.weight(1f)) { start = it }
                    TimeBox("শেষ", end, Modifier.weight(1f)) { end = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    dayOrder.forEach { d ->
                        val on = days and (1 shl d) != 0
                        Box(
                            Modifier
                                .weight(1f)
                                .pressable { days = days xor (1 shl d) }
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (on) Orange else OrangeSoft)
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                dayLabels[d] ?: "", maxLines = 1,
                                style = T.label.copy(fontSize = 10.sp, color = if (on) Color.White else Orange)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (title.isNotBlank() && days != 0) onSave(title.trim(), start, end, days) }) {
                Text("সেভ", color = Orange, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", color = Sub) } }
    )
}

@Composable
fun TimeBox(label: String, minutes: Int, modifier: Modifier, onPick: (Int) -> Unit) {
    val ctx = LocalContext.current
    Column(
        modifier
            .pressable {
                TimePickerDialog(ctx, { _, h, m -> onPick(h * 60 + m) }, minutes / 60, minutes % 60, false).show()
            }
            .clip(RoundedCornerShape(18.dp))
            .background(OrangeSoft)
            .padding(12.dp)
    ) {
        Text(label, style = T.sub)
        Text(fmtTime(minutes), style = T.title.copy(color = Orange, fontSize = 16.sp))
    }
}

// ───────────────────────── BLOCKLIST

data class AppItem(val label: String, val pkg: String)

private fun loadApps(ctx: android.content.Context): List<AppItem> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, 0)
        .map { AppItem(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
        .filter { it.pkg != ctx.packageName }
        .distinctBy { it.pkg }
        .sortedWith(compareByDescending<AppItem> { it.pkg in Store.defaultBlocked }.thenBy { it.label.lowercase() })
}

@Composable
fun BlockScreen(vm: AppVm) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<AppItem>?>(null) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.Default) { loadApps(ctx) } }
    val list = apps

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column {
                Header("ব্লক তালিকা", "${vm.blocked.size}টি অ্যাপ ফোকাসের সময় বন্ধ থাকবে")
                SbCard {
                    Text("সবসময় চালু থাকবে", style = T.title)
                    Text("ফোন কল ও SMS। WhatsApp-ও ডিফল্টে ব্লক হয় না — শুধু যেগুলো অন করবে সেগুলোই বন্ধ হবে।", style = T.sub)
                }
            }
        }
        if (list == null) {
            item { Text("অ্যাপ তালিকা লোড হচ্ছে…", style = T.sub, modifier = Modifier.padding(8.dp)) }
        } else {
            items(list, key = { it.pkg }) { app ->
                val icon = remember(app.pkg) {
                    try {
                        ctx.packageManager.getApplicationIcon(app.pkg).toBitmap(96, 96).asImageBitmap()
                    } catch (e: Exception) {
                        null
                    }
                }
                SbCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (icon != null) {
                            Image(
                                bitmap = icon, contentDescription = null,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Line))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(app.label, style = T.body, modifier = Modifier.weight(1f), maxLines = 1)
                        SbSwitch(app.pkg in vm.blocked) { vm.setBlocked(app.pkg, it) }
                    }
                }
            }
        }
    }
}

// ───────────────────────── MOTION ALERT + SOUND

@Composable
fun AlertScreen(vm: AppVm) {
    val ctx = LocalContext.current

    val ringtoneLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val data = r.data
        if (data != null) {
            val uri = IntentCompat.getParcelableExtra(data, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            if (uri != null) vm.useRingtone(uri)
        }
    }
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
                Text("ফোকাসের সময় নড়াচড়া বা স্ক্রিন অন হলে ভাইব্রেশন + সাউন্ড বাজবে।", style = T.sub)
            }
            Spacer(Modifier.width(12.dp))
            SbSwitch(vm.motionOn) { vm.setMotion(it) }
        }
        Spacer(Modifier.height(14.dp))
        Row {
            Text("সংবেদনশীলতা", style = T.body, modifier = Modifier.weight(1f))
            Text(
                when {
                    vm.sensitivity >= 85 -> "সর্বোচ্চ"
                    vm.sensitivity >= 60 -> "বেশি"
                    vm.sensitivity >= 30 -> "মাঝারি"
                    else -> "কম"
                },
                style = T.body.copy(color = Orange, fontWeight = FontWeight.SemiBold)
            )
        }
        Slider(
            value = vm.sensitivity.toFloat(),
            onValueChange = { vm.setSens(it.toInt()) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = Orange, activeTrackColor = Orange, inactiveTrackColor = OrangeSoft
            )
        )
        Text("ফোকাস শুরুর ১০ সেকেন্ড পর থেকে সেন্সর কাজ করে — ফোন নামিয়ে রাখার সময় দেবে।", style = T.sub)
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("অ্যালার্টের সাউন্ড", style = T.title)
        Spacer(Modifier.height(4.dp))
        Text("এখন: ${vm.soundName}", style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
        Spacer(Modifier.height(12.dp))

        SoundOption(Icons.Rounded.MusicNote, "ডিফল্ট অ্যালার্ম", vm.soundMode == "default") { vm.useDefaultSound() }
        SoundOption(Icons.Rounded.MusicNote, "ফোনের রিংটোন থেকে বাছো", vm.soundMode == "ringtone") {
            val i = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALL)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            ringtoneLauncher.launch(i)
        }
        SoundOption(Icons.Rounded.FileUpload, "নিজের অডিও আপলোড করো", false) { uploadLauncher.launch("audio/*") }
        SoundOption(
            if (vm.recording) Icons.Rounded.Stop else Icons.Rounded.Mic,
            if (vm.recording) "রেকর্ড হচ্ছে… থামাতে ট্যাপ করো" else "অ্যাপে রেকর্ড করো (সর্বোচ্চ ১৫ সেকেন্ড)",
            vm.recording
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
