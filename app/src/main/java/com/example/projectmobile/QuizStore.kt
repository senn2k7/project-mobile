package com.example.projectmobile

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * type "pg" = pilihan ganda (options + correctIndex), "isian" = isian singkat (answer,
 * beberapa jawaban yang dianggap benar dipisah tanda "|"). explanation = pembahasan (opsional).
 */
data class QuizQuestion(
    val text: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String = "",
    val type: String = "pg",
    val answer: String = ""
)

data class Quiz(
    val id: String,
    val classCode: String,
    val title: String,
    val durationMin: Int,
    val passScore: Int,
    val questions: List<QuizQuestion>,
    val createdAt: Long,
    val instruction: String = "",
    /** 0 = kuis umum, selain itu nomor pertemuan terkait. */
    val meeting: Int = 0,
    /** Urutan soal dan pilihan diacak untuk tiap pelajar. */
    val shuffle: Boolean = false,
    /** Lampiran kuis (misalnya foto soal tulisan tangan atau PDF); disimpan sebagai nama dan alamat file. */
    val attachmentName: String = "",
    val attachmentUri: String = ""
)

/** answers berisi indeks pilihan per soal, atau -1 bila tidak dijawab. */
data class QuizAttempt(
    val quizId: String,
    val answers: List<Int>,
    val correct: Int,
    val total: Int,
    val percent: Int,
    val finishedAt: Long,
    /** Jawaban teks untuk soal isian singkat (string kosong untuk soal lain). */
    val texts: List<String> = emptyList()
)

/**
 * Kuis kelas mandiri: dibuat pengajar, dikerjakan pelajar.
 * Disimpan di perangkat (SharedPreferences) sampai terhubung ke server.
 */
object QuizStore {

    private const val PREFS = "quiz_prefs"
    private const val KEY_QUIZZES = "quizzes"
    private const val KEY_ATTEMPTS = "attempts"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // ------------------------------------------------------------------ Kuis

    private fun readQuizzes(ctx: Context): MutableList<Quiz> {
        val raw = sp(ctx).getString(KEY_QUIZZES, null) ?: return mutableListOf()
        val out = mutableListOf<Quiz>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val qs = mutableListOf<QuizQuestion>()
                val qa = o.getJSONArray("questions")
                for (j in 0 until qa.length()) {
                    val q = qa.getJSONObject(j)
                    val opts = mutableListOf<String>()
                    val oa = q.optJSONArray("options")
                    if (oa != null) {
                        for (k in 0 until oa.length()) opts.add(oa.getString(k))
                    }
                    qs.add(
                        QuizQuestion(
                            q.getString("text"), opts, q.optInt("correct", -1),
                            q.optString("explanation"), q.optString("type", TYPE_PG), q.optString("answer")
                        )
                    )
                }
                out.add(
                    Quiz(
                        id = o.getString("id"),
                        classCode = o.getString("classCode"),
                        title = o.getString("title"),
                        durationMin = o.optInt("durationMin", 20),
                        passScore = o.optInt("passScore", 70),
                        questions = qs,
                        createdAt = o.optLong("createdAt"),
                        instruction = o.optString("instruction"),
                        meeting = o.optInt("meeting", 0),
                        shuffle = o.optBoolean("shuffle", false),
                        attachmentName = o.optString("attachmentName"),
                        attachmentUri = o.optString("attachmentUri")
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeQuizzes(ctx: Context, list: List<Quiz>) {
        val arr = JSONArray()
        for (z in list) {
            val qa = JSONArray()
            for (q in z.questions) {
                qa.put(
                    JSONObject().apply {
                        put("text", q.text)
                        put("options", JSONArray(q.options))
                        put("correct", q.correctIndex)
                        put("explanation", q.explanation)
                        put("type", q.type)
                        put("answer", q.answer)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", z.id)
                    put("classCode", z.classCode)
                    put("title", z.title)
                    put("durationMin", z.durationMin)
                    put("passScore", z.passScore)
                    put("questions", qa)
                    put("createdAt", z.createdAt)
                    put("instruction", z.instruction)
                    put("meeting", z.meeting)
                    put("shuffle", z.shuffle)
                    put("attachmentName", z.attachmentName)
                    put("attachmentUri", z.attachmentUri)
                }
            )
        }
        sp(ctx).edit().putString(KEY_QUIZZES, arr.toString()).apply()
    }

    fun quizzes(ctx: Context, classCode: String): List<Quiz> =
        readQuizzes(ctx).filter { it.classCode == classCode }.sortedBy { it.createdAt }

    fun byId(ctx: Context, id: String): Quiz? = readQuizzes(ctx).firstOrNull { it.id == id }

    fun add(
        ctx: Context,
        classCode: String,
        title: String,
        durationMin: Int,
        passScore: Int,
        questions: List<QuizQuestion>,
        instruction: String = "",
        meeting: Int = 0,
        shuffle: Boolean = false,
        attachmentName: String = "",
        attachmentUri: String = ""
    ): Quiz {
        val list = readQuizzes(ctx)
        val now = System.currentTimeMillis()
        val z = Quiz(
            "Q$now", classCode, title, durationMin, passScore, questions, now,
            instruction, meeting, shuffle, attachmentName, attachmentUri
        )
        list.add(z)
        writeQuizzes(ctx, list)
        return z
    }

    fun delete(ctx: Context, id: String) {
        writeQuizzes(ctx, readQuizzes(ctx).filter { it.id != id })
        writeAttempts(ctx, readAttempts(ctx).filter { it.quizId != id })
    }

    fun countFor(ctx: Context, classCode: String): Int = quizzes(ctx, classCode).size

    /** Kuis dari kelas yang diikuti dan belum pernah dikerjakan. */
    fun pendingCount(ctx: Context): Int =
        ClassStore.joined(ctx).sumOf { c -> quizzes(ctx, c.code).count { attempt(ctx, it.id) == null } }

    // -------------------------------------------------------------- Pengerjaan

    private fun readAttempts(ctx: Context): MutableList<QuizAttempt> {
        val raw = sp(ctx).getString(KEY_ATTEMPTS, null) ?: return mutableListOf()
        val out = mutableListOf<QuizAttempt>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ans = mutableListOf<Int>()
                val aa = o.getJSONArray("answers")
                for (k in 0 until aa.length()) ans.add(aa.getInt(k))
                out.add(
                    QuizAttempt(
                        quizId = o.getString("quizId"),
                        answers = ans,
                        correct = o.optInt("correct"),
                        total = o.optInt("total"),
                        percent = o.optInt("percent"),
                        finishedAt = o.optLong("finishedAt"),
                        texts = readTexts(o.optJSONArray("texts"))
                    )
                )
            }
        } catch (e: Exception) {
            // data rusak: abaikan
        }
        return out
    }

    private fun writeAttempts(ctx: Context, list: List<QuizAttempt>) {
        val arr = JSONArray()
        for (a in list) {
            arr.put(
                JSONObject().apply {
                    put("quizId", a.quizId)
                    put("answers", JSONArray(a.answers))
                    put("correct", a.correct)
                    put("total", a.total)
                    put("percent", a.percent)
                    put("finishedAt", a.finishedAt)
                    put("texts", JSONArray(a.texts))
                }
            )
        }
        sp(ctx).edit().putString(KEY_ATTEMPTS, arr.toString()).apply()
    }

    /** Hasil pengerjaan terakhir (mengerjakan ulang menggantikan hasil lama). */
    fun attempt(ctx: Context, quizId: String): QuizAttempt? =
        readAttempts(ctx).firstOrNull { it.quizId == quizId }

    const val TYPE_PG = "pg"
    const val TYPE_ISIAN = "isian"

    private fun readTexts(arr: JSONArray?): List<String> {
        val out = mutableListOf<String>()
        if (arr != null) {
            for (i in 0 until arr.length()) out.add(arr.optString(i))
        }
        return out
    }

    private fun normalize(s: String): String = s.trim().lowercase().replace(Regex("\\s+"), " ")

    /** Soal isian dianggap benar bila jawabannya sama (tanpa membedakan huruf besar/kecil) dengan salah satu kunci. */
    fun isCorrect(q: QuizQuestion, choice: Int, text: String): Boolean =
        if (q.type == TYPE_ISIAN) {
            val given = normalize(text)
            given.isNotEmpty() && q.answer.split("|").any { normalize(it) == given }
        } else {
            choice == q.correctIndex
        }

    /** True bila soal sudah dijawab (pilihan dipilih atau isian tidak kosong). */
    fun isAnswered(q: QuizQuestion, choice: Int, text: String): Boolean =
        if (q.type == TYPE_ISIAN) text.isNotBlank() else choice >= 0

    fun saveAttempt(ctx: Context, quiz: Quiz, answers: List<Int>, texts: List<String> = emptyList()): QuizAttempt {
        var correct = 0
        quiz.questions.forEachIndexed { i, q ->
            if (isCorrect(q, answers.getOrNull(i) ?: -1, texts.getOrNull(i) ?: "")) correct++
        }
        val total = quiz.questions.size
        val percent = if (total == 0) 0 else Math.round(correct * 100f / total)
        val a = QuizAttempt(quiz.id, answers, correct, total, percent, System.currentTimeMillis(), texts)
        val list = readAttempts(ctx).filter { it.quizId != quiz.id }.toMutableList()
        list.add(a)
        writeAttempts(ctx, list)
        return a
    }

    fun isPassed(quiz: Quiz, attempt: QuizAttempt): Boolean = attempt.percent >= quiz.passScore
}
