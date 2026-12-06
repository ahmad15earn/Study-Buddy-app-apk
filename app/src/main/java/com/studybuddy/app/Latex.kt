package com.studybuddy.app

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** সূত্রের গাছ: সাধারণ লেখা, ভগ্নাংশ, মূল। */
sealed class LSeg
data class LTxt(val s: String, val kind: Int) : LSeg()       // kind: 0 সাধারণ, 1 ঘাত (^), 2 নিম্ন সূচক (_)
data class LFrac(val num: List<LSeg>, val den: List<LSeg>) : LSeg()
data class LRoot(val body: List<LSeg>) : LSeg()

/**
 * LaTeX-এর সীমিত সাবসেট: x^{2}, x_{i}, \frac{a}{b}, \sqrt{x}, গ্রিক ও গাণিতিক চিহ্ন।
 * পূর্ণ LaTeX নয়। অচেনা কমান্ড বাদ যায়।
 */
object Latex {
    private val SYM = mapOf(
        "cdot" to "·", "times" to "×", "div" to "÷", "pm" to "±", "mp" to "∓",
        "pi" to "π", "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
        "Delta" to "Δ", "theta" to "θ", "lambda" to "λ", "mu" to "μ", "sigma" to "σ",
        "Sigma" to "Σ", "omega" to "ω", "Omega" to "Ω", "phi" to "φ", "rho" to "ρ",
        "epsilon" to "ε", "infty" to "∞", "le" to "≤", "leq" to "≤", "ge" to "≥", "geq" to "≥",
        "neq" to "≠", "approx" to "≈", "degree" to "°", "to" to "→", "rightarrow" to "→",
        "sum" to "Σ", "circ" to "°"
    )

    fun symbol(cmd: String): String = SYM[cmd] ?: ""
    fun isFormula(s: String): Boolean = s.any { it == '\\' || it == '^' || it == '_' }
    fun parse(s: String): List<LSeg> = LParser(s).parseAll()
    fun plain(s: String): String = flatten(parse(s))

    private fun flatten(list: List<LSeg>): String = list.joinToString("") { seg ->
        when (seg) {
            is LTxt -> when (seg.kind) {
                1 -> "^" + seg.s
                2 -> "_" + seg.s
                else -> seg.s
            }
            is LFrac -> "(" + flatten(seg.num) + ")/(" + flatten(seg.den) + ")"
            is LRoot -> "√(" + flatten(seg.body) + ")"
        }
    }
}

private class LParser(private val s: String) {
    private var i = 0

    fun parseAll(): List<LSeg> = parseUntil(null)

    private fun parseUntil(stop: Char?): List<LSeg> {
        val out = mutableListOf<LSeg>()
        val buf = StringBuilder()
        fun flush() {
            if (buf.isNotEmpty()) {
                out.add(LTxt(buf.toString(), 0))
                buf.clear()
            }
        }
        while (i < s.length) {
            val ch = s[i]
            if (stop != null && ch == stop) {
                i++
                break
            }
            when (ch) {
                '\\' -> {
                    i++
                    val start = i
                    while (i < s.length && s[i].isLetter()) i++
                    val cmd = when {
                        i > start -> s.substring(start, i)
                        i < s.length -> s[i++].toString()
                        else -> ""
                    }
                    when (cmd) {
                        "frac" -> {
                            flush()
                            val n = group()
                            val d = group()
                            out.add(LFrac(n, d))
                        }
                        "sqrt" -> {
                            flush()
                            out.add(LRoot(group()))
                        }
                        else -> buf.append(Latex.symbol(cmd))
                    }
                }
                '^', '_' -> {
                    i++
                    flush()
                    val kind = if (ch == '^') 1 else 2
                    val body: List<LSeg> = if (peekNonSpace() == '{') group() else listOf(LTxt(readChar(), 0))
                    out.addAll(body.map { if (it is LTxt) it.copy(kind = kind) else it })
                }
                '{', '}' -> i++
                else -> {
                    buf.append(ch)
                    i++
                }
            }
        }
        flush()
        return out
    }

    private fun peekNonSpace(): Char? {
        var j = i
        while (j < s.length && s[j] == ' ') j++
        return if (j < s.length) s[j] else null
    }

    private fun readChar(): String {
        while (i < s.length && s[i] == ' ') i++
        return if (i < s.length) s[i++].toString() else ""
    }

    private fun group(): List<LSeg> {
        while (i < s.length && s[i] == ' ') i++
        if (i < s.length && s[i] == '{') {
            i++
            return parseUntil('}')
        }
        return listOf(LTxt(readChar(), 0))
    }
}

/** সূত্রসহ লেখা দেখায়। সূত্র না থাকলে সাধারণ Text। */
@Composable
fun Formula(text: String, style: TextStyle = T.body, modifier: Modifier = Modifier) {
    if (!Latex.isFormula(text)) {
        Text(text, style = style, modifier = modifier)
        return
    }
    val segs = remember(text) { Latex.parse(text) }
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SegRow(segs, style)
    }
}

@Composable
private fun SegRow(segs: List<LSeg>, style: TextStyle) {
    var k = 0
    while (k < segs.size) {
        val seg = segs[k]
        if (seg is LTxt) {
            val run = mutableListOf<LTxt>()
            while (k < segs.size && segs[k] is LTxt) {
                run.add(segs[k] as LTxt)
                k++
            }
            Text(annotate(run, style), style = style)
        } else {
            when (seg) {
                is LFrac -> FracView(seg, style)
                is LRoot -> RootView(seg, style)
                else -> {}
            }
            k++
        }
    }
}

private fun annotate(run: List<LTxt>, style: TextStyle): AnnotatedString {
    val raw = style.fontSize.value
    val base = if (raw.isNaN()) 16f else raw
    val small = (base * 0.72f).sp
    return buildAnnotatedString {
        run.forEach { t ->
            when (t.kind) {
                1 -> withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = small)) { append(t.s) }
                2 -> withStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = small)) { append(t.s) }
                else -> append(t.s)
            }
        }
    }
}

@Composable
private fun FracView(f: LFrac, style: TextStyle) {
    Column(
        Modifier.padding(horizontal = 4.dp).width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) { SegRow(f.num, style) }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Ink))
        Row(verticalAlignment = Alignment.CenterVertically) { SegRow(f.den, style) }
    }
}

@Composable
private fun RootView(r: LRoot, style: TextStyle) {
    Row(verticalAlignment = Alignment.Top) {
        Text("√", style = style)
        Row(
            Modifier.drawBehind {
                drawLine(color = Ink, start = Offset(0f, 0f), end = Offset(size.width, 0f), strokeWidth = 1.dp.toPx())
            }
        ) { SegRow(r.body, style) }
    }
}
