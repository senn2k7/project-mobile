package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Hasil kuis pelajar: nilai, status penilaian, dan pembahasan per soal. */
class HasilKuisMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var quizId = ""
    private var classCode = ""
    private var showReview = false
    private var attemptListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var loadedQuiz: Quiz? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PELAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        quizId = intent.getStringExtra(EXTRA_QUIZ_ID).orEmpty()
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE).orEmpty().trim().uppercase()
        showReview = savedInstanceState?.getBoolean(STATE_REVIEW) ?: false
        load()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_REVIEW, showReview)
    }

    override fun onStop() {
        super.onStop()
        attemptListener?.remove()
        attemptListener = null
    }

    private fun load() {
        if (quizId.isBlank() || classCode.isBlank()) {
            UiKit.toast(this, "Data hasil kuis tidak lengkap")
            finish()
            return
        }
        showLoading()
        FirebaseManager.getClassQuizzes(
            classCode = classCode,
            onSuccess = { quizzes ->
                val quiz = quizzes.firstOrNull { it.id == quizId }
                if (quiz == null) {
                    UiKit.toast(this, "Kuis tidak ditemukan")
                    finish()
                    return@getClassQuizzes
                }
                loadedQuiz = quiz
                attachAttemptListener(quiz)
            },
            onFailure = { message ->
                showMessage("Gagal memuat hasil kuis: $message")
            }
        )
    }

    private fun attachAttemptListener(quiz: Quiz) {
        attemptListener?.remove()
        attemptListener = FirebaseManager.listenStudentQuizAttempt(
            classCode = classCode,
            quizId = quizId,
            onUpdate = { attempt ->
                if (attempt == null || !attempt.isFinished) {
                    showMessage("Hasil kuis belum tersedia. Selesaikan kuis terlebih dahulu.")
                    return@listenStudentQuizAttempt
                }
                // Render ulang dengan data percobaan terbaru dari server secara real-time
                runOnUiThread {
                    setContentView(build(quiz, attempt))
                }
            },
            onError = { message ->
                showMessage("Gagal memuat hasil kuis: $message")
            }
        )
    }

    private fun showLoading() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, "Memuat hasil kuis...", 13f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 36)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun showMessage(message: String) {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(22), px(28), px(22), px(28))
        }
        card.addView(UiKit.tv(this, message, 13f, UiKit.MUTED).apply { gravity = Gravity.CENTER })
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun build(q: Quiz, a: QuizAttempt): View {
        val total = q.questions.size
        // Kuis tanpa isian: sistem menilai langsung saat submit, nilai tersimpan di
        // field `correct`/`percent` pada dokumen percobaan. Kuis dengan isian: menunggu
        // penilaian manual pengajar (gradedAt).
        val hasEssay = q.questions.any { it.type == QuizStore.TYPE_ISIAN }
        val graded = if (hasEssay) a.gradedAt > 0 else a.isFinished
        // Nilai resmi diambil dari database (Firestore), bukan dihitung ulang di perangkat,
        // agar tombol/skor selalu sesuai dengan apa yang sudah penilai oleh pengajar.
        val percent = if (graded) a.percent else 0
        // Jumlah jawaban benar diambil dari hasil penilaian di Firestore.
        // Pelajar tidak memegang kunci jawaban, jadi tidak boleh menghitung sendiri.
        val correctCount = if (graded) gradedCorrectCount(q, a) else 0
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this, padTop = 16)

        // Piala + nilai
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        val circle = FrameLayout(this).apply { background = UiKit.oval(Color.parseColor("#FFC83D")) }
        circle.addView(
            UiKit.icon(this, R.drawable.ic_trophy, 64, Color.WHITE),
            FrameLayout.LayoutParams(px(64), px(64), Gravity.CENTER)
        )
        top.addView(circle, LinearLayout.LayoutParams(px(120), px(120)))
        top.addView(
            UiKit.tv(this, q.title, 14f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20)
        )
        top.addView(
            UiKit.tv(this, "Nilai Kuis", 14f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
        )
        top.addView(
            UiKit.tv(this, "$correctCount/$total ($percent%)", 30f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
        )
        val statusChip = if (!graded) {
            ClassUi.chip(this, "Menunggu Penilaian Pengajar", Color.WHITE, UiKit.DANGER)
        } else if (!hasEssay) {
            ClassUi.chip(this, "Sudah Dinilai Sistem", Color.WHITE, UiKit.SUCCESS)
        } else {
            ClassUi.chip(this, "Sudah Dinilai Pengajar", Color.WHITE, UiKit.SUCCESS)
        }
        top.addView(statusChip, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 12))
        if (!graded) {
            top.addView(
                UiKit.tv(this, "Nilai bisa berubah setelah pengajar menilai isian singkat.", 12f, UiKit.MUTED).apply {
                    gravity = Gravity.CENTER
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
            )
        }
        content.addView(top, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        // Benar / salah — hanya relevan setelah pengajar memberi nilai
        if (graded) {
            val stats = UiKit.card(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(px(16), px(16), px(16), px(16))
            }
            stats.addView(statColumn("Jawaban Benar", correctCount), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            stats.addView(UiKit.divider(this), UiKit.params(this, px(1), px(48), start = 8, end = 16))
            stats.addView(statColumn("Jawaban Salah", total - correctCount), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            content.addView(stats, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 24))
        }

        // Pembahasan
        if (showReview) {
            content.addView(
                UiKit.tv(this, "Pembahasan", 17f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22)
            )
            q.questions.forEachIndexed { i, question ->
                content.addView(
                    reviewCard(i, question, a.answers.getOrNull(i) ?: -1, a.texts.getOrNull(i).orEmpty(), a.manualScores),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
                )
            }
        }
        root.addView(scroll, UiKit.scrollParams())

        val review = UiKit.primaryButton(this, if (showReview) "Sembunyikan Pembahasan" else "Lihat Pembahasan") {
            showReview = !showReview
            val currentQuiz = loadedQuiz
            if (currentQuiz != null) {
                // render ulang dari listener state terakhir dengan memuat ulang
                attachAttemptListener(currentQuiz)
            } else {
                load()
            }
        }
        val home = UiKit.outlineButton(this, "Kembali") { finish() }
        home.layoutParams = UiKit.params(this, UiKit.MATCH, px(52), top = 10)
        root.addView(UiKit.bottomBar(this, review, home))
        return root
    }

    private fun statColumn(label: String, value: Int): LinearLayout {
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, label, 13f, UiKit.MUTED))
        col.addView(UiKit.tv(this, "$value", 24f, UiKit.NAVY, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))
        return col
    }

    private fun reviewCard(i: Int, q: QuizQuestion, chosen: Int, typed: String, manualScores: Map<String, Int>): View {
        val card = UiKit.card(this).apply { setPadding(px(14), px(14), px(14), px(14)) }
        card.addView(UiKit.tv(this, "Soal ${i + 1}", 12f, UiKit.MUTED, true))
        card.addView(
            UiKit.tv(this, q.text, 15f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        val manual = manualScores[i.toString()]
        val hasKey = q.correctIndex in q.options.indices || q.answer.isNotBlank()
        // Status benar/salah mengikuti poin dari pengajar di Firestore bila sudah ada.
        // Kunci jawaban tidak dikirim ke perangkat pelajar, jadi tidak dihitung ulang di sini.
        val right = when {
            manual != null -> manual > 0
            hasKey -> QuizStore.isCorrect(q, chosen, typed)
            else -> false
        }
        if (manual != null) {
            val chip = UiKit.tv(this, if (right) "Jawaban Benar" else "Jawaban Salah", 11.5f, Color.WHITE, true).apply {
                background = UiKit.rounded(
                    this@HasilKuisMandiriActivity,
                    if (right) UiKit.SUCCESS else UiKit.DANGER,
                    20
                )
                setPadding(px(10), px(4), px(10), px(4))
            }
            card.addView(chip, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8))
        }
        if (q.type == QuizStore.TYPE_ISIAN) {
            val mine = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = if (right) UiKit.rounded(this@HasilKuisMandiriActivity, UiKit.SUCCESS_SOFT, 10, UiKit.SUCCESS)
                else UiKit.rounded(this@HasilKuisMandiriActivity, UiKit.DANGER_SOFT, 10, UiKit.DANGER)
                setPadding(px(12), px(10), px(12), px(10))
            }
            mine.addView(UiKit.tv(this, "Jawabanmu", 11.5f, UiKit.MUTED))
            mine.addView(
                UiKit.tv(this, if (typed.isBlank()) "(tidak dijawab)" else typed, 14f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
            )
            card.addView(mine, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
            if (!right && q.answer.isNotBlank()) {
                card.addView(
                    UiKit.tv(this, "Jawaban yang benar: " + q.answer.split("|").joinToString(" / "), 13f, UiKit.SUCCESS, true),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }
            if (manual != null) {
                card.addView(
                    UiKit.tv(this, "Dinilai manual oleh pengajar: ${if (manual != null && manual > 0) "Benar" else "Salah"}", 12f, UiKit.PRIMARY, true),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            } else {
                card.addView(
                    UiKit.tv(this, "Status: menunggu penilaian manual pengajar untuk isian singkat.", 12f, UiKit.MUTED),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }
            if (q.explanation.isNotBlank()) {
                card.addView(
                    UiKit.tv(this, "Pembahasan: ${q.explanation}", 12.5f, UiKit.MUTED),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }
            return card
        }
        q.options.forEachIndexed { k, text ->
            val pickedByStudent = chosen == k
            val isCorrect = (k == q.correctIndex) || (manual != null && pickedByStudent && manual > 0)
            val wrongPick = pickedByStudent && !isCorrect
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
                background = when {
                    isCorrect -> UiKit.rounded(this@HasilKuisMandiriActivity, UiKit.SUCCESS_SOFT, 10, UiKit.SUCCESS)
                    wrongPick -> UiKit.rounded(this@HasilKuisMandiriActivity, UiKit.DANGER_SOFT, 10, UiKit.DANGER)
                    else -> UiKit.rounded(this@HasilKuisMandiriActivity, Color.WHITE, 10, UiKit.BORDER)
                }
                setPadding(px(12), px(10), px(12), px(10))
            }
            row.addView(UiKit.tv(this, "ABCD"[k].toString(), 13f, UiKit.MUTED, true), UiKit.params(this, px(24), UiKit.WRAP, end = 8))
            row.addView(UiKit.tv(this, text, 13.5f, UiKit.NAVY), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            if (isCorrect) {
                row.addView(UiKit.tv(this, "Benar", 11.5f, UiKit.SUCCESS, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 8))
            } else if (wrongPick) {
                row.addView(UiKit.tv(this, "Jawabanmu", 11.5f, UiKit.DANGER, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 8))
            }
            card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        }
        if (chosen < 0) {
            card.addView(
                UiKit.tv(this, "Soal ini tidak dijawab.", 12f, UiKit.DANGER, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8)
            )
        }
        if (q.explanation.isNotBlank()) {
            card.addView(
                UiKit.tv(this, "Pembahasan: ${q.explanation}", 12.5f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
            )
        }
        return card
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_hasil_kuis_mandiri_id"
        const val EXTRA_CLASS_CODE = "extra_hasil_kuis_mandiri_code"
        private const val STATE_REVIEW = "state_hasil_review"
    }
}
