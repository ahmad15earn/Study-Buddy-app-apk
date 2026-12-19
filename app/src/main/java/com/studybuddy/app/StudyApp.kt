package com.studybuddy.app

import android.app.Application

/** সব এন্ট্রি পয়েন্টে বাছা ভাষা লোড থাকে। */
class StudyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Lang.init(this)
    }
}
