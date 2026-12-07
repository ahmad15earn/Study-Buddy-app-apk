package com.studybuddy.app

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/** উইজেটের কার্ড স্ট্যাকের ডেটা জোগান দেয়। */
class CardService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory = CardFactory(applicationContext)
}

private class CardFactory(private val c: Context) : RemoteViewsService.RemoteViewsFactory {
    private var items: List<Question> = emptyList()

    override fun onCreate() {}

    override fun onDataSetChanged() {
        items = StudyWidget.deck(c)
    }

    override fun onDestroy() {}

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews {
        val q = items.getOrNull(position)
            ?: return RemoteViews(c.packageName, R.layout.widget_card_front)
        val flipped = StudyWidget.flippedId(c) == q.id
        val rv = RemoteViews(c.packageName, if (flipped) R.layout.widget_card_back else R.layout.widget_card_front)
        rv.setTextViewText(R.id.c_subject, if (flipped) "উত্তর" else q.subject)
        rv.setTextViewText(R.id.c_text, Latex.plain(if (flipped) q.a else q.q))
        rv.setTextViewText(R.id.c_tag, if (flipped) "ট্যাপ করলে প্রশ্ন · টান দিলে পরের কার্ড" else "ট্যাপ করে উত্তর দেখো · টান দিলে পরের কার্ড")
        rv.setOnClickFillInIntent(R.id.c_root, Intent().putExtra("qid", q.id))
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 2

    override fun getItemId(position: Int): Long = items.getOrNull(position)?.id ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
