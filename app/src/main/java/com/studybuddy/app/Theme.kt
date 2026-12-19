package com.studybuddy.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Orange = Color(0xFFFF6A1F)
val OrangeSoft = Color(0xFFFFE8DA)
val Ink = Color(0xFF1C1612)
val Sub = Color(0xFF8B8279)
val Bg = Color(0xFFF5F2EC)
val Line = Color(0xFFE6E1D8)
val Cream = Color(0xFFFFEFC4)

@Composable
fun StudyBuddyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Orange,
            onPrimary = Color.White,
            background = Bg,
            surface = Color.White,
            onSurface = Ink
        ),
        content = content
    )
}

/** Type scale: big text = tight tracking, small text = slight positive tracking, generous leading for Bangla. */
object T {
    val display = TextStyle(fontSize = 25.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, color = Ink)
    val title = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = Ink)
    val body = TextStyle(fontSize = 14.sp, lineHeight = 22.sp, color = Ink)
    val sub = TextStyle(fontSize = 12.sp, lineHeight = 18.sp, color = Sub)
    val label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp)
    val timer = TextStyle(
        fontSize = 76.sp, lineHeight = 88.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp,
        color = Ink, fontFeatureSettings = "tnum"
    )
}

/** Feedback on press-down (not on release): instant, critically damped spring. */
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val s by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 1f, stiffness = 900f),
        label = "press"
    )
    this
        .scale(s)
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

@Composable
fun SbCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth().appear(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(18.dp), content = content)
    }
}

@Composable
fun SbButton(text: String, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .pressable(onClick = onClick)
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(if (filled) Orange else OrangeSoft),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = T.title.copy(color = if (filled) Color.White else Orange)
        )
    }
}

@Composable
fun SbSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = Orange,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = Color.White,
            uncheckedTrackColor = Line,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

/** Mascot that springs in when it appears. */
/** মাসকট: স্প্রিংয়ে পপ করে আসে, তারপর আস্তে ভেসে থাকে। */
@Composable
fun Mascot(res: Int, size: Dp, modifier: Modifier = Modifier, bob: Boolean = true) {
    val sc = remember(res) { Animatable(0.82f) }
    LaunchedEffect(res) {
        sc.snapTo(0.82f)
        sc.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
    }
    val inf = rememberInfiniteTransition(label = "bob")
    val y by inf.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )
    val dens = LocalDensity.current.density
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = modifier
            .height(size)
            .graphicsLayer {
                translationY = if (bob) y * dens else 0f
                scaleX = sc.value
                scaleY = sc.value
            }
    )
}

/** কার্ড নিচ থেকে নরমভাবে ভেসে ওঠে। */
fun Modifier.appear(): Modifier = composed {
    val a = remember { Animatable(0f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow)) }
    this.graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 40f
    }
}

/** Circular progress ring (like the stopwatch reference) with content in the middle. */
@Composable
fun Ring(progress: Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessLow),
        label = "ring"
    )
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val half = stroke / 2f
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = OrangeSoft, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = Offset(half, half), size = sz, style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            if (p > 0.005f) {
                drawArc(
                    color = Orange, startAngle = -90f, sweepAngle = 360f * p, useCenter = false,
                    topLeft = Offset(half, half), size = sz, style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

@Composable
fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Line)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 14.dp)) {
            Text(value, style = T.title.copy(fontSize = 26.sp, lineHeight = 32.sp, color = Orange))
            Text(label, style = T.sub)
        }
    }
}

/** Seven soft bars, today highlighted. Height animates with a critically-damped spring. */
@Composable
fun WeekBars(data: List<Pair<String, Int>>) {
    val max = maxOf(30, data.maxOfOrNull { it.second } ?: 0)
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        data.forEachIndexed { i, (label, v) ->
            val h by animateDpAsState(
                targetValue = (6 + 84f * v / max).dp,
                animationSpec = spring(dampingRatio = 1f, stiffness = Spring.StiffnessMediumLow),
                label = "bar"
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(38.dp)) {
                Text(if (v > 0) bn("$v") else "", style = T.label.copy(color = Sub, fontSize = 10.sp))
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .width(24.dp)
                        .height(h)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (i == data.lastIndex) Orange else Color(0xFFFFC9A8))
                )
                Spacer(Modifier.height(6.dp))
                Text(label, style = T.label.copy(color = if (i == data.lastIndex) Ink else Sub, fontSize = 11.sp))
            }
        }
    }
}
