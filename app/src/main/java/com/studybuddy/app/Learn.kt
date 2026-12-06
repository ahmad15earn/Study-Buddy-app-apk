package com.studybuddy.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Question(
    val id: Long,
    val subject: String,
    val q: String,
    val a: String,
    val hint: String,
    val correct: Int = 0,
    val wrong: Int = 0,
    val hints: Int = 0
) {
    val attempts: Int get() = correct + wrong

    /** আয়ত্ত % = (সঠিক − সংকেতের অর্ধেক) ÷ মোট চেষ্টা */
    fun mastery(): Int {
        if (attempts == 0) return 0
        val score = (correct - 0.5f * hints).coerceAtLeast(0f)
        return ((score / attempts) * 100f).coerceAtMost(100f).toInt()
    }

    fun isMastered(): Boolean = attempts >= 3 && mastery() >= 80
    fun isStruggling(): Boolean = attempts > 0 && mastery() < 50
}

object LearnStore {
    private val DEFAULT_SUBJECTS = listOf("Physics", "Biology", "Chemistry", "Math")
    private fun p(c: Context) = c.getSharedPreferences("learn", Context.MODE_PRIVATE)

    fun subjects(c: Context): List<String> {
        val raw = p(c).getString("subjects", null) ?: return DEFAULT_SUBJECTS
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getString(it) }
        } catch (e: Exception) {
            DEFAULT_SUBJECTS
        }
    }

    private fun saveSubjects(c: Context, list: List<String>) {
        val a = JSONArray()
        list.forEach { a.put(it) }
        p(c).edit().putString("subjects", a.toString()).apply()
    }

    fun all(c: Context): List<Question> {
        val raw = p(c).getString("items", "[]") ?: "[]"
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { fromJson(a.getJSONObject(it)) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveAll(c: Context, list: List<Question>) {
        val a = JSONArray()
        list.forEach { a.put(toJson(it)) }
        p(c).edit().putString("items", a.toString()).apply()
        StudyWidget.refreshAll(c)
    }

    private fun toJson(q: Question): JSONObject = JSONObject()
        .put("id", q.id).put("s", q.subject).put("q", q.q).put("a", q.a)
        .put("h", q.hint).put("c", q.correct).put("w", q.wrong).put("hi", q.hints)

    private fun fromJson(o: JSONObject): Question = Question(
        id = o.getLong("id"),
        subject = o.getString("s"),
        q = o.getString("q"),
        a = o.getString("a"),
        hint = o.optString("h", ""),
        correct = o.optInt("c", 0),
        wrong = o.optInt("w", 0),
        hints = o.optInt("hi", 0)
    )

    fun addQuestion(c: Context, subject: String, q: String, a: String, hint: String) {
        val item = Question(System.currentTimeMillis(), subject, q.trim(), a.trim(), hint.trim())
        saveAll(c, all(c) + item)
    }

    /** এডিটে পরিসংখ্যান অক্ষুণ্ণ থাকে, কারণ item-এ পুরনো সংখ্যাগুলোই যায়। */
    fun updateQuestion(c: Context, item: Question) {
        saveAll(c, all(c).map { if (it.id == item.id) item else it })
    }

    fun deleteQuestion(c: Context, id: Long) {
        saveAll(c, all(c).filter { it.id != id })
    }

    fun resetStats(c: Context, id: Long) {
        saveAll(c, all(c).map { if (it.id == id) it.copy(correct = 0, wrong = 0, hints = 0) else it })
    }

    fun recordAttempt(c: Context, id: Long, right: Boolean) {
        saveAll(c, all(c).map {
            when {
                it.id != id -> it
                right -> it.copy(correct = it.correct + 1)
                else -> it.copy(wrong = it.wrong + 1)
            }
        })
    }

    fun recordHint(c: Context, id: Long) {
        saveAll(c, all(c).map { if (it.id == id) it.copy(hints = it.hints + 1) else it })
    }

    fun addSubject(c: Context, name: String): Boolean {
        val n = name.trim()
        val cur = subjects(c)
        if (n.isEmpty() || cur.any { it.equals(n, ignoreCase = true) }) return false
        saveSubjects(c, cur + n)
        return true
    }

    fun renameSubject(c: Context, old: String, name: String): Boolean {
        val n = name.trim()
        val cur = subjects(c)
        if (n.isEmpty() || (n != old && cur.any { it.equals(n, ignoreCase = true) })) return false
        saveSubjects(c, cur.map { if (it == old) n else it })
        saveAll(c, all(c).map { if (it.subject == old) it.copy(subject = n) else it })
        return true
    }

    /** শুধু খালি বিষয় মোছা যায়, যাতে কারও প্রশ্ন না হারায়। */
    fun deleteSubject(c: Context, name: String): Boolean {
        if (all(c).any { it.subject == name }) return false
        saveSubjects(c, subjects(c) - name)
        return true
    }

    /** সব বিষয় ও প্রশ্ন (পরিসংখ্যানসহ) এক JSON লেখায়। */
    fun exportJson(c: Context): String {
        val o = JSONObject()
        o.put("app", "StudyBuddy")
        o.put("version", 1)
        val sa = JSONArray()
        subjects(c).forEach { sa.put(it) }
        o.put("subjects", sa)
        val ia = JSONArray()
        all(c).forEach { ia.put(toJson(it)) }
        o.put("items", ia)
        return o.toString()
    }

    /**
     * নতুন ID দিয়ে যোগ হয়। একই বিষয়, প্রশ্ন ও উত্তর আগে থেকে থাকলে বাদ যায়।
     * কিছু মোছা বা বদলানো হয় না। ভুল লেখা হলে -১ ফেরত।
     */
    fun importJson(c: Context, text: String): Int {
        return try {
            val o = JSONObject(text.trim())
            val items = o.getJSONArray("items")
            val subs = subjects(c).toMutableList()
            val oSubs = o.optJSONArray("subjects")
            if (oSubs != null) {
                for (i in 0 until oSubs.length()) {
                    val n = oSubs.getString(i)
                    if (subs.none { it.equals(n, ignoreCase = true) }) subs.add(n)
                }
            }
            val cur = all(c).toMutableList()
            var added = 0
            var seed = System.currentTimeMillis()
            for (i in 0 until items.length()) {
                val q = fromJson(items.getJSONObject(i))
                if (cur.any { it.subject == q.subject && it.q == q.q && it.a == q.a }) continue
                if (subs.none { it == q.subject }) subs.add(q.subject)
                seed++
                cur.add(q.copy(id = seed))
                added++
            }
            saveSubjects(c, subs)
            saveAll(c, cur)
            added
        } catch (e: Exception) {
            -1
        }
    }

    /** দুর্বল প্রশ্নের দিকে ঝোঁক, তবে একই প্রশ্ন পর পর আসে না। */
    fun pickChallenge(c: Context, subject: String?, excludeId: Long?): Question? {
        val pool = all(c).filter { subject == null || it.subject == subject }
        if (pool.isEmpty()) return null
        val candidates = pool.filter { it.id != excludeId }.ifEmpty { pool }
        val lowest = candidates.minOf { it.mastery() }
        return candidates.filter { it.mastery() <= lowest + 20 }.random()
    }
}

object Answers {
    fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    /** সূত্র থাকলে সেটার সাধারণ লেখাও তুলনা হয়। অল্প ভুল বানান (১২%) গ্রহণযোগ্য, ছোট উত্তরে নয়। */
    fun matches(input: String, expected: String): Boolean {
        val a = norm(input)
        val b = norm(Latex.plain(expected))
        if (a.isEmpty() || b.isEmpty()) return false
        if (a == b) return true
        if (b.length < 6) return false
        return dist(a, b) <= (b.length * 0.12).toInt().coerceAtLeast(1)
    }

    private fun dist(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
            }
            prev = cur
        }
        return prev[b.length]
    }
}
