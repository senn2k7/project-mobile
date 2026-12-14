package com.example.projectmobile

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Form "Buat Kelas" (pengajar, mode mandiri). Dipakai juga untuk mengedit kelas. */
class BuatKelasActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var editing: TeacherClass? = null

    private lateinit var etName: EditText
    private lateinit var etDesc: EditText
    private lateinit var ddTopic: InlineDropdown
    private lateinit var ddCategory: InlineDropdown
    private lateinit var ddLevel: InlineDropdown
    private lateinit var ddHari: InlineDropdown
    private lateinit var etTanggal: EditText
    private lateinit var etJamMulai: EditText
    private lateinit var etJamSelesai: EditText
    private var hariPilihan = 0
    private val fmtTanggal = SimpleDateFormat("dd/MM/yyyy", Locale.US).apply { isLenient = false }
    private val dropdowns = mutableListOf<InlineDropdown>()
    private lateinit var tvCapacity: TextView
    private lateinit var etRuang: EditText
    private lateinit var stepperBox: LinearLayout
    private lateinit var btnMinus: TextView
    private lateinit var btnPlus: TextView
    private var capacity = 30
    private var unlimited = false
    private var isSubmitting = false
    private var submitButton: View? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN)
            ?: ModePembelajaranActivity.MODE_MANDIRI
        editing = intent.getStringExtra(EXTRA_CODE)?.let { TeacherClassStore.byCode(this, it) }
        val savedCapacity = editing?.capacity
        unlimited = mode != ModePembelajaranActivity.MODE_INSTITUSI &&
            savedCapacity != null && TeacherClassStore.isUnlimited(savedCapacity)
        capacity = if (savedCapacity == null || unlimited) 30 else savedCapacity.coerceIn(5, maxCapacity)
        setContentView(build())
    }

    private fun build(): View {
        val ed = editing
        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, if (ed == null) "Buat Kelas" else "Edit Kelas") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // Jadwal Pertemuan (wajib): pilih hari, tanggal maju otomatis.
        val scheduleCard = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }
        scheduleCard.addView(label("Jadwal Pertemuan", required = true))
        scheduleCard.addView(
            UiKit.tv(
                this,
                "Jadwal berulang mingguan. Tanggal otomatis maju ke hari yang sama saat hari diubah.",
                12f,
                UiKit.MUTED
            ),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2, bottom = 8)
        )

        hariPilihan = if (editing != null && editing!!.tanggal > 0L) {
            hariDariTanggal(editing!!.tanggal)
        } else {
            editing?.hari ?: 0
        }

        scheduleCard.addView(label("Hari", required = true))
        ddHari = InlineDropdown(
            "Pilih hari",
            TeacherClassStore.HARI_NAMA[hariPilihan.coerceIn(0, 6)],
            TeacherClassStore.HARI_NAMA,
            R.drawable.ic_calendar
        )
        ddHari.onSelect = { name ->
            hariPilihan = TeacherClassStore.HARI_NAMA.indexOf(name).coerceAtLeast(0)
            val now = System.currentTimeMillis()
            val anchor = parseTanggal(etTanggal.text.toString()).takeIf { it >= now } ?: now
            etTanggal.setText(formatTanggal(TeacherClassStore.tanggalUntukHari(hariPilihan, anchor)))
        }
        scheduleCard.addView(ddHari.view)

        scheduleCard.addView(label("Tanggal Pertemuan Pertama", required = true))
        etTanggal = UiKit.input(
            this,
            "dd/MM/yyyy",
            if (editing != null && editing!!.tanggal > 0L) formatTanggal(editing!!.tanggal) else "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS,
            R.drawable.ic_calendar
        )
        scheduleCard.addView(etTanggal)

        scheduleCard.addView(label("Jam Mulai", required = true))
        etJamMulai = UiKit.input(
            this,
            "HH:mm",
            if (editing != null) editing!!.jamMulai.ifBlank { "08:00" } else "08:00",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_NUMBER_FLAG_DECIMAL,
            R.drawable.ic_clock
        )
        scheduleCard.addView(etJamMulai)

        scheduleCard.addView(label("Jam Selesai", required = true))
        etJamSelesai = UiKit.input(
            this,
            "HH:mm",
            if (editing != null) editing!!.jamSelesai.ifBlank { "09:40" } else "09:40",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_NUMBER_FLAG_DECIMAL,
            R.drawable.ic_clock
        )
        scheduleCard.addView(etJamSelesai)

        content.addView(scheduleCard, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16, bottom = 16))

        content.addView(
            UiKit.tv(this, "Informasi kelas", 18f, UiKit.NAVY, true),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8)
        )
        content.addView(
            UiKit.tv(this, "Lengkapi detail kelas untuk mulai belajar bersama.", 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4, bottom = 16)
        )

        val card = UiKit.card(this).apply { setPadding(px(16), px(4), px(16), px(16)) }

        // Nama kelas
        card.addView(label("Nama Kelas", required = true))
        etName = UiKit.input(
            this, "Masukkan nama kelas", ed?.name ?: "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, R.drawable.ic_book
        )
        card.addView(etName)

        // Deskripsi
        card.addView(label("Deskripsi Kelas", required = false))
        val descBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = UiKit.rounded(this@BuatKelasActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), px(12), px(16), px(10))
        }
        etDesc = EditText(this).apply {
            hint = "Tuliskan deskripsi singkat kelas"
            setText(ed?.description ?: "")
            textSize = 15f
            setTextColor(UiKit.NAVY)
            setHintTextColor(Color.parseColor("#9AABC4"))
            background = null
            inputType = InputType.TYPE_CLASS_TEXT or
                InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minLines = 3
            maxLines = 6
            gravity = Gravity.TOP
            setPadding(0, 0, 0, 0)
            filters = arrayOf(InputFilter.LengthFilter(TeacherClassStore.MAX_DESC))
        }
        val tvCount = UiKit.tv(
            this, "${etDesc.text.length}/${TeacherClassStore.MAX_DESC}", 12f, UiKit.MUTED
        ).apply { gravity = Gravity.END }
        etDesc.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                tvCount.text = "${s?.length ?: 0}/${TeacherClassStore.MAX_DESC}"
            }
        })
        descBox.addView(etDesc, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))
        descBox.addView(tvCount, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6))
        card.addView(descBox, LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP))

        // Topik, kategori (hanya untuk mandiri)
        if (mode != ModePembelajaranActivity.MODE_INSTITUSI) {
            card.addView(label("Mata Pelajaran / Topik", required = true))
            ddTopic = InlineDropdown("Pilih topik kelas", ed?.topic ?: "", TeacherClassStore.TOPICS, R.drawable.ic_folder)
            card.addView(ddTopic.view)

            card.addView(label("Kategori", required = true))
            ddCategory = InlineDropdown("Pilih kategori", ed?.category ?: "", TeacherClassStore.CATEGORIES, R.drawable.ic_flag)
            card.addView(ddCategory.view)
        } else {
            // Institusi: inisialisasi dropdown dengan nilai kosong
            ddTopic = InlineDropdown("", "", emptyList(), R.drawable.ic_folder)
            ddCategory = InlineDropdown("", "", emptyList(), R.drawable.ic_flag)
        }

        card.addView(label("Jenjang Pendidikan", required = true))
        ddLevel = InlineDropdown("Pilih jenjang pendidikan", ed?.level ?: "", TeacherClassStore.LEVELS, R.drawable.ic_description)
        card.addView(ddLevel.view)

        // Ruang / kelas (diisi manual pengajar)
        card.addView(label("Ruang / Kelas", required = true))
        etRuang = UiKit.input(
            this, "Contoh: Ruang 3A", ed?.ruang ?: "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, R.drawable.ic_home
        )
        card.addView(etRuang)

        // Kapasitas peserta
        if (mode == ModePembelajaranActivity.MODE_INSTITUSI) {
            card.addView(
                UiKit.tv(this, "Kapasitas Peserta", 14f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 16, bottom = 8)
            )
        } else {
            card.addView(label("Kapasitas Peserta", required = false))
        }
        val stepper = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@BuatKelasActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(8), 0)
        }
        stepper.addView(UiKit.icon(this, R.drawable.ic_people, 22, UiKit.MUTED), LinearLayout.LayoutParams(px(22), px(22)))
        tvCapacity = UiKit.tv(this, "$capacity", 15f, UiKit.NAVY)
        stepper.addView(tvCapacity, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        btnMinus = stepButton("−") { changeCapacity(-5) }
        btnPlus = stepButton("+") { changeCapacity(5) }
        
        // Institusi: sembunyikan tombol +/-
        if (mode != ModePembelajaranActivity.MODE_INSTITUSI) {
            stepper.addView(btnMinus, UiKit.params(this, px(36), px(36), end = 6))
            stepper.addView(btnPlus, UiKit.params(this, px(36), px(36)))
        }
        stepperBox = stepper
        card.addView(stepper, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))

        val cbUnlimited = CheckBox(this).apply {
            text = "Tanpa Batas (Unlimited)"
            textSize = 14f
            setTextColor(UiKit.NAVY)
            buttonTintList = ColorStateList.valueOf(UiKit.PRIMARY)
            isChecked = unlimited
            setOnCheckedChangeListener { _, checked ->
                unlimited = checked
                applyCapacityState()
            }
        }
        if (mode != ModePembelajaranActivity.MODE_INSTITUSI) {
            card.addView(cbUnlimited, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8))
            card.addView(
                UiKit.tv(this, "Tanpa batas dibatasi sistem hingga ${TeacherClassStore.CAPACITY_DEFAULT} peserta.", 12f, UiKit.MUTED),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2, start = 4)
            )
        } else {
            card.addView(
                UiKit.tv(this, "Kapasitas kelas institusi ditetapkan maksimal 30 peserta.", 12f, UiKit.MUTED),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8, start = 4)
            )
        }
        applyCapacityState()

        content.addView(card)
        root.addView(scroll, UiKit.scrollParams())

        // Tombol bawah
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row.addView(
            UiKit.outlineButton(this, "Batal") { finish() },
            UiKit.params(this, 0, px(52), weight = 1f)
        )
        val button = UiKit.primaryButton(
            this,
            if (ed == null) "+ Buat Kelas" else "Simpan Perubahan"
        ) { submit() }
        submitButton = button
        row.addView(
            button,
            UiKit.params(this, 0, px(52), start = 12, weight = 2f)
        )
        root.addView(UiKit.bottomBar(this, row))
        root.addView(UiKit.bottomNav(this, "Kelas", role, mode))
        return root
    }

    private fun hideKeyboard() {
        currentFocus?.let {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(it.windowToken, 0)
            it.clearFocus()
        }
    }

    /**
     * Dropdown yang terbuka di tempat (di dalam scroll form), bukan pop-up.
     * Mengetuk field membuka daftar pilihan tepat di bawahnya; memilih satu pilihan
     * menutup daftar dan pengguna langsung lanjut mengisi field berikutnya.
     */
    private inner class InlineDropdown(
        private val placeholder: String,
        current: String,
        private val options: List<String>,
        iconRes: Int
    ) {
        private val ctx = this@BuatKelasActivity
        private val valueView = UiKit.tv(ctx, "", 15f, UiKit.NAVY)
        private val chevron = UiKit.icon(ctx, R.drawable.ic_chevron_down, 22, UiKit.MUTED)
        private var expanded = false

        private val optionList = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = UiKit.rounded(ctx, Color.WHITE, 12, UiKit.BORDER)
            setPadding(0, px(6), 0, px(6))
        }

        private val header = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(ctx, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(16), 0)
            isClickable = true
            isFocusable = true
            addView(UiKit.icon(ctx, iconRes, 22, UiKit.MUTED), LinearLayout.LayoutParams(px(22), px(22)))
            addView(valueView, UiKit.params(ctx, 0, UiKit.WRAP, start = 12, weight = 1f))
            addView(chevron, LinearLayout.LayoutParams(px(22), px(22)))
            setOnClickListener { toggle() }
        }

        val view = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, UiKit.WRAP)
            addView(header, LinearLayout.LayoutParams(UiKit.MATCH, px(52)))
            addView(optionList, UiKit.params(ctx, UiKit.MATCH, UiKit.WRAP, top = 6))
        }

        var selected: String = ""
            set(value) {
                field = value
                valueView.text = if (value.isBlank()) placeholder else value
                valueView.setTextColor(if (value.isBlank()) UiKit.MUTED else UiKit.NAVY)
                renderOptions()
            }

        /** Dipanggil saat pengguna memilih pilihan (bukan saat inisialisasi). */
        var onSelect: (String) -> Unit = {}

        init {
            selected = current
            dropdowns.add(this)
        }

        fun collapse() {
            expanded = false
            optionList.visibility = View.GONE
            chevron.rotation = 0f
        }

        private fun toggle() {
            if (expanded) {
                collapse()
                return
            }
            hideKeyboard()
            dropdowns.filter { it !== this }.forEach { it.collapse() }
            expanded = true
            optionList.visibility = View.VISIBLE
            chevron.rotation = 180f
            view.post { view.requestRectangleOnScreen(Rect(0, 0, view.width, view.height), false) }
        }

        private fun renderOptions() {
            optionList.removeAllViews()
            options.forEach { option ->
                val isSelected = option == selected
                val row = UiKit.tv(
                    ctx, option, 15f,
                    if (isSelected) UiKit.PRIMARY else UiKit.NAVY, isSelected
                ).apply {
                    setPadding(px(14), px(13), px(14), px(13))
                    if (isSelected) background = UiKit.rounded(ctx, UiKit.SOFT, 8)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        selected = option
                        onSelect(option)
                        collapse()
                    }
                }
                optionList.addView(row, UiKit.params(ctx, UiKit.MATCH, UiKit.WRAP, start = 6, end = 6))
            }
        }
    }

    private fun stepButton(label: String, onClick: () -> Unit): TextView =
        UiKit.tv(this, label, 20f, UiKit.PRIMARY, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.rounded(this@BuatKelasActivity, UiKit.SOFT, 10)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }

    /** Batas kapasitas: institusi paten 30 peserta, mandiri tetap 195. */
    private val maxCapacity: Int
        get() = if (mode == ModePembelajaranActivity.MODE_INSTITUSI) 30 else 195

    private fun changeCapacity(delta: Int) {
        if (unlimited) return
        capacity = (capacity + delta).coerceIn(5, maxCapacity)
        tvCapacity.text = "$capacity"
    }

    /** Menampilkan kapasitas sesuai pilihan "Tanpa Batas"; stepper dinonaktifkan saat tanpa batas. */
    private fun applyCapacityState() {
        tvCapacity.text = if (unlimited) "Tanpa Batas" else "$capacity"
        stepperBox.alpha = if (unlimited) 0.45f else 1f
        btnMinus.isEnabled = !unlimited
        btnPlus.isEnabled = !unlimited
    }

    /** Label field: "(wajib)" untuk field yang harus diisi, "(Opsional)" untuk sisanya. */
    private fun label(text: String, required: Boolean): TextView {
        val view = UiKit.fieldLabel(this, text)
        val sb = SpannableStringBuilder(text)
        if (required) {
            val starStart = sb.length
            sb.append(" *")
            sb.setSpan(ForegroundColorSpan(UiKit.DANGER), starStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        val noteStart = sb.length
        sb.append(if (required) "(wajib)" else " (Opsional)")
        sb.setSpan(ForegroundColorSpan(UiKit.MUTED), noteStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        sb.setSpan(StyleSpan(Typeface.NORMAL), noteStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.text = sb
        return view
    }

    private fun formatTanggal(millis: Long): String =
        if (millis > 0L) fmtTanggal.format(Date(millis)) else ""

    private fun parseTanggal(text: String): Long =
        runCatching { fmtTanggal.parse(text.trim())?.time ?: 0L }.getOrDefault(0L)

    private fun hariDariTanggal(millis: Long): Int {
        if (millis <= 0L) return 0
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return (cal.get(Calendar.DAY_OF_WEEK) - 2 + 7) % 7
    }

    /** "8:00" / "08.00" -> "08:00"; null kalau bukan jam valid. */
    private fun normalisasiJam(raw: String): String? {
        val t = raw.trim().replace(".", ":")
        val m = Regex("^([01]?\\d|2[0-3]):([0-5]\\d)$").matchEntire(t)
        return m?.groupValues?.let { "%02d:%s".format(it[1].toInt(), it[2]) }
    }

    private fun submit() {
        if (isSubmitting) return

        etName.error = null
        val name = etName.text.toString().trim()
        if (name.isEmpty()) {
            etName.error = "Nama kelas wajib diisi"
            etName.requestFocus()
            return
        }
        
        // Validasi field wajib: institusi hanya cek jenjang, mandiri cek semua
        if (mode == ModePembelajaranActivity.MODE_INSTITUSI) {
            if (ddLevel.selected.isBlank()) {
                UiKit.toast(this, "Pilih jenjang pendidikan")
                return
            }
        } else {
            if (ddTopic.selected.isBlank() || ddCategory.selected.isBlank() || ddLevel.selected.isBlank()) {
                UiKit.toast(this, "Lengkapi topik, kategori, dan tingkat belajar")
                return
            }
        }
        if (hariPilihan !in 0..6) {
            UiKit.toast(this, "Pilih hari pertemuan.")
            return
        }
        val tanggal = parseTanggal(etTanggal.text.toString())
        if (tanggal <= 0L) {
            etTanggal.error = "Tanggal pertemuan wajib diisi (dd/MM/yyyy)"
            etTanggal.requestFocus()
            return
        }
        etTanggal.error = null

        val jamMulai = normalisasiJam(etJamMulai.text.toString())
        val jamSelesai = normalisasiJam(etJamSelesai.text.toString())
        if (jamMulai == null || jamSelesai == null) {
            UiKit.toast(this, "Format jam harus HH:mm, contoh 08:00")
            etJamMulai.requestFocus()
            return
        }
        if (jamMulai >= jamSelesai) {
            UiKit.toast(this, "Jam selesai harus setelah jam mulai.")
            return
        }

        val desc = etDesc.text.toString().trim()
        val ruang = etRuang.text.toString().trim()
        val ed = editing
        if (ed == null && ruang.isEmpty()) {
            etRuang.error = "Ruang / kelas wajib diisi"
            etRuang.requestFocus()
            return
        }
        // "Tanpa Batas" disimpan sebagai batas sistem (200) karena Firestore Rules belum menerima nilai 0.
        val finalCapacity = if (unlimited) TeacherClassStore.CAPACITY_DEFAULT else capacity

        if (ed == null) {
            val uid = FirebaseAuthManager.currentUser?.uid
            if (uid.isNullOrBlank()) {
                UiKit.toast(this, "Silakan login kembali untuk membuat kelas.")
                return
            }

            val pending = TeacherClassStore.createPending(
                this,
                name,
                desc,
                ddTopic.selected,
                ddCategory.selected,
                ddLevel.selected,
                finalCapacity,
                uid,
                ruang,
                hariPilihan,
                tanggal,
                jamMulai,
                jamSelesai
            )

            isSubmitting = true
            submitButton?.isEnabled = false

            FirebaseManager.saveTeacherClass(
                pending,
                teacherName = ProfileStore.get(
                    this,
                    PilihPeranActivity.ROLE_PENGAJAR,
                    mode,
                    ProfileStore.NAMA
                ),
                maxCapacity = if (mode == ModePembelajaranActivity.MODE_INSTITUSI) 30
                else TeacherClassStore.CAPACITY_DEFAULT,
                onSuccess = {
                    if (isFinishing || isDestroyed) return@saveTeacherClass

                    TeacherClassStore.cacheCreated(this, pending)

                    if (mode == ModePembelajaranActivity.MODE_INSTITUSI) {
                        Toast.makeText(this, "Kelas berhasil dibuat", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        val next = UiKit.withProfile(
                            Intent(this, KelasBerhasilActivity::class.java),
                            role,
                            mode
                        )
                        next.putExtra(KelasBerhasilActivity.EXTRA_CODE, pending.code)
                        next.putExtra(KelasBerhasilActivity.EXTRA_CREATED, true)
                        startActivity(next)
                        finish()
                    }
                },
                onFailure = { message ->
                    if (isFinishing || isDestroyed) return@saveTeacherClass

                    isSubmitting = false
                    submitButton?.isEnabled = true
                    UiKit.toast(this, message)
                }
            )
            return
        }

        val updatedClass = ed.copy(
            name = name,
            description = desc,
            topic = ddTopic.selected,
            category = ddCategory.selected,
            level = ddLevel.selected,
            capacity = finalCapacity,
            ruang = ruang,
            hari = hariPilihan,
            tanggal = tanggal,
            jamMulai = jamMulai,
            jamSelesai = jamSelesai
        )

        isSubmitting = true
        submitButton?.isEnabled = false

        FirebaseManager.updateTeacherClass(
            teacherClass = updatedClass,
            onSuccess = {
                if (isFinishing || isDestroyed) return@updateTeacherClass

                TeacherClassStore.update(this, updatedClass)
                UiKit.toast(this, "Perubahan kelas berhasil disimpan.")
                finish()
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@updateTeacherClass

                isSubmitting = false
                submitButton?.isEnabled = true
                UiKit.toast(this, message)
            }
        )
    }

    companion object {
        const val EXTRA_CODE = "extra_buat_kelas_code"
    }
}
