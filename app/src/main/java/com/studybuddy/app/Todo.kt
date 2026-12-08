package com.studybuddy.app

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject

data class Todo(val id: Long, val title: String, val done: Boolean)

/** করণীয় তালিকা (জিম, প্রাইভেট, বাজার…)। ফোনেই সংরক্ষিত, ইন্টারনেট লাগে না। */
object TodoStore {
    private fun p(c: Context) = c.getSharedPreferences("todo", Context.MODE_PRIVATE)

    fun all(c: Context): List<Todo> {
        val raw = p(c).getString("items", "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Todo(o.getLong("id"), o.getString("t"), o.optBoolean("d", false))
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun save(c: Context, list: List<Todo>) {
        val a = JSONArray()
        list.forEach { a.put(JSONObject().put("id", it.id).put("t", it.title).put("d", it.done)) }
        p(c).edit().putString("items", a.toString()).apply()
        TodoWidget.refreshAll(c)
    }

    fun add(c: Context, title: String) {
        val t = title.trim()
        if (t.isEmpty()) return
        save(c, all(c) + Todo(System.currentTimeMillis(), t, false))
    }

    fun toggle(c: Context, id: Long) {
        save(c, all(c).map { if (it.id == id) it.copy(done = !it.done) else it })
    }

    fun rename(c: Context, id: Long, title: String) {
        val t = title.trim()
        if (t.isEmpty()) return
        save(c, all(c).map { if (it.id == id) it.copy(title = t) else it })
    }

    fun delete(c: Context, id: Long) {
        save(c, all(c).filter { it.id != id })
    }

    fun clearDone(c: Context) {
        save(c, all(c).filter { !it.done })
    }
}

@Composable
fun TodoScreen(vm: AppVm) {
    val ctx = LocalContext.current
    var version by remember { mutableStateOf(0) }
    val items = remember(vm.now / 3000, version) { TodoStore.all(ctx) }
    var text by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Todo?>(null) }
    var editText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Todo?>(null) }
    var clearing by remember { mutableStateOf(false) }
    val done = items.count { it.done }

    Header("করণীয়", "ছোট ছোট কাজ গুছিয়ে রাখো")

    SbCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(bn("$done/${items.size}") + " কাজ শেষ", style = T.title, modifier = Modifier.weight(1f))
            if (items.isNotEmpty()) {
                Text(bn(done * 100 / items.size) + "%", style = T.title.copy(color = Orange))
            }
        }
        Spacer(Modifier.height(8.dp))
        ProgressBar(if (items.isEmpty()) 0f else done.toFloat() / items.size.toFloat())
    }

    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            singleLine = true,
            label = { Text("নতুন কাজ") },
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Orange, focusedLabelColor = Orange, cursorColor = Orange
            )
        )
        Pill("যোগ") {
            if (text.isNotBlank()) {
                TodoStore.add(ctx, text)
                text = ""
                version++
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        listOf("জিমে যাওয়া", "প্রাইভেট", "বাজার", "নামাজ", "ব্যায়াম", "অ্যাসাইনমেন্ট").forEach { s ->
            Pill(s, filled = false, compact = false) { text = s }
        }
    }
    Spacer(Modifier.height(14.dp))

    if (items.isEmpty()) {
        SbCard {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Mascot(R.drawable.mascot_smug, 100.dp)
                Spacer(Modifier.height(8.dp))
                Text("কোনো কাজ নেই", style = T.title)
                Text("ওপরে লিখে যোগ করো। উইজেটেও দেখতে পাবে।", style = T.sub, textAlign = TextAlign.Center)
            }
        }
    }

    items.sortedBy { it.done }.forEach { t ->
        SbCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .pressable {
                            TodoStore.toggle(ctx, t.id)
                            if (!t.done) Fx.play(ctx, R.raw.ding)
                            version++
                        }
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (t.done) Orange else OrangeSoft),
                    contentAlignment = Alignment.Center
                ) {
                    if (t.done) Text("✓", style = T.label.copy(color = Color.White))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    t.title,
                    style = T.body.copy(
                        color = if (t.done) Sub else Ink,
                        textDecoration = if (t.done) TextDecoration.LineThrough else null
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .pressable {
                            editing = t
                            editText = t.title
                        }
                )
                Box(Modifier.pressable { deleting = t }.padding(6.dp)) {
                    Icon(Icons.Rounded.Delete, "মুছো", tint = Sub, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    if (done > 0) {
        Spacer(Modifier.height(6.dp))
        Pill("সম্পন্ন কাজগুলো মুছে ফেলো", modifier = Modifier.fillMaxWidth(), filled = false) { clearing = true }
    }

    editing?.let { e ->
        AlertDialog(
            onDismissRequest = { editing = null },
            shape = RoundedCornerShape(30.dp),
            containerColor = Color.White,
            title = { Text("কাজ বদলাও", style = T.title) },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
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
                    if (editText.isNotBlank()) {
                        TodoStore.rename(ctx, e.id, editText)
                        version++
                        editing = null
                    }
                }) { Text("সেভ", style = T.title.copy(color = Orange)) }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text("বাতিল", style = T.body.copy(color = Sub)) }
            }
        )
    }
    deleting?.let { d ->
        ConfirmDialog(
            title = "কাজ মুছবে?",
            text = "\"${d.title}\" মুছে যাবে।",
            confirmLabel = "মুছো",
            onConfirm = {
                TodoStore.delete(ctx, d.id)
                version++
                deleting = null
            },
            onDismiss = { deleting = null }
        )
    }
    if (clearing) {
        ConfirmDialog(
            title = "সম্পন্ন কাজ মুছবে?",
            text = "টিক দেওয়া সব কাজ তালিকা থেকে চলে যাবে।",
            confirmLabel = "মুছো",
            onConfirm = {
                TodoStore.clearDone(ctx)
                version++
                clearing = false
            },
            onDismiss = { clearing = false }
        )
    }
}
