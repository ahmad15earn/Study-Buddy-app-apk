package com.studybuddy.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.RemoteViews

/**
 * ফ্ল্যাশকার্ড স্ট্যাক উইজেট: র‍্যান্ডম সাজানো কার্ড, টান দিলে পরের কার্ড, ট্যাপ করলে প্রশ্ন ↔ উত্তর।
 * Android উইজেটে (RemoteViews) নিজের ইচ্ছামতো বাম-ডান সোয়াইপ সম্ভব নয়; স্ট্যাক ভিউর টান সিস্টেম নিয়ন্ত্রণ করে।
 * পুরো বাম-ডান টিন্ডার সোয়াইপ আছে অ্যাপের ভেতরে (শেখা → কার্ড)।
 */
class StudyWidget : AppWidgetProvider() {

    companion object {
        const val ACT_FLIP = "com.studybuddy.app.W_FLIP"
        const val ACT_SHUFFLE = "com.studybuddy.app.W_SHUFFLE"
        const val ACT_AUTO = "com.studybuddy.app.W_AUTO"
        private const val ALARM_CODE = 77

        private fun p(c: Context) = c.getSharedPreferences("widget", Context.MODE_PRIVATE)

        fun autoEnabled(c: Context): Boolean = p(c).getBoolean("auto", false)

        fun setAuto(c: Context, v: Boolean) {
            p(c).edit().putBoolean("auto", v).apply()
        }

        /** র‍্যান্ডম সাজানো কার্ড; seed বদলালে নতুন ক্রম। */
        fun deck(c: Context): List<Question> =
            LearnStore.all(c).shuffled(java.util.Random(p(c).getLong("seed", 7L)))

        fun flippedId(c: Context): Long = p(c).getLong("flip_id", -1L)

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

            val svc = Intent(c, CardService::class.java)
            svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
            views.setRemoteAdapter(R.id.w_stack, svc)
            views.setEmptyView(R.id.w_stack, R.id.w_empty)

            val flipTemplate = PendingIntent.getBroadcast(
                c, 9,
                Intent(c, StudyWidget::class.java).setAction(ACT_FLIP),
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setPendingIntentTemplate(R.id.w_stack, flipTemplate)

            views.setOnClickPendingIntent(R.id.w_shuffle, broadcast(c, ACT_SHUFFLE, 4))
            views.setOnClickPendingIntent(
                R.id.w_open,
                PendingIntent.getActivity(
                    c, 5, Intent(c, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            mgr.updateAppWidget(id, views)
            mgr.notifyAppWidgetViewDataChanged(id, R.id.w_stack)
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
        when (intent.action) {
            ACT_FLIP -> {
                val id = intent.getLongExtra("qid", -1L)
                val cur = pr.getLong("flip_id", -1L)
                pr.edit().putLong("flip_id", if (cur == id) -1L else id).apply()
            }
            ACT_SHUFFLE -> pr.edit().putLong("seed", System.nanoTime()).putLong("flip_id", -1L).apply()
            ACT_AUTO -> if (autoEnabled(c)) pr.edit().putLong("seed", System.nanoTime()).putLong("flip_id", -1L).apply()
            else -> return
        }
        refreshAll(c)
    }
}
