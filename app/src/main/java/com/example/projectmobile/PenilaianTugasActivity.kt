package com.example.projectmobile

import android.content.Intent
import android.net.Uri
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

/** Pengajar melihat pengumpulan sebuah tugas lalu memberi nilai dan catatan. */
class PenilaianTugasActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var classCode = ""
    private var taskId = ""
    // Data dari Firestore untuk Detail Tugas
    private var totalParticipants = 0
    private val submissions = mutableListOf<StudentSubmissionDto>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE) ?: ""
        taskId = intent.getStringExtra(EXTRA_TASK_ID) ?: ""
    }

    override fun onResume() {
        super.onResume()
        // Fetch data dari Firestore sebelum render
        loadCloudData()
    }

    /** Ambil data peserta dan pengumpulan dari Firestore sebelum render UI. */
    private fun loadCloudData() {
        val remaining = java.util.concurrent.atomic.AtomicInteger(2)
        
        // 1. Ambil jumlah peserta dari dokumen kelas (field participantCount)
        FirebaseManager.getTeacherClasses(
            onSuccess = { classes ->
                val cls = classes.firstOrNull { it.code == classCode }
                totalParticipants = cls?.participantCount ?: TeacherClassStore.participantCount(this, classCode)
                if (remaining.decrementAndGet() == 0) render()
            },
            onFailure = { msg ->
                // Fallback: gunakan nilai lokal (cache)
                totalParticipants = TeacherClassStore.participantCount(this, classCode)
                if (remaining.decrementAndGet() == 0) render()
            }
        )
        
        // 2. Ambil daftar pengumpulan dari Firestore
        FirebaseManager.getTaskSubmissions(
            classCode,
            taskId,
            onSuccess = { subs ->
                submissions.clear()
                submissions.addAll(subs)
                if (remaining.decrementAndGet() == 0) render()
            },
            onFailure = { msg ->
                // Fallback: list kosong (atau gunakan cache lokal jika ada)
                submissions.clear()
                if (remaining.decrementAndGet() == 0) render()
            }
        )
    }

    private fun render() {
        val cls = TeacherClassStore.byCode(this, classCode)
        val task = TeacherClassStore.tasks(this, classCode).firstOrNull { it.id == taskId }
        if (cls == null || task == null) {
            finish()
            return
        }
        setContentView(build(cls, task))
    }

    private fun initials(name: String): String =
        name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

    private fun build(cls: TeacherClass, task: TeacherTask): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Detail Tugas") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val ongoing = task.deadlineMillis > System.currentTimeMillis()

        // Ringkasan tugas
        val info = UiKit.card(this).apply { setPadding(px(16), px(16), px(16), px(16)) }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        top.addView(UiKit.badge(this, R.drawable.ic_assignment_check, Color.WHITE, UiKit.PRIMARY, 52, 14, 26))
        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(UiKit.tv(this, task.title, 17f, UiKit.NAVY, true))
        titleCol.addView(
            UiKit.tv(
                this,
                if (task.meeting > 0) "${cls.name}  •  Pertemuan ${task.meeting}" else cls.name,
                12.5f, UiKit.MUTED
            ),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 3)
        )
        top.addView(titleCol, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        info.addView(top)
        info.addView(
            if (ongoing) ClassUi.chip(this, "Tugas Berlangsung")
            else ClassUi.chip(this, "Tugas Selesai", UiKit.MUTED, UiKit.DISABLED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 12)
        )
        content.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))

        // Deskripsi tugas
        content.addView(
            UiKit.tv(this, "Deskripsi Tugas", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20)
        )
        val desc = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(16)) }
        val steps = task.instructions.lines().map { it.trim() }.filter { it.isNotEmpty() }
        when {
            steps.isEmpty() -> desc.addView(UiKit.tv(this, "Tidak ada instruksi tambahan.", 13.5f, UiKit.MUTED))
            steps.size == 1 -> desc.addView(UiKit.tv(this, steps[0], 14f, UiKit.NAVY).apply { setLineSpacing(px(2).toFloat(), 1f) })
            else -> steps.forEachIndexed { i, step ->
                desc.addView(
                    UiKit.tv(this, "${i + 1}. $step", 14f, UiKit.NAVY),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = if (i == 0) 0 else 8)
                )
            }
        }
        content.addView(desc, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        // Detail pengumpulan
        val detail = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        detail.addView(
            infoRow(R.drawable.ic_clock, "Batas Pengumpulan", TaskStore.format(task.deadlineMillis), remainingText(task.deadlineMillis)),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14)
        )
        detail.addView(
            infoRow(R.drawable.ic_person, "Tipe Tugas", "Individu", null),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14)
        )
        if (task.attachmentName.isNotBlank()) {
            detail.addView(
                infoRow(R.drawable.ic_attach, "Lampiran Tugas", task.attachmentName, null),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14)
            )
        }
        content.addView(detail, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

        // Status pengumpulan dari data cloud
        content.addView(
            UiKit.tv(this, "Status Pengumpulan", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20)
        )
        val submitted = submissions.size
        val notYet = (totalParticipants - submitted).coerceAtLeast(0)
        val tiles = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        tiles.addView(statTile(submitted, "Mengumpulkan", UiKit.SUCCESS, UiKit.SUCCESS_SOFT), UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        tiles.addView(statTile(notYet, "Belum Mengumpulkan", UiKit.DANGER, UiKit.DANGER_SOFT), UiKit.params(this, 0, UiKit.WRAP, start = 10, weight = 1f))
        content.addView(tiles, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))
        content.addView(
            UiKit.tv(this, "Data pengumpulan tersinkronisasi dari server.", 11.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )

        content.addView(
            UiKit.tv(this, "Daftar Pengumpulan Pelajar", 16f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 20)
        )

        if (submissions.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(28), px(24), px(28))
            }
            empty.addView(UiKit.badge(this, R.drawable.ic_assignment_check, UiKit.PRIMARY, UiKit.SOFT, 56, 28, 26))
            empty.addView(
                UiKit.tv(this, "Belum ada pengumpulan", 15f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14)
            )
            empty.addView(
                UiKit.tv(this, "Pengumpulan pelajar akan tampil di sini.", 12.5f, UiKit.MUTED).apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
            )
            content.addView(empty, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
            root.addView(scroll, UiKit.scrollParams())
            root.addView(UiKit.bottomBar(this, UiKit.primaryButton(this, "Edit Tugas") { openEdit() }))
            return root
        }

        // Render daftar pengumpulan
        for (sub in submissions) {
            val card = UiKit.card(this).apply { setPadding(px(16), px(16), px(16), px(16)) }
            val head = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            head.addView(
                UiKit.tv(this, initials(sub.uid), 14f, UiKit.PRIMARY, true).apply {
                    gravity = Gravity.CENTER
                    background = UiKit.oval(UiKit.SOFT)
                },
                LinearLayout.LayoutParams(px(44), px(44))
            )
            val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            col.addView(UiKit.tv(this, sub.studentName.ifBlank { sub.uid }, 15f, UiKit.NAVY, true))
            if (sub.studentName.isNotBlank()) {
                col.addView(UiKit.tv(this, "UID: ${sub.uid}", 10.5f, UiKit.MUTED))
            }
            col.addView(
                UiKit.tv(this, "Dikumpulkan ${TaskStore.format(sub.submittedAt)}", 12f, UiKit.MUTED),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
            )
            head.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
            card.addView(head)

            if (sub.answer.isNotBlank()) {
                card.addView(UiKit.tv(this, "Jawaban", 12.5f, UiKit.MUTED, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16))
                val answerBox = UiKit.tv(this, sub.answer, 14f, UiKit.NAVY).apply {
                    background = UiKit.rounded(this@PenilaianTugasActivity, UiKit.SOFT, 12)
                    setPadding(px(14), px(12), px(14), px(12))
                }
                card.addView(answerBox, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
            }

            if (sub.files.isNotEmpty() || sub.fileNames.isNotEmpty()) {
                card.addView(UiKit.tv(this, "Lampiran", 12.5f, UiKit.MUTED, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14))
                val count = maxOf(sub.files.size, sub.fileNames.size)
                for (index in 0 until count) {
                    val path = sub.files.getOrNull(index).orEmpty()
                    val label = sub.fileNames.getOrNull(index)
                        ?: path.substringAfterLast('/').ifBlank { "Lampiran ${index + 1}" }
                    val row = LinearLayout(this).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        if (path.isNotBlank()) {
                            isClickable = true
                            isFocusable = true
                            setOnClickListener { openSubmissionFile(path) }
                        }
                    }
                    row.addView(UiKit.icon(this, R.drawable.ic_description, 18, UiKit.PRIMARY), LinearLayout.LayoutParams(px(18), px(18)))
                    row.addView(UiKit.tv(this, label, 13.5f, UiKit.NAVY), UiKit.params(this, 0, UiKit.WRAP, start = 8, weight = 1f))
                    if (path.isNotBlank()) row.addView(UiKit.tv(this, "Buka", 12f, UiKit.PRIMARY, true))
                    card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
                }
            }

            // Nilai dan feedback melekat pada UID pelajar ini, bukan dibagikan ke semua pengumpulan.
            val grade = UiKit.card(this).apply { setPadding(px(14), px(8), px(14), px(14)) }
            grade.addView(UiKit.fieldLabel(this, "Nilai (0–100)"))
            val scoreField = UiKit.input(
                this, "Contoh: 85", sub.score?.toString() ?: "",
                InputType.TYPE_CLASS_NUMBER, R.drawable.ic_assignment_check
            )

            scoreField.filters = arrayOf(InputFilter { source, start, end, dest, dstart, dend ->
                val inserted = source.subSequence(start, end).toString()
                val candidate = dest.toString().replaceRange(dstart, dend, inserted)

                if (candidate.isEmpty()) {
                    null
                } else {
                    val number = candidate.toIntOrNull()
                    if (number != null && number in 0..100) null else ""
                }
            })

            grade.addView(scoreField)

            val scoreError = UiKit.tv(
                this,
                "Nilai hanya boleh antara 0–100.",
                12f,
                Color.RED
            ).apply {
                visibility = View.GONE
            }
            grade.addView(
                scoreError,
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 5)
            )

            scoreField.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    val value = scoreField.text?.toString()?.trim()?.toIntOrNull()
                    val invalid = value != null && value !in 0..100
                    scoreError.visibility = if (invalid) View.VISIBLE else View.GONE
                }
            }

            grade.addView(UiKit.fieldLabel(this, "Catatan untuk pelajar (opsional)"))
            val feedbackField = EditText(this).apply {
                hint = "Tuliskan masukan untuk pelajar"
                setText(sub.feedback)
                textSize = 15f
                setTextColor(UiKit.NAVY)
                setHintTextColor(Color.parseColor("#9AABC4"))
                background = UiKit.rounded(this@PenilaianTugasActivity, Color.WHITE, 12, UiKit.BORDER)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                minLines = 2
                maxLines = 5
                gravity = Gravity.TOP
                setPadding(px(16), px(12), px(16), px(12))
            }
            grade.addView(feedbackField, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
            grade.addView(
                UiKit.primaryButton(this, if (sub.score == null) "Simpan Nilai" else "Perbarui Nilai") {
                    saveGrade(sub, scoreField, scoreError, feedbackField)
                },
                UiKit.params(this, UiKit.MATCH, px(48), top = 12)
            )
            card.addView(grade, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))
            content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        }

        root.addView(scroll, UiKit.scrollParams())
        val editButton = UiKit.outlineButton(this, "Edit Tugas") { openEdit() }.apply {
            layoutParams = UiKit.params(this@PenilaianTugasActivity, UiKit.MATCH, px(52), top = 10)
        }
        root.addView(UiKit.bottomBar(this, editButton))
        return root
    }

    private fun openEdit() {
        val next = UiKit.withProfile(Intent(this, TambahKontenActivity::class.java), role, mode)
        next.putExtra(TambahKontenActivity.EXTRA_CODE, classCode)
        next.putExtra(TambahKontenActivity.EXTRA_TYPE, TambahKontenActivity.TYPE_TUGAS)
        next.putExtra(TambahKontenActivity.EXTRA_TASK_ID, taskId)
        startActivity(next)
    }

    private fun infoRow(iconRes: Int, label: String, value: String, extra: String?): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        row.addView(UiKit.badge(this, iconRes, UiKit.PRIMARY, UiKit.SOFT, 38, 10, 18))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, label, 11.5f, UiKit.MUTED))
        col.addView(UiKit.tv(this, value, 14f, UiKit.NAVY, true), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2))
        if (extra != null) {
            col.addView(UiKit.tv(this, extra, 12f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2))
        }
        row.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        return row
    }

    private fun statTile(count: Int, label: String, color: Int, bg: Int): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.rounded(this@PenilaianTugasActivity, bg, 14)
            setPadding(px(14), px(14), px(14), px(14))
        }
        tile.addView(UiKit.tv(this, "$count", 24f, color, true))
        tile.addView(UiKit.tv(this, label, 12f, UiKit.MUTED), UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2))
        return tile
    }

    private fun remainingText(deadline: Long): String {
        val diff = deadline - System.currentTimeMillis()
        if (diff <= 0L) return "Waktu pengumpulan sudah berakhir"
        val days = diff / 86_400_000L
        val hours = (diff % 86_400_000L) / 3_600_000L
        return when {
            days > 0L -> "Sisa $days hari $hours jam"
            hours > 0L -> "Sisa $hours jam"
            else -> "Kurang dari 1 jam lagi"
        }
    }

    private fun openSubmissionFile(filePath: String) {
        FirebaseAuthManager.getIdToken(
            onSuccess = { token ->
                Thread {
                    try {
                        val signedUrl = MateriStorageApi.signedUrl(token, classCode, filePath)
                        runOnUiThread {
                            try {
                                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(signedUrl)))
                            } catch (_: Exception) {
                                UiKit.toast(this, "Tidak ada aplikasi untuk membuka lampiran.")
                            }
                        }
                    } catch (error: Exception) {
                        runOnUiThread { UiKit.toast(this, "Gagal membuka lampiran: ${error.message}") }
                    }
                }.start()
            },
            onFailure = { error -> UiKit.toast(this, "Sesi login tidak valid: $error") }
        )
    }

    private fun saveGrade(
        submission: StudentSubmissionDto,
        scoreField: EditText,
        scoreError: android.widget.TextView,
        feedbackField: EditText
    ) {
        val score = scoreField.text?.toString()?.trim()?.toIntOrNull()
        if (score == null || score !in 0..100) {
            scoreError.text = "Nilai hanya boleh antara 0–100."
            scoreError.visibility = View.VISIBLE
            scoreField.requestFocus()
            return
        }

        scoreError.visibility = View.GONE
        val feedback = feedbackField.text?.toString()?.trim().orEmpty()
        FirebaseManager.saveTeacherGrade(
            classCode = classCode,
            taskId = taskId,
            studentUid = submission.uid,
            score = score,
            feedback = feedback,
            onSuccess = {
                UiKit.toast(this, "Nilai ${submission.studentName.ifBlank { submission.uid }} berhasil disimpan")
                loadCloudData()
            },
            onFailure = { error -> UiKit.toast(this, "Gagal menyimpan nilai: $error") }
        )
    }

    companion object {
        const val EXTRA_CLASS_CODE = "extra_penilaian_class"
        const val EXTRA_TASK_ID = "extra_penilaian_task"
    }
}

