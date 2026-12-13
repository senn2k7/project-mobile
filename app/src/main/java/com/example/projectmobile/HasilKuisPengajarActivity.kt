package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.QuerySnapshot
import kotlin.math.roundToInt

/** Pengajar melihat hasil kuis dari Firestore dan menghitung nilai dengan kunci milik pengajar. */
class HasilKuisPengajarActivity : AppCompatActivity() {

    private var quizId = ""
    private var classCode = ""
    private var attemptListener: com.google.firebase.firestore.ListenerRegistration? = null

    // Cache nama asli pelajar per uid (dari pelajar_mandiri/{uid}.nama), diperbarui tiap snapshot attempt masuk.
    private val studentNameCache = mutableMapOf<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        quizId = intent.getStringExtra(EXTRA_QUIZ_ID).orEmpty()
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE).orEmpty()
            .ifBlank { QuizStore.byId(this, quizId)?.classCode.orEmpty() }
    }

    override fun onResume() {
        super.onResume()
        if (quizId.isBlank() || classCode.isBlank()) {
            showMessage("Data kuis tidak lengkap. Buka hasil kuis dari daftar kuis kelas.")
            return
        }
        showLoading()
        FirebaseManager.getTeacherQuiz(
            classCode,
            quizId,
            onSuccess = { quiz ->
                FirebaseManager.listenTeacherQuizAttempts(
                    classCode,
                    quizId,
                    onUpdate = { attempts ->
                        // Render dulu dengan nama cache (jika ada), lalu segarkan nama dari cloud dan render ulang.
                        setContentView(build(quiz, attempts))
                        refreshStudentNames(attempts.map { it.uid }.distinct()) {
                            setContentView(build(quiz, attempts))
                        }
                    },
                    onError = { message -> showMessage(message) }
                )?.let { listener ->
                    attemptListener?.remove()
                    attemptListener = listener
                }
            },
            onFailure = { message -> showMessage(message) }
        )
    }

    private fun showLoading() {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER
            setPadding(px(24), px(32), px(24), px(32))
        }
        card.addView(UiKit.tv(this, "Memuat hasil kuis dari Firestore...", 14f, UiKit.MUTED))
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun showMessage(message: String) {
        if (isFinishing) return
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(22), px(28), px(22), px(28))
        }
        card.addView(UiKit.tv(this, "Hasil belum dapat dimuat", 16f, UiKit.NAVY, true))
        card.addView(
            UiKit.tv(this, message, 13f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 18))
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun statColumn(label: String, value: String): LinearLayout {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        col.addView(
            UiKit.tv(this, value, 22f, UiKit.NAVY, true).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP)
        )
        col.addView(
            UiKit.tv(this, label, 12f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        return col
    }

    private fun build(q: Quiz, allAttempts: List<QuizAttempt>): View {
        val finished = allAttempts.filter { it.isFinished }
        val inProgress = allAttempts.count { !it.isFinished }
        val scored = finished.map { attempt ->
            val correct = effectiveCorrectCount(q, attempt)
            val total = q.questions.size
            val percent = effectivePercent(q, attempt)
            attempt.copy(correct = correct, total = total, percent = percent)
        }
        val average = if (scored.isEmpty()) 0 else scored.map { it.percent }.average().roundToInt()
        val passed = scored.count { it.percent >= q.passScore }
        val className = TeacherClassStore.byCode(this, q.classCode)?.name.orEmpty()

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Hasil Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val summary = UiKit.card(this).apply {
            setPadding(px(16), px(16), px(16), px(16))
        }
        summary.addView(UiKit.tv(this, q.title, 18f, UiKit.NAVY, true))
        summary.addView(
            UiKit.tv(
                this,
                "${className.ifBlank { q.classCode }}  •  ${q.questions.size} soal  •  ${q.durationMin} menit",
                12.5f,
                UiKit.MUTED
            ),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
        )
        summary.addView(UiKit.divider(this), UiKit.params(this, UiKit.MATCH, px(1), top = 14, bottom = 14))

        val editBtn = UiKit.outlineButton(this, "Edit Kuis") {
            val editIntent = Intent(this, BuatKuisMandiriActivity::class.java)
            editIntent.putExtra(BuatKuisMandiriActivity.EXTRA_EDIT_QUIZ_ID, q.id)
            editIntent.putExtra(BuatKuisMandiriActivity.EXTRA_CODE, q.classCode)
            startActivity(editIntent)
        }
        summary.addView(editBtn, UiKit.params(this, UiKit.MATCH, px(48), top = 4, bottom = 12))

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(statColumn("Mengerjakan", "$inProgress"), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        stats.addView(statColumn("Selesai", "${scored.size}"), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        summary.addView(stats)
        summary.addView(
            UiKit.tv(this, "Lulus: $passed dari ${scored.size} pelajar", 12f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
        )
        content.addView(summary, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))

        if (allAttempts.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(28), px(24), px(28))
            }
            empty.addView(UiKit.tv(this, "Belum ada yang mengerjakan", 15f, UiKit.NAVY, true))
            empty.addView(
                UiKit.tv(this, "Hasil pelajar akan tampil di sini setelah kuis dikerjakan.", 12.5f, UiKit.MUTED)
                    .apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
            )
            content.addView(empty, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
            root.addView(scroll, UiKit.scrollParams())
            return root
        }

        content.addView(
            UiKit.tv(this, "Hasil Pelajar", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22)
        )
        allAttempts.forEach { attempt ->
            val score = scored.firstOrNull { it.uid == attempt.uid }
            val isFinished = attempt.isFinished
            val passedAttempt = score != null && score.percent >= q.passScore
            val card = UiKit.card(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(px(16), px(14), px(16), px(14))
            }
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val identity = attempt.uid.ifBlank { "UID tidak tersedia" }
            val realName = studentNameCache[attempt.uid]?.trim().orEmpty()
            val studentLabel = if (realName.isNotBlank()) {
                realName
            } else {
                "Pelajar • ${identity.take(12)}"
            }
            col.addView(UiKit.tv(this, studentLabel, 14f, UiKit.NAVY, true))
            val detail = if (isFinished) {
                "${score?.correct ?: 0}/${q.questions.size} benar  •  ${if (attempt.finishedAt > 0) TaskStore.format(attempt.finishedAt) else "Waktu tidak tersedia"}"
            } else {
                "Sedang mengerjakan"
            }
            col.addView(UiKit.tv(this, detail, 12f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 3))
            card.addView(col, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
            if (isFinished && score != null) {
                val hasEssay = q.questions.any { it.type == QuizStore.TYPE_ISIAN }
                val isGraded = if (hasEssay) attempt.gradedAt > 0 else isFinished
                card.addView(
                    UiKit.tv(this, "${score.percent}", 22f, if (passedAttempt) UiKit.SUCCESS else UiKit.DANGER, true),
                    UiKit.params(this, UiKit.WRAP, UiKit.WRAP, end = 10)
                )
                if (isGraded) {
                    if (hasEssay) {
                        card.addView(
                            ClassUi.chip(this, "Sudah Dinilai Pengajar", UiKit.SUCCESS, UiKit.SUCCESS_SOFT),
                            UiKit.params(this, UiKit.WRAP, UiKit.WRAP)
                        )
                    } else {
                        card.addView(
                            ClassUi.chip(this, "Sudah Dinilai Sistem", UiKit.SUCCESS, UiKit.SUCCESS_SOFT),
                            UiKit.params(this, UiKit.WRAP, UiKit.WRAP)
                        )
                    }
                } else {
                    card.addView(
                        ClassUi.chip(this, "Belum Dinilai", UiKit.MUTED, UiKit.SOFT),
                        UiKit.params(this, UiKit.WRAP, UiKit.WRAP)
                    )
                }
            } else {
                card.addView(ClassUi.chip(this, "Berlangsung", UiKit.PRIMARY, UiKit.SOFT))
            }
            // Klik salah satu pelajar untuk melihat hasil pengerjaan kuisnya (analisis soal per pelajar)
            if (isFinished && attempt.uid.isNotBlank()) {
                card.isClickable = true
                card.isFocusable = true
                card.setOnClickListener {
                    val intent = Intent(this, DetailHasilKuisPelajarActivity::class.java)
                    intent.putExtra(DetailHasilKuisPelajarActivity.EXTRA_QUIZ_ID, q.id)
                    intent.putExtra(DetailHasilKuisPelajarActivity.EXTRA_CLASS_CODE, classCode.ifBlank { q.classCode })
                    intent.putExtra(DetailHasilKuisPelajarActivity.EXTRA_STUDENT_UID, attempt.uid)
                    intent.putExtra(DetailHasilKuisPelajarActivity.EXTRA_STUDENT_LABEL, studentLabel)
                    startActivity(intent)
                }
            }
            content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        }

        root.addView(scroll, UiKit.scrollParams())
        return root
    }

    /** Ambil nama asli pelajar dari dokumen profil pelajar_mandiri/{uid} untuk setiap uid yang belum/cukup segar. */
    private fun refreshStudentNames(uids: List<String>, onDone: () -> Unit) {
        val todo = uids.filter { it.isNotBlank() }
        if (todo.isEmpty()) {
            onDone()
            return
        }
        val db = com.google.firebase.firestore.FirebaseFirestore.getInstance()
        val tasks = todo.map { uid -> db.collection("pelajar_mandiri").document(uid).get() }
        com.google.android.gms.tasks.Tasks.whenAllSuccess<com.google.firebase.firestore.DocumentSnapshot>(tasks)
            .addOnSuccessListener { profiles ->
                profiles.forEach { prof ->
                    val name = prof.getString("nama")?.trim().orEmpty()
                    if (name.isNotBlank()) studentNameCache[prof.id] = name
                }
                onDone()
            }
            .addOnFailureListener { onDone() }
    }

    companion object {
        const val EXTRA_QUIZ_ID = "extra_hasil_kuis_pengajar_id"
        const val EXTRA_CLASS_CODE = "extra_hasil_kuis_pengajar_code"
    }
}
