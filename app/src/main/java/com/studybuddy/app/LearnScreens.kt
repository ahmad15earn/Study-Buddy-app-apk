package com.studybuddy.app

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.input.ImeAction
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.LaunchedEffect
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ───────────── শেয়ার্ড ছোট অংশ

@Composable
fun Pill(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(22.dp))
            .background(if (filled) Orange else OrangeSoft)
            .padding(horizontal = if (compact) 4.dp else 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            maxLines = 1,
            style = T.label.copy(fontSize = if (compact) 12.sp else 13.sp, color = if (filled) Color.White else Orange)
        )
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(OrangeSoft)) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(8.dp)
                .clip(CircleShape)
                .background(Orange)
        )
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color.White,
        title = { Text(title, style = T.title) },
        text = { Text(text, style = T.body.copy(color = Sub)) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, style = T.title.copy(color = Color(0xFFC62828), fontWeight = FontWeight.Bold))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("না", style = T.body.copy(color = Sub)) }
        }
    )
}

private fun statusOf(q: Question): String = when {
    q.attempts == 0 -> "নতুন"
    q.isMastered() -> "আয়ত্তে ✅"
    q.isStruggling() -> "কঠিন ⚠️"
    else -> "চলছে"
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(OrangeSoft)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            Pill(label, modifier = Modifier.weight(1f), filled = i == selected, compact = true) { onSelect(i) }
        }
    }
}

// ───────────── শেখা ট্যাব

@Composable
fun LearnScreen(lvm: LearnVm) {
    var sub by remember { mutableStateOf(0) }
    Header("শেখা", "প্রশ্ন বানাও, অনুশীলন করো, অগ্রগতি দেখো")
    Segmented(listOf("প্রশ্ন", "অনুশীলন", "ড্যাশবোর্ড"), sub) { sub = it }
    Spacer(Modifier.height(14.dp))
    when (sub) {
        0 -> QuestionsPart(lvm)
        1 -> PracticePart(lvm)
        else -> DashboardPart(lvm)
    }
}

@Composable
private fun QuestionsPart(lvm: LearnVm) {
    val ctx = LocalContext.current
    var filter by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Question?>(null) }
    var detail by remember { mutableStateOf<Question?>(null) }
    var subjOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var weakFirst by remember { mutableStateOf(false) }

    Pill("＋ নতুন প্রশ্ন", modifier = Modifier.fillMaxWidth()) { creating = true }
    Spacer(Modifier.height(8.dp))
    Pill("বিষয় সম্পাদনা", modifier = Modifier.fillMaxWidth(), filled = false) { subjOpen = true }
    Spacer(Modifier.height(12.dp))
    FieldBox("খুঁজুন (প্রশ্ন বা উত্তরে)", query) { query = it }
    Spacer(Modifier.height(14.dp))

    val f = filter
    if (f == null && query.isBlank()) {
        // প্রতিটি বিষয়ের আলাদা ঘর: ফিজিক্সের প্রশ্ন শুধু ফিজিক্সে, সংখ্যাসহ
        if (lvm.subjects.isEmpty()) {
            SbCard {
                Text("এখনো কোনো বিষয় নেই", style = T.title)
                Text("'বিষয় সম্পাদনা' থেকে একটা বিষয় যোগ করো।", style = T.sub)
            }
        }
        lvm.subjects.forEach { s ->
            val list = lvm.questions.filter { it.subject == s }
            val att = list.filter { it.attempts > 0 }
            val avg = if (att.isEmpty()) 0 else att.map { it.mastery() }.average().toInt()
            SbCard(Modifier.pressable { filter = s }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s, style = T.title)
                        Text(
                            L(bn(list.size) + "টি প্রশ্ন · আয়ত্তে " + bn(list.count { it.isMastered() }) + "টি", "${list.size} questions · ${list.count { it.isMastered() }} mastered"),
                            style = T.sub
                        )
                    }
                    Text(bn(avg) + "%", style = T.title.copy(color = Orange))
                }
                Spacer(Modifier.height(8.dp))
                ProgressBar(avg / 100f)
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(L("মোট " + bn(lvm.questions.size) + "টি প্রশ্ন", "Total ${lvm.questions.size} questions"), style = T.sub)
    } else {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("← সব বিষয়", filled = false) {
                filter = null
                query = ""
            }
            if (f != null) {
                Text(f + " · " + bn(lvm.questions.count { it.subject == f }) + L("টি", " q"), style = T.title)
            }
        }
        Spacer(Modifier.height(10.dp))
        Pill(
            if (weakFirst) "দুর্বল প্রশ্ন আগে ✓" else "দুর্বল প্রশ্ন আগে দেখাও",
            modifier = Modifier.fillMaxWidth(),
            filled = weakFirst
        ) { weakFirst = !weakFirst }
        Spacer(Modifier.height(12.dp))

        val shown = lvm.questions
            .filter { f == null || it.subject == f }
            .filter { query.isBlank() || it.q.contains(query, ignoreCase = true) || it.a.contains(query, ignoreCase = true) }
            .let { list -> if (weakFirst) list.sortedBy { if (it.attempts == 0) 101 else it.mastery() } else list }
        if (shown.isEmpty()) {
            SbCard {
                Text("কোনো প্রশ্ন নেই", style = T.title)
                Text("নতুন প্রশ্ন যোগ করো। উত্তর, সংকেত আর সূত্রও লিখতে পারবে।", style = T.sub)
            }
        }
        shown.forEach { q ->
            QuestionCard(q) { detail = q }
            Spacer(Modifier.height(10.dp))
        }
    }

    if (creating) {
        QuestionEditor(
            initial = null,
            subjects = lvm.subjects,
            defaultSubject = filter,
            onDismiss = { creating = false },
            onSave = { s, qq, aa, hh ->
                LearnStore.addQuestion(ctx, s, qq, aa, hh)
                lvm.reload()
                creating = false
            },
            onDelete = null
        )
    }
    editing?.let { e ->
        QuestionEditor(
            initial = e,
            subjects = lvm.subjects,
            defaultSubject = null,
            onDismiss = { editing = null },
            onSave = { s, qq, aa, hh ->
                LearnStore.updateQuestion(ctx, e.copy(subject = s, q = qq.trim(), a = aa.trim(), hint = hh.trim()))
                lvm.reload()
                editing = null
            },
            onDelete = {
                LearnStore.deleteQuestion(ctx, e.id)
                lvm.reload()
                editing = null
            }
        )
    }
    detail?.let { d ->
        QuestionDetail(
            q = lvm.questions.firstOrNull { it.id == d.id } ?: d,
            onEdit = {
                editing = d
                detail = null
            },
            onChanged = { lvm.reload() },
            onDismiss = { detail = null }
        )
    }
    if (subjOpen) {
        SubjectManager(lvm = lvm, onDismiss = { subjOpen = false })
    }
}

@Composable
private fun QuestionCard(q: Question, onClick: () -> Unit) {
    SbCard(Modifier.pressable(onClick = onClick)) {
        Text(q.subject, style = T.label.copy(color = Orange))
        Spacer(Modifier.height(6.dp))
        Formula(q.q, T.title)
        Spacer(Modifier.height(10.dp))
        MasteryLine(q)
    }
}

@Composable
private fun MasteryLine(q: Question) {
    Text(
        if (q.attempts == 0) "এখনো চর্চা হয়নি"
        else L(bn("আয়ত্ত ${q.mastery()}% · ঠিক ${q.correct} · ভুল ${q.wrong} · সংকেত ${q.hints}"), "Mastery ${q.mastery()}% · Right ${q.correct} · Wrong ${q.wrong} · Hints ${q.hints}"),
        style = T.label.copy(color = Sub)
    )
    Spacer(Modifier.height(6.dp))
    ProgressBar(q.mastery() / 100f)
}

@Composable
private fun FieldBox(label: String, value: String, onFocus: () -> Unit = {}, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
        )
    )
}

@Composable
private fun QuestionEditor(
    initial: Question?,
    subjects: List<String>,
    defaultSubject: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    var subject by remember { mutableStateOf(initial?.subject ?: defaultSubject ?: subjects.firstOrNull() ?: "") }
    var q by remember { mutableStateOf(initial?.q ?: "") }
    var a by remember { mutableStateOf(initial?.a ?: "") }
    var hint by remember { mutableStateOf(initial?.hint ?: "") }
    var confirmDel by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(0) }
    val canSave = subject.isNotBlank() && q.isNotBlank() && a.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = Color.White,
        title = { Text(if (initial == null) "নতুন প্রশ্ন" else "প্রশ্ন সম্পাদনা", style = T.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (subjects.isEmpty()) {
                    Text("আগে 'বিষয় সম্পাদনা' থেকে একটা বিষয় যোগ করো।", style = T.sub)
                }
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjects.forEach { s -> Pill(s, filled = subject == s) { subject = s } }
                }
                FieldBox("প্রশ্ন", q, onFocus = { active = 0 }) { q = it }
                if (q.isNotBlank() && Latex.isFormula(q)) {
                    Text("প্রশ্নের পূর্বরূপ", style = T.label.copy(color = Sub))
                    Formula(q, T.body)
                }
                FieldBox("উত্তর", a, onFocus = { active = 1 }) { a = it }
                if (a.isNotBlank() && Latex.isFormula(a)) {
                    Text("উত্তরের পূর্বরূপ", style = T.label.copy(color = Sub))
                    Formula(a, T.body)
                }
                FieldBox("সংকেত (ঐচ্ছিক)", hint, onFocus = { active = 2 }) { hint = it }
                Text(L("সূত্রের বোতাম (যে ঘরে লিখছ সেখানে যোগ হবে)", "Formula keys (added to the field you're typing in)"), style = T.label.copy(color = Sub))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "x²" to "^{2}", "xₙ" to "_{n}", "a/b" to "\\frac{a}{b}", "√" to "\\sqrt{x}",
                        "π" to "\\pi", "α" to "\\alpha", "θ" to "\\theta", "Δ" to "\\Delta",
                        "×" to "\\times", "≤" to "\\le", "≥" to "\\ge", "°" to "\\degree", "∞" to "\\infty"
                    ).forEach { (label, tok) ->
                        Pill(label, filled = false) {
                            if (active == 0) {
                                q = q + tok
                            } else if (active == 1) {
                                a = a + tok
                            } else {
                                hint = hint + tok
                            }
                        }
                    }
                }
                Text("সূত্র লিখতে: x^{2}, x_{i}, \\frac{a}{b}, \\sqrt{x}, \\alpha, \\pi", style = T.sub)
                if (onDelete != null) {
                    Text(
                        "এই প্রশ্নটি মুছে ফেলো",
                        style = T.label.copy(color = Color(0xFFC62828)),
                        modifier = Modifier.pressable { confirmDel = true }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canSave, onClick = { onSave(subject, q, a, hint) }) {
                Text("সেভ", style = T.title.copy(color = if (canSave) Orange else Sub))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", style = T.body.copy(color = Sub)) }
        }
    )

    if (confirmDel && onDelete != null) {
        ConfirmDialog(
            title = "প্রশ্ন মুছবে?",
            text = "এই প্রশ্নের সব পরিসংখ্যানও মুছে যাবে। এটা ফেরানো যাবে না।",
            confirmLabel = "মুছো",
            onConfirm = {
                confirmDel = false
                onDelete()
            },
            onDismiss = { confirmDel = false }
        )
    }
}

@Composable
private fun QuestionDetail(
    q: Question,
    onEdit: (() -> Unit)?,
    onChanged: () -> Unit,
    onDismiss: () -> Unit
) {
    val ctx = LocalContext.current
    var showAns by remember(q.id) { mutableStateOf(false) }
    var confirmReset by remember(q.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = Color.White,
        title = { Text(q.subject, style = T.label.copy(color = Orange)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Formula(q.q, T.title)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatTile(bn(q.correct), "ঠিক", Modifier.weight(1f))
                    StatTile(bn(q.wrong), "ভুল", Modifier.weight(1f))
                    StatTile(bn(q.hints), "সংকেত", Modifier.weight(1f))
                }
                Text(L("আয়ত্ত ", "Mastery ") + bn("${q.mastery()}%") + " · " + Lang.tr(statusOf(q)), style = T.body.copy(fontWeight = FontWeight.SemiBold))
                ProgressBar(q.mastery() / 100f)
                if (q.hint.isNotBlank()) {
                    Text("সংকেত", style = T.label.copy(color = Sub))
                    Formula(q.hint, T.body)
                }
                if (showAns) {
                    Text("উত্তর", style = T.label.copy(color = Sub))
                    Formula(q.a, T.body.copy(color = Orange, fontWeight = FontWeight.SemiBold))
                } else {
                    Text("উত্তর দেখাও", style = T.label.copy(color = Orange), modifier = Modifier.pressable { showAns = true })
                }
                Text(
                    "প্রশ্নটির কপি বানাও",
                    style = T.label.copy(color = Orange),
                    modifier = Modifier.pressable {
                        LearnStore.addQuestion(ctx, q.subject, q.q, q.a, q.hint)
                        onChanged()
                        toast(ctx, "কপি যোগ হয়েছে")
                    }
                )
                Text(
                    "পরিসংখ্যান রিসেট করো",
                    style = T.label.copy(color = Sub),
                    modifier = Modifier.pressable { confirmReset = true }
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (onEdit != null) onEdit() else onDismiss()
            }) {
                Text(if (onEdit != null) "সম্পাদনা" else "ঠিক আছে", style = T.title.copy(color = Orange))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ", style = T.body.copy(color = Sub)) }
        }
    )

    if (confirmReset) {
        ConfirmDialog(
            title = "পরিসংখ্যান রিসেট?",
            text = "ঠিক, ভুল ও সংকেতের হিসাব শূন্য হবে। প্রশ্ন আর উত্তর থাকবে।",
            confirmLabel = "রিসেট",
            onConfirm = {
                LearnStore.resetStats(ctx, q.id)
                onChanged()
                confirmReset = false
            },
            onDismiss = { confirmReset = false }
        )
    }
}

@Composable
private fun SubjectManager(lvm: LearnVm, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var newName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<String?>(null) }
    var renameTo by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = Color.White,
        title = { Text("বিষয়সমূহ", style = T.title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                lvm.subjects.forEach { s ->
                    val n = lvm.questions.count { it.subject == s }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s, style = T.title.copy(fontSize = 16.sp))
                            Text(L(bn("$n টি প্রশ্ন"), "$n questions"), style = T.sub)
                        }
                        Text(
                            "নাম বদলাও",
                            style = T.label.copy(color = Orange),
                            modifier = Modifier.pressable {
                                renaming = s
                                renameTo = s
                            }
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            "মুছো",
                            style = T.label.copy(color = Color(0xFFC62828)),
                            modifier = Modifier.pressable {
                                if (n == 0) deleting = s
                                else toast(ctx, "আগে এই বিষয়ের প্রশ্ন মুছে ফেলো বা অন্য বিষয়ে সরাও।")
                            }
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("নতুন বিষয়") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                        )
                    )
                    Pill("যোগ") {
                        if (LearnStore.addSubject(ctx, newName)) {
                            newName = ""
                            lvm.reload()
                        } else {
                            toast(ctx, "নামটি খালি বা আগে থেকেই আছে।")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("বন্ধ", style = T.title.copy(color = Orange)) }
        }
    )

    renaming?.let { old ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            shape = RoundedCornerShape(30.dp),
            containerColor = Color.White,
            title = { Text("বিষয়ের নাম বদলাও", style = T.title) },
            text = {
                OutlinedTextField(
                    value = renameTo,
                    onValueChange = { renameTo = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (LearnStore.renameSubject(ctx, old, renameTo)) {
                        renaming = null
                        lvm.reload()
                    } else {
                        toast(ctx, "নামটি খালি বা আগে থেকেই আছে।")
                    }
                }) { Text("সেভ", style = T.title.copy(color = Orange)) }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("বাতিল", style = T.body.copy(color = Sub)) }
            }
        )
    }

    deleting?.let { d ->
        ConfirmDialog(
            title = "বিষয় মুছবে?",
            text = L("\"$d\" বিষয়টি মুছে যাবে।", "\"$d\" will be deleted."),
            confirmLabel = "মুছো",
            onConfirm = {
                if (LearnStore.deleteSubject(ctx, d)) lvm.reload()
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
}

// ───────────── অনুশীলন

@Composable
private fun PracticePart(lvm: LearnVm) {
    val ctx = LocalContext.current
    var subj by remember { mutableStateOf<String?>(null) }
    var cur by remember { mutableStateOf(LearnStore.pickChallenge(ctx, null, null)) }

    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Pill("সব", filled = subj == null) {
            subj = null
            cur = LearnStore.pickChallenge(ctx, null, null)
        }
        lvm.subjects.forEach { s ->
            Pill(s, filled = subj == s) {
                subj = s
                cur = LearnStore.pickChallenge(ctx, s, null)
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    val c = cur
    if (c == null) {
        SbCard {
            Text("অনুশীলনের প্রশ্ন নেই", style = T.title)
            Text("প্রশ্ন ট্যাবে গিয়ে প্রশ্ন যোগ করো।", style = T.sub)
        }
    } else {
        ChallengeCard(c, "পরের প্রশ্ন") { cur = LearnStore.pickChallenge(ctx, subj, c.id) }
        Spacer(Modifier.height(10.dp))
        Text(
            "অনুশীলনের উত্তর আয়ত্তের হিসাবে যায়। অ্যাপ আনলক হয় শুধু কোটার চ্যালেঞ্জে।",
            style = T.sub
        )
    }
}

/** উত্তর যাচাই, সংকেত, উত্তর দেখানো। প্রতিটি চেষ্টা ও সংকেত সংরক্ষিত হয়। */
@Composable
fun ChallengeCard(q: Question, nextLabel: String, onNext: () -> Unit) {
    val ctx = LocalContext.current
    var input by remember(q.id) { mutableStateOf("") }
    var hintOn by remember(q.id) { mutableStateOf(false) }
    var revealOn by remember(q.id) { mutableStateOf(false) }
    var hintCounted by remember(q.id) { mutableStateOf(false) }
    var solved by remember(q.id) { mutableStateOf(false) }
    var error by remember(q.id) { mutableStateOf<String?>(null) }

    fun countHint() {
        if (!hintCounted) {
            hintCounted = true
            LearnStore.recordHint(ctx, q.id)
        }
    }

    SbCard {
        Text(q.subject, style = T.label.copy(color = Orange))
        Spacer(Modifier.height(6.dp))
        Formula(q.q, T.title)
        if (hintOn) {
            Spacer(Modifier.height(10.dp))
            Text("সংকেত", style = T.label.copy(color = Sub))
            Formula(q.hint.ifBlank { "এই প্রশ্নে সংকেত লেখা নেই" }, T.body)
        }
        if (revealOn) {
            Spacer(Modifier.height(10.dp))
            Text("উত্তর", style = T.label.copy(color = Sub))
            Formula(q.a, T.body.copy(color = Orange, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.height(12.dp))
        if (solved) {
            Text(Tone.right(ctx), style = T.title.copy(color = Color(0xFF2E7D32)))
            Spacer(Modifier.height(10.dp))
            Pill(nextLabel, modifier = Modifier.fillMaxWidth()) { onNext() }
        } else {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    error = null
                },
                label = { Text("তোমার উত্তর") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                )
            )
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = T.sub.copy(color = Color(0xFFC62828)))
            }
            Spacer(Modifier.height(10.dp))
            Pill("যাচাই করো", modifier = Modifier.fillMaxWidth()) {
                val ok = Answers.matches(input, q.a)
                LearnStore.recordAttempt(ctx, q.id, ok)
                Fx.play(ctx, if (ok) R.raw.ding else R.raw.emotional_damage)
                if (ok) solved = true else error = Tone.wrong(ctx)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("সংকেত", modifier = Modifier.weight(1f), filled = false) {
                    hintOn = true
                    countHint()
                }
                Pill("উত্তর দেখাও", modifier = Modifier.weight(1f), filled = false) {
                    revealOn = true
                    countHint()
                }
            }
        }
    }
}

// ───────────── কোটা চ্যালেঞ্জ (অ্যাপ ব্লকের সময় দেখায়)

@Composable
fun QuotaChallenge(app: String, onSolved: () -> Unit, onExit: () -> Unit) {
    val ctx = LocalContext.current
    var pick by remember { mutableStateOf(LearnStore.pickChallenge(ctx, null, null)) }
    var shown by remember { mutableStateOf(false) }
    var mood by remember { mutableStateOf(if (pick == null) R.drawable.mascot_shrug else R.drawable.mascot_scheme) }
    var celebrate by remember { mutableStateOf(0) }
    val usage = remember { Quota.state(ctx) }
    LaunchedEffect(Unit) {
        shown = true
        Voice.play(ctx, if (pick == null) "v_empty_01" else Voice.quotaKey())
    }

    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xCC2B1305), Color(0xE61C1612)))),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = shown,
            enter = fadeIn(tween(180)) +
                scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(initialOffsetY = { it / 5 }, animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow))
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .systemBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 58.dp)
                            .clip(RoundedCornerShape(34.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0x33FF6A1F), RoundedCornerShape(34.dp))
                            .padding(start = 20.dp, end = 20.dp, top = 64.dp, bottom = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(Tone.quotaTitle(ctx, app), style = T.title.copy(fontSize = 20.sp, lineHeight = 27.sp), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text(Tone.quotaIntro(ctx, Quota.allowanceMin(ctx)), style = T.sub, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Chip(
                            L("আজ ব্যবহৃত ", "Used today ") +
                                bn("${usage.used / 60_000L}/${usage.granted / 60_000L}") +
                                L(" মিনিট", " min")
                        )
                        Spacer(Modifier.height(16.dp))
                        val q = pick
                        if (q == null) {
                            Text("এখনো কোনো প্রশ্ন নেই", style = T.title, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(4.dp))
                            Text("StudyBuddy অ্যাপে গিয়ে প্রশ্ন যোগ করো। তারপর এখানে উত্তর দিয়ে আনলক করতে পারবে।", style = T.sub, textAlign = TextAlign.Center)
                            Spacer(Modifier.height(16.dp))
                            Pill("ঠিক আছে", modifier = Modifier.fillMaxWidth(), filled = false) { onExit() }
                        } else {
                            PopupChallenge(
                                q = q,
                                onOutcome = { ok ->
                                    mood = if (ok) R.drawable.mascot_cool else R.drawable.mascot_facepalm
                                    if (ok) {
                                        celebrate++
                                        Voice.play(ctx, "v_right_01")
                                    } else {
                                        Voice.play(ctx, "v_wrong_01")
                                    }
                                },
                                onSolved = onSolved,
                                onOther = {
                                    pick = LearnStore.pickChallenge(ctx, null, q.id)
                                    mood = R.drawable.mascot_think
                                },
                                onExit = onExit
                            )
                        }
                    }
                    Mascot(mood, 118.dp, Modifier.align(Alignment.TopCenter))
                }
            }
        }
        if (celebrate > 0) Confetti(celebrate)
    }
}

@Composable
private fun GradButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .pressable(onClick = onClick)
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.horizontalGradient(listOf(Color(0xFFFF8A3D), Orange))),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = T.title.copy(color = Color.White))
    }
}

@Composable
private fun PopupChallenge(
    q: Question,
    onOutcome: (Boolean) -> Unit,
    onSolved: () -> Unit,
    onOther: () -> Unit,
    onExit: () -> Unit
) {
    val ctx = LocalContext.current
    var input by remember(q.id) { mutableStateOf("") }
    var hintOn by remember(q.id) { mutableStateOf(false) }
    var revealOn by remember(q.id) { mutableStateOf(false) }
    var hintCounted by remember(q.id) { mutableStateOf(false) }
    var solved by remember(q.id) { mutableStateOf(false) }
    var error by remember(q.id) { mutableStateOf<String?>(null) }

    fun countHint() {
        if (!hintCounted) {
            hintCounted = true
            LearnStore.recordHint(ctx, q.id)
        }
    }

    fun check() {
        val ok = Answers.matches(input, q.a)
        LearnStore.recordAttempt(ctx, q.id, ok)
        Fx.play(ctx, if (ok) R.raw.ding else R.raw.emotional_damage)
        onOutcome(ok)
        if (ok) solved = true else error = Tone.wrong(ctx)
    }

    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(OrangeSoft).padding(horizontal = 10.dp, vertical = 4.dp)) {
            Text(q.subject, style = T.label.copy(color = Orange, fontWeight = FontWeight.SemiBold))
        }
        Spacer(Modifier.height(10.dp))
        Formula(q.q, T.title.copy(fontSize = 19.sp, lineHeight = 28.sp))

        if (hintOn) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color(0xFFFFF7E0)).padding(12.dp)) {
                Text("💡 " + L("সংকেত", "Hint"), style = T.label.copy(color = Sub))
                Formula(q.hint.ifBlank { L("এই প্রশ্নে সংকেত লেখা নেই", "No hint written for this question") }, T.body)
            }
        }
        if (revealOn) {
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(OrangeSoft).padding(12.dp)) {
                Text(L("উত্তর", "Answer"), style = T.label.copy(color = Orange))
                Formula(q.a, T.title.copy(fontSize = 18.sp, color = Orange, fontWeight = FontWeight.Bold))
            }
        }
        Spacer(Modifier.height(14.dp))

        if (solved) {
            Text(Tone.right(ctx), style = T.title.copy(color = Color(0xFF2E7D32)))
            Spacer(Modifier.height(12.dp))
            GradButton(L("আনলক করো", "Unlock")) { onSolved() }
        } else {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    error = null
                },
                label = { Text(L("তোমার উত্তর", "Your answer")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { check() }),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange)
            )
            error?.let {
                Spacer(Modifier.height(6.dp))
                Text(it, style = T.sub.copy(color = Color(0xFFC62828)))
            }
            Spacer(Modifier.height(12.dp))
            GradButton(L("যাচাই করো", "Check")) { check() }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(L("সংকেত", "Hint"), modifier = Modifier.weight(1f), filled = false) {
                    hintOn = true
                    countHint()
                }
                Pill(L("উত্তর দেখাও", "Show answer"), modifier = Modifier.weight(1f), filled = false) {
                    revealOn = true
                    countHint()
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(L("অন্য প্রশ্ন", "Another question"), modifier = Modifier.weight(1f), filled = false) { onOther() }
                Pill(L("পরে", "Later"), modifier = Modifier.weight(1f), filled = false) { onExit() }
            }
        }
    }
}

/** সঠিক উত্তরে রঙিন কনফেটি */
@Composable
private fun Confetti(trigger: Int) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(1100))
    }
    val colors = remember { listOf(Color(0xFFFF6A1F), Color(0xFFFFC107), Color(0xFF4CAF50), Color(0xFF42A5F5), Color(0xFFE91E63)) }
    val seeds = remember(trigger) {
        List(40) { Triple(kotlin.random.Random.nextFloat(), kotlin.random.Random.nextFloat(), kotlin.random.Random.nextFloat()) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val p = progress.value
        if (p < 1f) {
            val cx = size.width / 2f
            val cy = size.height * 0.34f
            val ease = 1f - (1f - p) * (1f - p)
            seeds.forEachIndexed { i, s ->
                val ang = (-160f + 140f * s.first) * (Math.PI.toFloat() / 180f)
                val dist = (180f + 420f * s.second) * ease
                val x = cx + cos(ang) * dist
                val y = cy + sin(ang) * dist + p * p * 460f
                drawCircle(
                    color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                    radius = 6f + s.third * 9f,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
private fun DashboardPart(lvm: LearnVm) {
    val ctx = LocalContext.current
    val qs = lvm.questions
    val attempted = qs.filter { it.attempts > 0 }
    val avg = if (attempted.isEmpty()) 0 else attempted.map { it.mastery() }.average().toInt()
    val totalCorrect = qs.sumOf { it.correct }
    val totalWrong = qs.sumOf { it.wrong }
    val totalHints = qs.sumOf { it.hints }
    var detail by remember { mutableStateOf<Question?>(null) }
    var auto by remember { mutableStateOf(StudyWidget.autoEnabled(ctx)) }
    var importOpen by remember { mutableStateOf(false) }

    val dueNow = qs.count { it.isDue(System.currentTimeMillis()) }
    SbCard {
        Text("রিভিউ (স্পেসড রিপিটিশন)", style = T.title)
        Text(L(bn(dueNow) + "টি প্রশ্ন এখন রিভিউর জন্য তৈরি", "$dueNow questions are due for review now"), style = T.body.copy(color = Orange, fontWeight = FontWeight.Medium))
        Text(
            L(
                "সঠিক উত্তরে প্রশ্ন ১, ২, ৪, ৮… দিন পর আবার আসে। ভুল হলে ১০ মিনিট পর।",
                "A correct answer brings a question back after 1, 2, 4, 8… days. A wrong one comes back in 10 minutes."
            ),
            style = T.sub
        )
    }
    Spacer(Modifier.height(14.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(bn(qs.size), "মোট প্রশ্ন", Modifier.weight(1f))
        StatTile(bn(totalCorrect), "সঠিক উত্তর", Modifier.weight(1f))
        StatTile(bn(totalWrong), "ভুল উত্তর", Modifier.weight(1f))
    }
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile(bn(avg) + "%", "গড় আয়ত্ত", Modifier.weight(1f))
        StatTile(bn(totalHints), "সংকেত নেওয়া", Modifier.weight(1f))
        StatTile(bn(qs.count { it.isMastered() }), "আয়ত্তে", Modifier.weight(1f))
    }
    Spacer(Modifier.height(14.dp))

    SbCard {
        Text("বিষয়ভিত্তিক অগ্রগতি", style = T.title)
        Spacer(Modifier.height(10.dp))
        if (lvm.subjects.isEmpty()) Text("কোনো বিষয় নেই।", style = T.sub)
        lvm.subjects.forEach { s ->
            val list = qs.filter { it.subject == s }
            val att = list.filter { it.attempts > 0 }
            val m = if (att.isEmpty()) 0 else att.map { it.mastery() }.average().toInt()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(s, style = T.body, modifier = Modifier.weight(1f))
                Text(L(bn("${list.size} প্রশ্ন · গড় $m%"), "${list.size} questions · avg $m%"), style = T.label.copy(color = Sub))
            }
            Spacer(Modifier.height(6.dp))
            ProgressBar(m / 100f)
            Spacer(Modifier.height(12.dp))
        }
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("আয়ত্তে আছে", style = T.title)
        val mastered = qs.filter { it.isMastered() }
        if (mastered.isEmpty()) Text("এখনো কোনো প্রশ্ন পুরোপুরি আয়ত্তে আসেনি।", style = T.sub)
        mastered.forEach { q -> QuestionRow(q) { detail = q } }
        Spacer(Modifier.height(14.dp))
        Text("কঠিন মনে হচ্ছে", style = T.title)
        val struggling = qs.filter { it.isStruggling() }
        if (struggling.isEmpty()) Text("কঠিন প্রশ্ন নেই। ভালো যাচ্ছে!", style = T.sub)
        struggling.forEach { q -> QuestionRow(q) { detail = q } }
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("হোম স্ক্রিন উইজেট", style = T.title)
        Text(
            "ফোনের হোম স্ক্রিনে ফাঁকা জায়গায় চেপে ধরো → Widgets → StudyBuddy যোগ করো। উইজেটে র‍্যান্ডম প্রশ্ন আসে, 'উত্তর দেখো' চাপলে উত্তর দেখা যায়।",
            style = T.sub
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("অটো নতুন সাজানো (প্রতি ৩০ মিনিটে)", style = T.body, modifier = Modifier.weight(1f))
            SbSwitch(auto) {
                auto = it
                StudyWidget.setAuto(ctx, it)
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    SbCard {
        Text("ব্যাকআপ", style = T.title)
        Text(
            "সব প্রশ্ন ক্লিপবোর্ডে কপি করে কোথাও রেখে দাও। দরকারে পেস্ট করে ফিরিয়ে আনো। কিছু মুছে যায় না, শুধু নতুন যোগ হয়।",
            style = T.sub
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("কপি করো", modifier = Modifier.weight(1f)) {
                val cm = ctx.getSystemService(ClipboardManager::class.java)
                cm.setPrimaryClip(ClipData.newPlainText("StudyBuddy", LearnStore.exportJson(ctx)))
                toast(ctx, L("${qs.size}টি প্রশ্ন ক্লিপবোর্ডে কপি হয়েছে", "${qs.size} questions copied to clipboard"))
            }
            Pill("শেয়ার", modifier = Modifier.weight(1f), filled = false) {
                val send = Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_TEXT, LearnStore.exportJson(ctx))
                ctx.startActivity(Intent.createChooser(send, "ব্যাকআপ পাঠাও").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            Pill("পেস্ট করে আনো", modifier = Modifier.weight(1f), filled = false) { importOpen = true }
        }
    }
    if (importOpen) {
        ImportDialog(lvm = lvm, onDismiss = { importOpen = false })
    }

    detail?.let { d ->
        QuestionDetail(
            q = qs.firstOrNull { it.id == d.id } ?: d,
            onEdit = null,
            onChanged = { lvm.reload() },
            onDismiss = { detail = null }
        )
    }
}

@Composable
private fun QuestionRow(q: Question, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .pressable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(Latex.plain(q.q), style = T.body, maxLines = 2)
            Text(q.subject + " · " + bn("${q.mastery()}%"), style = T.label.copy(color = Sub))
        }
    }
}

@Composable
private fun ImportDialog(lvm: LearnVm, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = Color.White,
        title = { Text("ব্যাকআপ ইমপোর্ট", style = T.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("কপি করা ব্যাকআপের লেখা এখানে পেস্ট করো।", style = T.sub)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
                    )
                )
                Pill("ক্লিপবোর্ড থেকে বসাও", filled = false) {
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    val clip = cm.primaryClip
                    if (clip != null && clip.itemCount > 0) {
                        text = clip.getItemAt(0).text?.toString() ?: ""
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val n = LearnStore.importJson(ctx, text)
                if (n < 0) {
                    toast(ctx, "লেখাটা সঠিক ব্যাকআপ নয়।")
                } else {
                    toast(ctx, L("${n}টি নতুন প্রশ্ন যোগ হয়েছে।", "$n new questions added."))
                    lvm.reload()
                    onDismiss()
                }
            }) { Text("ইমপোর্ট", style = T.title.copy(color = Orange)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("বাতিল", style = T.body.copy(color = Sub)) }
        }
    )
}
