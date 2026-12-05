package com.studybuddy.app

import android.content.Context
import java.util.Calendar

data class QState(val used: Long, val granted: Long, val allow: Int)

/**
 * সোশ্যাল অ্যাপের দৈনিক কোটা।
 * প্রতিদিন শুরুতে granted = allowance। ব্যবহার বাড়ে, কোটা শেষ হলে চ্যালেঞ্জ।
 * সঠিক উত্তরে granted বাড়ে (একই allowance)।
 */
object Quota {
    private const val DEFAULT_MIN = 10
    private fun p(c: Context) = c.getSharedPreferences("quota", Context.MODE_PRIVATE)

    private fun today(): String {
        val cal = Calendar.getInstance()
        return "%04d%02d%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun allowanceMin(c: Context): Int = p(c).getInt("allow_min", DEFAULT_MIN)

    fun setAllowanceMin(c: Context, v: Int) {
        p(c).edit().putInt("allow_min", v.coerceIn(5, 60)).apply()
    }

    private fun roll(c: Context) {
        val pr = p(c)
        if (pr.getString("day", "") != today()) {
            pr.edit()
                .putString("day", today())
                .putLong("used", 0L)
                .putLong("granted", allowanceMin(c) * 60_000L)
                .apply()
        }
    }

    fun state(c: Context): QState {
        roll(c)
        val pr = p(c)
        return QState(pr.getLong("used", 0L), pr.getLong("granted", 0L), allowanceMin(c))
    }

    fun exhausted(c: Context): Boolean {
        val s = state(c)
        return s.used >= s.granted
    }

    fun addUsage(c: Context, ms: Long) {
        roll(c)
        val pr = p(c)
        pr.edit().putLong("used", pr.getLong("used", 0L) + ms).apply()
    }

    fun grant(c: Context) {
        roll(c)
        val pr = p(c)
        pr.edit().putLong("granted", pr.getLong("granted", 0L) + allowanceMin(c) * 60_000L).apply()
    }
}
