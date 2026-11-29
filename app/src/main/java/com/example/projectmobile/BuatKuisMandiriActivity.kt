package com.example.projectmobile

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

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
    private lateinit var etPaste: EditText
    private lateinit var questionsBox: LinearLayout
    private lateinit var panel: LinearLayout
    private var tvQuestions: TextView? = null
    private var tvImportInfo: TextView? = null
    private var tvAttach: TextView? = null
    private var meeting = 0
    private var duration = 20
    private var passScore = 70
    private var shuffle = false
    private var panelIndex = 0
    private var sheetCount = 10
    private var attachmentName = ""
    private var attachmentUri = ""

    private class Block(
        val type: String,
        val root: LinearLayout,
        val heading: TextView,
        val etQuestion: EditText,
        val etOptions: List<EditText>,
        val letters: List<TextView>,
        val etAnswer: EditText?,
        val etExplanation: EditText,
        var correct: Int = -1
    )

    private val blocks = mutableListOf<Block>()

    private val attachPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // izin tidak bisa dipertahankan; lampiran tetap bisa dibuka selama sesi ini
            }
            attachmentUri = uri.toString()
            attachmentName = displayName(uri)
            tvAttach?.text = attachmentName
        }
    }

    private val importPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) importFromFile(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        code = intent.getStringExtra(EXTRA_CODE) ?: ""
        if (TeacherClassStore.byCode(this, code) == null) {
            finish()
            return
        }
        setContentView(build())
        showPanel(0)
        updateQuestionCount()
    }

    private fun displayName(uri: Uri): String {
        var name = "Lampiran"
        try {
            contentResolver.query(uri, null, null, null, null)?.use { cur ->
                val i = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && cur.moveToFirst()) name = cur.getString(i) ?: name
            }
        } catch (e: Exception) {
            // pakai nama bawaan
        }
        return name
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
        fun update(delta: Int) {
            value = (value + delta).coerceIn(min, max)
            tv.text = "$value $suffix"
            onChange(value)
        }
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
        info.addView(UiKit.fieldLabel(this, "Pertemuan Terkait (opsional)"))
        val meetingLabels = listOf("Umum") + TeacherClassStore.materials(this, code).indices.map { "Pertemuan ${it + 1}" }
        info.addView(chipGroup(meetingLabels, meeting) { meeting = it })
        info.addView(UiKit.fieldLabel(this, "Durasi"))
        info.addView(stepper(duration, 5, 5, 120, "menit") { duration = it })
        info.addView(UiKit.fieldLabel(this, "Nilai Minimal Lulus"))
        info.addView(stepper(passScore, 5, 10, 100, "") { passScore = it })
        val cbShuffle = CheckBox(this).apply {
            text = "Acak urutan soal dan pilihan jawaban"
            textSize = 14f
            setTextColor(UiKit.NAVY)
            buttonTintList = ColorStateList.valueOf(UiKit.PRIMARY)
            isChecked = shuffle
            setOnCheckedChangeListener { _, checked -> shuffle = checked }
        }
        info.addView(cbShuffle, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14))
        content.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

        // ---------------- Lampiran kuis ----------------
        val attach = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        attach.addView(UiKit.fieldLabel(this, "Lampiran Kuis (opsional)"))
        val (attachBox, attachText) = pickerBox(
            R.drawable.ic_upload,
            if (attachmentName.isBlank()) "Pilih foto atau PDF soal" else attachmentName
        ) { attachPicker.launch(arrayOf("image/*", "application/pdf", "*/*")) }
        tvAttach = attachText
        attach.addView(attachBox, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))
        attach.addView(
            UiKit.tv(
                this,
                "Cocok untuk soal tulisan tangan di buku. Pelajar membuka lampiran saat mengerjakan, lalu menjawab di lembar jawaban A–D.",
                11.5f, UiKit.MUTED
            ),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )
        attach.addView(UiKit.fieldLabel(this, "Jumlah soal pada lampiran"))
        attach.addView(stepper(sheetCount, 1, 1, 50, "soal") { sheetCount = it })
        attach.addView(
            UiKit.outlineButton(this, "Buat Lembar Jawaban A–D") { createAnswerSheet() },
            UiKit.params(this, UiKit.MATCH, px(48), top = 10)
        )
        content.addView(attach, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // ---------------- Tambah soal ----------------
        content.addView(
            UiKit.tv(this, "Tambah Soal", 17f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22)
        )
        val seg = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@BuatKuisMandiriActivity, Color.WHITE, 14, UiKit.BORDER)
            setPadding(px(4), px(4), px(4), px(4))
        }
        val segViews = mutableListOf<TextView>()
        listOf("Tulis", "Tempel", "Impor File").forEachIndexed { i, label ->
            val item = UiKit.tv(this, label, 14f, UiKit.MUTED, true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    showPanel(i)
                    segViews.forEachIndexed { k, v ->
                        val on = k == i
                        v.setTextColor(if (on) Color.WHITE else UiKit.MUTED)
                        v.background = if (on) UiKit.rounded(this@BuatKuisMandiriActivity, UiKit.PRIMARY, 10) else null
                    }
                }
            }
            segViews.add(item)
            seg.addView(item, UiKit.params(this, 0, px(40), weight = 1f))
        }
        segViews.forEachIndexed { k, v ->
            val on = k == panelIndex
            v.setTextColor(if (on) Color.WHITE else UiKit.MUTED)
            v.background = if (on) UiKit.rounded(this, UiKit.PRIMARY, 10) else null
        }
        content.addView(seg, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        etPaste = field("Tempel soal di sini", true, 7)
        panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(panel, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))
        val importInfo = UiKit.tv(this, "", 12.5f, UiKit.MUTED)
        importInfo.visibility = View.GONE
        tvImportInfo = importInfo
        content.addView(importInfo, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        // ---------------- Daftar soal ----------------
        val questionsTitle = UiKit.tv(this, "Daftar Soal", 17f, UiKit.NAVY, true)
        tvQuestions = questionsTitle
        content.addView(questionsTitle, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22))
        content.addView(
            UiKit.tv(this, "Ketuk huruf A–D untuk menandai jawaban yang benar. Periksa kembali soal hasil tempel atau impor.", 12.5f, UiKit.MUTED),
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

    // ------------------------------------------------------------------ Panel cara menambah soal

    private fun showPanel(index: Int) {
        panelIndex = index
        panel.removeAllViews()
        when (index) {
            0 -> {
                panel.addView(
                    UiKit.tv(this, "Tambahkan soal satu per satu.", 13f, UiKit.MUTED),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 10)
                )
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(
                    UiKit.outlineButton(this, "+ Pilihan Ganda") { addBlock(QuizStore.TYPE_PG) },
                    UiKit.params(this, 0, px(50), weight = 1f)
                )
                row.addView(
                    UiKit.outlineButton(this, "+ Isian Singkat") { addBlock(QuizStore.TYPE_ISIAN) },
                    UiKit.params(this, 0, px(50), start = 10, weight = 1f)
                )
                panel.addView(row, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
            }
            1 -> {
                panel.addView(
                    UiKit.tv(
                        this,
                        "Tempel beberapa soal sekaligus. Nomori tiap soal, tulis pilihan A–D, lalu baris \"Jawaban: B\". Soal tanpa pilihan dengan \"Jawaban: ...\" dibaca sebagai isian singkat.",
                        12.5f, UiKit.MUTED
                    ),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 10)
                )
                (etPaste.parent as? LinearLayout)?.removeView(etPaste)
                panel.addView(etPaste, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(
                    UiKit.outlineButton(this, "Isi Contoh") { etPaste.setText(QuizImport.SAMPLE) },
                    UiKit.params(this, 0, px(50), weight = 1f)
                )
                row.addView(
                    UiKit.primaryButton(this, "Baca Soal") { importFromText(etPaste.text.toString(), true) },
                    UiKit.params(this, 0, px(50), start = 10, weight = 1f)
                )
                panel.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))
            }
            else -> {
                panel.addView(
                    UiKit.tv(
                        this,
                        "Pilih berkas Word (.docx) atau teks (.txt) yang berisi soal dengan format yang sama seperti di tab Tempel. PDF dan foto belum dapat dibaca otomatis, lampirkan saja lewat \"Lampiran Kuis\" lalu buat lembar jawabannya.",
                        12.5f, UiKit.MUTED
                    ),
                    UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 10)
                )
                panel.addView(
                    UiKit.primaryButton(this, "Pilih Berkas Soal") {
                        importPicker.launch(
                            arrayOf(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                "text/plain",
                                "text/csv",
                                "*/*"
                            )
                        )
                    },
                    UiKit.params(this, UiKit.MATCH, px(52))
                )
            }
        }
    }

    private fun showInfo(message: String, isError: Boolean) {
        val tv = tvImportInfo ?: return
        tv.text = message
        tv.setTextColor(if (isError) UiKit.DANGER else UiKit.SUCCESS)
        tv.visibility = View.VISIBLE
    }

    private fun importFromFile(uri: Uri) {
        val text = QuizImport.readText(this, uri)
        if (text == null) {
            showInfo("Berkas tidak bisa dibaca. Gunakan .docx atau .txt, atau lampirkan berkas ini lewat \"Lampiran Kuis\".", true)
            return
        }
        importFromText(text, false)
    }

    private fun importFromText(text: String, clearAfter: Boolean) {
        if (text.isBlank()) {
            showInfo("Belum ada soal yang ditempel.", true)
            return
        }
        val result = QuizImport.parse(text)
        if (result.questions.isEmpty()) {
            showInfo("Tidak ada soal yang terbaca. Pastikan tiap soal bernomor dan memakai pilihan A–D atau \"Jawaban: ...\".", true)
            return
        }
        for (q in result.questions) addBlock(q.type, q)
        if (clearAfter) etPaste.setText("")
        val notes = mutableListOf("${result.questions.size} soal berhasil dibaca.")
        if (result.missingKey > 0) notes.add("${result.missingKey} soal belum punya kunci jawaban, tandai hurufnya di daftar soal.")
        if (result.skipped > 0) notes.add("${result.skipped} bagian dilewati karena formatnya tidak lengkap.")
        showInfo(notes.joinToString(" "), result.missingKey > 0 || result.skipped > 0)
        tvQuestions?.post {
            val tv = tvQuestions
            if (tv != null) tv.requestRectangleOnScreen(Rect(0, 0, tv.width, tv.height), false)
        }
    }

    /** Membuat soal pilihan ganda kosong (A–D) untuk soal yang ada di lampiran. */
    private fun createAnswerSheet() {
        val start = blocks.size
        for (i in 1..sheetCount) {
            addBlock(
                QuizStore.TYPE_PG,
                QuizQuestion("Soal nomor ${start + i} (lihat lampiran)", listOf("A", "B", "C", "D"), -1)
            )
        }
        showInfo("Lembar jawaban $sheetCount soal dibuat. Ketuk huruf kunci jawaban pada tiap soal.", false)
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
        val etExp = field("Pembahasan (opsional)", true)
        if (prefill != null) etExp.setText(prefill.explanation)

        val holder = arrayOfNulls<Block>(1)
        if (type == QuizStore.TYPE_ISIAN) {
            val a = field("Jawaban benar (beberapa jawaban dipisah tanda |)", false)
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
        card.addView(etExp, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        val block = Block(type, card, heading, etQ, etOpts, letters, etAnswer, etExp, prefill?.correctIndex ?: -1)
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
            val expl = b.etExplanation.text.toString().trim()
            if (q.isEmpty()) {
                UiKit.toast(this, "Soal ${i + 1}: pertanyaan belum diisi")
                return
            }
            if (b.type == QuizStore.TYPE_ISIAN) {
                val keys = (b.etAnswer?.text?.toString() ?: "").split("|").map { it.trim() }.filter { it.isNotEmpty() }
                if (keys.isEmpty()) {
                    UiKit.toast(this, "Soal ${i + 1}: isi jawaban yang benar")
                    return
                }
                questions.add(QuizQuestion(q, emptyList(), -1, expl, QuizStore.TYPE_ISIAN, keys.joinToString("|")))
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
                questions.add(QuizQuestion(q, kept.map { it.value }, correctIndex, expl))
            }
        }
        val quiz = QuizStore.add(
            this, code, title, duration, passScore, questions,
            etInstruction.text.toString().trim(), meeting, shuffle, attachmentName, attachmentUri
        )
        showSuccess(quiz)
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
            SuccessScreen.Row(R.drawable.ic_clock, "Durasi", "${quiz.durationMin} menit"),
            SuccessScreen.Row(R.drawable.ic_trophy, "Nilai Minimal Lulus", "${quiz.passScore}")
        )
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
                    startActivity(next)
                    finish()
                },
                "Kembali ke Kelas", { finish() }
            )
        )
    }

    companion object {
        const val EXTRA_CODE = "extra_buat_kuis_mandiri_code"
    }
}
