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
    val attachmentUri: String = "",
    /** Jadwal mulai kuis (timestamp). 0 = tanpa jadwal. */
    val scheduleStart: Long = 0,
    /** Jadwal selesai kuis (timestamp). 0 = tanpa jadwal akhir. */
    val scheduleEnd: Long = 0
) {
    /** Waktu sekarang sudah mencapai jadwal mulai. */
    fun isStarted(now: Long = System.currentTimeMillis()): Boolean =
        scheduleStart <= 0L || now >= scheduleStart

    /** Waktu sekarang masih di dalam jendela kuis (belum melewati jadwal selesai). */
    fun isNotEnded(now: Long = System.currentTimeMillis()): Boolean =
        scheduleEnd <= 0L || now < scheduleEnd

    /** Kuis boleh dimulai/dikerjakan sekarang. */
    fun isOpenNow(now: Long = System.currentTimeMillis()): Boolean = isStarted(now) && isNotEnded(now)

    /** Pesan alasan kuis belum bisa dibuka, atau null jika sudah bisa. */
    fun closedReason(now: Long = System.currentTimeMillis()): String = when {
        scheduleStart > 0L && now < scheduleStart -> "belum dimulai"
        scheduleEnd > 0L && now >= scheduleEnd -> "sudah berakhir"
        else -> ""
    }
}

/** answers berisi indeks pilihan per soal, atau -1 bila tidak dijawab. */
data class QuizAttempt(
    val quizId: String,
    val uid: String = "",
    val answers: List<Int>,
    val correct: Int,          // Jawaban benar (otomatis)
    val total: Int,            // Jumlah soal
    val percent: Int,          // Skala 0-100 (total poin / total soal)
    val finishedAt: Long,
    /** Jawaban teks untuk soal isian singkat (string kosong untuk soal lain). */
    val texts: List<String> = emptyList(),
    /** True jika pelajar sudah selesai/submit; false jika sedang mengerjakan. */
    val isFinished: Boolean = true,
    /**
     * Nilai manual dari pengajar per soal (kunci = indeks soal sebagai string, nilai = bobot poin 0 s.d. maxP).
     * Kosong bila belum dinilai oleh pengajar.
     */
    val manualScores: Map<String, Int> = emptyMap(),
    /** Kapan pengajar terakhir memberi nilai manual (timestamp). */
    val gradedAt: Long = 0L
)

/** Total skor per soal: pilihan ganda otomatis, isian singkat poin manual dari pengajar bila ada. */
fun effectiveCorrectCount(q: Quiz, a: QuizAttempt): Int =
    q.questions.indices.count { index ->
        val question = q.questions[index]
        val chosen = a.answers.getOrNull(index) ?: -1
        val typed = a.texts.getOrNull(index).orEmpty()
        if (question.type == QuizStore.TYPE_ISIAN) {
            val key = index.toString()
            a.manualScores.getOrDefault(key, 0) > 0
        } else {
            QuizStore.isCorrect(question, chosen, typed)
        }
    }

/** Persentase skor (skala 0-100). */
fun effectivePercent(q: Quiz, a: QuizAttempt): Int {
    val total = q.questions.size
    return calculateScore(q, a).second
}

/**
 * Jumlah soal yang benar sesuai hasil penilaian pengajar yang tersimpan di database.
 *
 * Pelajar tidak menerima kunci jawaban dari Firestore (`toPublicQuiz` mengosongkan
 * `correctIndex`/`answer`), sehingga jumlah jawaban benar TIDAK boleh dihitung ulang
 * di perangkat pelajar. Nilainya harus berasal dari dokumen percobaan:
 * 1. peta `manualScores` lengkap (penilaian baru menulis poin untuk semua soal), atau
 * 2. field `correct` (jumlah soal benar), atau
 * 3. data lama yang menyimpan skor 0-100 di `correct` -> diturunkan dari `percent`.
 */
fun gradedCorrectCount(q: Quiz, a: QuizAttempt): Int {
    val total = q.questions.size
    if (total <= 0) return 0

    // Kuis tanpa isian: sistem menilai langsung saat submit, nilai disimpan di
    // field `correct` pada dokumen percobaan. Jadi tidak perlu gradedAt.
    if (a.correct in 0..total) return a.correct
    if (a.gradedAt <= 0L) return 0

    val manual = a.manualScores
    if (manual.isNotEmpty()) {
        val covered = (0 until total).count { manual.containsKey(it.toString()) }
        if (covered >= total) {
            return (0 until total).count { (manual[it.toString()] ?: 0) > 0 }
        }
    }

    // Data lama: `correct` berisi skor 0-100, bukan jumlah soal.
    val ratio = a.percent.coerceIn(0, 100) / 100.0
    return Math.round(ratio * total).toInt().coerceIn(0, total)
}

/** Bobot maksimal poin untuk soal ke-i pada skala total 100 poin (dibagi rata ke semua soal). */
fun getQuestionMaxPoints(totalQuestions: Int, index: Int): Int {
    if (totalQuestions <= 0) return 0
    val base = 100 / totalQuestions
    val rem = 100 % totalQuestions
    return base + if (index < rem) 1 else 0
}

/**
 * Total skor (0-100) berdasarkan jawaban otomatis dan nilai manual pengajar.
 * manualScores (jika diterima) akan dipakai sebagai overriden per soal.
 */
fun calculateScore(
    q: Quiz,
    a: QuizAttempt,
    manualScores: Map<String, Int>? = a.manualScores
): Pair<Int, Int> {
    val totalQuestions = q.questions.size
    if (totalQuestions == 0) return 0 to 0

    var totalScore = 0
    q.questions.forEachIndexed { i, question ->
        val maxP = getQuestionMaxPoints(totalQuestions, i)
        val manualKey = i.toString()
        val manualVal = manualScores?.get(manualKey)

        val scoreForThisQ = if (manualVal != null) {
            manualVal.coerceIn(0, maxP)
        } else if (question.type == QuizStore.TYPE_ISIAN) {
            0 // isian belum dinilai: 0 poin sampai pengajar memberi nilai manual
        } else {
            if (QuizStore.isCorrect(question, a.answers.getOrNull(i) ?: -1, a.texts.getOrNull(i) ?: "")) maxP else 0
        }
        totalScore += scoreForThisQ
    }

    return totalScore to totalScore
}

/**
 * Kuis kelas mandiri: dibuat pengajar, dikerjakan pelajar.
 * Disimpan di perangkat (SharedPreferences) sampai terhubung ke server.
 */
object QuizStore {

    private const val PREFS = "quiz_prefs"
    private const val KEY_QUIZZES = "quizzes"
    private const val KEY_ATTEMPTS = "attempts"

    private fun sp(ctx: Context) = UserPrefs.of(ctx, PREFS)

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
                        passScore = o.optInt("passScore", 0),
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

    fun update(ctx: Context, updated: Quiz) {
        writeQuizzes(ctx, readQuizzes(ctx).map { if (it.id == updated.id) updated else it })
    }

    fun delete(ctx: Context, id: String) {
        writeQuizzes(ctx, readQuizzes(ctx).filter { it.id != id })
        writeAttempts(ctx, readAttempts(ctx).filter { it.quizId != id })
    }

    fun countFor(ctx: Context, classCode: String): Int = quizzes(ctx, classCode).size

    /** Kuis dari kelas yang diikuti dan belum pernah dikerjakan. */
    fun pendingCount(ctx: Context): Int =
        ClassStore.joined(ctx).sumOf { c -> quizzes(ctx, c.code).count { attempt(ctx, it.id) == null } }

    /** Jumlah kuis yang belum dikerjakan di dalam kelas tertentu. */
    fun pendingCountFor(ctx: Context, classCode: String): Int =
        quizzes(ctx, classCode).count { attempt(ctx, it.id) == null }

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
                // Baca manualScores jika ada (opsional untuk data lama)
                val manualScores = o.optJSONObject("manualScores")?.toString()?.let { json ->
                    val m = mutableMapOf<String, Int>()
                    val scores = JSONObject(json)
                    val keys = scores.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        m[key] = scores.getInt(key)
                    }
                    m
                } ?: emptyMap<String, Int>()
                out.add(
                    QuizAttempt(
                        quizId = o.getString("quizId"),
                        uid = o.optString("uid", ""),
                        answers = ans,
                        correct = o.optInt("correct"),
                        total = o.optInt("total"),
                        percent = o.optInt("percent"),
                        finishedAt = o.optLong("finishedAt"),
                        texts = readTexts(o.optJSONArray("texts")),
                        isFinished = o.optBoolean("isFinished", true),
                        manualScores = manualScores,
                        gradedAt = o.optLong("gradedAt", 0L)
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
                    put("uid", a.uid)
                    put("answers", JSONArray(a.answers))
                    put("correct", a.correct)
                    put("total", a.total)
                    put("percent", a.percent)
                    put("finishedAt", a.finishedAt)
                    put("texts", JSONArray(a.texts))
                    put("isFinished", a.isFinished)
                    put("manualScores", JSONObject(a.manualScores))
                    put("gradedAt", a.gradedAt)
                }
            )
        }
        sp(ctx).edit().putString(KEY_ATTEMPTS, arr.toString()).apply()
    }

    /** Hasil pengerjaan terakhir (mengerjakan ulang menggantikan hasil lama). */
    fun attempt(ctx: Context, quizId: String): QuizAttempt? =
        readAttempts(ctx).firstOrNull { it.quizId == quizId && it.isFinished }

    /** Semua attempt untuk satu kuis (termasuk yang sedang berlangsung). */
    fun attemptsForQuiz(ctx: Context, quizId: String): List<QuizAttempt> =
        readAttempts(ctx).filter { it.quizId == quizId }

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

    fun saveAttempt(
        ctx: Context,
        quiz: Quiz,
        answers: List<Int>,
        texts: List<String> = emptyList(),
        uid: String = ""
    ): QuizAttempt {
        val tempAttempt = QuizAttempt(quiz.id, uid, answers, 0, quiz.questions.size, 0, System.currentTimeMillis(), texts, true)
        val (score, pct) = calculateScore(quiz, tempAttempt, emptyMap())
        val a = QuizAttempt(quiz.id, uid, answers, score, quiz.questions.size, score, System.currentTimeMillis(), texts, true)
        val list = readAttempts(ctx).filter { it.quizId != quiz.id }.toMutableList()
        list.add(a)
        writeAttempts(ctx, list)
        return a
    }

    /** Simpan attempt in-progress ketika pelajar mulai mengerjakan kuis. */
    fun saveInProgressAttempt(
        ctx: Context,
        quiz: Quiz,
        uid: String
    ): QuizAttempt {
        val answers = List(quiz.questions.size) { -1 }
        val texts = List(quiz.questions.size) { "" }
        val a = QuizAttempt(quiz.id, uid, answers, 0, quiz.questions.size, 0, System.currentTimeMillis(), texts, false)
        val list = readAttempts(ctx).filter { it.quizId != quiz.id }.toMutableList()
        list.add(a)
        writeAttempts(ctx, list)
        return a
    }

    fun replaceQuizzesWithCloud(ctx: Context, classCode: String, quizzes: List<Quiz>) {
        val list = readQuizzes(ctx).filter { it.classCode != classCode }.toMutableList()
        list.addAll(quizzes)
        writeQuizzes(ctx, list)
    }

    fun isPassed(quiz: Quiz, attempt: QuizAttempt): Boolean = attempt.percent >= quiz.passScore
}
