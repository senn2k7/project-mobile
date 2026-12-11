package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Locale

/** Ringkasan kuis sebelum dikerjakan; data dan status diambil dari Firestore. */
class DetailKuisMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var quizId = ""
    private var classCode = ""
    private var loading = false
    private var attemptListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var loadedQuiz: Quiz? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PELAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        quizId = intent.getStringExtra(EXTRA_QUIZ_ID).orEmpty()
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE).orEmpty().trim().uppercase()
        loadQuiz()
    }

    override fun onDestroy() {
        super.onDestroy()
        attemptListener?.remove()
        attemptListener = null
    }

    private fun loadQuiz() {
        if (loading) return
        if (classCode.isBlank() || quizId.isBlank()) {
            showError("Informasi kelas atau kuis tidak lengkap.")
            return
        }
        loading = true
        showLoading()
        FirebaseManager.getClassQuizzes(
            classCode = classCode,
            onSuccess = { quizzes ->
                val quiz = quizzes.firstOrNull { it.id == quizId }
                if (quiz == null) {
                    loading = false
                    showError("Kuis tidak ditemukan atau sudah dihapus.")
                    return@getClassQuizzes
                }
                loadedQuiz = quiz
                attachAttemptListener(quiz)
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@getClassQuizzes
                loading = false
                showError(message)
            }
        )
    }

    private fun attachAttemptListener(quiz: Quiz) {
        attemptListener?.remove()
        attemptListener = FirebaseManager.listenStudentQuizAttempt(
            classCode = classCode,
            quizId = quizId,
            onUpdate = { attempt ->
                if (isFinishing || isDestroyed) return@listenStudentQuizAttempt
                loading = false
                runOnUiThread {
                    setContentView(build(quiz, attempt))
                }
            },
            onError = { message ->
                if (isFinishing || isDestroyed) return@listenStudentQuizAttempt
                loading = false
                // Fallback sekali baca jika listener gagal (mis. permission/rules)
                FirebaseManager.getStudentQuizAttempt(
                    classCode = classCode,
                    quizId = quizId,
                    onSuccess = { attempt ->
                        if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                        runOnUiThread { setContentView(build(quiz, attempt)) }
                    },
                    onFailure = { err ->
                        if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                        showError("$message ($err)")
                    }
                )
            }
        )
    }

    private fun showLoading() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Detail Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, "Memuat detail kuis dari server...", 13f, UiKit.MUTED).apply {
                gravity = Gravity.CENTER
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 36)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun showError(message: String) {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Detail Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, "Gagal memuat kuis: $message", 13f, UiKit.DANGER),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20)
        )
        content.addView(
            UiKit.outlineButton(this, "Coba Lagi") { loadQuiz() },
            UiKit.params(this, UiKit.MATCH, px(48), top = 16)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun build(q: Quiz, attempt: QuizAttempt?): View {
        val className = ClassStore.byCode(this, q.classCode)?.name ?: q.classCode
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, q.title) { finish() })
        val (scroll, content) = UiKit.scroll(this)

        content.addView(
            UiKit.tv(this, className, 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 14)
        )

        val meta = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(16), px(16), px(16), px(16))
        }
        meta.addView(UiKit.icon(this, R.drawable.ic_clock, 22, UiKit.PRIMARY), LinearLayout.LayoutParams(px(22), px(22)))
        meta.addView(
            UiKit.tv(this, "${q.durationMin} menit", 15f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, start = 10, weight = 1f)
        )
        meta.addView(
            UiKit.tv(this, "${q.questions.size} soal", 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 6)
        )
        content.addView(meta)

        val ins = UiKit.card(this).apply { setPadding(px(16), px(16), px(16), px(16)) }
        ins.addView(UiKit.tv(this, "Instruksi", 16f, UiKit.NAVY, true))
        if (q.instruction.isNotBlank()) {
            ins.addView(
                UiKit.tv(this, q.instruction, 13.5f, UiKit.NAVY),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
            )
        }
        val pgCount = q.questions.count { it.type != QuizStore.TYPE_ISIAN }
        val isianCount = q.questions.size - pgCount
        val kinds = listOfNotNull(
            if (pgCount > 0) "$pgCount pilihan ganda" else null,
            if (isianCount > 0) "$isianCount isian singkat" else null
        ).joinToString(" dan ")
        val instructions = mutableListOf(
            "1. Kuis terdiri dari ${q.questions.size} soal ($kinds).",
            "2. Pilih atau ketik jawaban yang paling tepat, lalu tekan Selanjutnya.",
            "3. Kuis otomatis dikirim saat waktu habis atau setelah kamu menekan Selesai."
        )
        if (q.shuffle) instructions.add("4. Urutan soal dan pilihan jawaban diacak.")
        instructions.forEach { line ->
            ins.addView(
                UiKit.tv(this, line, 13.5f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
            )
        }
        content.addView(ins, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        if (q.attachmentUri.isNotBlank()) {
            val att = UiKit.card(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(16), px(14), px(16), px(14))
                isClickable = true
                isFocusable = true
                setOnClickListener { QuizAttachment.open(this@DetailKuisMandiriActivity, q) }
            }
            att.addView(UiKit.icon(this, R.drawable.ic_attach, 22, UiKit.PRIMARY), LinearLayout.LayoutParams(px(22), px(22)))
            val attCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            attCol.addView(UiKit.tv(this, "Lampiran soal", 12f, UiKit.MUTED))
            attCol.addView(
                UiKit.tv(this, q.attachmentName.ifBlank { "Lampiran" }, 14f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
            )
            att.addView(attCol, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
            att.addView(UiKit.tv(this, "Buka", 13f, UiKit.PRIMARY, true))
            content.addView(att, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))
        }

        // --- Jadwal kuis ---
        val scheduleInfo = when {
            q.scheduleStart <= 0L && q.scheduleEnd <= 0L -> ""
            !q.isStarted() -> {
                val formatted = formatSchedule(q.scheduleStart)
                val endPart = if (q.scheduleEnd > 0) "  •  Selesai: ${formatSchedule(q.scheduleEnd)}" else ""
                "Kuis akan dimulai pada $formatted$endPart"
            }
            !q.isNotEnded() -> "Jadwal kuis telah berakhir"
            else -> {
                if (q.scheduleEnd > 0) "Kuis terbuka. Selesai pada ${formatSchedule(q.scheduleEnd)}"
                else if (q.scheduleStart > 0) "Kuis terbuka. Mulai pada ${formatSchedule(q.scheduleStart)}"
                else "Kuis terbuka"
            }
        }
        if (scheduleInfo.isNotBlank()) {
            val schedCard = UiKit.card(this).apply { setPadding(px(16), px(8), px(16), px(8)) }
            schedCard.addView(UiKit.tv(this, "Jadwal", 13f, UiKit.MUTED))
            schedCard.addView(
                UiKit.tv(this, scheduleInfo, 13f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, start = 4)
            )
            content.addView(schedCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))
        }

        val statusText = when {
            attempt == null -> "Belum dikerjakan"
            attempt.isFinished -> "Jawaban sudah dikirim. Nilai menunggu pemeriksaan pengajar."
            else -> "Sedang dikerjakan. Kamu dapat melanjutkan pengerjaan."
        }
        val statusCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        statusCard.addView(UiKit.tv(this, "Status pengerjaan", 12f, UiKit.MUTED))
        statusCard.addView(
            UiKit.tv(this, statusText, 14f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        content.addView(statusCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        root.addView(scroll, UiKit.scrollParams())
        // Tombol Mulai/Kuis atau Lihat Hasil
        val canStart = q.isOpenNow()
        if (attempt?.isFinished == true) {
            root.addView(
                UiKit.bottomBar(
                    this,
                    UiKit.primaryButton(this, "Lihat Hasil") {
                        val next = UiKit.withProfile(Intent(this, HasilKuisMandiriActivity::class.java), role, mode)
                        next.putExtra(HasilKuisMandiriActivity.EXTRA_QUIZ_ID, q.id)
                        next.putExtra(HasilKuisMandiriActivity.EXTRA_CLASS_CODE, q.classCode)
                        startActivity(next)
                    }
                )
            )
        } else if (canStart) {
            val buttonText = if (attempt == null) "Mulai Kuis" else "Lanjutkan Kuis"
            root.addView(
                UiKit.bottomBar(
                    this,
                    UiKit.primaryButton(this, buttonText) {
                        val next = UiKit.withProfile(Intent(this, MulaiKuisMandiriActivity::class.java), role, mode)
                        next.putExtra(MulaiKuisMandiriActivity.EXTRA_QUIZ_ID, q.id)
                        next.putExtra(MulaiKuisMandiriActivity.EXTRA_CLASS_CODE, q.classCode)
                        startActivity(next)
                    }
                )
            )
        }
        return root
    }

    /** Format schedule time ke string "dd MMMM yyyy, HH:mm" */
    private fun formatSchedule(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_detail_kuis_mandiri_id"
        const val EXTRA_CLASS_CODE = "extra_kuis_pelajar_code"
    }
}
