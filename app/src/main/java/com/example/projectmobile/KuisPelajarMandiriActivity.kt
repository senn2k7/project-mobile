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

/** Daftar kuis Firestore dari pengajar untuk satu kelas mandiri (sisi pelajar). */
class KuisPelajarMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var code = ""

    override fun finish() {
        super.finish()
        UiKit.slideTransition(this, opening = false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PELAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        code = intent.getStringExtra(EXTRA_CODE).orEmpty().trim().uppercase()
    }

    override fun onResume() {
        super.onResume()
        val info = ClassStore.byCode(this, code)
        if (info == null) {
            finish()
            return
        }
        showLoading(info)
        FirebaseManager.getClassQuizzes(
            classCode = info.code,
            onSuccess = { quizzes ->
                if (isFinishing || isDestroyed) return@getClassQuizzes
                if (quizzes.isEmpty()) {
                    setContentView(build(info, emptyList(), emptyMap()))
                    return@getClassQuizzes
                }

                val attempts = mutableMapOf<String, QuizAttempt?>()
                var remaining = quizzes.size
                quizzes.forEach { quiz ->
                    FirebaseManager.getStudentQuizAttempt(
                        classCode = info.code,
                        quizId = quiz.id,
                        onSuccess = { attempt ->
                            if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                            attempts[quiz.id] = attempt
                            remaining--
                            if (remaining == 0) {
                                setContentView(build(info, quizzes, attempts))
                            }
                        },
                        onFailure = { message ->
                            if (isFinishing || isDestroyed) return@getStudentQuizAttempt
                            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                            attempts[quiz.id] = null
                            remaining--
                            if (remaining == 0) {
                                setContentView(build(info, quizzes, attempts))
                            }
                        }
                    )
                }
            },
            onFailure = { message ->
                if (!isFinishing && !isDestroyed) {
                    showError(info, message)
                }
            }
        )
    }

    private fun showLoading(info: ClassInfo) {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(UiKit.tv(this, info.name, 14f, UiKit.MUTED))
        content.addView(
            UiKit.tv(this, "Memuat kuis dari server...", 13f, UiKit.MUTED).apply {
                gravity = Gravity.CENTER
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 32)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun showError(info: ClassInfo, message: String) {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(UiKit.tv(this, info.name, 14f, UiKit.MUTED))
        content.addView(
            UiKit.tv(this, "Gagal memuat kuis: $message", 13f, UiKit.DANGER),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20)
        )
        root.addView(scroll, UiKit.scrollParams())
        setContentView(root)
    }

    private fun build(
        info: ClassInfo,
        quizzes: List<Quiz>,
        attempts: Map<String, QuizAttempt?>
    ): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)
        content.addView(
            UiKit.tv(this, info.name, 14f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 8)
        )

        if (quizzes.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(32), px(24), px(32))
            }
            empty.addView(UiKit.badge(this, R.drawable.ic_assignment_check, UiKit.PRIMARY, UiKit.SOFT, 64, 32, 30))
            empty.addView(
                UiKit.tv(this, "Belum Ada Kuis", 16f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16)
            )
            empty.addView(
                UiKit.tv(this, "Kuis dari pengajar akan tampil di sini.", 13f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
            )
            content.addView(empty, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        } else {
            quizzes.forEach { quiz ->
                content.addView(
                    quizCard(quiz, attempts[quiz.id]),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
                )
            }
        }
        root.addView(scroll, UiKit.scrollParams())
        return root
    }

    private fun quizCard(q: Quiz, attempt: QuizAttempt?): View {
        val card = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            setPadding(px(14), px(14), px(14), px(14))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val next = UiKit.withProfile(
                    Intent(this@KuisPelajarMandiriActivity, DetailKuisMandiriActivity::class.java),
                    role,
                    mode
                )
                next.putExtra(DetailKuisMandiriActivity.EXTRA_QUIZ_ID, q.id)
                next.putExtra(EXTRA_CODE, q.classCode.ifBlank { code })
                startActivity(next)
                UiKit.slideTransition(this@KuisPelajarMandiriActivity, opening = true)
            }
        }
        card.addView(UiKit.badge(this, R.drawable.ic_assignment_check, Color.WHITE, UiKit.PRIMARY, 48, 12, 24))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, q.title, 15f, UiKit.NAVY, true))
        val subTextRaw = buildString {
            append("${q.questions.size} soal  •  ${q.durationMin} menit")
            if (q.scheduleStart > 0 || q.scheduleEnd > 0) {
                val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale("id", "ID"))
                if (q.scheduleStart > 0) append("  •  Mulai: ${sdf.format(java.util.Date(q.scheduleStart))}")
                if (q.scheduleEnd > 0) append("  •  Selesai: ${sdf.format(java.util.Date(q.scheduleEnd))}")
            }
        }
        val subText = subTextRaw.replace("  \u2022  Mulai", "\nMulai")
        col.addView(
            UiKit.tv(this, subText, 12f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        card.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 14, weight = 1f))
        val status = when {
            attempt == null -> "Belum dikerjakan"
            attempt.isFinished -> "Sudah dikerjakan"
            else -> "Sedang dikerjakan"
        }
        card.addView(ClassUi.chip(this, status), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 8))
        return card
    }

    companion object {
        const val EXTRA_CODE = "extra_kuis_pelajar_code"
    }
}
