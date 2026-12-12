package com.example.projectmobile.ui.pengajar.institusi

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.projectmobile.R
import com.example.projectmobile.SuccessScreen
import com.example.projectmobile.UiKit
import com.example.projectmobile.px
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PengajarBuatKuisActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_kelas_id"
        const val TIPE_PG = "pg"
        const val TIPE_ISIAN = "isian"
    }

    private val viewModel: PengajarKuisViewModel by viewModels()

    private lateinit var etTitle: EditText
    private lateinit var etInstruction: EditText
    private lateinit var questionsBox: LinearLayout
    private var pertemuanBox: LinearLayout? = null
    private var tvQuestions: TextView? = null
    private var tvSchedule: TextView? = null
    private var tvScheduleEnd: TextView? = null
    private var btnBatal: TextView? = null
    private var btnSimpan: TextView? = null
    private var setDurationDisplay: ((Int) -> Unit)? = null
    private var currentPertemuan: List<Materi> = emptyList()
    private var lastToastedError: String? = null
    private var successShown = false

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

    private fun col(res: Int): Int = ContextCompat.getColor(this, res)
    private val navy: Int get() = col(R.color.inst_navy)
    private val muted: Int get() = col(R.color.inst_muted)
    private val primary: Int get() = col(R.color.inst_primary)
    private val border: Int get() = col(R.color.inst_border)
    private val soft: Int get() = col(R.color.inst_soft)
    private val success: Int get() = col(R.color.inst_success)
    private val danger: Int get() = col(R.color.inst_danger)
    private val white: Int get() = col(R.color.inst_white)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val initialKelasId = intent.getStringExtra(EXTRA_KELAS_ID)
        if (!initialKelasId.isNullOrBlank()) {
            viewModel.setSelectedKelas(initialKelasId)
        }

        setContentView(build())

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.errorMessage.collectLatest { err ->
                        if (err != null && err != lastToastedError) {
                            lastToastedError = err
                            UiKit.toast(this@PengajarBuatKuisActivity, err)
                        }
                    }
                }
                launch {
                    viewModel.isLoading.collectLatest { loading ->
                        btnBatal?.isEnabled = !loading
                        btnSimpan?.isEnabled = !loading
                        btnBatal?.alpha = if (loading) 0.6f else 1f
                        btnSimpan?.alpha = if (loading) 0.6f else 1f
                    }
                }
                launch {
                    viewModel.durasiMenit.collectLatest { setDurationDisplay?.invoke(it) }
                }
                launch {
                    viewModel.jadwalMulai.collectLatest {
                        tvSchedule?.text = if (it > 0) formatSchedule(it) else "Belum ditentukan"
                    }
                }
                launch {
                    viewModel.jadwalSelesai.collectLatest {
                        tvScheduleEnd?.text = if (it > 0) formatSchedule(it) else "Belum ditentukan"
                    }
                }
                launch {
                    viewModel.pertemuanList.collectLatest { list ->
                        currentPertemuan = list
                        renderPertemuanChips()
                    }
                }
                launch {
                    viewModel.pertemuanKe.collectLatest { renderPertemuanChips() }
                }
                launch {
                    viewModel.successResult.collectLatest { res ->
                        if (res != null && !successShown) {
                            successShown = true
                            showSuccess(res.second)
                        }
                    }
                }
            }
        }
    }

    private fun textWatcher(onText: (String) -> Unit): TextWatcher = object : TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            onText(s?.toString().orEmpty())
        }
        override fun afterTextChanged(s: Editable?) {}
    }

    private fun field(hint: String, multiline: Boolean, minLines: Int = 2): EditText = EditText(this).apply {
        this.hint = hint
        textSize = 15f
        setTextColor(navy)
        setHintTextColor(col(R.color.inst_hint_input))
        background = UiKit.rounded(this@PengajarBuatKuisActivity, white, 12, border)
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

    private fun chipGroup(labels: List<String>, selected: Int, onSelect: (Int) -> Unit): View {
        val scroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        fun paint(sel: Int) {
            row.removeAllViews()
            labels.forEachIndexed { i, label ->
                val on = i == sel
                val chip = UiKit.tv(this, label, 13f, if (on) white else muted, on).apply {
                    gravity = Gravity.CENTER
                    setPadding(px(16), 0, px(16), 0)
                    background = if (on) UiKit.rounded(this@PengajarBuatKuisActivity, primary, 18)
                    else UiKit.rounded(this@PengajarBuatKuisActivity, white, 18, border)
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

    private fun renderPertemuanChips() {
        val box = pertemuanBox ?: return
        val list = currentPertemuan
        box.removeAllViews()
        val labels = listOf("Umum") + list.map { "Pertemuan ${it.pertemuanKe}" }
        val ke = viewModel.pertemuanKe.value
        val selectedIndex = if (ke <= 0) 0 else {
            val idx = list.indexOfFirst { it.pertemuanKe == ke }
            if (idx >= 0) idx + 1 else 0
        }
        box.addView(chipGroup(labels, selectedIndex) { sel ->
            if (sel == 0) viewModel.setPertemuan(0) else viewModel.setPertemuan(list[sel - 1].pertemuanKe)
        })
    }

    private fun stepButton(label: String, onClick: () -> Unit): TextView =
        UiKit.tv(this, label, 20f, primary, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.rounded(this@PengajarBuatKuisActivity, soft, 10)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    private fun stepper(initial: Int, step: Int, min: Int, max: Int, suffix: String, onChange: (Int) -> Unit): View {
        var value = initial
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@PengajarBuatKuisActivity, white, 12, border)
            setPadding(px(16), 0, px(8), 0)
        }
        val tv = UiKit.tv(this, "$value $suffix", 15f, navy)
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
            background = UiKit.rounded(this@PengajarBuatKuisActivity, white, 12, border)
            setPadding(px(16), 0, px(16), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        box.addView(UiKit.icon(this, iconRes, 22, muted), LinearLayout.LayoutParams(px(22), px(22)))
        val tv = UiKit.tv(this, text, 15f, navy)
        box.addView(tv, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        return Pair(box, tv)
    }

    private fun formatSchedule(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale("id", "ID"))
        return sdf.format(Date(millis))
    }

    private fun pickScheduleStart() {
        val cal = Calendar.getInstance()
        val current = viewModel.jadwalMulai.value
        if (current > 0) cal.timeInMillis = current
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            TimePickerDialog(this, { _, hourOfDay, minute ->
                val c = Calendar.getInstance()
                c.set(year, month, dayOfMonth, hourOfDay, minute, 0)
                c.set(Calendar.MILLISECOND, 0)
                viewModel.setJadwalMulai(c.timeInMillis)
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun pickScheduleEnd() {
        val cal = Calendar.getInstance()
        val current = viewModel.jadwalSelesai.value
        if (current > 0) cal.timeInMillis = current
        DatePickerDialog(this, { _, year, month, dayOfMonth ->
            TimePickerDialog(this, { _, hourOfDay, minute ->
                val c = Calendar.getInstance()
                c.set(year, month, dayOfMonth, hourOfDay, minute, 0)
                c.set(Calendar.MILLISECOND, 0)
                val candidate = c.timeInMillis
                val start = viewModel.jadwalMulai.value
                if (start > 0 && candidate <= start) {
                    UiKit.toast(this, "Jadwal selesai harus setelah jadwal mulai")
                    return@TimePickerDialog
                }
                viewModel.setJadwalSelesai(candidate)
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun build(): View {
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Buat Kuis") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        val info = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        info.addView(UiKit.fieldLabel(this, "Judul Kuis", true))
        etTitle = UiKit.input(
            this, "Contoh: Kuis Pengenalan Android", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES, R.drawable.ic_assignment_check
        )
        etTitle.addTextChangedListener(textWatcher { viewModel.setJudul(it) })
        info.addView(etTitle)
        info.addView(UiKit.fieldLabel(this, "Instruksi (opsional)"))
        etInstruction = field("Tuliskan instruksi pengerjaan kuis", true)
        etInstruction.addTextChangedListener(textWatcher { viewModel.setInstruksi(it) })
        info.addView(etInstruction, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        content.addView(info, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))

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

        val settings = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        settings.addView(UiKit.fieldLabel(this, "Pertemuan Terkait (opsional)"))
        val pertemuanContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        pertemuanBox = pertemuanContainer
        settings.addView(pertemuanContainer)
        settings.addView(UiKit.fieldLabel(this, "Durasi"))
        settings.addView(
            stepper(
                viewModel.durasiMenit.value, 5,
                PengajarKuisViewModel.MIN_DURATION, PengajarKuisViewModel.MAX_DURATION, "menit"
            ) { viewModel.setDurasi(it) }
        )
        val rowButtons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowButtons.addView(
            UiKit.outlineButton(this, "+ Pilihan Ganda") { addBlock(TIPE_PG) },
            UiKit.params(this, 0, px(50), weight = 1f)
        )
        rowButtons.addView(
            UiKit.outlineButton(this, "+ Isian Singkat") { addBlock(TIPE_ISIAN) },
            UiKit.params(this, 0, px(50), start = 10, weight = 1f)
        )
        settings.addView(rowButtons, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        content.addView(settings, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        val questionsTitle = UiKit.tv(this, "Daftar Soal", 17f, navy, true)
        tvQuestions = questionsTitle
        content.addView(questionsTitle, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 22))
        content.addView(
            UiKit.tv(this, "Ketuk huruf A–D untuk menandai jawaban yang benar.", 12.5f, muted),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4, bottom = 4)
        )
        questionsBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(questionsBox, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        root.addView(scroll, UiKit.scrollParams())
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        btnBatal = UiKit.outlineButton(this, "Batal") { finish() }
        btnSimpan = UiKit.primaryButton(this, "Simpan Kuis") { submit() }
        row.addView(btnBatal, UiKit.params(this, 0, px(52), weight = 1f))
        row.addView(btnSimpan, UiKit.params(this, 0, px(52), start = 12, weight = 2f))
        root.addView(UiKit.bottomBar(this, row))
        return root
    }

    private fun updateQuestionCount() {
        tvQuestions?.text = "Daftar Soal (${blocks.size})"
    }

    private fun renumber() {
        blocks.forEachIndexed { n, b ->
            b.heading.text = "Soal ${n + 1}  •  " + if (b.type == TIPE_ISIAN) "Isian Singkat" else "Pilihan Ganda"
        }
        updateQuestionCount()
    }

    private fun addBlock(type: String) {
        val card = UiKit.card(this).apply { setPadding(px(14), px(12), px(14), px(14)) }
        val heading = UiKit.tv(this, "", 14f, navy, true)
        card.addView(heading)

        val etQ = field("Tuliskan pertanyaan", true)
        card.addView(etQ, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))

        val etOpts = mutableListOf<EditText>()
        val letters = mutableListOf<TextView>()
        var etAnswer: EditText? = null

        val holder = arrayOfNulls<Block>(1)
        if (type == TIPE_ISIAN) {
            val a = field("Jawaban pelajar", false)
            etAnswer = a
            card.addView(a, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        } else {
            for (i in 0 until 4) {
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val letter = UiKit.tv(this, "ABCD"[i].toString(), 14f, muted, true).apply {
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
                letters.add(letter)
                etOpts.add(et)
                row.addView(letter, UiKit.params(this, px(36), px(36), end = 10))
                row.addView(et, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
                card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
            }
        }
        val block = Block(type, card, heading, etQ, etOpts, letters, etAnswer, -1)
        holder[0] = block
        if (type != TIPE_ISIAN) refreshLetters(block)

        val remove = UiKit.tv(this, "Hapus soal", 12f, danger, true).apply {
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
            tv.setTextColor(if (on) white else muted)
            tv.background = UiKit.rounded(this, if (on) success else soft, 18)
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
        val soalBaru = mutableListOf<Soal>()
        for ((i, b) in blocks.withIndex()) {
            val q = b.etQuestion.text.toString().trim()
            if (q.isEmpty()) {
                UiKit.toast(this, "Soal ${i + 1}: pertanyaan belum diisi")
                return
            }
            if (b.type == TIPE_ISIAN) {
                val keys = (b.etAnswer?.text?.toString() ?: "").split("|").map { it.trim() }.filter { it.isNotEmpty() }
                soalBaru.add(
                    Soal(
                        nomor = i + 1,
                        pertanyaan = q,
                        opsi = emptyList(),
                        kunciJawaban = "A",
                        tipe = TIPE_ISIAN,
                        jawabanIsian = keys.joinToString("|")
                    )
                )
            } else {
                val kept = b.etOptions.mapIndexed { idx, et -> idx to et.text.toString().trim() }
                    .filter { it.second.isNotEmpty() }
                if (kept.size < 2) {
                    UiKit.toast(this, "Soal ${i + 1}: isi minimal dua pilihan")
                    return
                }
                if (b.correct < 0) {
                    UiKit.toast(this, "Soal ${i + 1}: tandai jawaban yang benar")
                    return
                }
                val correctIndex = kept.indexOfFirst { it.first == b.correct }
                if (correctIndex < 0) {
                    UiKit.toast(this, "Soal ${i + 1}: jawaban yang benar harus berupa pilihan yang terisi")
                    return
                }
                soalBaru.add(
                    Soal(
                        nomor = i + 1,
                        pertanyaan = q,
                        opsi = kept.mapIndexed { newIdx, pair ->
                            OpsiSoal(kode = "ABCD"[newIdx].toString(), teks = pair.second)
                        },
                        kunciJawaban = "ABCD"[correctIndex].toString(),
                        tipe = TIPE_PG
                    )
                )
            }
        }
        viewModel.setSoalList(soalBaru)
        viewModel.simpan("dipublikasikan")
    }

    private fun showSuccess(quizId: String) {
        val kelas = viewModel.classList.value.find { it.id == viewModel.selectedKelasId.value }
        val className = if (kelas != null) "${kelas.namaMataKuliah} • ${kelas.namaKelas}" else ""
        val isianCount = blocks.count { it.type == TIPE_ISIAN }
        val pertemuan = viewModel.pertemuanKe.value
        val rows = mutableListOf(
            SuccessScreen.Row(R.drawable.ic_book, "Kelas", className),
            SuccessScreen.Row(
                R.drawable.ic_calendar, "Pertemuan",
                if (pertemuan > 0) "Pertemuan $pertemuan" else "Umum"
            ),
            SuccessScreen.Row(R.drawable.ic_assignment_check, "Judul Kuis", viewModel.judul.value.trim()),
            SuccessScreen.Row(
                R.drawable.ic_description, "Jumlah Soal",
                "${blocks.size} soal" + if (isianCount > 0) " ($isianCount isian singkat)" else ""
            ),
            SuccessScreen.Row(R.drawable.ic_clock, "Durasi", "${viewModel.durasiMenit.value} menit")
        )
        setContentView(
            SuccessScreen.build(
                this,
                "Kuis Berhasil Diunggah",
                "Kuis disimpan dan siap dikerjakan oleh pelajar.",
                rows,
                "Lihat Kuis", {
                    val next = Intent(this, PengajarNilaiHasilKuisActivity::class.java).apply {
                        putExtra(PengajarNilaiHasilKuisActivity.EXTRA_KELAS_ID, viewModel.selectedKelasId.value)
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    startActivity(next)
                    finish()
                },
                "Kembali ke Kelas", { finish() }
            )
        )
    }
}
