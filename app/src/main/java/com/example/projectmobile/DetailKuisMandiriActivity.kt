package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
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
    private var quizListener: com.google.firebase.firestore.ListenerRegistration? = null
    private var loadedQuiz: Quiz? = null
    private var lastAttempt: QuizAttempt? = null
    private var lastRenderKey: String? = null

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
        quizListener?.remove()
        quizListener = null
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
                attachQuizListener()
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@getClassQuizzes
                loading = false
                showError(message)
            }
        )
    }

    /** Mendengarkan perubahan dokumen kuis (jadwal, judul, soal) secara real-time dari Firestore. */
    private fun attachQuizListener() {
        quizListener?.remove()
        quizListener = FirebaseManager.listenClassQuizzes(
            classCode = classCode,
            onUpdate = { quizzes ->
                val quiz = quizzes.firstOrNull { it.id == quizId } ?: return@listenClassQuizzes
                loadedQuiz = quiz
                loading = false
                render(quiz, lastAttempt, force = false)
            },
            onError = { /* biarkan data awal tetap tampil; percobaan listener attempt tetap jalan */ }
        )
    }

    /**
     * Render ulang hanya jika status yang tampil benar-benar berubah,
     * supaya posisi gulir tidak melompat saat ticker/listener berjalan.
     */
    private fun render(quiz: Quiz, attempt: QuizAttempt?, force: Boolean) {
        lastAttempt = attempt
        val key = buildString {
            append(quiz.title).append('|').append(quiz.questions.size).append('|')
            append(quiz.scheduleStart).append('|').append(quiz.scheduleEnd).append('|')
            append(attempt?.isFinished).append('|').append(attempt?.gradedAt).append('|')
            append(scheduleState(quiz, attempt).label).append('|')
            append(attempt?.answers?.size ?: 0)
        }
        if (!force && key == lastRenderKey) return
        lastRenderKey = key
        runOnUiThread {
            if (!isFinishing && !isDestroyed) setContentView(build(quiz, attempt ?: lastAttempt))
        }
    }

    private fun attachAttemptListener(quiz: Quiz) {
        attemptListener?.remove()
        attemptListener = FirebaseManager.listenStudentQuizAttempt(
            classCode = classCode,
            quizId = quizId,
            onUpdate = { attempt ->
                if (isFinishing || isDestroyed) return@listenStudentQuizAttempt
                loading = false
                render(loadedQuiz ?: quiz, attempt, force = true)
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
                        render(loadedQuiz ?: quiz, attempt, force = true)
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
            "Kuis terdiri dari ${q.questions.size} soal ($kinds).",
            "Pilih atau ketik jawaban yang paling tepat, lalu tekan Selanjutnya.",
            "Kuis otomatis dikirim saat waktu habis atau setelah kamu menekan Selesai."
        )
        if (q.shuffle) instructions.add("Urutan soal dan pilihan jawaban diacak.")
        instructions.forEachIndexed { i, line ->
            val itemRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
            }
            itemRow.addView(
                UiKit.tv(this, "${i + 1}.", 13.5f, UiKit.MUTED),
                LinearLayout.LayoutParams(px(22), UiKit.WRAP)
            )
            itemRow.addView(
                UiKit.tv(this, line, 13.5f, UiKit.MUTED),
                UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
            )
            ins.addView(itemRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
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

        // --- Jadwal & status kuis: mengikuti jam perangkat dan data terbaru di Firestore ---
        val sched = scheduleState(q, attempt)
        val schedCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        val schedHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        schedHeader.addView(
            UiKit.tv(this, "Jadwal Kuis", 13f, UiKit.MUTED),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        schedHeader.addView(badge(sched.label, sched.bg, sched.fg), UiKit.params(this, UiKit.WRAP, UiKit.WRAP))
        schedCard.addView(schedHeader, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))
        if (q.scheduleStart > 0L) {
            schedCard.addView(
                infoRow("Mulai", formatSchedule(q.scheduleStart)),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
            )
        }
        if (q.scheduleEnd > 0L) {
            schedCard.addView(
                infoRow("Selesai", formatSchedule(q.scheduleEnd)),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
            )
        }
        schedCard.addView(
            UiKit.tv(this, sched.detail, 13f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
        )
        content.addView(schedCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // --- Status pengerjaan & penilaian ---
        val hasEssay = q.questions.any { it.type == QuizStore.TYPE_ISIAN }
        // Kuis tanpa isian: sistem menilai saat isFinished, tidak perlu gradedAt.
        val graded = if (hasEssay) (attempt?.gradedAt ?: 0L) > 0L else (attempt?.isFinished ?: false)
        val statusLabel: String
        val statusDetail: String
        val statusFg: Int
        val statusBg: Int
        when {
            attempt == null -> {
                statusLabel = "Belum dikerjakan"
                statusDetail = "Kamu belum mengerjakan kuis ini."
                statusFg = UiKit.MUTED
                statusBg = UiKit.DISABLED
            }
            attempt.isFinished && graded -> {
                statusLabel = "Sudah dinilai pengajar"
                statusDetail = "Jawaban sudah dikirim dan dinilai pengajar. Buka Lihat Hasil untuk melihat rinciannya."
                statusFg = UiKit.SUCCESS
                statusBg = UiKit.SUCCESS_SOFT
            }
            attempt.isFinished -> {
                statusLabel = "Menunggu penilaian pengajar"
                statusDetail = "Jawaban sudah dikirim. Nilai muncul otomatis setelah pengajar memeriksa jawabanmu."
                statusFg = UiKit.PRIMARY
                statusBg = UiKit.SOFT
            }
            else -> {
                statusLabel = "Sedang dikerjakan"
                statusDetail = "Jawaban tersimpan otomatis. Kamu dapat melanjutkan pengerjaan."
                statusFg = UiKit.PRIMARY
                statusBg = UiKit.SOFT
            }
        }
        val statusCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        val statusHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusHeader.addView(
            UiKit.tv(this, "Status pengerjaan", 13f, UiKit.MUTED),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        statusHeader.addView(badge(statusLabel, statusBg, statusFg), UiKit.params(this, UiKit.WRAP, UiKit.WRAP))
        statusCard.addView(statusHeader, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))
        statusCard.addView(
            UiKit.tv(this, statusDetail, 13f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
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

    /** Hasil evaluasi jadwal kuis untuk kartu status. */
    private data class ScheduleState(
        val label: String,
        val detail: String,
        val bg: Int,
        val fg: Int
    )

    /** Format schedule time ke string "dd MMMM yyyy, HH:mm" */
    private fun formatSchedule(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }

    /** Evaluasi status tampilan jadwal berdasarkan waktu database dan usaha pelajar. */
    private fun scheduleState(q: Quiz, attempt: QuizAttempt?): ScheduleState {
        val finished = attempt?.isFinished == true
        val graded = (attempt?.gradedAt ?: 0L) > 0L
        val hasStart = q.scheduleStart > 0L
        val hasEnd = q.scheduleEnd > 0L
        return when {
            finished && graded -> ScheduleState(
                "Sudah dinilai",
                "Kuis sudah selesai kamu kerjakan dan jawaban sudah dinilai pengajar.",
                UiKit.SUCCESS_SOFT, UiKit.SUCCESS
            )
            finished -> ScheduleState(
                "Sudah dikerjakan",
                "Kuis sudah selesai kamu kerjakan. Nilai menunggu pemeriksaan pengajar.",
                UiKit.SUCCESS_SOFT, UiKit.SUCCESS
            )
            hasEnd && !q.isNotEnded() -> ScheduleState(
                "Ditutup",
                "Jadwal kuis sudah berakhir dan kamu belum mengerjakannya, jadi kuis ditutup.",
                UiKit.DANGER_SOFT, UiKit.DANGER
            )
            hasStart && !q.isStarted() -> ScheduleState(
                "Belum dimulai",
                "Kuis belum bisa dibuka. Tunggu sampai jadwal mulainya tiba.",
                UiKit.SOFT, UiKit.PRIMARY
            )
            hasEnd -> ScheduleState(
                "Sedang berlangsung",
                "Kuis terbuka sekarang. Selesaikan sebelum jadwal berakhir.",
                UiKit.SUCCESS_SOFT, UiKit.SUCCESS
            )
            else -> ScheduleState(
                "Terbuka",
                "Kuis dapat dikerjakan sekarang.",
                UiKit.SOFT, UiKit.PRIMARY
            )
        }
    }

    /** Baris info horizontal label+nilai. */
    private fun infoRow(label: String, value: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
        }
        row.addView(UiKit.tv(this, label, 12.5f, UiKit.MUTED), LinearLayout.LayoutParams(px(64), UiKit.WRAP))
        row.addView(UiKit.tv(this, value, 13f, UiKit.NAVY, true), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        return row
    }

    /** Badge melingkar di kanan header. */
    private fun badge(text: String, bg: Int, fg: Int): TextView =
        UiKit.tv(this, text, 11.5f, fg, true).apply {
            background = UiKit.rounded(this@DetailKuisMandiriActivity, bg, 20)
            setPadding(px(10), px(4), px(10), px(4))
        }

    /** Catatan footer jika kuis belum bisa dikerjakan/sudah selesai. */
    private fun footerNote(text: String): LinearLayout {
        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(10), px(16), px(10))
            setBackgroundColor(Color.WHITE)
        }
        wrap.addView(
            UiKit.tv(this, text, 13f, UiKit.MUTED, true).apply {
                gravity = Gravity.CENTER
                background = UiKit.rounded(this@DetailKuisMandiriActivity, UiKit.DISABLED, 14)
                setPadding(px(12), px(14), px(12), px(14))
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP)
        )
        return wrap
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_detail_kuis_mandiri_id"
        const val EXTRA_CLASS_CODE = "extra_kuis_pelajar_code"
    }
}
