package com.studybuddy.app

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.Calendar

class AppVm(private val c: Context) {
    var guardOn by mutableStateOf(Store.guardOn(c))
    var manualEnd by mutableLongStateOf(Store.manualEnd(c))
    var now by mutableLongStateOf(System.currentTimeMillis())
    var schedules by mutableStateOf(Store.schedules(c))
    var blocked by mutableStateOf(Store.blocked(c))
    var motionOn by mutableStateOf(Store.motionOn(c))
    var sensitivity by mutableIntStateOf(Store.sensitivity(c))
    var soundMode by mutableStateOf(Store.soundMode(c))
    var soundName by mutableStateOf(Store.soundName(c))
    var recording by mutableStateOf(false)
    var previewing by mutableStateOf(false)
    var a11y by mutableStateOf(false)
    var overlay by mutableStateOf(false)
    var notif by mutableStateOf(true)
    var onboarded by mutableStateOf(Store.onboarded(c))
    var todayMin by mutableIntStateOf(Store.todayFocusMin(c))
    var todayBlocks by mutableIntStateOf(Store.todayBlocks(c))
    var todayAlerts by mutableIntStateOf(Store.todayAlerts(c))
    var week by mutableStateOf(Store.week(c))
    var manualTotal by mutableLongStateOf(Store.manualTotal(c))

    private var recorder: MediaRecorder? = null
    private var preview: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())

    val manualRunning: Boolean get() = manualEnd > now

    fun refreshStats() {
        todayMin = Store.todayFocusMin(c)
        todayBlocks = Store.todayBlocks(c)
        todayAlerts = Store.todayAlerts(c)
        week = Store.week(c)
    }

    fun finishOnboarding() {
        Store.setOnboarded(c, true)
        onboarded = true
        toggleGuard(true)
    }

    fun showTutorial() {
        onboarded = false
    }

    fun refresh() {
        refreshStats()
        guardOn = Store.guardOn(c)
        manualEnd = Store.manualEnd(c)
        a11y = Perms.accessibility(c)
        overlay = Perms.overlay(c)
        notif = Perms.notif(c)
        FocusService.instance?.stopAlert()
        if (guardOn || Store.manualEnd(c) > System.currentTimeMillis()) {
            try {
                FocusService.start(c)
            } catch (_: Exception) {
            }
        }
    }

    // ---- focus
    fun toggleGuard(on: Boolean) {
        Store.setGuardOn(c, on)
        guardOn = on
        if (on) FocusService.start(c) else if (!manualRunning) FocusService.stop(c)
    }

    fun startManual(minutes: Int) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        Store.setManualEnd(c, end)
        manualEnd = end
        Store.setManualTotal(c, minutes * 60_000L)
        manualTotal = minutes * 60_000L
        now = System.currentTimeMillis()
        Store.setGuardOn(c, true)
        guardOn = true
        FocusService.start(c)
    }

    fun stopManual() {
        Store.setManualEnd(c, 0L)
        manualEnd = 0L
    }

    fun statusLine(): String {
        Store.activeSchedule(c)?.let { return L("এখন চলছে: ${it.title} (${fmtTime(it.endMin)} পর্যন্ত)", "Running: ${it.title} (until ${fmtTime(it.endMin)})") }
        val cal = Calendar.getInstance()
        val bit = cal.get(Calendar.DAY_OF_WEEK) - 1
        val m = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val next = schedules.filter { it.enabled && (it.days and (1 shl bit)) != 0 && it.startMin > m }
            .minByOrNull { it.startMin }
        return if (next != null) L("পরের রুটিন: ${next.title}, ${fmtTime(next.startMin)}", "Next routine: ${next.title}, ${fmtTime(next.startMin)}") else L("আজ আর কোনো রুটিন নেই", "No more routines today")
    }

    // ---- schedules
    fun addSchedule(title: String, start: Int, end: Int, days: Int) {
        val list = schedules + Schedule(System.currentTimeMillis(), title, start, end, days, true)
        schedules = list
        Store.saveSchedules(c, list)
        if (!guardOn) toggleGuard(true)
    }

    fun deleteSchedule(id: Long) {
        val list = schedules.filter { it.id != id }
        schedules = list
        Store.saveSchedules(c, list)
    }

    fun toggleSchedule(id: Long, on: Boolean) {
        val list = schedules.map { if (it.id == id) it.copy(enabled = on) else it }
        schedules = list
        Store.saveSchedules(c, list)
    }

    // ---- blocklist
    fun setBlocked(pkg: String, on: Boolean) {
        val set = if (on) blocked + pkg else blocked - pkg
        blocked = set
        Store.setBlocked(c, set)
    }

    // ---- motion
    fun setMotion(v: Boolean) {
        motionOn = v
        Store.setMotionOn(c, v)
    }

    fun setSens(v: Int) {
        sensitivity = v
        Store.setSensitivity(c, v)
    }

    // ---- sound
    fun useDefaultSound() {
        stopPreview()
        Store.setSound(c, "default", "", "ডিফল্ট অ্যালার্ম")
        soundMode = "default"
        soundName = "ডিফল্ট অ্যালার্ম"
    }

    fun useRingtone(uri: Uri) {
        stopPreview()
        val name = try {
            RingtoneManager.getRingtone(c, uri)?.getTitle(c) ?: "রিংটোন"
        } catch (_: Exception) {
            "রিংটোন"
        }
        Store.setSound(c, "ringtone", uri.toString(), name)
        soundMode = "ringtone"
        soundName = name
    }

    fun useUpload(uri: Uri) {
        stopPreview()
        try {
            var name = "আপলোড করা অডিও"
            c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) name = it.getString(0) ?: name
            }
            val out = File(c.filesDir, "alert_upload")
            c.contentResolver.openInputStream(uri)?.use { i ->
                out.outputStream().use { o -> i.copyTo(o) }
            }
            Store.setSound(c, "file", out.absolutePath, name)
            soundMode = "file"
            soundName = name
        } catch (_: Exception) {
        }
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= 31) MediaRecorder(c) else MediaRecorder()

    fun startRecording(): Boolean {
        stopPreview()
        return try {
            val out = File(c.filesDir, "alert_record.m4a")
            val r = newRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(out.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recording = true
            true
        } catch (e: Exception) {
            try {
                recorder?.release()
            } catch (_: Exception) {
            }
            recorder = null
            recording = false
            false
        }
    }

    fun stopRecording() {
        val r = recorder ?: return
        try {
            r.stop()
        } catch (_: Exception) {
        }
        try {
            r.release()
        } catch (_: Exception) {
        }
        recorder = null
        recording = false
        val out = File(c.filesDir, "alert_record.m4a")
        if (out.exists() && out.length() > 0) {
            Store.setSound(c, "file", out.absolutePath, "আমার রেকর্ডিং")
            soundMode = "file"
            soundName = "আমার রেকর্ডিং"
        }
    }

    fun togglePreview() {
        if (previewing) {
            stopPreview()
            return
        }
        preview = AlertSound.player(c, false)
        if (preview != null) {
            previewing = true
            handler.postDelayed({ stopPreview() }, 6000)
        }
    }

    fun stopPreview() {
        handler.removeCallbacksAndMessages(null)
        try {
            preview?.stop()
        } catch (_: Exception) {
        }
        try {
            preview?.release()
        } catch (_: Exception) {
        }
        preview = null
        previewing = false
    }
}

fun fmtTime(m: Int): String {
    val h = m / 60
    val mm = m % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    if (Lang.isEn) return "%d:%02d %s".format(h12, mm, if (h < 12) "AM" else "PM")
    val period = when {
        h < 4 -> "রাত"
        h < 12 -> "সকাল"
        h < 15 -> "দুপুর"
        h < 18 -> "বিকাল"
        h < 20 -> "সন্ধ্যা"
        else -> "রাত"
    }
    return bn("$period %d:%02d".format(h12, mm))
}
