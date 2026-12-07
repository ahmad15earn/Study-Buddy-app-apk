package com.studybuddy.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * টিন্ডার-স্টাইল ফ্ল্যাশকার্ড: ডানে সোয়াইপ = জানি, বামে = জানি না, ট্যাপে ফ্লিপ।
 * প্রতিটি সিদ্ধান্ত মাস্টারিতে যায়। ফ্লিপ করে উত্তর দেখলে সেটা সংকেত হিসেবে গোনা হয়।
 */
@Composable
fun FlashPart(lvm: LearnVm) {
    val ctx = LocalContext.current
    var subj by remember { mutableStateOf<String?>(null) }
    var cur by remember { mutableStateOf(LearnStore.pickChallenge(ctx, null, null)) }
    var streak by remember { mutableStateOf(0) }
    var lastRight by remember { mutableStateOf<Boolean?>(null) }
    var msg by remember { mutableStateOf("") }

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
            Text("কার্ড নেই", style = T.title)
            Text("প্রশ্ন ট্যাবে গিয়ে প্রশ্ন যোগ করো।", style = T.sub)
        }
    } else {
        val decide: (Boolean) -> Unit = { know ->
            LearnStore.recordAttempt(ctx, c.id, know)
            Fx.play(ctx, if (know) R.raw.ding else R.raw.emotional_damage)
            streak = if (know) streak + 1 else 0
            lastRight = know
            msg = if (know) Tone.streak(ctx, streak).ifBlank { Tone.right(ctx) } else Tone.wrong(ctx)
            cur = LearnStore.pickChallenge(ctx, subj, c.id)
            lvm.reload()
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Mascot(
                when {
                    lastRight == true -> R.drawable.mascot_smug
                    lastRight == false -> R.drawable.mascot_pray
                    else -> R.drawable.mascot_stern
                },
                64.dp
            )
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("টানা সঠিক: $streak 🔥", style = T.title)
                Text(
                    msg.ifBlank { "ডানে টান = জানি · বামে টান = জানি না · ট্যাপ = ফ্লিপ" },
                    style = T.sub
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SwipeCard(
            q = c,
            onFirstFlip = { LearnStore.recordHint(ctx, c.id) },
            onDecision = decide
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Pill("জানি না ✗", modifier = Modifier.weight(1f), filled = false) { decide(false) }
            Pill("জানি ✓", modifier = Modifier.weight(1f)) { decide(true) }
        }
    }
}

@Composable
private fun SwipeCard(q: Question, onFirstFlip: () -> Unit, onDecision: (Boolean) -> Unit) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val threshold = 120f * density
    val offsetX = remember(q.id) { Animatable(0f) }
    var flipped by remember(q.id) { mutableStateOf(false) }
    var counted by remember(q.id) { mutableStateOf(false) }
    val rot by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "flip"
    )
    val progress = (offsetX.value / threshold).coerceIn(-1f, 1f)

    Box(
        Modifier
            .fillMaxWidth()
            .height(340.dp)
            .graphicsLayer {
                translationX = offsetX.value
                rotationZ = offsetX.value / (30f * density)
            }
            .pointerInput(q.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            if (abs(offsetX.value) > threshold) {
                                val dir = if (offsetX.value > 0f) 1f else -1f
                                offsetX.animateTo(dir * threshold * 4f, tween(220))
                                onDecision(dir > 0f)
                            } else {
                                offsetX.animateTo(0f, spring(dampingRatio = 0.6f))
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offsetX.animateTo(0f) } },
                    onDrag = { change, drag ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + drag.x) }
                    }
                )
            }
            .pressable {
                flipped = !flipped
                if (flipped && !counted) {
                    counted = true
                    onFirstFlip()
                }
            }
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    rotationY = rot
                    cameraDistance = 14f * density
                }
        ) {
            if (rot <= 90f) {
                CardFace(q, back = false, progress = progress)
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    CardFace(q, back = true, progress = progress)
                }
            }
        }
    }
}

@Composable
private fun CardFace(q: Question, back: Boolean, progress: Float) {
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(30.dp))
            .background(if (back) OrangeSoft else Color.White)
            .border(2.dp, Orange, RoundedCornerShape(30.dp))
            .padding(22.dp)
    ) {
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (back) "উত্তর" else q.subject, style = T.label.copy(color = Orange, fontSize = 13.sp))
            Spacer(Modifier.height(10.dp))
            Formula(if (back) q.a else q.q, T.title.copy(fontSize = 22.sp, lineHeight = 32.sp))
            Spacer(Modifier.height(14.dp))
            Text(if (back) "আবার ট্যাপ করলে প্রশ্ন" else "ট্যাপ করে ফ্লিপ করো", style = T.sub)
        }
        if (progress > 0.05f) {
            Text(
                "জানি ✓",
                style = T.title.copy(color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold),
                modifier = Modifier.align(Alignment.TopStart).alpha(progress)
            )
        }
        if (progress < -0.05f) {
            Text(
                "জানি না ✗",
                style = T.title.copy(color = Color(0xFFC62828), fontWeight = FontWeight.Bold),
                modifier = Modifier.align(Alignment.TopEnd).alpha(-progress)
            )
        }
    }
}
