package com.studybuddy.app

private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

/** ইংরেজি অঙ্ক → বাংলা অঙ্ক */
fun bn(s: String): String {
    val sb = StringBuilder(s.length)
    for (ch in s) sb.append(if (ch in '0'..'9') BN_DIGITS[ch - '0'] else ch)
    return sb.toString()
}

fun bn(n: Int): String = bn(n.toString())
fun bn(n: Long): String = bn(n.toString())
