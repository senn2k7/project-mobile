package com.example.projectmobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Presensi pengajar untuk satu pertemuan kelas mandiri.
 * Tab "QR / Kode": pengajar membuka presensi (berlaku 15 menit) dan menampilkan QR serta kode.
 * Tab "Manual": pengajar menandai Hadir / Izin / Sakit / Alpha untuk tiap pelajar di daftar kelas.
 */
class PresensiPengajarActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var classCode = ""
    private var materialId = ""
    private var showQr = true
    private var meetingNumber = 0

    private val handler = Handler(Looper.getMainLooper())
    private var tvCountdown: TextView? = null
    private var tvAttended: TextView? = null
    private val summaryNumbers = mutableMapOf<String, TextView>()

    private val ticker = object : Runnable {
        override fun run() {
            val s = AttendanceStore.session(this@PresensiPengajarActivity, classCode, materialId)
            if (s == null || !s.open) return
            if (AttendanceStore.isActive(s)) {
                tvCountdown?.text = AttendanceStore.formatRemaining(AttendanceStore.remainingMs(s))
                tvAttended?.text = attendedText()
                handler.postDelayed(this, 1000L)
            } else {
                render()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE) ?: ""
        materialId = savedInstanceState?.getString(STATE_MATERIAL) ?: intent.getStringExtra(EXTRA_MATERIAL_ID) ?: ""
        showQr = savedInstanceState?.getBoolean(STATE_QR) ?: (intent.getStringExtra(EXTRA_MODE_PRESENSI) != MODE_MANUAL)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_MATERIAL, materialId)
        outState.putBoolean(STATE_QR, showQr)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(ticker)
    }

    private fun render() {
        handler.removeCallbacks(ticker)
        val cls = TeacherClassStore.byCode(this, classCode)
        if (cls == null) {
            finish()
            return
        }
        val materials = TeacherClassStore.materials(this, classCode)
        if (materials.none { it.id == materialId }) {
            materialId = materials.lastOrNull()?.id ?: ""
        }
        setContentView(build(cls, materials))
        if (showQr && AttendanceStore.isActive(AttendanceStore.session(this, classCode, materialId))) {
            handler.post(ticker)
        }
    }

    private fun attendedText(): String =
        "${AttendanceStore.attendedCount(this, classCode, materialId)} pelajar telah melakukan presensi"

    private fun initials(name: String): String =
        name.trim().split(" ").filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercase() }.ifEmpty { "?" }

    private fun statusColor(key: String): Int = when (key) {
        AttendanceStore.HADIR -> UiKit.SUCCESS
        AttendanceStore.IZIN -> UiKit.PRIMARY
        AttendanceStore.SAKIT -> ORANGE
        else -> UiKit.DANGER
    }

    private fun build(cls: TeacherClass, materials: List<TeacherMaterial>): View {
        tvCountdown = null
        tvAttended = null
        summaryNumbers.clear()

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Presensi") { finish() })
        val (scroll, content) = UiKit.scroll(this)

        // Kelas
        val head = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        head.addView(UiKit.badge(this, TeacherClassStore.iconFor(cls.topic), Color.WHITE, UiKit.PRIMARY, 48, 12, 24))
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(UiKit.tv(this, cls.name, 16f, UiKit.NAVY, true))
        col.addView(
            UiKit.tv(this, "${materials.size} pertemuan", 12.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 2)
        )
        head.addView(col, UiKit.params(this, 0, UiKit.WRAP, start = 12, weight = 1f))
        content.addView(head, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6, bottom = 14))

        if (materials.isEmpty()) {
            val empty = UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(px(24), px(28), px(24), px(28))
            }
            empty.addView(UiKit.badge(this, R.drawable.ic_folder, UiKit.PRIMARY, UiKit.SOFT, 56, 28, 26))
            empty.addView(
                UiKit.tv(this, "Belum ada pertemuan", 15f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14)
            )
            empty.addView(
                UiKit.tv(this, "Presensi dilakukan per pertemuan. Tambahkan materi terlebih dahulu.", 12.5f, UiKit.MUTED)
                    .apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6)
            )
            content.addView(empty)
            root.addView(scroll, UiKit.scrollParams())
            root.addView(
                UiKit.bottomBar(
                    this,
                    UiKit.primaryButton(this, "Tambah Materi") {
                        val next = UiKit.withProfile(Intent(this, TambahKontenActivity::class.java), role, mode)
                        next.putExtra(TambahKontenActivity.EXTRA_CODE, classCode)
                        next.putExtra(TambahKontenActivity.EXTRA_TYPE, TambahKontenActivity.TYPE_MATERI)
                        startActivity(next)
                    }
                )
            )
            return root
        }

        val index = materials.indexOfFirst { it.id == materialId }.coerceAtLeast(0)
        val material = materials[index]
        meetingNumber = index + 1

        // Pilih pertemuan
        val chipScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        materials.forEachIndexed { i, m ->
            val on = m.id == materialId
            val chip = UiKit.tv(this, "Pertemuan ${i + 1}", 13f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                gravity = Gravity.CENTER
                setPadding(px(16), 0, px(16), 0)
                background = if (on) UiKit.rounded(this@PresensiPengajarActivity, UiKit.PRIMARY, 19)
                else UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 19, UiKit.BORDER)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (materialId != m.id) {
                        materialId = m.id
                        render()
                    }
                }
            }
            chipRow.addView(chip, UiKit.params(this, UiKit.WRAP, px(38), end = 8))
        }
        chipScroll.addView(chipRow)
        content.addView(chipScroll, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))
        content.addView(
            UiKit.tv(this, material.title, 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8)
        )

        // Tab QR / Kode dan Manual
        val seg = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 14, UiKit.BORDER)
            setPadding(px(4), px(4), px(4), px(4))
        }
        listOf(true to "QR / Kode", false to "Manual").forEach { (isQr, label) ->
            val on = showQr == isQr
            val item = UiKit.tv(this, label, 14f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                gravity = Gravity.CENTER
                if (on) background = UiKit.rounded(this@PresensiPengajarActivity, UiKit.PRIMARY, 10)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (showQr != isQr) {
                        showQr = isQr
                        render()
                    }
                }
            }
            seg.addView(item, UiKit.params(this, 0, px(40), weight = 1f))
        }
        content.addView(seg, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        val bottom = if (showQr) qrSection(content, material) else manualSection(content, material)
        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, bottom))
        return root
    }

    // ------------------------------------------------------------------ QR / Kode

    private fun qrBitmap(text: String, size: Int): Bitmap? = try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
        val w = matrix.width
        val h = matrix.height
        val pixels = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                pixels[y * w + x] = if (matrix.get(x, y)) UiKit.NAVY else Color.WHITE
            }
        }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        bmp
    } catch (e: Exception) {
        null
    }

    private fun qrSection(content: LinearLayout, m: TeacherMaterial): View {
        val session = AttendanceStore.session(this, classCode, m.id)
        val active = AttendanceStore.isActive(session)

        val card = UiKit.card(this).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(px(16), px(18), px(16), px(18))
        }
        if (active && session != null) {
            val size = px(220)
            val bmp = qrBitmap("temanstudi://presensi?kelas=$classCode&kode=${session.code}", size)
            if (bmp != null) {
                card.addView(
                    ImageView(this).apply {
                        setImageBitmap(bmp)
                        background = UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 12, UiKit.BORDER)
                        setPadding(px(8), px(8), px(8), px(8))
                    },
                    LinearLayout.LayoutParams(size + px(16), size + px(16))
                )
            }
            card.addView(
                UiKit.tv(this, "Pelajar memindai QR ini atau memasukkan kode di bawah.", 12.5f, UiKit.MUTED)
                    .apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
            )

            val box = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = UiKit.rounded(this@PresensiPengajarActivity, UiKit.SOFT, 12)
                setPadding(px(16), px(12), px(12), px(12))
            }
            box.addView(
                UiKit.tv(this, session.code, 28f, UiKit.PRIMARY, true).apply {
                    gravity = Gravity.CENTER
                    letterSpacing = 0.15f
                },
                UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
            )
            val salin = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Kode presensi", session.code))
                    UiKit.toast(this@PresensiPengajarActivity, "Kode presensi disalin")
                }
                addView(UiKit.icon(this@PresensiPengajarActivity, R.drawable.ic_copy, 20, UiKit.PRIMARY), LinearLayout.LayoutParams(px(20), px(20)))
                addView(
                    UiKit.tv(this@PresensiPengajarActivity, "Salin", 11f, UiKit.PRIMARY, true),
                    UiKit.params(this@PresensiPengajarActivity, UiKit.WRAP, UiKit.WRAP, top = 2)
                )
            }
            box.addView(salin)
            card.addView(box, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12))

            val countdown = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            countdown.addView(UiKit.icon(this, R.drawable.ic_clock, 18, UiKit.MUTED), LinearLayout.LayoutParams(px(18), px(18)))
            countdown.addView(
                UiKit.tv(this, "Kode aktif selama", 13f, UiKit.MUTED),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 6)
            )
            val tvCd = UiKit.tv(this, AttendanceStore.formatRemaining(AttendanceStore.remainingMs(session)), 15f, UiKit.NAVY, true)
            tvCountdown = tvCd
            countdown.addView(tvCd, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, start = 6))
            card.addView(countdown, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14))

            val tvAtt = UiKit.tv(this, attendedText(), 12.5f, UiKit.MUTED)
            tvAttended = tvAtt
            card.addView(tvAtt, UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 6))
        } else {
            val label = when {
                session == null -> "Presensi belum dibuka"
                session.open -> "Kode presensi sudah kedaluwarsa"
                else -> "Presensi sudah ditutup"
            }
            card.addView(UiKit.badge(this, R.drawable.ic_qr_code, UiKit.PRIMARY, UiKit.SOFT, 72, 36, 34))
            card.addView(
                UiKit.tv(this, label, 16f, UiKit.NAVY, true),
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 14)
            )
            card.addView(
                UiKit.tv(this, "Buka presensi untuk menampilkan QR dan kode. Kode berlaku 15 menit.", 12.5f, UiKit.MUTED)
                    .apply { gravity = Gravity.CENTER },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 6)
            )
        }
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // Rekap
        val hadir = AttendanceStore.attendedCount(this, classCode, m.id)
        val record = AttendanceStore.record(this, classCode, m.id)
        val rekap = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        rekap.addView(UiKit.tv(this, "Rekap Kehadiran", 15f, UiKit.NAVY, true))
        rekap.addView(
            UiKit.tv(this, "$hadir pelajar hadir lewat kode/QR", 14f, UiKit.NAVY),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 8)
        )
        rekap.addView(
            UiKit.tv(
                this,
                if (record != null) "Presensi tercatat pukul ${AttendanceStore.formatTime(record.at)}"
                else "Belum ada pelajar yang melakukan presensi.",
                12.5f, UiKit.MUTED
            ),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 4)
        )
        content.addView(rekap, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        return if (active) {
            UiKit.outlineButton(this, "Tutup Presensi") {
                AttendanceStore.close(this, classCode, m.id)
                UiKit.toast(this, "Presensi ditutup")
                render()
            }
        } else {
            UiKit.primaryButton(this, if (session == null) "Buka Presensi" else "Buka Kembali Presensi") {
                AttendanceStore.open(this, classCode, m.id)
                UiKit.toast(this, "Presensi dibuka selama 15 menit")
                render()
            }
        }
    }

    // ------------------------------------------------------------------ Manual

    private fun refreshSummary(materialId: String) {
        val counts = AttendanceStore.manualCounts(this, classCode, materialId)
        for ((key, tv) in summaryNumbers) {
            tv.text = "${counts[key] ?: 0}"
        }
    }

    private fun manualSection(content: LinearLayout, m: TeacherMaterial): View {
        val roster = AttendanceStore.roster(this, classCode)

        // Ringkasan H / I / S / A
        val sum = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val defs = listOf(
            Triple(AttendanceStore.HADIR, "Hadir", UiKit.SUCCESS),
            Triple(AttendanceStore.IZIN, "Izin", UiKit.PRIMARY),
            Triple(AttendanceStore.SAKIT, "Sakit", ORANGE),
            Triple(AttendanceStore.ALPHA, "Alpha", UiKit.DANGER)
        )
        defs.forEachIndexed { i, (key, label, color) ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 14, UiKit.BORDER)
                setPadding(px(6), px(12), px(6), px(12))
            }
            val num = UiKit.tv(this, "0", 20f, color, true)
            summaryNumbers[key] = num
            tile.addView(num)
            tile.addView(UiKit.tv(this, label, 11.5f, UiKit.MUTED))
            sum.addView(tile, UiKit.params(this, 0, UiKit.WRAP, start = if (i == 0) 0 else 8, weight = 1f))
        }
        refreshSummary(m.id)
        content.addView(sum, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // Tambah pelajar ke daftar
        val addCard = UiKit.card(this).apply { setPadding(px(14), px(12), px(14), px(14)) }
        addCard.addView(UiKit.tv(this, "Tambah Pelajar", 14f, UiKit.NAVY, true))
        val addRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val etName = UiKit.input(
            this, "Nama pelajar", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS, R.drawable.ic_person
        )
        addRow.addView(etName, UiKit.params(this, 0, px(52), weight = 1f))
        addRow.addView(
            UiKit.primaryButton(this, "Tambah") {
                if (AttendanceStore.addStudent(this, classCode, etName.text.toString())) {
                    render()
                } else {
                    UiKit.toast(this, "Isi nama pelajar yang belum ada di daftar")
                }
            }.apply { textSize = 14f },
            UiKit.params(this, px(90), px(52), start = 8)
        )
        addCard.addView(addRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))
        content.addView(addCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))

        // Daftar pelajar
        val listHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listHead.addView(
            UiKit.tv(this, "Daftar Pelajar (${roster.size})", 16f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        if (roster.isNotEmpty()) {
            listHead.addView(
                UiKit.tv(this, "Semua Hadir", 13f, UiKit.PRIMARY, true).apply {
                    setPadding(px(8), px(8), px(0), px(8))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        for (st in roster) {
                            AttendanceStore.setManualStatus(
                                this@PresensiPengajarActivity, classCode, m.id, st.id, AttendanceStore.HADIR
                            )
                        }
                        render()
                    }
                }
            )
        }
        content.addView(listHead, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20))

        if (roster.isEmpty()) {
            content.addView(
                UiKit.infoBox(this, "Belum ada pelajar di daftar. Tambahkan nama pelajar di atas untuk mulai mencatat kehadiran."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
            )
        }
        for (st in roster) {
            content.addView(studentRow(st, m), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        }
        if (roster.isNotEmpty()) {
            content.addView(
                UiKit.tv(this, "Ketuk huruf untuk menandai, ketuk lagi untuk membatalkan. Tahan nama untuk menghapus pelajar dari daftar.", 11.5f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
            )
        }

        return UiKit.primaryButton(this, "Selesai") {
            UiKit.toast(this, "Presensi Pertemuan $meetingNumber tersimpan")
            finish()
        }
    }

    private fun studentRow(st: RosterStudent, m: TeacherMaterial): View {
        val row = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12), px(10), px(12), px(10))
        }
        row.addView(
            UiKit.tv(this, initials(st.name), 13f, UiKit.PRIMARY, true).apply {
                gravity = Gravity.CENTER
                background = UiKit.oval(UiKit.SOFT)
            },
            LinearLayout.LayoutParams(px(38), px(38))
        )
        val name = UiKit.tv(this, st.name, 14f, UiKit.NAVY, true).apply {
            maxLines = 2
            setOnLongClickListener {
                confirmRemove(st)
                true
            }
        }
        row.addView(name, UiKit.params(this, 0, UiKit.WRAP, start = 10, end = 4, weight = 1f))

        val buttons = mutableMapOf<String, TextView>()
        fun refresh() {
            val current = AttendanceStore.manualStatus(this, classCode, m.id, st.id)
            for ((key, b) in buttons) {
                val on = key == current
                b.setTextColor(if (on) Color.WHITE else UiKit.MUTED)
                b.background = if (on) UiKit.oval(statusColor(key)) else UiKit.rounded(this, Color.WHITE, 16, UiKit.BORDER)
            }
        }
        for (key in listOf(AttendanceStore.HADIR, AttendanceStore.IZIN, AttendanceStore.SAKIT, AttendanceStore.ALPHA)) {
            val b = UiKit.tv(this, key, 12.5f, UiKit.MUTED, true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val cur = AttendanceStore.manualStatus(this@PresensiPengajarActivity, classCode, m.id, st.id)
                    AttendanceStore.setManualStatus(
                        this@PresensiPengajarActivity, classCode, m.id, st.id, if (cur == key) "" else key
                    )
                    refresh()
                    refreshSummary(m.id)
                }
            }
            buttons[key] = b
            row.addView(b, UiKit.params(this, px(32), px(32), start = 6))
        }
        refresh()
        return row
    }

    private fun confirmRemove(st: RosterStudent) {
        AlertDialog.Builder(this)
            .setTitle("Hapus pelajar?")
            .setMessage("\"${st.name}\" akan dihapus dari daftar presensi kelas ini.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                AttendanceStore.removeStudent(this, classCode, st.id)
                render()
            }
            .show()
    }

    companion object {
        const val EXTRA_CLASS_CODE = "extra_presensi_pengajar_class"
        const val EXTRA_MATERIAL_ID = "extra_presensi_pengajar_material"
        const val EXTRA_NUMBER = "extra_presensi_pengajar_number"
        const val EXTRA_MODE_PRESENSI = "extra_presensi_pengajar_mode"
        const val MODE_QR = "qr"
        const val MODE_MANUAL = "manual"
        private const val STATE_MATERIAL = "state_presensi_material"
        private const val STATE_QR = "state_presensi_qr"
        private val ORANGE: Int = Color.parseColor("#FFA62B")
    }
}
