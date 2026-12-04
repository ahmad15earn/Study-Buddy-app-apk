package com.studybuddy.app

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

object AlertSound {
    fun player(c: Context, loop: Boolean): MediaPlayer? {
        return try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(c, Store.soundUri(c))
            mp.isLooping = loop
            mp.setOnPreparedListener { it.start() }
            mp.setOnErrorListener { m, _, _ ->
                try {
                    m.release()
                } catch (_: Exception) {
                }
                true
            }
            mp.prepareAsync()
            mp
        } catch (e: Exception) {
            null
        }
    }
}
