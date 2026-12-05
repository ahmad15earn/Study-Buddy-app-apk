package com.studybuddy.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class LearnVm(private val c: Context) {
    var subjects by mutableStateOf(LearnStore.subjects(c))
    var questions by mutableStateOf(LearnStore.all(c))
    var quota by mutableStateOf(Quota.state(c))

    fun reload() {
        subjects = LearnStore.subjects(c)
        questions = LearnStore.all(c)
        quota = Quota.state(c)
    }
}
