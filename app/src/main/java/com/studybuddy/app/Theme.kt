package com.studybuddy.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
    val display = TextStyle(fontSize = 34.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.7).sp, color = Ink)
    val title = TextStyle(fontSize = 19.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp, color = Ink)
    val body = TextStyle(fontSize = 15.sp, lineHeight = 24.sp, color = Ink)
    val sub = TextStyle(fontSize = 13.sp, lineHeight = 20.sp, color = Sub)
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
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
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
@Composable
fun Mascot(res: Int, size: Dp, modifier: Modifier = Modifier) {
    val sc = remember(res) { Animatable(0.82f) }
    LaunchedEffect(res) {
        sc.snapTo(0.82f)
        sc.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
    }
    Image(
        painter = painterResource(res),
        contentDescription = null,
        modifier = modifier
            .height(size)
            .scale(sc.value)
    )
}
