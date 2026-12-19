package com.studybuddy.app

import android.app.Notification
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Foreground service: ticks every 3 s, decides if focus time is active,
 * posts mascot notifications and runs the motion / screen-on alert.
 */
class FocusService : Service(), SensorEventListener {

    companion object {
        @Volatile
        var instance: FocusService? = null
        private const val ONGOING_ID = 1
        private const val MASCOT_ID = 2

        fun start(c: Context) {
            ContextCompat.startForegroundService(c, Intent(c, FocusService::class.java))
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, FocusService::class.java))
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var wasActive = false
    private var sensing = false
    private var armedAt = 0L
    private var playing = false
    private var lastMotion = 0L
    private var alertStartedAt = 0L
    private var vibeUntil = 0L
    private var voice: MediaPlayer? = null
    private var lastCheckin = 0L
    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val last = FloatArray(3)
    private var hasLast = false
    private var lastState = ""

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trigger()
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            check()
            handler.postDelayed(this, 3000)
        }
    }

    /** ফোন ৩ সেকেন্ড স্থির থাকলে (বা ৬০ সেকেন্ড পার হলে) অ্যালার্ট থামে। */
    private val stillCheck = object : Runnable {
        override fun run() {
            if (!playing) return
            val now = System.currentTimeMillis()
            if (now - lastMotion >= 3000 || now - alertStartedAt >= 60_000) {
                stopAlert()
            } else {
                handler.postDelayed(this, 400)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        Notifier.ensureChannels(this)
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, f, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = ongoing(L("পাহারায় আছি", "On guard"))
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ONGOING_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ONGOING_ID, n)
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
        return START_STICKY
    }

    private fun ongoing(text: String): Notification {
        return NotificationCompat.Builder(this, Notifier.CH_GUARD)
            .setSmallIcon(R.drawable.ic_stat_sb)
            .setContentTitle("StudyBuddy")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun check() {
        val active = Store.focusActive(this)
        val manual = Store.manualEnd(this) > System.currentTimeMillis()
        val sch = Store.activeSchedule(this)
        val title = if (manual) L("ফোকাস সেশন", "Focus session") else (sch?.title ?: "")

        if (active && !wasActive) {
            armedAt = System.currentTimeMillis() + 10_000
            lastCheckin = System.currentTimeMillis()
            acquireWake()
            Voice.play(this, Voice.startKey())
            if (!manual) Notifier.mascot(this, MASCOT_ID, Mascots.start(this, title))
        } else if (!active && wasActive) {
            stopAlert()
            releaseWake()
            Voice.play(this, Voice.endKey())
            Notifier.mascot(this, MASCOT_ID, Mascots.done(this))
        }
        if (active) Store.addFocusSeconds(this, 3)
        wasActive = active
        if (active && !playing && System.currentTimeMillis() - lastCheckin > 20 * 60_000L) {
            lastCheckin = System.currentTimeMillis()
            Voice.play(this, "v_checkin_01")
        }

        val shouldSense = active && Store.motionOn(this)
        if (shouldSense && !sensing) startSensing()
        if (!shouldSense && sensing) stopSensing()

        val state = if (active) L("$title চলছে", "$title in progress") else L("পাহারায় আছি", "On guard")
        if (state != lastState) {
            lastState = state
            try {
                NotificationManagerCompat.from(this).notify(ONGOING_ID, ongoing(state))
            } catch (_: SecurityException) {
            }
        }
    }

    private fun startSensing() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        hasLast = false
        sm.registerListener(this, acc, SensorManager.SENSOR_DELAY_GAME)
        sensing = true
    }

    private fun stopSensing() {
        val sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        sm.unregisterListener(this)
        sensing = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val x = e.values[0]
        val y = e.values[1]
        val z = e.values[2]
        if (hasLast) {
            val d = abs(x - last[0]) + abs(y - last[1]) + abs(z - last[2])
            if (d > threshold()) {
                val now = System.currentTimeMillis()
                if (now >= vibeUntil) lastMotion = now
                trigger()
            }
        }
        last[0] = x
        last[1] = y
        last[2] = z
        hasLast = true
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    /** sensitivity 0..100 → threshold 1.4 .. 0.1 (m/s², very small movement at 100) */
    private fun threshold(): Float = 1.4f - Store.sensitivity(this) / 100f * 1.3f

    private fun trigger() {
        if (playing) return
        if (!Store.focusActive(this) || !Store.motionOn(this)) return
        if (System.currentTimeMillis() < armedAt) return
        playing = true
        Store.incAlerts(this)
        Notifier.mascot(this, MASCOT_ID, Mascots.alert(this))
        val now = System.currentTimeMillis()
        alertStartedAt = now
        lastMotion = now
        vibrate()
        voice = Voice.play(this, Voice.alertKey(Store.todayAlerts(this))) {
            if (playing && player == null) player = AlertSound.player(this, true)
        }
        handler.postDelayed(stillCheck, 400)
    }

    fun stopAlert() {
        handler.removeCallbacks(stillCheck)
        try {
            voice?.stop()
        } catch (_: Exception) {
        }
        try {
            voice?.release()
        } catch (_: Exception) {
        }
        voice = null
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        try {
            vibrator().cancel()
        } catch (_: Exception) {
        }
        if (playing) armedAt = System.currentTimeMillis() + 3000
        playing = false
    }

    private fun vibrator(): Vibrator {
        return if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    private fun vibrate() {
        vibeUntil = System.currentTimeMillis() + 1200
        try {
            vibrator().vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 600), -1)
            )
        } catch (_: Exception) {
        }
    }

    private fun acquireWake() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "studybuddy:focus").apply {
                acquire(4 * 60 * 60 * 1000L)
            }
        } catch (_: Exception) {
        }
    }

    private fun releaseWake() {
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        wakeLock = null
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopAlert()
        if (sensing) stopSensing()
        releaseWake()
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        instance = null
        super.onDestroy()
    }
}
