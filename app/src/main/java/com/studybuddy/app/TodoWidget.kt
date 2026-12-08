package com.studybuddy.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** করণীয় তালিকার উইজেট: তালিকায় ট্যাপ করলে কাজ সম্পন্ন/অসম্পন্ন হয়। */
class TodoWidget : AppWidgetProvider() {

    companion object {
        const val ACT_TOGGLE = "com.studybuddy.app.T_TOGGLE"

        fun refreshAll(c: Context) {
            val mgr = AppWidgetManager.getInstance(c)
            val ids = mgr.getAppWidgetIds(ComponentName(c, TodoWidget::class.java))
            ids.forEach { render(c, mgr, it) }
        }

        private fun render(c: Context, mgr: AppWidgetManager, id: Int) {
            val views = RemoteViews(c.packageName, R.layout.widget_todo)
            val svc = Intent(c, TodoService::class.java)
            svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            svc.data = Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME))
            views.setRemoteAdapter(R.id.t_list, svc)
            views.setEmptyView(R.id.t_list, R.id.t_empty)

            views.setPendingIntentTemplate(
                R.id.t_list,
                PendingIntent.getBroadcast(
                    c, 21,
                    Intent(c, TodoWidget::class.java).setAction(ACT_TOGGLE),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )

            val all = TodoStore.all(c)
            val done = all.count { it.done }
            views.setTextViewText(R.id.t_count, bn("$done/${all.size}"))
            views.setOnClickPendingIntent(
                R.id.t_open,
                PendingIntent.getActivity(
                    c, 22,
                    Intent(c, MainActivity::class.java).putExtra("tab", 2),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            mgr.updateAppWidget(id, views)
            mgr.notifyAppWidgetViewDataChanged(id, R.id.t_list)
        }
    }

    override fun onUpdate(c: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(c, mgr, it) }
    }

    override fun onReceive(c: Context, intent: Intent) {
        super.onReceive(c, intent)
        if (intent.action == ACT_TOGGLE) {
            val id = intent.getLongExtra("tid", -1L)
            if (id != -1L) TodoStore.toggle(c, id)
        }
    }
}

class TodoService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = TodoFactory(applicationContext)
}

private class TodoFactory(private val c: Context) : RemoteViewsService.RemoteViewsFactory {
    private var items: List<Todo> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        items = TodoStore.all(c).sortedBy { it.done }
    }

    override fun onDestroy() {}

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val t = items.getOrNull(position) ?: return RemoteViews(c.packageName, R.layout.widget_todo_item)
        val rv = RemoteViews(c.packageName, R.layout.widget_todo_item)
        rv.setTextViewText(R.id.ti_check, if (t.done) "✔" else "○")
        rv.setTextColor(R.id.ti_check, if (t.done) 0xFFFF6A1F.toInt() else 0xFFB8AEA3.toInt())
        rv.setTextViewText(R.id.ti_title, t.title)
        rv.setTextColor(R.id.ti_title, if (t.done) 0xFF9A9087.toInt() else 0xFF1C1612.toInt())
        rv.setOnClickFillInIntent(R.id.ti_root, Intent().putExtra("tid", t.id))
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
