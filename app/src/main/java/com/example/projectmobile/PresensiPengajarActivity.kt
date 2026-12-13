package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Presensi pengajar untuk satu pertemuan kelas mandiri.
 * Tab "Manual": pengajar menandai Hadir / Izin / Sakit / Alpha untuk tiap pelajar yang join kelas.
 */
class PresensiPengajarActivity : AppCompatActivity() {

    private lateinit var role: String
    private lateinit var mode: String
    private var classCode = ""
    private var materialId = ""
    private var meetingNumber = 0
    private var students: List<FirebaseManager.JoinedStudent> = emptyList()
    private var studentsLoaded = false
    private var studentsError: String? = null

    private val summaryNumbers = mutableMapOf<String, TextView>()
    private var marksDirty = false
    /** Waktu upload terakhir; mencegah muat cloud menimpa tanda yang baru disimpan. */
    private var lastUploadAt = 0L


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        role = PilihPeranActivity.ROLE_PENGAJAR
        mode = ModePembelajaranActivity.MODE_MANDIRI
        classCode = intent.getStringExtra(EXTRA_CLASS_CODE) ?: ""
        materialId = savedInstanceState?.getString(STATE_MATERIAL) ?: intent.getStringExtra(EXTRA_MATERIAL_ID) ?: ""
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_MATERIAL, materialId)
    }

    override fun onPause() {
        super.onPause()
        if (marksDirty) {
            marksDirty = false
            uploadPresence(quiet = true)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!studentsLoaded) loadStudents()
        else if (System.currentTimeMillis() - lastUploadAt > 15_000) loadCloudPresence()
    }

    /** Membaca tanda manual dari database dan menaruhnya ke daftar lokal. */
    private fun loadCloudPresence() {
        if (marksDirty) return
        FirebaseManager.loadTeacherManualPresence(
            classCode = classCode,
            materialId = materialId,
            onSuccess = { cloud ->
                val known = students.map { it.uid }.toSet()
                cloud.forEach { (uid, status) ->
                    if (uid in known && status.isNotEmpty()) {
                        AttendanceStore.setManualStatus(
                            this@PresensiPengajarActivity,
                            classCode,
                            materialId,
                            uid,
                            status
                        )
                    }
                }
                render()
            },
            onFailure = { render() }
        )
    }

    /** Mengirim tanda manual ke database (satu batch, satu dokumen per pelajar). */
    private fun uploadPresence(quiet: Boolean = false) {
        lastUploadAt = System.currentTimeMillis()
        val entries = AttendanceStore.manualEntries(this, classCode, materialId)
        FirebaseManager.saveManualPresence(
            classCode,
            materialId,
            entries,
            knownStudentUids = students.map { it.uid },
            onSuccess = { if (!quiet) UiKit.toast(this, "Presensi Pertemuan $meetingNumber tersimpan") },
            onFailure = { msg -> if (!quiet) UiKit.toast(this, msg) }
        )
    }

    private fun loadStudents() {
        FirebaseManager.getJoinedStudents(
            classCode,
            onSuccess = { list ->
                students = list
                studentsLoaded = true
                studentsError = null
                loadCloudPresence()
            },
            onFailure = { msg ->
                studentsLoaded = true
                studentsError = msg
                render()
            }
        )
    }

    private fun render() {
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
    }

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
        summaryNumbers.clear()

        val root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Presensi") { finish() })
        val (scroll, content) = UiKit.scroll(this, padTop = 2)
        // ponytail: matikan fillViewport — tanpa ini ScrollView memaksa content setinggi layar, timbul gap ~150px di tengah antara ringkasan dan daftar pelajar.
        (scroll as android.widget.ScrollView).isFillViewport = false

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
        content.addView(head, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2, bottom = 2))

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
        val chipScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, 0, px(20), 0)
        }
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        materials.forEachIndexed { i, m ->
            val on = m.id == materialId
            val chip = UiKit.tv(this, "Pertemuan ${i + 1}", 13f, if (on) Color.WHITE else UiKit.MUTED, on).apply {
                gravity = Gravity.CENTER
                setPadding(px(16), 0, px(16), 0)
                background = if (on) UiKit.rounded(this@PresensiPengajarActivity, UiKit.PRIMARY, 18)
                else UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 18, UiKit.BORDER)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (materialId != m.id) {
                        materialId = m.id
                        render()
                    }
                }
            }
            chipRow.addView(chip, UiKit.params(this, UiKit.WRAP, px(36), end = 8))
        }
        chipScroll.addView(chipRow)
        content.addView(chipScroll, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))
        content.addView(
            UiKit.tv(this, material.title, 13f, UiKit.MUTED),
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2)
        )

        val bottom = manualSection(content, material)
        root.addView(scroll, UiKit.scrollParams())
        root.addView(UiKit.bottomBar(this, bottom))
        return root
    }

    // ------------------------------------------------------------------ Manual

    private fun refreshSummary(materialId: String) {
        val counts = AttendanceStore.manualCounts(this, classCode, materialId)
        for ((key, tv) in summaryNumbers) {
            tv.text = "${counts[key] ?: 0}"
        }
    }

    private fun manualSection(content: LinearLayout, m: TeacherMaterial): View {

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
                background = UiKit.rounded(this@PresensiPengajarActivity, Color.WHITE, 12, UiKit.BORDER)
                setPadding(px(4), px(10), px(4), px(10))
            }
            val num = UiKit.tv(this, "0", 18f, color, true)
            summaryNumbers[key] = num
            tile.addView(num)
            tile.addView(UiKit.tv(this, label, 11f, UiKit.MUTED))
            sum.addView(tile, UiKit.params(this, 0, UiKit.WRAP, start = if (i == 0) 0 else 8, weight = 1f))
        }
        refreshSummary(m.id)
        content.addView(sum, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 0))

        // Daftar pelajar dari database
        val listHead = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listHead.addView(
            UiKit.tv(this, "Daftar Pelajar (${students.size})", 16f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        if (students.isNotEmpty()) {
            listHead.addView(
                UiKit.tv(this, "Semua Hadir", 12f, UiKit.PRIMARY, true).apply {
                    setPadding(px(12), px(10), px(0), px(10))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        for (st in students) {
                            AttendanceStore.setManualStatus(
                                this@PresensiPengajarActivity, classCode, m.id, st.uid, AttendanceStore.HADIR
                            )
                        }
                        render()
                        marksDirty = true
                    }
                },
                UiKit.params(this, UiKit.WRAP, UiKit.WRAP)
            )
        }
        content.addView(listHead, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 2))

        if (!studentsLoaded) {
            content.addView(
                UiKit.infoBox(this, "Memuat daftar pelajar dari database..."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
        } else if (studentsError != null) {
            content.addView(
                UiKit.infoBox(this, studentsError ?: "Gagal memuat daftar pelajar."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
            content.addView(
                UiKit.outlineButton(this, "Coba Lagi") { loadStudents() },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
        } else if (students.isEmpty()) {
            content.addView(
                UiKit.infoBox(this, "Belum ada pelajar yang join kelas ini."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
        } else {
            for (st in students) {
                content.addView(studentCard(st, m), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
            }
            content.addView(
                UiKit.tv(this, "Ketuk opsi absensi untuk menandai; ketuk lagi untuk membatalkan.", 11f, UiKit.MUTED),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4)
            )
        }

        return UiKit.primaryButton(this, "Selesai") {
            uploadPresence()
            finish()
        }
    }

    private fun studentCard(st: FirebaseManager.JoinedStudent, m: TeacherMaterial): View {
        val card = UiKit.card(this).apply { setPadding(px(10), px(8), px(10), px(8)) }
        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        topRow.addView(
            UiKit.tv(this, initials(st.name), 13f, UiKit.PRIMARY, true).apply {
                gravity = Gravity.CENTER
                background = UiKit.oval(UiKit.SOFT)
            },
            LinearLayout.LayoutParams(px(32), px(32))
        )
        val name = UiKit.tv(this, st.name, 14f, UiKit.NAVY, true).apply { maxLines = 2 }
        topRow.addView(name, UiKit.params(this, 0, UiKit.WRAP, start = 8, end = 4, weight = 1f))
        card.addView(topRow, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 0))

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val buttons = mutableMapOf<String, TextView>()
        fun refresh() {
            val current = AttendanceStore.manualStatus(this, classCode, m.id, st.uid)
            for ((key, b) in buttons) {
                val on = key == current
                b.setTextColor(if (on) Color.WHITE else UiKit.NAVY)
                b.background = if (on) UiKit.rounded(this, statusColor(key), 10) else UiKit.rounded(this, Color.rgb(240, 244, 255), 10, UiKit.BORDER)
            }
        }
        for (key in listOf(AttendanceStore.HADIR, AttendanceStore.IZIN, AttendanceStore.SAKIT, AttendanceStore.ALPHA)) {
            val b = UiKit.tv(this, statusLabel(key), 12f, UiKit.NAVY, true).apply {
                gravity = Gravity.CENTER
                setPadding(px(4), px(6), px(4), px(6))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val cur = AttendanceStore.manualStatus(this@PresensiPengajarActivity, classCode, m.id, st.uid)
                    AttendanceStore.setManualStatus(
                        this@PresensiPengajarActivity, classCode, m.id, st.uid, if (cur == key) "" else key
                    )
                    refresh()
                    refreshSummary(m.id)
                    marksDirty = true
                }
            }
            buttons[key] = b
            row.addView(b, UiKit.params(this, 0, px(36), weight = 1f, start = if (row.childCount > 0) 6 else 0, end = 0))
        }
        refresh()
        card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        return card
    }

    private fun statusLabel(key: String): String = when (key) {
        AttendanceStore.HADIR -> "Hadir"
        AttendanceStore.IZIN -> "Izin"
        AttendanceStore.SAKIT -> "Sakit"
        else -> "Alpha"
    }

    companion object {
        const val EXTRA_CLASS_CODE = "extra_presensi_pengajar_class"
        const val EXTRA_MATERIAL_ID = "extra_presensi_pengajar_material"
        const val EXTRA_NUMBER = "extra_presensi_pengajar_number"
        const val MODE_MANUAL = "manual"
        private const val STATE_MATERIAL = "state_presensi_material"
        private val ORANGE: Int = Color.parseColor("#FFA62B")
    }
}