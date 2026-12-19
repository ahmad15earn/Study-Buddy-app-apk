package com.studybuddy.app

import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap

// ───────────── রুটিন (এডিট ও মোছা সহ)

private val dayOrder = listOf(6, 0, 1, 2, 3, 4, 5)
private val dayLabels = mapOf(6 to "শনি", 0 to "রবি", 1 to "সোম", 2 to "মঙ্গ", 3 to "বুধ", 4 to "বৃহ", 5 to "শুক্র")

private fun daysSummary(mask: Int): String =
    if (mask == 127) "প্রতিদিন"
    else dayOrder.filter { mask and (1 shl it) != 0 }.joinToString(" · ") { Lang.tr(dayLabels[it] ?: "") }

private fun persist(ctx: Context, vm: AppVm, list: List<Schedule>) {
    Store.saveSchedules(ctx, list)
    vm.schedules = list
    if (!vm.guardOn) vm.toggleGuard(true)
}

@Composable
fun ScheduleScreen(vm: AppVm) {
    val ctx = LocalContext.current
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Schedule?>(null) }
    var deleting by remember { mutableStateOf<Schedule?>(null) }

    Header("রুটিন", "ক্লাস বা পড়ার সময় ঠিক করো, বদলাও বা মুছো")
    SbButton("＋ নতুন রুটিন") { creating = true }
    Spacer(Modifier.height(16.dp))

    if (vm.schedules.isEmpty()) {
        SbCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Mascot(R.drawable.mascot_shrug, 120.dp)
                Spacer(Modifier.height(8.dp))
                Text("এখনো কোনো রুটিন নেই", style = T.title)
                Text("একটা রুটিন বানাও, সময় হলে আমি মনে করিয়ে দেব।", style = T.sub, textAlign = TextAlign.Center)
            }
        }
    }
    vm.schedules.forEach { s ->
        SbCard(Modifier.padding(bottom = 12.dp).pressable { editing = s }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    if (Store.isActive(s, vm.now)) {
                        Chip("● এখন চলছে")
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(s.title, style = T.title)
                    Text(
                        "${fmtTime(s.startMin)} – ${fmtTime(s.endMin)}",
                        style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium)
                    )
                    Text(daysSummary(s.days), style = T.sub)
                    Text("বদলাতে ট্যাপ করো", style = T.label.copy(color = Sub))
                }
                Column(horizontalAlignment = Alignment.End) {
                    SbSwitch(s.enabled) { vm.toggleSchedule(s.id, it) }
                    Box(Modifier.pressable { deleting = s }.padding(8.dp)) {
                        Icon(Icons.Rounded.Delete, "মুছো", tint = Sub, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }

    if (creating) {
        ScheduleDialog(
            initial = null,
            onDismiss = { creating = false },
            onSave = { t, st, en, d ->
                val list = vm.schedules + Schedule(System.currentTimeMillis(), t, st, en, d, true)
                persist(ctx, vm, list)
                creating = false
            }
        )
    }
    editing?.let { e ->
        ScheduleDialog(
            initial = e,
            onDismiss = { editing = null },
            onSave = { t, st, en, d ->
                val list = vm.schedules.map {
                    if (it.id == e.id) it.copy(title = t, startMin = st, endMin = en, days = d) else it
                }
                persist(ctx, vm, list)
                editing = null
            }
        )
    }
    deleting?.let { d ->
        ConfirmDialog(
            title = "রুটিন মুছবে?",
            text = L("\"${d.title}\" রুটিনটি মুছে যাবে।", "\"${d.title}\" will be deleted."),
            confirmLabel = "মুছো",
            onConfirm = {
                vm.deleteSchedule(d.id)
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

@Composable
private fun ScheduleDialog(
    initial: Schedule?,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title ?: "ক্লাস") }
    var start by remember { mutableStateOf(initial?.startMin ?: (10 * 60)) }
    var end by remember { mutableStateOf(initial?.endMin ?: (12 * 60)) }
    var days by remember { mutableStateOf(initial?.days ?: 95) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(32.dp),
        containerColor = Color.White,
        title = { Text(if (initial == null) "নতুন রুটিন" else "রুটিন সম্পাদনা", style = T.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ক্লাস", "পড়াশোনা", "কোচিং").forEach { t ->
                        Pill(t, filled = title == t) { title = t }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text("নাম") },
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                    )
                )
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
            TextButton(onClick = {
                if (title.isNotBlank() && days != 0 && start != end) onSave(title.trim(), start, end, days)
            }) {
                Text("সেভ", style = T.title.copy(color = Orange))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("বাতিল", style = T.body.copy(color = Sub)) } }
    )
}

@Composable
private fun TimeBox(label: String, minutes: Int, modifier: Modifier, onPick: (Int) -> Unit) {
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

// ───────────── ব্লক তালিকা + কোটা

data class AppItem(val label: String, val pkg: String)

private fun loadApps(ctx: Context): List<AppItem> {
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
    androidx.compose.runtime.LaunchedEffect(Unit) {
        apps = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            loadApps(ctx).filter { it.pkg in Store.defaultBlocked }
        }
    }
    val list = apps

    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Header("ব্লক ও কোটা", if (list == null) "খোঁজা হচ্ছে…" else L(bn(list.size) + "টি সোশ্যাল অ্যাপ নিয়ন্ত্রিত", "${list.size} social apps controlled"))
        }
        item { QuotaCard(vm) }
        item {
            SbCard {
                Text("নিজে থেকেই নিয়ন্ত্রণ", style = T.title)
                Text(
                    "শুধু সোশ্যাল মিডিয়া অ্যাপগুলো নিজে থেকে নিয়ন্ত্রিত হয়। ফোন কল, SMS, WhatsApp আর অন্য সব অ্যাপ সবসময় চালু।",
                    style = T.sub
                )
            }
        }
        if (list != null && list.isEmpty()) {
            item { Text("ফোনে কোনো সোশ্যাল মিডিয়া অ্যাপ পাওয়া যায়নি।", style = T.sub, modifier = Modifier.padding(8.dp)) }
        }
        if (list != null) {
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
                        Chip("নিয়ন্ত্রিত")
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotaCard(vm: AppVm) {
    val ctx = LocalContext.current
    val s = remember(vm.now / 5000) { Quota.state(ctx) }
    var allow by remember(s.allow) { mutableStateOf(s.allow.toFloat()) }
    val usedMin = (s.used / 60_000L).toInt()
    val grantMin = (s.granted / 60_000L).toInt()
    val frac = if (s.granted == 0L) 0f else s.used.toFloat() / s.granted.toFloat()

    SbCard {
        Text("দৈনিক ব্যবহার-কোটা", style = T.title)
        Text(
            "নিয়ন্ত্রিত অ্যাপে এই সময় পর্যন্ত ব্যবহার করা যাবে। শেষ হলে একটা প্রশ্নের সঠিক উত্তর দিলে আবার কোটা পাবে।",
            style = T.sub
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("আজ ব্যবহৃত", style = T.body, modifier = Modifier.weight(1f))
            Text(L(bn("$usedMin / $grantMin মিনিট"), "$usedMin / $grantMin min"), style = T.body.copy(color = Orange, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.height(8.dp))
        ProgressBar(frac)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("প্রতি সঠিক উত্তরে পাবে", style = T.body, modifier = Modifier.weight(1f))
            Text(L(bn("${allow.toInt()} মিনিট"), "${allow.toInt()} min"), style = T.body.copy(color = Orange, fontWeight = FontWeight.SemiBold))
        }
        Slider(
            value = allow,
            onValueChange = { allow = it },
            onValueChangeFinished = { Quota.setAllowanceMin(ctx, allow.toInt()) },
            valueRange = 5f..60f,
            steps = 10,
            colors = SliderDefaults.colors(
                thumbColor = Orange, activeTrackColor = Orange, inactiveTrackColor = OrangeSoft
            )
        )
    }
}
