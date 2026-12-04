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
        "com.instagram.android", "com.instagram.lite",
        "com.facebook.katana", "com.facebook.lite",
        "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go",
        "com.twitter.android", "com.twitter.android.lite",
        "com.google.android.youtube"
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
    fun blocked(c: Context): Set<String> =
        p(c).getStringSet("blocked", null)?.toSet() ?: defaultBlocked

    fun setBlocked(c: Context, set: Set<String>) =
        p(c).edit().putStringSet("blocked", HashSet(set)).apply()

    // ---- motion alert
    fun motionOn(c: Context) = p(c).getBoolean("motion", true)
    fun setMotionOn(c: Context, v: Boolean) = p(c).edit().putBoolean("motion", v).apply()
    fun sensitivity(c: Context) = p(c).getInt("sens", 85)
    fun setSensitivity(c: Context, v: Int) = p(c).edit().putInt("sens", v).apply()

    // ---- sound: mode = default | ringtone | file
    fun soundMode(c: Context) = p(c).getString("sound_mode", "default") ?: "default"
    fun soundValue(c: Context) = p(c).getString("sound_value", "") ?: ""
    fun soundName(c: Context) = p(c).getString("sound_name", "ডিফল্ট অ্যালার্ম") ?: "ডিফল্ট অ্যালার্ম"
    fun setSound(c: Context, mode: String, value: String, name: String) =
        p(c).edit().putString("sound_mode", mode).putString("sound_value", value)
            .putString("sound_name", name).apply()

    fun soundUri(c: Context): Uri {
        val v = soundValue(c)
        return when (soundMode(c)) {
            "ringtone" -> if (v.isNotEmpty()) Uri.parse(v) else defaultAlarm()
            "file" -> if (v.isNotEmpty() && File(v).exists()) Uri.fromFile(File(v)) else defaultAlarm()
            else -> defaultAlarm()
        }
    }

    private fun defaultAlarm(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
}
