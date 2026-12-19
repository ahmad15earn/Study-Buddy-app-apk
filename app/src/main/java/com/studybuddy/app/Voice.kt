package com.studybuddy.app

import android.content.Context
import android.media.MediaPlayer

/** ElevenLabs-এর ভয়েস লাইন (res/raw/v_*.mp3)। অ্যালার্টে কতবার ধরা হয়েছে সে অনুযায়ী ধীরে ধীরে রাগ বাড়ে। */
object Voice {
    fun play(c: Context, key: String, onDone: () -> Unit = {}): MediaPlayer? {
        val id = c.resources.getIdentifier(key, "raw", c.packageName)
        if (id == 0) {
            onDone()
            return null
        }
        return try {
            val mp = MediaPlayer.create(c, id)
            if (mp == null) {
                onDone()
                null
            } else {
                mp.setOnCompletionListener {
                    it.release()
                    onDone()
                }
                mp.start()
                mp
            }
        } catch (e: Exception) {
            onDone()
            null
        }
    }

    fun quotaKey(): String = listOf("v_quota_01", "v_quota_02", "v_quota_03", "v_quota_04").random()
    fun startKey(): String = listOf("v_start_01", "v_start_02", "v_start_04", "v_start_05").random()
    fun endKey(): String = listOf("v_end_01", "v_end_02", "v_end_04", "v_end_05").random()

    /** n = আজকের কততম অ্যালার্ট */
    fun alertKey(n: Int): String = when {
        n <= 1 -> "v_alert_01"
        n == 2 -> listOf("v_alert_02", "v_alert_03").random()
        n == 3 -> "v_alert_05"
        n == 4 -> "v_alert_06"
        n == 5 -> "v_alert_07"
        n == 6 -> "v_alert_08"
        else -> listOf("v_alert_06", "v_alert_07", "v_alert_08", "v_alert_09").random()
    }
}
