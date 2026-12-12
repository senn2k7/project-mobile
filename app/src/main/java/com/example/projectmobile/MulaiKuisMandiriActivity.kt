package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Locale

import com.example.projectmobile.FirebaseAuthManager

/** Mengerjakan kuis: satu soal per layar, dengan timer, dan kirim otomatis saat waktu habis. */
class MulaiKuisMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var quiz: Quiz? = null
    private var answers = IntArray(0)
    private var texts: Array<String> = emptyArray()
    private var order = IntArray(0)
    private var optionOrders: Array<IntArray> = emptyArray()
    private var seed = 0L
    private var index = 0
    private var endAt = 0L
    private var timer: CountDownTimer? = null
    private var tvTimer: TextView? = null
    private var submitted = false
    private var classCode = ""
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PELAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE).orEmpty().trim().uppercase()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                confirmExit()
            }
        })
        loadQuiz(savedInstanceState)
    }

    private fun loadQuiz(savedInstanceState: Bundle?) {
        if (loading) return
        val quizId = intent.getStringExtra(EXTRA_QUIZ_ID).orEmpty()
        if (classCode.isBlank() || quizId.isBlank()) {
            UiKit.toast(this, "Informasi kelas atau kuis tidak lengkap")
            finish()
            return
        }
        loading = true
        showLoading()
        FirebaseManager.getClassQuizzes(
            classCode = classCode,
            onSuccess = { quizzes ->
                val q = quizzes.firstOrNull { it.id == quizId }
                if (q == null) {
                    loading = false
                    UiKit.toast(this, "Kuis tidak ditemukan atau sudah dihapus")
                    finish()
                    return@getClassQuizzes
                }
                FirebaseManager.getStudentQuizAttempt(
                    classCode = classCode,
                    quizId = quizId,
                    onSuccess = { attempt ->
                        if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                        loading = false
                        beginQuiz(q, attempt, savedInstanceState)
                    },
                    onFailure = { message ->
                        if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                        loading = false
                        UiKit.toast(this, "Gagal memeriksa pengerjaan: $message")
                        finish()
                    }
                )
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@getClassQuizzes
                loading = false
                UiKit.toast(this, "Gagal memuat kuis: $message")
                finish()
            }
        )
    }

    private fun showLoading() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Memuat Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, "Mengambil soal dari server...", 13f, UiKit.MUTED).apply {
                gravity = Gravity.CENTER
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 36)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun beginQuiz(q: Quiz, attempt: QuizAttempt?, savedInstanceState: Bundle?) {
        if (attempt?.isFinished == true) {
            UiKit.toast(this, "Kuis ini sudah dikirim. Tidak dapat dikerjakan ulang.")
            finish()
            return
        }
        if (!q.isOpenNow()) {
            val reason = q.closedReason()
            val formatted = if (reason.isNotBlank()) reason else "jadwal"
            UiKit.toast(this, "Kuis ini $formatted. Anda tidak dapat memulai kuis ini sekarang.")
            finish()
            return
        }
        quiz = q
        seed = savedInstanceState?.getLong(STATE_SEED) ?: System.nanoTime()
        buildOrder(q)
        val restoredAnswers = savedInstanceState?.getIntArray(STATE_ANSWERS)
            ?.takeIf { it.size == q.questions.size }
        val restoredTexts = savedInstanceState?.getStringArray(STATE_TEXTS)
            ?.takeIf { it.size == q.questions.size }
        answers = restoredAnswers ?: attempt?.answers?.takeIf { it.size == q.questions.size }?.toIntArray()
            ?: IntArray(q.questions.size) { -1 }
        texts = restoredTexts ?: attempt?.texts?.takeIf { it.size == q.questions.size }?.toTypedArray()
            ?: Array(q.questions.size) { "" }
        index = (savedInstanceState?.getInt(STATE_INDEX) ?: 0).coerceIn(0, q.questions.size - 1)
        endAt = if (savedInstanceState != null && savedInstanceState.containsKey(STATE_END_AT)) {
            savedInstanceState.getLong(STATE_END_AT)
        } else {
            System.currentTimeMillis() + q.durationMin * 60_000L
        }

        render()
        startTimer()
        if (attempt == null) {
            persistProgress()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putIntArray(STATE_ANSWERS, answers)
        outState.putStringArray(STATE_TEXTS, texts)
        outState.putLong(STATE_SEED, seed)
        outState.putInt(STATE_INDEX, index)
        outState.putLong(STATE_END_AT, endAt)
    }

    override fun onDestroy() {
        timer?.cancel()
        super.onDestroy()
    }

    /** Urutan tampil soal dan pilihan. Jawaban tetap disimpan dengan indeks asli, jadi penilaian tidak terpengaruh. */
    private fun buildOrder(q: Quiz) {
        val n = q.questions.size
        if (!q.shuffle) {
            order = IntArray(n) { it }
            optionOrders = Array(n) { i -> IntArray(q.questions[i].options.size) { it } }
            return
        }
        val rnd = java.util.Random(seed)
        val questionOrder = (0 until n).toMutableList()
        java.util.Collections.shuffle(questionOrder, rnd)
        order = questionOrder.toIntArray()
        optionOrders = Array(n) { i ->
            val idx = (0 until q.questions[i].options.size).toMutableList()
            java.util.Collections.shuffle(idx, rnd)
            idx.toIntArray()
        }
    }

    private fun format(ms: Long): String {
        val total = (ms / 1000L).coerceAtLeast(0L)
        return String.format("%02d:%02d", total / 60, total % 60)
    }

    private fun startTimer() {
        timer?.cancel()
        val remaining = endAt - System.currentTimeMillis()
        if (remaining <= 0L) {
            submit(true)
            return
        }
        timer = object : CountDownTimer(remaining, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                tvTimer?.text = format(millisUntilFinished)
            }

            override fun onFinish() {
                submit(true)
            }
        }.start()
    }

    private fun render() {
        val q = quiz ?: return
        setContentView(build(q))
    }

    private fun build(q: Quiz): View {
        val total = q.questions.size
        val qi = order[index]
        val question = q.questions[qi]
        val root = UiKit.root(this)

        // Bar atas: kembali, nomor soal, timer
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(20), px(16), px(20), px(8))
        }
        top.addView(
            ImageView(this).apply {
                setImageResource(R.drawable.ic_back)
                contentDescription = "Kembali"
                isClickable = true
                isFocusable = true
                setOnClickListener { confirmExit() }
            },
            LinearLayout.LayoutParams(px(32), px(32))
        )
        top.addView(
            UiKit.tv(this, "Soal ${index + 1} dari $total", 15f, UiKit.PRIMARY, true),
            UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f)
        )
        if (q.attachmentUri.isNotBlank()) {
            top.addView(
                UiKit.tv(this, "Lampiran", 13f, UiKit.PRIMARY, true).apply {
                    setPadding(px(8), px(8), px(12), px(8))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { QuizAttachment.open(this@MulaiKuisMandiriActivity, q) }
                }
            )
        }
        val timerView = UiKit.tv(this, format(endAt - System.currentTimeMillis()), 15f, UiKit.DANGER, true)
        tvTimer = timerView
        top.addView(timerView)
        root.addView(top)

        // Progres
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@MulaiKuisMandiriActivity, UiKit.SOFT, 4)
        }
        val fill = View(this).apply {
            background = UiKit.rounded(this@MulaiKuisMandiriActivity, UiKit.PRIMARY, 4)
        }
        bar.addView(fill, LinearLayout.LayoutParams(0, px(6), (index + 1).toFloat()))
        bar.addView(View(this), LinearLayout.LayoutParams(0, px(6), (total - index - 1).toFloat()))
        root.addView(bar, UiKit.params(this, UiKit.MATCH, px(6), start = 20, end = 20, top = 4))

        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, "${index + 1}. ${question.text}", 20f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16, bottom = 8)
        )
        if (question.type == QuizStore.TYPE_ISIAN) {
            content.addView(
                UiKit.tv(this, "Ketik jawabanmu di kolom berikut.", 13f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
            val et = UiKit.input(this, "Jawabanmu", texts[qi], InputType.TYPE_CLASS_TEXT, R.drawable.ic_description)
            et.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    texts[qi] = s?.toString() ?: ""
                }
            })
            content.addView(et, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        } else {
            val optOrder = optionOrders[qi]
            for (pos in optOrder.indices) {
                val orig = optOrder[pos]
                content.addView(
                    optionCard(pos, question.options[orig], answers[qi] == orig, qi, orig),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
                )
            }
        }
        root.addView(scroll, UiKit.scrollParams())

        // Tombol bawah
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val prev = UiKit.outlineButton(this, "Sebelumnya") {
            if (index > 0) {
                persistProgress()
                index--
                render()
            }
        }
        if (index == 0) prev.alpha = 0.4f
        val isLast = index == total - 1
        val next = UiKit.primaryButton(this, if (isLast) "Selesai" else "Selanjutnya") {
            if (isLast) {
                finishQuiz()
            } else {
                persistProgress()
                index++
                render()
            }
        }
        row.addView(prev, UiKit.params(this, 0, px(52), end = 6, weight = 1f))
        row.addView(next, UiKit.params(this, 0, px(52), start = 6, weight = 1f))
        root.addView(UiKit.bottomBar(this, row))
        return root
    }

    private fun optionCard(i: Int, text: String, selected: Boolean, qi: Int, orig: Int): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            background = if (selected) UiKit.rounded(this@MulaiKuisMandiriActivity, UiKit.SOFT, 14, UiKit.PRIMARY)
            else UiKit.rounded(this@MulaiKuisMandiriActivity, Color.WHITE, 14, UiKit.BORDER)
            setPadding(px(14), px(14), px(14), px(14))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                answers[qi] = orig
                persistProgress()
                render()
            }
        }
        val letter = UiKit.tv(this, "ABCD"[i].toString(), 14f, if (selected) Color.WHITE else UiKit.MUTED, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.rounded(this@MulaiKuisMandiriActivity, if (selected) UiKit.PRIMARY else UiKit.SOFT, 18)
        }
        card.addView(letter, LinearLayout.LayoutParams(px(36), px(36)))
        card.addView(
            UiKit.tv(this, text, 15f, UiKit.NAVY),
            UiKit.params(this, 0, UiKit.WRAP, start = 12, top = 8, weight = 1f)
        )
        return card
    }

    private fun confirmExit() {
        AlertDialog.Builder(this)
            .setTitle("Keluar dari kuis?")
            .setMessage("Jawaban yang sudah tersimpan akan tetap ada. Jawaban pada soal yang sedang terbuka akan disimpan sebelum keluar.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Keluar") { _, _ ->
                persistProgress()
                timer?.cancel()
                finish()
            }
            .show()
    }

    private fun finishQuiz() {
        val q = quiz ?: return
        val unanswered = q.questions.indices.count { !QuizStore.isAnswered(q.questions[it], answers[it], texts[it]) }
        if (unanswered > 0) {
            AlertDialog.Builder(this)
                .setTitle("Kirim kuis?")
                .setMessage("Masih ada $unanswered soal yang belum dijawab.")
                .setNegativeButton("Kembali", null)
                .setPositiveButton("Kirim") { _, _ -> submit(false) }
                .show()
        } else {
            submit(false)
        }
    }

    private fun persistProgress() {
        val q = quiz ?: return
        if (submitted || classCode.isBlank()) return
        FirebaseManager.saveStudentQuizAttempt(
            classCode = classCode,
            quizId = q.id,
            answers = answers.toList(),
            texts = texts.toList(),
            isFinished = false,
            onSuccess = {},
            onFailure = { message ->
                if (!isFinishing && !isDestroyed) {
                    UiKit.toast(this, "Gagal menyimpan progres: $message")
                }
            }
        )
    }

    private fun submit(timeUp: Boolean) {
        val q = quiz ?: return
        if (submitted) return
        submitted = true
        timer?.cancel()
        FirebaseManager.saveStudentQuizAttempt(
            classCode = classCode,
            quizId = q.id,
            answers = answers.toList(),
            texts = texts.toList(),
            isFinished = true,
            onSuccess = {
                if (isFinishing || isDestroyed) return@saveStudentQuizAttempt
                if (timeUp) {
                    UiKit.toast(this, "Waktu habis. Jawaban berhasil dikirim.")
                } else {
                    UiKit.toast(this, "Jawaban berhasil dikirim.")
                }
                val hasil = UiKit.withProfile(Intent(this, HasilKuisMandiriActivity::class.java), role, mode)
                hasil.putExtra(HasilKuisMandiriActivity.EXTRA_QUIZ_ID, q.id)
                hasil.putExtra(HasilKuisMandiriActivity.EXTRA_CLASS_CODE, classCode)
                startActivity(hasil)
                finish()
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@saveStudentQuizAttempt
                submitted = false
                UiKit.toast(this, "Gagal mengirim jawaban: $message")
                if (!timeUp) startTimer()
            }
        )
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_mulai_kuis_mandiri_id"
        const val EXTRA_CLASS_CODE = "extra_mulai_kuis_mandiri_class_code"
        private const val STATE_ANSWERS = "state_kuis_answers"
        private const val STATE_INDEX = "state_kuis_index"
        private const val STATE_END_AT = "state_kuis_end_at"
        private const val STATE_TEXTS = "state_kuis_texts"
        private const val STATE_SEED = "state_kuis_seed"
    }
}
