package com.studybuddy.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews

/**
 * হোম স্ক্রিন উইজেট। RemoteViews-এ শুধু সাধারণ লেখা যায়, তাই সূত্র সাধারণ রূপে দেখায়।
 * অটো বদল অ্যালার্ম দিয়ে হয়; Android ন্যূনতম ~৩০ মিনিট পর্যন্ত ঢিলা রাখতে পারে।
 */
class StudyWidget : AppWidgetProvider() {

    companion object {
        const val ACT_NEXT = "com.studybuddy.app.W_NEXT"
        const val ACT_PREV = "com.studybuddy.app.W_PREV"
        const val ACT_REVEAL = "com.studybuddy.app.W_REVEAL"
        const val ACT_AUTO = "com.studybuddy.app.W_AUTO"
        private const val ALARM_CODE = 77

        private fun p(c: Context) = c.getSharedPreferences("widget", Context.MODE_PRIVATE)

        fun autoEnabled(c: Context): Boolean = p(c).getBoolean("auto", false)

        fun setAuto(c: Context, v: Boolean) {
            p(c).edit().putBoolean("auto", v).apply()
        }

        fun refreshAll(c: Context) {
            val mgr = AppWidgetManager.getInstance(c)
            val ids = mgr.getAppWidgetIds(ComponentName(c, StudyWidget::class.java))
            ids.forEach { render(c, mgr, it) }
        }

        private fun broadcast(c: Context, action: String, code: Int): PendingIntent =
            PendingIntent.getBroadcast(
                c, code,
                Intent(c, StudyWidget::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

        private fun render(c: Context, mgr: AppWidgetManager, id: Int) {
            val views = RemoteViews(c.packageName, R.layout.widget_study)
            val list = LearnStore.all(c)
            if (list.isEmpty()) {
                views.setTextViewText(R.id.w_subject, "StudyBuddy")
                views.setTextViewText(R.id.w_question, "অ্যাপে গিয়ে প্রশ্ন যোগ করো")
                views.setTextViewText(R.id.w_answer, "")
                views.setTextViewText(R.id.w_reveal, "—")
            } else {
                val idx = p(c).getInt("idx", 0).mod(list.size)
                val item = list[idx]
                val rev = p(c).getBoolean("rev", false)
                views.setTextViewText(R.id.w_subject, "${item.subject} · ${idx + 1}/${list.size}")
                views.setTextViewText(R.id.w_question, Latex.plain(item.q))
                views.setTextViewText(R.id.w_answer, if (rev) Latex.plain(item.a) else "উত্তর লুকানো")
                views.setTextViewText(R.id.w_reveal, if (rev) "লুকাও" else "দেখাও")
            }
            views.setOnClickPendingIntent(R.id.w_prev, broadcast(c, ACT_PREV, 1))
            views.setOnClickPendingIntent(R.id.w_next, broadcast(c, ACT_NEXT, 2))
            views.setOnClickPendingIntent(R.id.w_reveal, broadcast(c, ACT_REVEAL, 3))
            mgr.updateAppWidget(id, views)
        }

        private fun autoAlarm(c: Context): PendingIntent =
            PendingIntent.getBroadcast(
                c, ALARM_CODE,
                Intent(c, StudyWidget::class.java).setAction(ACT_AUTO),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

        private fun scheduleAuto(c: Context) {
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setInexactRepeating(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_HALF_HOUR,
                AlarmManager.INTERVAL_HALF_HOUR,
                autoAlarm(c)
            )
        }

        private fun cancelAuto(c: Context) {
            val am = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.cancel(autoAlarm(c))
        }
    }

    override fun onUpdate(c: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(c, mgr, it) }
    }

    override fun onEnabled(c: Context) {
        scheduleAuto(c)
    }

    override fun onDisabled(c: Context) {
        cancelAuto(c)
    }

    override fun onReceive(c: Context, intent: Intent) {
        super.onReceive(c, intent)
        val pr = p(c)
        val idx = pr.getInt("idx", 0)
        when (intent.action) {
            ACT_NEXT -> pr.edit().putInt("idx", idx + 1).putBoolean("rev", false).apply()
            ACT_PREV -> pr.edit().putInt("idx", idx - 1).putBoolean("rev", false).apply()
            ACT_REVEAL -> pr.edit().putBoolean("rev", !pr.getBoolean("rev", false)).apply()
            ACT_AUTO -> if (autoEnabled(c)) pr.edit().putInt("idx", idx + 1).putBoolean("rev", false).apply()
            else -> return
        }
        refreshAll(c)
    }
}
