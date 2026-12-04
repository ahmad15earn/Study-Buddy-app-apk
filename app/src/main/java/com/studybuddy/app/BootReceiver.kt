package com.studybuddy.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Store.guardOn(context)) {
            try {
                FocusService.start(context)
            } catch (_: Exception) {
            }
        }
    }
}
