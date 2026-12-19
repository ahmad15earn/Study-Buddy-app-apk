package com.studybuddy.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews

/**
 * প্রশ্নের উইজেট: র‍্যান্ডম প্রশ্ন, "উত্তর দেখো" দিয়ে উত্তর (বড় ও পরিষ্কার), "পরের প্রশ্ন" দিয়ে আরেকটা।
 */
class StudyWidget : AppWidgetProvider() {

    companion object {
        const val ACT_NEXT = "com.studybuddy.app.W_NEXT"
        const val ACT_REVEAL = "com.studybuddy.app.W_REVEAL"
        const val ACT_AUTO = "com.studybuddy.app.W_AUTO"
        private const val ALARM_CODE = 77

        private fun p(c: Context) = c.getSharedPreferences("widget", Context.MODE_PRIVATE)

        fun autoEnabled(c: Context): Boolean = p(c).getBoolean("auto", false)

        fun setAuto(c: Context, v: Boolean) {
            p(c).edit().putBoolean("auto", v).apply()
        }

        /** পুরনো CardService.kt GitHub-এ থেকে গেলেও কম্পাইল যেন ফেল না করে। */
        fun deck(c: Context): List<Question> = LearnStore.all(c)

        fun flippedId(c: Context): Long = -1L

        private fun pickRandom(c: Context, list: List<Question>, exceptId: Long): Question {
            val pool = list.filter { it.id != exceptId }.ifEmpty { list }
            val q = pool.random()
            p(c).edit().putLong("cur_id", q.id).putBoolean("rev", false).apply()
            return q
        }

        private fun current(c: Context, list: List<Question>): Question {
            val id = p(c).getLong("cur_id", -1L)
            return list.firstOrNull { it.id == id } ?: pickRandom(c, list, -1L)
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

        private fun qSize(len: Int): Float = when {
            len <= 60 -> 16f
            len <= 120 -> 15f
            else -> 13f
        }

        private fun aSize(len: Int): Float = when {
            len <= 40 -> 22f
            len <= 100 -> 19f
            else -> 16f
        }

        private fun render(c: Context, mgr: AppWidgetManager, id: Int) {
            val views = RemoteViews(c.packageName, R.layout.widget_study)
            val list = LearnStore.all(c)
            views.setTextViewText(R.id.w_next, "🎲 " + L("পরের প্রশ্ন", "Next question"))
            views.setTextViewText(R.id.w_anslabel, L("উত্তর", "Answer"))

            if (list.isEmpty()) {
                views.setTextViewText(R.id.w_subject, "StudyBuddy")
                views.setTextViewText(R.id.w_meta, "")
                views.setTextViewText(R.id.w_question, L("এখনো কোনো প্রশ্ন নেই। অ্যাপ খুলে প্রশ্ন যোগ করো!", "No questions yet. Open the app and add some!"))
                views.setTextViewTextSize(R.id.w_question, TypedValue.COMPLEX_UNIT_SP, 15f)
                views.setViewVisibility(R.id.w_ans_box, View.GONE)
                views.setImageViewResource(R.id.w_mascot, R.drawable.mascot_shrug)
                views.setTextViewText(R.id.w_reveal, L("অ্যাপ খোলো", "Open app"))
                views.setOnClickPendingIntent(
                    R.id.w_reveal,
                    PendingIntent.getActivity(
                        c, 5, Intent(c, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                    )
                )
            } else {
                val q = current(c, list)
                val rev = p(c).getBoolean("rev", false)
                val qText = Latex.plain(q.q)
                val aText = Latex.plain(q.a)
                views.setViewVisibility(R.id.w_ans_box, View.VISIBLE)
                views.setTextViewText(R.id.w_subject, q.subject)
                views.setTextViewText(R.id.w_meta, L("আয়ত্ত ", "Mastery ") + bn(q.mastery()) + "%")
                views.setTextViewText(R.id.w_question, qText)
                views.setTextViewTextSize(R.id.w_question, TypedValue.COMPLEX_UNIT_SP, qSize(qText.length))
                if (rev) {
                    views.setTextViewText(R.id.w_answer, aText)
                    views.setTextViewTextSize(R.id.w_answer, TypedValue.COMPLEX_UNIT_SP, aSize(aText.length))
                    views.setImageViewResource(R.id.w_mascot, R.drawable.mascot_cool)
                } else {
                    views.setTextViewText(R.id.w_answer, L("ভাবো… তারপর উত্তর দেখো 👀", "Think… then reveal the answer 👀"))
                    views.setTextViewTextSize(R.id.w_answer, TypedValue.COMPLEX_UNIT_SP, 15f)
                    views.setImageViewResource(R.id.w_mascot, R.drawable.mascot_think)
                }
                views.setTextViewText(R.id.w_reveal, if (rev) L("লুকাও", "Hide") else L("উত্তর দেখো", "Show answer"))
                views.setOnClickPendingIntent(R.id.w_reveal, broadcast(c, ACT_REVEAL, 3))
            }
            views.setOnClickPendingIntent(R.id.w_next, broadcast(c, ACT_NEXT, 2))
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
        val list = LearnStore.all(c)
        when (intent.action) {
            ACT_NEXT -> if (list.isNotEmpty()) pickRandom(c, list, pr.getLong("cur_id", -1L))
            ACT_REVEAL -> pr.edit().putBoolean("rev", !pr.getBoolean("rev", false)).apply()
            ACT_AUTO -> if (autoEnabled(c) && list.isNotEmpty()) pickRandom(c, list, pr.getLong("cur_id", -1L))
            else -> return
        }
        refreshAll(c)
    }
}
