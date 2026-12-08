package com.studybuddy.app

import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar

data class Schedule(
    val id: Long,
    val title: String,
    val startMin: Int,
    val endMin: Int,
    val days: Int,
    val enabled: Boolean
)

/** days bitmask: bit (Calendar.DAY_OF_WEEK - 1)  → Sun=0 ... Sat=6 */
object Store {
    private fun p(c: Context) = c.getSharedPreferences("studybuddy", Context.MODE_PRIVATE)

    val defaultBlocked: Set<String> = setOf(
        "com.instagram.android", "com.instagram.lite", "com.instagram.barcelona",
        "com.facebook.katana", "com.facebook.lite",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go",
        "com.twitter.android", "com.twitter.android.lite",
        "com.google.android.youtube",
        "com.snapchat.android", "com.reddit.frontpage", "com.pinterest", "com.tumblr",
        "video.like", "com.kwai.video"
    )

    // ---- guard / manual session
    fun guardOn(c: Context) = p(c).getBoolean("guard", false)
    fun setGuardOn(c: Context, v: Boolean) = p(c).edit().putBoolean("guard", v).apply()
    fun manualEnd(c: Context) = p(c).getLong("manual_end", 0L)
    fun setManualEnd(c: Context, v: Long) = p(c).edit().putLong("manual_end", v).apply()

    // ---- schedules
    fun schedules(c: Context): List<Schedule> {
        return try {
            val a = JSONArray(p(c).getString("schedules", "[]") ?: "[]")
            (0 until a.length()).map {
                val o = a.getJSONObject(it)
                Schedule(
                    o.getLong("id"), o.getString("title"), o.getInt("start"),
                    o.getInt("end"), o.getInt("days"), o.getBoolean("on")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveSchedules(c: Context, list: List<Schedule>) {
        val a = JSONArray()
        list.forEach {
            a.put(
                JSONObject().put("id", it.id).put("title", it.title).put("start", it.startMin)
                    .put("end", it.endMin).put("days", it.days).put("on", it.enabled)
            )
        }
        p(c).edit().putString("schedules", a.toString()).apply()
    }

    fun isActive(s: Schedule, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!s.enabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val bit = cal.get(Calendar.DAY_OF_WEEK) - 1
        if (s.days and (1 shl bit) == 0) return false
        val m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (s.endMin > s.startMin) m >= s.startMin && m < s.endMin
        else m >= s.startMin || m < s.endMin
    }

    fun activeSchedule(c: Context): Schedule? = schedules(c).firstOrNull { isActive(it) }

    fun focusActive(c: Context): Boolean {
        if (manualEnd(c) > System.currentTimeMillis()) return true
        return guardOn(c) && activeSchedule(c) != null
    }

    // ---- blocked apps
    /** শুধু সোশ্যাল মিডিয়া, স্বয়ংক্রিয়। ব্যবহারকারী বদলাতে পারে না। */
    fun blocked(c: Context): Set<String> = defaultBlocked

    fun setBlocked(c: Context, set: Set<String>) =
        p(c).edit().putStringSet("blocked", HashSet(set)).apply()

    // ---- motion alert
    fun motionOn(c: Context) = p(c).getBoolean("motion", true)
    fun setMotionOn(c: Context, v: Boolean) = p(c).edit().putBoolean("motion", v).apply()
    /** স্থির, বদলানো যায় না */
    fun sensitivity(c: Context): Int = 90
    fun setSensitivity(c: Context, v: Int) = p(c).edit().putInt("sens", v).apply()

    // ---- onboarding
    fun onboarded(c: Context) = p(c).getBoolean("onboarded", false)
    fun setOnboarded(c: Context, v: Boolean) = p(c).edit().putBoolean("onboarded", v).apply()

    fun manualTotal(c: Context) = p(c).getLong("manual_total", 25 * 60_000L)
    fun setManualTotal(c: Context, v: Long) = p(c).edit().putLong("manual_total", v).apply()

    // ---- daily stats (focus seconds, blocks, alerts) keyed by yyyyMMdd
    private fun dayKey(offset: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -offset)
        return "%04d%02d%02d".format(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
    }

    fun addFocusSeconds(c: Context, n: Int) {
        val k = "f_" + dayKey()
        p(c).edit().putLong(k, p(c).getLong(k, 0L) + n).apply()
    }

    fun incBlocks(c: Context) {
        val k = "b_" + dayKey()
        p(c).edit().putInt(k, p(c).getInt(k, 0) + 1).apply()
    }

    fun incAlerts(c: Context) {
        val k = "a_" + dayKey()
        p(c).edit().putInt(k, p(c).getInt(k, 0) + 1).apply()
    }

    fun todayFocusMin(c: Context): Int = (p(c).getLong("f_" + dayKey(), 0L) / 60).toInt()
    fun todayBlocks(c: Context): Int = p(c).getInt("b_" + dayKey(), 0)
    fun todayAlerts(c: Context): Int = p(c).getInt("a_" + dayKey(), 0)

    /** last 7 days, oldest first: (bangla short day name, focus minutes) */
    fun week(c: Context): List<Pair<String, Int>> {
        val names = listOf("রবি", "সোম", "মঙ্গ", "বুধ", "বৃহ", "শুক্র", "শনি")
        return (6 downTo 0).map { off ->
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -off)
            val label = names[cal.get(Calendar.DAY_OF_WEEK) - 1]
            label to (p(c).getLong("f_" + dayKey(off), 0L) / 60).toInt()
        }
    }

    // ---- sound: mode = default | ringtone | file
    fun soundMode(c: Context) = p(c).getString("sound_mode", "default") ?: "default"
    fun soundValue(c: Context) = p(c).getString("sound_value", "") ?: ""
    fun soundName(c: Context) = p(c).getString("sound_name", "ফোনের ডিফল্ট রিংটোন") ?: "ফোনের ডিফল্ট রিংটোন"
    fun setSound(c: Context, mode: String, value: String, name: String) =
        p(c).edit().putString("sound_mode", mode).putString("sound_value", value)
            .putString("sound_name", name).apply()

    fun soundUri(c: Context): Uri {
        val v = soundValue(c)
        return when (soundMode(c)) {
            "ringtone" -> if (v.isNotEmpty()) Uri.parse(v) else defaultAlarm()
            "file" -> if (v.isNotEmpty() && File(v).exists()) Uri.fromFile(File(v)) else defaultAlarm()
            "raw" -> if (v.isNotEmpty()) Uri.parse("android.resource://" + c.packageName + "/raw/" + v) else defaultAlarm()
            "alarm" -> defaultAlarm()
            else -> defaultRingtone()
        }
    }

    private fun defaultRingtone(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: defaultAlarm()

    private fun defaultAlarm(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
}
