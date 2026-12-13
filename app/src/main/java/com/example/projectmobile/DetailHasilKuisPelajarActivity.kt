package com.example.projectmobile

import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Pengajar membuka hasil pengerjaan satu pelajar: jawaban per soal,
 * jawaban yang benar, dan pembahasan kunci milik pengajar.
 *
 * Satu soal dirender sebagai SATU kartu (pertanyaan, status, jawaban pelajar,
 * kunci, pembahasan, dan panel evaluasi isian singkat) agar mudah dibaca.
 */
class DetailHasilKuisPelajarActivity : AppCompatActivity() {

    private var quizId = ""
    private var classCode = ""
    private var studentUid = ""
    private var studentLabel = ""
    private var loadedQuiz: Quiz? = null
    private var attemptListener: com.google.firebase.firestore.ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        quizId = intent.getStringExtra(EXTRA_QUIZ_ID).orEmpty()
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE).orEmpty()
        studentUid = intent.getStringExtra(EXTRA_STUDENT_UID).orEmpty()
        studentLabel = intent.getStringExtra(EXTRA_STUDENT_LABEL).orEmpty()
    }

    override fun onResume() {
        super.onResume()
        if (quizId.isBlank() || classCode.isBlank() || studentUid.isBlank()) {
            showMessage("Data hasil pelajar tidak lengkap.")
            return
        }
        showLoading()
        FirebaseManager.getTeacherQuiz(
            classCode,
            quizId,
            onSuccess = { quiz ->
                loadedQuiz = quiz
                resolveStudentNameIfNeeded { reload() }
            },
            onFailure = { message -> showMessage(message) }
        )
    }

    override fun onStop() {
        super.onStop()
        attemptListener?.remove()
        attemptListener = null
    }

    /** Bila label yang diterima masih berupa UID/kosong, ambil nama asli dari pelajar_mandiri/{uid} sekali. */
    private fun resolveStudentNameIfNeeded(onDone: () -> Unit) {
        val looksLikeUid = studentLabel.isBlank() ||
            studentLabel.startsWith("Pelajar • ") ||
            studentLabel.startsWith("Pelajar •")
        if (!looksLikeUid || studentUid.isBlank()) {
            onDone()
            return
        }
        com.google.firebase.firestore.FirebaseFirestore.getInstance()
            .collection("pelajar_mandiri")
            .document(studentUid)
            .get()
            .addOnSuccessListener { snapshot ->
                val name = snapshot.getString("nama")?.trim().orEmpty()
                if (name.isNotBlank()) studentLabel = name
                onDone()
            }
            .addOnFailureListener { onDone() }
    }

    /** Memantau percobaan pelajar terpilih secara real-time. */
    private fun reload() {
        val quiz = loadedQuiz ?: return
        attemptListener?.remove()
        attemptListener = FirebaseManager.listenTeacherQuizAttempts(
            classCode,
            quizId,
            onUpdate = { attempts ->
                val attempt = attempts.firstOrNull { it.uid == studentUid }
                if (attempt == null) {
                    showMessage("Hasil pelajar ini tidak ditemukan.")
                    return@listenTeacherQuizAttempts
                }
                if (!attempt.isFinished) {
                    showMessage("Pelajar masih mengerjakan kuis ini.")
                    return@listenTeacherQuizAttempts
                }
                setContentView(build(quiz, attempt))
            },
            onError = { message -> showMessage(message) }
        )
    }

    private fun showLoading() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Pelajar") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER
            setPadding(px(24), px(32), px(24), px(32))
        }
        card.addView(UiKit.tv(this, "Memuat hasil pelajar dari Firestore...", 14f, UiKit.MUTED))
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun showMessage(message: String) {
        if (isFinishing) return
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Pelajar") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(22), px(28), px(22), px(28))
        }
        card.addView(UiKit.tv(this, "Hasil pelajar belum dapat dimuat", 16f, UiKit.NAVY, true))
        card.addView(
            UiKit.tv(this, message, 13f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun build(q: Quiz, a: QuizAttempt): View {
        val (score, percent) = calculateScore(q, a)
        val total = q.questions.size

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Pelajar") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val summary = UiKit.card(this).apply {
            setPadding(px(16), px(16), px(16), px(16))
        }
        summary.addView(
            UiKit.tv(this, studentLabel.ifBlank { "Pelajar" }, 17f, UiKit.NAVY, true)
        )
        summary.addView(
            UiKit.tv(this, q.title, 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        summary.addView(
            UiKit.divider(this),
            UiKit.params(this, UiKit.MATCH, px(1), top = 12, bottom = 12)
        )

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(
            UiKit.tv(this, "Skor: $score", 24f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        stats.addView(
            UiKit.tv(this, "$percent%", 24f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        summary.addView(stats)

        summary.addView(
            UiKit.tv(
                this,
                "Selesai ${if (a.finishedAt > 0) TaskStore.format(a.finishedAt) else "Waktu tidak tersedia"}",
                12f,
                UiKit.MUTED
            ),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        val hasEssay = q.questions.any { it.type == QuizStore.TYPE_ISIAN }
        val isGraded = if (hasEssay) a.gradedAt > 0 else a.isFinished
        summary.addView(
            UiKit.tv(
                this,
                if (isGraded) "Sudah dinilai" else "Belum dinilai - klik soal isian untuk memberi nilai manual",
                12f,
                if (isGraded) UiKit.SUCCESS else UiKit.DANGER
            ),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        content.addView(summary, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))

        content.addView(
            UiKit.tv(this, "Analisis Soal", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22)
        )

        q.questions.forEachIndexed { index, question ->
            val chosen = a.answers.getOrNull(index) ?: -1
            val typed = a.texts.getOrNull(index).orEmpty()
            val maxP = getQuestionMaxPoints(total, index)
            val manualKey = index.toString()
            val manualScores = a.manualScores.toMutableMap()
            val currentManual: Int? = manualScores[manualKey]

            val autoRight = QuizStore.isCorrect(question, chosen, typed)
            val assignedPoints = currentManual ?: if (autoRight) maxP else 0
            val effectiveRight = assignedPoints > 0

            // ---- Satu kartu per soal ----
            val card = UiKit.card(this).apply {
                setPadding(px(16), px(14), px(16), px(14))
            }

            // Header: nomor + teks soal + chip status / poin
            val headerRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.TOP
            }
            val qCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            qCol.addView(UiKit.tv(this, "Soal ${index + 1} (Bobot: $maxP poin)", 12f, UiKit.MUTED, true))
            qCol.addView(
                UiKit.tv(this, question.text, 14.5f, UiKit.NAVY).apply {
                    maxLines = 5
                    ellipsize = TextUtils.TruncateAt.END
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2)
            )
            headerRow.addView(qCol, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            headerRow.addView(
                ClassUi.chip(this, "$assignedPoints / $maxP", if (assignedPoints > 0) UiKit.SUCCESS else UiKit.DANGER, if (assignedPoints > 0) UiKit.SUCCESS_SOFT else UiKit.DANGER_SOFT),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 10)
            )
            card.addView(headerRow)

            // Jawaban pelajar
            card.addView(
                UiKit.divider(this),
                UiKit.params(this, UiKit.MATCH, px(1), top = 10, bottom = 8)
            )
            card.addView(
                UiKit.tv(
                    this,
                    if (question.type == QuizStore.TYPE_ISIAN) "Jawaban pelajar" else "Pilihan pelajar",
                    11.5f,
                    UiKit.MUTED
                )
            )
            val answerLine = when {
                question.type == QuizStore.TYPE_ISIAN ->
                    if (typed.isBlank()) "(tidak dijawab)" else typed
                chosen < 0 -> "(tidak dijawab)"
                else -> "ABCD"[chosen] + ". " + question.options.getOrElse(chosen) { "" }
            }
            card.addView(
                UiKit.tv(this, answerLine, 14f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2)
            )

            // Kunci jawaban
            val keyLine = if (question.type == QuizStore.TYPE_ISIAN) {
                question.answer.split("|").joinToString(" / ")
            } else {
                "ABCD"[question.correctIndex.coerceIn(0, 3)] + ". " +
                    question.options.getOrElse(question.correctIndex) { "" }
            }
            if (keyLine.isNotBlank()) {
                card.addView(
                    UiKit.tv(this, "Kunci: $keyLine", 13f, UiKit.SUCCESS, true),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }

            // Pembahasan
            if (question.explanation.isNotBlank()) {
                card.addView(
                    UiKit.tv(this, "Pembahasan: ${question.explanation}", 12.5f, UiKit.MUTED),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
            }

            // ---- Panel evaluasi khusus soal isian singkat ----
            if (question.type == QuizStore.TYPE_ISIAN) {
                card.addView(
                    UiKit.divider(this),
                    UiKit.params(this, UiKit.MATCH, px(1), top = 12, bottom = 10)
                )

                val statusBox = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(px(12), px(10), px(12), px(10))
                }

                fun paintStatus(pts: Int, mode: String) {
                    val isGood = pts > 0
                    val accent = if (isGood) UiKit.SUCCESS else UiKit.DANGER
                    val soft = if (isGood) UiKit.SUCCESS_SOFT else UiKit.DANGER_SOFT
                    statusBox.background = UiKit.rounded(this, soft, 10, accent)
                    statusBox.removeAllViews()
                    val title = when (mode) {
                        "manual" -> "Status: Nilai Manual Pengajar ($pts / $maxP Poin)"
                        "preview" -> "Poin yang akan disimpan: $pts / $maxP"
                        else -> "Status: Penilaian Otomatis ($pts / $maxP Poin)"
                    }
                    statusBox.addView(UiKit.tv(this, title, 12.5f, accent, true))
                    if (mode == "auto") {
                        statusBox.addView(
                            UiKit.tv(
                                this,
                                "Soal isian dapat dinilai manual (0 s.d. $maxP poin) lewat tombol Evaluasi.",
                                11.5f,
                                UiKit.MUTED
                            ),
                            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2)
                        )
                    }
                }
                paintStatus(assignedPoints, if (currentManual != null) "manual" else "auto")
                card.addView(statusBox, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))

                // Text box nilai poin (lebih besar agar mudah diketik)
                val inputWrap = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    visibility = View.GONE
                }
                val valueField = UiKit.input(
                    this,
                    "Masukkan nilai (0 - $maxP poin)",
                    currentManual?.toString() ?: "",
                    InputType.TYPE_CLASS_NUMBER
                ).apply {
                    textSize = 18f
                    gravity = Gravity.CENTER
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        px(60)
                    )
                }
                inputWrap.addView(
                    UiKit.tv(this, "Ketik nilai poin (maks $maxP) lalu tekan Simpan.", 11.5f, UiKit.MUTED)
                )
                inputWrap.addView(valueField, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
                card.addView(inputWrap, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

                valueField.addTextChangedListener(object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                        val v = parsePoints(s?.toString().orEmpty(), maxP)
                        if (v != null) paintStatus(v, "preview")
                    }
                    override fun afterTextChanged(s: Editable?) {}
                })

                // Tombol aksi: Evaluasi -> Simpan Nilai (besar, penuh lebar, mudah ditekan)
                val holder = arrayOfNulls<TextView>(1)
                val actionBtn = UiKit.tv(
                    this,
                    "Evaluasi",
                    16f,
                    UiKit.PRIMARY,
                    true
                ).apply {
                    gravity = Gravity.CENTER
                    minHeight = px(56)
                    setPadding(px(18), px(16), px(18), px(16))
                    background = UiKit.rounded(this@DetailHasilKuisPelajarActivity, android.graphics.Color.WHITE, 16, UiKit.PRIMARY)
                    isClickable = true
                    isFocusable = true
                    layoutParams = UiKit.params(
                        this@DetailHasilKuisPelajarActivity,
                        UiKit.MATCH,
                        UiKit.WRAP,
                        top = 14
                    )
                }
                fun setActionMode(saving: Boolean = false) {
                    val inputOpen = inputWrap.visibility == View.VISIBLE
                    actionBtn.text = when {
                        saving -> "Menyimpan..."
                        inputOpen -> "Simpan Nilai"
                        else -> "Evaluasi"
                    }
                    actionBtn.alpha = if (saving) 0.7f else 1f
                    actionBtn.isEnabled = !saving
                    actionBtn.setTextColor(if (inputOpen || saving) android.graphics.Color.WHITE else UiKit.PRIMARY)
                    actionBtn.background = UiKit.rounded(
                        this,
                        if (inputOpen || saving) UiKit.PRIMARY else android.graphics.Color.WHITE,
                        16,
                        UiKit.PRIMARY
                    )
                }
                actionBtn.setOnClickListener {
                    if (inputWrap.visibility != View.VISIBLE) {
                        // Tahap 1: tampilkan text box nilai
                        inputWrap.visibility = View.VISIBLE
                        setActionMode()
                        valueField.requestFocus()
                    } else {
                        // Tahap 2: validasi lalu simpan ke Firestore
                        val value = parsePoints(valueField.text?.toString().orEmpty(), maxP)
                        if (value == null) {
                            Toast.makeText(
                                this,
                                "Masukkan nilai antara 0 sampai $maxP.",
                                Toast.LENGTH_SHORT
                            ).show()
                            return@setOnClickListener
                        }
                        manualScores[manualKey] = value
                        // Tulis poin untuk SEMUA soal, bukan hanya soal isian yang diedit.
                        // Dengan begitu perangkat pelajar bisa mengetahui soal mana yang benar
                        // tanpa perlu menerima kunci jawaban dari Firestore.
                        val totalQuestions = q.questions.size
                        val fullScores = LinkedHashMap<String, Int>()
                        q.questions.forEachIndexed { i, question ->
                            val key = i.toString()
                            val maxPts = getQuestionMaxPoints(totalQuestions, i)
                            val autoPts = if (
                                QuizStore.isCorrect(
                                    question,
                                    a.answers.getOrNull(i) ?: -1,
                                    a.texts.getOrNull(i).orEmpty()
                                )
                            ) maxPts else 0
                            val chosenPts = manualScores[key] ?: autoPts
                            fullScores[key] = chosenPts.coerceIn(0, maxPts)
                        }
                        val (_, newPercent) = calculateScore(q, a, fullScores)
                        val newCorrect = fullScores.values.count { it > 0 }

                        manualScores.clear()
                        manualScores.putAll(fullScores)

                        setActionMode(saving = true)
                        FirebaseManager.saveTeacherManualScores(
                            classCode = classCode,
                            quizId = quizId,
                            studentUid = studentUid,
                            manualScores = fullScores,
                            correct = newCorrect,
                            percent = newPercent,
                            onSuccess = {
                                Toast.makeText(this, "Nilai poin berhasil disimpan", Toast.LENGTH_SHORT).show()
                                reload()
                            },
                            onFailure = { err ->
                                setActionMode(saving = false)
                                Toast.makeText(this, "Gagal menyimpan: $err", Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                }
                holder[0] = actionBtn
                card.addView(actionBtn)
            }

            content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))
        }

        root.addView(scroll, UiKit.scrollParams())
        return root
    }

    private fun parsePoints(raw: String, maxP: Int): Int? {
        val t = raw.trim()
        if (t.isEmpty()) return null
        val n = t.toIntOrNull() ?: return null
        if (n < 0 || n > maxP) return null
        return n
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_detail_hasil_pelajar_id"
        const val EXTRA_CLASS_CODE = "extra_detail_hasil_pelajar_code"
        const val EXTRA_STUDENT_UID = "extra_detail_hasil_pelajar_uid"
        const val EXTRA_STUDENT_LABEL = "extra_detail_hasil_pelajar_label"
    }
}