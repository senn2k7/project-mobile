package com.example.projectmobile

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.util.Log
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Pengajar membuat kuis untuk kelas mandiri. Soal bisa ditulis satu per satu, ditempel sekaligus,
 * atau diimpor dari berkas (.docx / .txt). Ada soal pilihan ganda dan isian singkat.
 */
class BuatKuisMandiriActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var code = ""

    private lateinit var etTitle: EditText
    private lateinit var etInstruction: EditText
    private lateinit var questionsBox: LinearLayout
    private var tvQuestions: TextView? = null
    private var tvSchedule: TextView? = null
    private var tvScheduleEnd: TextView? = null
    private var meeting = 0
    private var duration = 20
    private var scheduleStart = 0L
    private var scheduleEnd = 0L
    private var editQuizId = ""
    private var setDurationDisplay: ((Int) -> Unit)? = null

    private class Block(
        val type: String,
        val root: LinearLayout,
        val heading: TextView,
        val etQuestion: EditText,
        val etOptions: List<EditText>,
        val letters: List<TextView>,
        val etAnswer: EditText?,
        var correct: Int = -1
    )

    private val blocks = mutableListOf<Block>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        code = intent.getStringExtra(EXTRA_CODE) ?: ""
        editQuizId = intent.getStringExtra(EXTRA_EDIT_QUIZ_ID) ?: ""
        if (TeacherClassStore.byCode(this, code) == null) {
            finish()
            return
        }
        setContentView(build())
        if (editQuizId.isNotEmpty()) prefillExistingQuiz()
        updateQuestionCount()
    }

    private fun prefillExistingQuiz() {
        FirebaseManager.getTeacherQuiz(
            classCode = code,
            quizId = editQuizId,
            onSuccess = { existing ->
                etTitle.setText(existing.title)
                etInstruction.setText(existing.instruction)
                duration = existing.durationMin
                meeting = existing.meeting
                scheduleStart = existing.scheduleStart
                scheduleEnd = existing.scheduleEnd
                if (scheduleStart > 0 && scheduleEnd > scheduleStart) {
                    syncDurationFromSchedule()
                } else {
                    setDurationDisplay?.invoke(duration)
                    updateScheduleText()
                }
                existing.questions.forEach { addBlock(it.type, it) }
                updateQuestionCount()
            },
            onFailure = { message ->
                UiKit.toast(this, message)
                finish()
            }
        )
    }

    private fun field(hint: String, multiline: Boolean, minLines: Int = 2): EditText = EditText(this).apply {
        this.hint = hint
        textSize = 15f
        setTextColor(UiKit.NAVY)
        setHintTextColor(Color.parseColor("#9AABC4"))
        background = UiKit.rounded(this@BuatKuisMandiriActivity, Color.WHITE, 12, UiKit.BORDER)
        setPadding(px(14), px(10), px(14), px(10))
        if (multiline) {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            this.minLines = minLines
            maxLines = 8
            gravity = Gravity.TOP
        } else {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            maxLines = 2
        }
    }

    /** Deretan pilihan (chip) yang tampil langsung di form, tanpa pop-up. */
    private fun chipGroup(labels: List<String>, selected: Int, onSelect: (Int) -> Unit): View {
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun paint(sel: Int) {
            row.removeAllViews()
            labels.forEachIndexed { i, label ->
                val on = i == sel
                val chip = UiKit.tv(this, label, 13f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                    gravity = Gravity.CENTER
                    setPadding(px(16), 0, px(16), 0)
                    background = if (on) UiKit.rounded(this@BuatKuisMandiriActivity, UiKit.PRIMARY, 18)
                    else UiKit.rounded(this@BuatKuisMandiriActivity, Color.WHITE, 18, UiKit.BORDER)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        onSelect(i)
                        paint(i)
                    }
                }
                row.addView(chip, UiKit.params(this, UiKit.WRAP, px(36), end = 8))
            }
        }
        paint(selected)
        scroll.addView(row)
        return scroll
    }

    private fun updateQuestionCount() {
        tvQuestions?.text = "Daftar Soal (${blocks.size})"
    }

    private fun stepButton(label: String, onClick: () -> Unit): TextView =
        UiKit.tv(this, label, 20f, UiKit.PRIMARY, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.rounded(this@BuatKuisMandiriActivity, UiKit.SOFT, 10)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun stepper(initial: Int, step: Int, min: Int, max: Int, suffix: String, onChange: (Int) -> Unit): View {
        var value = initial
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@BuatKuisMandiriActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(8), 0)
        }
        val tv = UiKit.tv(this, "$value $suffix", 15f, UiKit.NAVY)
        fun setValue(newValue: Int) {
            value = newValue.coerceIn(min, max)
            tv.text = "$value $suffix"
        }
        fun update(delta: Int) {
            setValue(value + delta)
            onChange(value)
        }
        setDurationDisplay = { setValue(it) }
        box.addView(tv, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        box.addView(stepButton("−") { update(-step) }, UiKit.params(this, px(36), px(36), end = 6))
        box.addView(stepButton("+") { update(step) }, UiKit.params(this, px(36), px(36)))
        box.layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, px(52))
        return box
    }

    private fun pickerBox(iconRes: Int, text: String, onClick: () -> Unit): Pair<LinearLayout, TextView> {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@BuatKuisMandiriActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(16), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        box.addView(UiKit.icon(this, iconRes, 22, UiKit.MUTED), LinearLayout.LayoutParams(px(22), px(22)))
        val tv = UiKit.tv(this, text, 15f, UiKit.NAVY)
        box.addView(tv, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        return Pair(box, tv)
    }

    private fun formatSchedule(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(java.util.Date(millis))
    }

    private fun pickScheduleStart() {
        val cal = Calendar.getInstance()
        if (scheduleStart > 0) cal.timeInMillis = scheduleStart
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            TimePickerDialog(this, { _, hourOfDay, minute ->
                val c = Calendar.getInstance()
                c.set(year, month, dayOfMonth, hourOfDay, minute, 0)
                c.set(Calendar.MILLISECOND, 0)
                scheduleStart = c.timeInMillis
                applyScheduleChange()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun pickScheduleEnd() {
        val cal = Calendar.getInstance()
        if (scheduleEnd > 0) cal.timeInMillis = scheduleEnd
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            TimePickerDialog(this, { _, hourOfDay, minute ->
                val c = Calendar.getInstance()
                c.set(year, month, dayOfMonth, hourOfDay, minute, 0)
                c.set(Calendar.MILLISECOND, 0)
                val candidate = c.timeInMillis
                if (scheduleStart > 0 && candidate <= scheduleStart) {
                    UiKit.toast(this, "Jadwal selesai harus setelah jadwal mulai")
                    return@TimePickerDialog
                }
                scheduleEnd = candidate
                applyScheduleChange()
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    /** Durasi mengikuti selisih jadwal selesai - jadwal mulai. */
    private fun syncDurationFromSchedule() {
        if (scheduleStart > 0 && scheduleEnd > scheduleStart) {
            duration = ((scheduleEnd - scheduleStart) / (60 * 1000L)).toInt().coerceIn(MIN_DURATION, MAX_DURATION)
        }
        setDurationDisplay?.invoke(duration)
        updateScheduleText()
    }

    /** Jadwal selesai mengikuti jadwal mulai + durasi. */
    private fun syncEndFromDuration() {
        if (scheduleStart > 0) {
            scheduleEnd = scheduleStart + duration * 60 * 1000L
        }
        updateScheduleText()
    }

    /** Jadwal mulai mengikuti jadwal selesai - durasi. */
    private fun syncStartFromDuration() {
        if (scheduleEnd > 0) {
            scheduleStart = scheduleEnd - duration * 60 * 1000L
        }
        updateScheduleText()
    }

    /** Dipanggil setelah pengguna mengubah jadwal mulai atau selesai. */
    private fun applyScheduleChange() {
        syncDurationFromSchedule()
    }

    /** Dipanggil setelah pengguna mengubah durasi lewat tombol +/-. */
    private fun applyDurationChange(newDuration: Int) {
        duration = newDuration
        if (scheduleStart > 0) syncEndFromDuration() else syncStartFromDuration()
    }

    private fun updateScheduleText() {
        tvSchedule?.text = if (scheduleStart > 0) formatSchedule(scheduleStart) else "Belum ditentukan"
        tvScheduleEnd?.text = if (scheduleEnd > 0) formatSchedule(scheduleEnd) else "Belum ditentukan"
    }

    private fun build(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Buat Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // ---------------- Info kuis ----------------
        val info = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        info.addView(UiKit.fieldLabel(this, "Judul Kuis", true))
        etTitle = UiKit.input(
            this, "Contoh: Kuis Pengenalan Android", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, R.drawable.ic_assignment_check
        )
        info.addView(etTitle)
        info.addView(UiKit.fieldLabel(this, "Instruksi (opsional)"))
        etInstruction = field("Tuliskan instruksi pengerjaan kuis", true)
        info.addView(etInstruction, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        content.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        // ---------------- Jadwal Kuis ----------------
        val scheduleCard = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        scheduleCard.addView(UiKit.fieldLabel(this, "Jadwal Mulai"))
        val (scheduleBoxStart, scheduleTvStart) = pickerBox(R.drawable.ic_calendar, "Belum ditentukan") { pickScheduleStart() }
        tvSchedule = scheduleTvStart
        scheduleBoxStart.layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, px(52))
        scheduleCard.addView(scheduleBoxStart)
        scheduleCard.addView(UiKit.fieldLabel(this, "Jadwal Selesai"))
        val (scheduleBoxEnd, scheduleTvEnd) = pickerBox(R.drawable.ic_calendar, "Belum ditentukan") { pickScheduleEnd() }
        tvScheduleEnd = scheduleTvEnd
        scheduleBoxEnd.layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, px(52))
        scheduleCard.addView(scheduleBoxEnd)
        content.addView(scheduleCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // ---------------- Pengaturan kuis ----------------
        val settings = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        settings.addView(UiKit.fieldLabel(this, "Pertemuan Terkait (opsional)"))
        val meetingLabels = listOf("Umum") + TeacherClassStore.materials(this, code).indices.map { "Pertemuan ${it + 1}" }
        settings.addView(chipGroup(meetingLabels, meeting) { meeting = it })
        settings.addView(UiKit.fieldLabel(this, "Durasi"))
        settings.addView(stepper(duration, 5, MIN_DURATION, MAX_DURATION, "menit") { applyDurationChange(it) })
        val rowButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowButtons.addView(
            UiKit.outlineButton(this, "+ Pilihan Ganda") { addBlock(QuizStore.TYPE_PG) },
            UiKit.params(this, 0, px(50), weight = 1f)
        )
        rowButtons.addView(
            UiKit.outlineButton(this, "+ Isian Singkat") { addBlock(QuizStore.TYPE_ISIAN) },
            UiKit.params(this, 0, px(50), start = 10, weight = 1f)
        )
        settings.addView(rowButtons, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        content.addView(settings, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // ---------------- Daftar soal ----------------
        val questionsTitle = UiKit.tv(this, "Daftar Soal", 17f, UiKit.NAVY, true)
        tvQuestions = questionsTitle
        content.addView(questionsTitle, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22))
        content.addView(
            UiKit.tv(this, "Ketuk huruf A–D untuk menandai jawaban yang benar.", 12.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4, bottom = 4)
        )
        questionsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(questionsBox, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        root.addView(scroll, UiKit.scrollParams())
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(UiKit.outlineButton(this, "Batal") { finish() }, UiKit.params(this, 0, px(52), weight = 1f))
        row.addView(UiKit.primaryButton(this, "Simpan Kuis") { submit() }, UiKit.params(this, 0, px(52), start = 12, weight = 2f))
        root.addView(UiKit.bottomBar(this, row))
        return root
    }

    // ------------------------------------------------------------------ Soal

    private fun renumber() {
        blocks.forEachIndexed { n, b ->
            b.heading.text = "Soal ${n + 1}  •  " + if (b.type == QuizStore.TYPE_ISIAN) "Isian Singkat" else "Pilihan Ganda"
        }
        updateQuestionCount()
    }

    private fun addBlock(type: String, prefill: QuizQuestion? = null) {
        val card = UiKit.card(this).apply { setPadding(px(14), px(12), px(14), px(14)) }
        val heading = UiKit.tv(this, "", 14f, UiKit.NAVY, true)
        card.addView(heading)

        val etQ = field("Tuliskan pertanyaan", true)
        if (prefill != null) etQ.setText(prefill.text)
        card.addView(etQ, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        val etOpts = mutableListOf<EditText>()
        val letters = mutableListOf<TextView>()
        var etAnswer: EditText? = null

        val holder = arrayOfNulls<Block>(1)
        if (type == QuizStore.TYPE_ISIAN) {
            val a = field("Jawaban pelajar", false)
            if (prefill != null) a.setText(prefill.answer)
            etAnswer = a
            card.addView(a, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        } else {
            for (i in 0 until 4) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val letter = UiKit.tv(this, "ABCD"[i].toString(), 14f, UiKit.MUTED, true).apply {
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        val b = holder[0]
                        if (b != null) {
                            b.correct = i
                            refreshLetters(b)
                        }
                    }
                }
                val et = field("Pilihan ${"ABCD"[i]}", false)
                if (prefill != null) et.setText(prefill.options.getOrNull(i) ?: "")
                letters.add(letter)
                etOpts.add(et)
                row.addView(letter, UiKit.params(this, px(36), px(36), end = 10))
                row.addView(et, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
                card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
            }
        }
        val block = Block(type, card, heading, etQ, etOpts, letters, etAnswer, prefill?.correctIndex ?: -1)
        holder[0] = block
        if (type != QuizStore.TYPE_ISIAN) refreshLetters(block)

        val remove = UiKit.tv(this, "Hapus soal", 12f, UiKit.DANGER, true).apply {
            setPadding(0, px(8), px(4), px(4))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                questionsBox.removeView(card)
                blocks.remove(block)
                renumber()
            }
        }
        card.addView(remove, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))

        blocks.add(block)
        questionsBox.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        renumber()
    }

    private fun refreshLetters(b: Block) {
        b.letters.forEachIndexed { i, tv ->
            val on = i == b.correct
            tv.setTextColor(if (on) Color.WHITE else UiKit.MUTED)
            tv.background = UiKit.rounded(this, if (on) UiKit.SUCCESS else UiKit.SOFT, 18)
        }
    }

    private fun submit() {
        etTitle.error = null
        val title = etTitle.text.toString().trim()
        if (title.isEmpty()) {
            etTitle.error = "Judul kuis wajib diisi"
            etTitle.requestFocus()
            return
        }
        if (blocks.isEmpty()) {
            UiKit.toast(this, "Tambahkan minimal satu soal")
            return
        }
        val questions = mutableListOf<QuizQuestion>()
        for ((i, b) in blocks.withIndex()) {
            val q = b.etQuestion.text.toString().trim()
            if (q.isEmpty()) {
                UiKit.toast(this, "Soal ${i + 1}: pertanyaan belum diisi")
                return
            }
            if (b.type == QuizStore.TYPE_ISIAN) {
                val keys = (b.etAnswer?.text?.toString() ?: "").split("|").map { it.trim() }.filter { it.isNotEmpty() }
                questions.add(QuizQuestion(q, emptyList(), -1, "", QuizStore.TYPE_ISIAN, keys.joinToString("|")))
            } else {
                val kept = b.etOptions.map { it.text.toString().trim() }.withIndex().filter { it.value.isNotEmpty() }
                if (kept.size < 2) {
                    UiKit.toast(this, "Soal ${i + 1}: isi minimal dua pilihan")
                    return
                }
                if (b.correct < 0) {
                    UiKit.toast(this, "Soal ${i + 1}: tandai jawaban yang benar")
                    return
                }
                val correctIndex = kept.indexOfFirst { it.index == b.correct }
                if (correctIndex < 0) {
                    UiKit.toast(this, "Soal ${i + 1}: jawaban yang benar harus berupa pilihan yang terisi")
                    return
                }
                questions.add(QuizQuestion(q, kept.map { it.value }, correctIndex, ""))
            }
        }
        val quiz = Quiz(
            id = editQuizId.ifBlank { "Q${UUID.randomUUID()}" },
            classCode = code.trim().uppercase(),
            title = title,
            durationMin = duration,
            passScore = 0,
            questions = questions,
            createdAt = System.currentTimeMillis(),
            instruction = etInstruction.text.toString().trim(),
            meeting = meeting,
            shuffle = false,
            attachmentName = "",
            attachmentUri = "",
            scheduleStart = scheduleStart,
            scheduleEnd = scheduleEnd
        )

        FirebaseManager.saveTeacherQuiz(
            quiz = quiz,
            onSuccess = {
                // Sinkronkan kuis dari server agar cache lokal terupdate langsung
                FirebaseManager.getTeacherQuizzesForClass(
                    classCode = code,
                    onSuccess = { quizzes ->
                        QuizStore.replaceQuizzesWithCloud(this, code, quizzes)
                        showSuccess(quiz)
                    },
                    onFailure = {
                        // Tetap tampilkan success meski sync gagal
                        showSuccess(quiz)
                    }
                )
            },
            onFailure = { message ->
                UiKit.toast(this, message)
            }
        )
    }

    private fun showSuccess(quiz: Quiz) {
        val className = TeacherClassStore.byCode(this, code)?.name ?: ""
        val isianCount = quiz.questions.count { it.type == QuizStore.TYPE_ISIAN }
        val rows = mutableListOf(
            SuccessScreen.Row(R.drawable.ic_book, "Kelas", className),
            SuccessScreen.Row(
                R.drawable.ic_calendar, "Pertemuan",
                if (quiz.meeting > 0) "Pertemuan ${quiz.meeting}" else "Umum"
            ),
            SuccessScreen.Row(R.drawable.ic_assignment_check, "Judul Kuis", quiz.title),
            SuccessScreen.Row(
                R.drawable.ic_description, "Jumlah Soal",
                "${quiz.questions.size} soal" + if (isianCount > 0) " ($isianCount isian singkat)" else ""
            ),
            SuccessScreen.Row(R.drawable.ic_clock, "Durasi", "${quiz.durationMin} menit"))
        if (quiz.shuffle) rows.add(SuccessScreen.Row(R.drawable.ic_refresh, "Urutan", "Soal dan pilihan diacak"))
        if (quiz.attachmentName.isNotBlank()) rows.add(SuccessScreen.Row(R.drawable.ic_attach, "Lampiran", quiz.attachmentName))
        setContentView(
            SuccessScreen.build(
                this,
                "Kuis Berhasil Diunggah",
                "Kuis disimpan dan siap dikerjakan oleh pelajar.",
                rows,
                "Lihat Kuis", {
                    val next = UiKit.withProfile(Intent(this, HasilKuisPengajarActivity::class.java), role, mode)
                    next.putExtra(HasilKuisPengajarActivity.EXTRA_QUIZ_ID, quiz.id)
                    next.putExtra(HasilKuisPengajarActivity.EXTRA_CLASS_CODE, quiz.classCode)
                    startActivity(next)
                    finish()
                },
                "Kembali ke Kelas", { finish() }
            )
        )
    }

    companion object {
        const val EXTRA_CODE = "extra_buat_kuis_mandiri_code"
        const val EXTRA_EDIT_QUIZ_ID = "extra_edit_quiz_id"
        const val MIN_DURATION = 1
        const val MAX_DURATION = 720
    }
}
