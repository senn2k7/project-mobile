package com.example.projectmobile.ui.pengajar.institusi

import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.AttendanceStore
import com.example.projectmobile.R
import com.example.projectmobile.UiKit
import com.example.projectmobile.px
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** Presensi manual untuk kelas Pengajar Mode Institusi. Catatan mengikuti penyimpanan lokal AttendanceStore. */
class PengajarPresensiManualInstitusiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_presensi_institusi_kelas_id"
        const val EXTRA_NAMA_KELAS = "extra_presensi_institusi_nama_kelas"
        const val EXTRA_PERTEMUAN = "extra_presensi_institusi_pertemuan"
        private const val CLASS_PREFIX = "institusi:"
        private const val MEETING_PREFIX = "pertemuan:"
    }

    private var kelasId = ""
    private var namaKelas = ""
    private var pertemuanDipilih = 1
    private var pertemuanTersedia = listOf(1)
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private val summaryNumbers = mutableMapOf<String, TextView>()

    private val attendanceClassCode: String get() = CLASS_PREFIX + kelasId
    private val attendanceMeetingId: String get() = MEETING_PREFIX + pertemuanDipilih

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        kelasId = intent.getStringExtra(EXTRA_KELAS_ID).orEmpty()
        namaKelas = intent.getStringExtra(EXTRA_NAMA_KELAS).orEmpty()
        pertemuanDipilih = savedInstanceState?.getInt(EXTRA_PERTEMUAN)
            ?: intent.getIntExtra(EXTRA_PERTEMUAN, 0)
        if (kelasId.isBlank()) {
            finish()
            return
        }
        render()
        lifecycleScope.launch {
            PengajarRepositoryProvider.provideMateriRepo()
                .materiPerKelas(kelasId)
                .collectLatest { materi ->
                    pertemuanTersedia = (materi.map { it.pertemuanKe } + 1).distinct().sorted()
                    if (pertemuanDipilih == 0 || pertemuanDipilih !in pertemuanTersedia) {
                        pertemuanDipilih = pertemuanTersedia.lastOrNull() ?: 1
                    }
                    render()
                }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(EXTRA_PERTEMUAN, pertemuanDipilih)
        super.onSaveInstanceState(outState)
    }

    private fun render() {
        summaryNumbers.clear()
        root = UiKit.root(this)
        root.addView(UiKit.topBar(this, "Presensi Manual") { finish() })
        val (scroll, body) = UiKit.scroll(this)
        content = body

        val classCard = UiKit.card(this).apply { setPadding(px(16), px(14), px(16), px(14)) }
        classCard.addView(UiKit.tv(this, namaKelas.ifBlank { "Kelas Institusi" }, 16f, UiKit.NAVY, true))
        classCard.addView(
            UiKit.tv(this, "Pengajar Mode Institusi", 12.5f, UiKit.MUTED),
            UiKit.params(this, UiKit.WRAP, UiKit.WRAP, top = 3)
        )
        content.addView(classCard, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, bottom = 14))

        content.addView(UiKit.tv(this, "Pertemuan ke-", 13f, UiKit.NAVY, true))
        val meetingPicker = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@PengajarPresensiManualInstitusiActivity, Color.WHITE, 12, UiKit.BORDER)
            setPadding(px(16), 0, px(16), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { showMeetingPicker() }
        }
        meetingPicker.addView(
            UiKit.tv(this, "Pertemuan $pertemuanDipilih", 14f, UiKit.NAVY),
            UiKit.params(this, 0, px(50), weight = 1f)
        )
        meetingPicker.addView(UiKit.icon(this, R.drawable.ic_chevron_down, 20, UiKit.MUTED))
        content.addView(meetingPicker, UiKit.params(this, UiKit.MATCH, px(50), top = 6))

        addSummary()
        addStudentForm()
        addRoster()

        root.addView(scroll, UiKit.scrollParams())
        root.addView(
            UiKit.bottomBar(this,
                UiKit.primaryButton(this, "Selesai") {
                    UiKit.toast(this, "Presensi Pertemuan $pertemuanDipilih tersimpan")
                    finish()
                }
            )
        )
        setContentView(root)
    }

    private fun showMeetingPicker() {
        val options = pertemuanTersedia.map { "Pertemuan $it" }.toTypedArray()
        val selected = pertemuanTersedia.indexOf(pertemuanDipilih).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Pertemuan ke-")
            .setSingleChoiceItems(options, selected) { dialog, which ->
                pertemuanDipilih = pertemuanTersedia[which]
                dialog.dismiss()
                render()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun addSummary() {
        val counts = AttendanceStore.manualCounts(this, attendanceClassCode, attendanceMeetingId)
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val items = listOf(
            Triple(AttendanceStore.HADIR, "Hadir", UiKit.SUCCESS),
            Triple(AttendanceStore.IZIN, "Izin", UiKit.PRIMARY),
            Triple(AttendanceStore.SAKIT, "Sakit", Color.rgb(255, 152, 0)),
            Triple(AttendanceStore.ALPHA, "Alpha", UiKit.DANGER)
        )
        items.forEachIndexed { index, (key, label, color) ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = UiKit.rounded(this@PengajarPresensiManualInstitusiActivity, Color.WHITE, 16, UiKit.BORDER)
                setPadding(px(6), px(12), px(6), px(12))
            }
            val number = UiKit.tv(this, "${counts[key] ?: 0}", 20f, color, true)
            summaryNumbers[key] = number
            tile.addView(number)
            tile.addView(UiKit.tv(this, label, 11.5f, UiKit.MUTED))
            row.addView(tile, UiKit.params(this, 0, UiKit.WRAP, start = if (index == 0) 0 else 8, weight = 1f))
        }
        content.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))
    }

    private fun addStudentForm() {
        val card = UiKit.card(this).apply { setPadding(px(14), px(12), px(14), px(14)) }
        card.addView(UiKit.tv(this, "Tambah Pelajar", 14f, UiKit.NAVY, true))
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val input = UiKit.input(
            this, "Nama pelajar", "",
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS,
            R.drawable.ic_person
        )
        row.addView(input, UiKit.params(this, 0, px(52), weight = 1f))
        row.addView(
            UiKit.primaryButton(this, "Tambah") {
                if (AttendanceStore.addStudent(this, attendanceClassCode, input.text.toString())) {
                    render()
                } else {
                    UiKit.toast(this, "Isi nama pelajar yang belum ada di daftar")
                }
            }.apply { textSize = 14f },
            UiKit.params(this, px(90), px(52), start = 8)
        )
        card.addView(row, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10))
        content.addView(card, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 14))
    }

    private fun addRoster() {
        val roster = AttendanceStore.roster(this, attendanceClassCode)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(
            UiKit.tv(this, "Daftar Pelajar (${roster.size})", 16f, UiKit.NAVY, true),
            UiKit.params(this, 0, UiKit.WRAP, weight = 1f)
        )
        if (roster.isNotEmpty()) {
            header.addView(UiKit.tv(this, "Semua Hadir", 13f, UiKit.PRIMARY, true).apply {
                setPadding(px(8), px(8), 0, px(8))
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    roster.forEach { student ->
                        AttendanceStore.setManualStatus(
                            this@PengajarPresensiManualInstitusiActivity,
                            attendanceClassCode,
                            attendanceMeetingId,
                            student.id,
                            AttendanceStore.HADIR
                        )
                    }
                    render()
                }
            })
        }
        content.addView(header, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 20))

        if (roster.isEmpty()) {
            content.addView(
                UiKit.infoBox(this, "Belum ada pelajar di daftar. Tambahkan nama pelajar di atas untuk mulai mencatat kehadiran."),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
            )
        }
        roster.forEach { student ->
            content.addView(studentRow(student), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
        }
    }

    private fun studentRow(student: com.example.projectmobile.RosterStudent): View {
        val row = UiKit.card(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(12), px(10), px(12), px(10))
        }
        val initials = student.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            .take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
        row.addView(UiKit.tv(this, initials, 13f, UiKit.PRIMARY, true).apply {
            gravity = Gravity.CENTER
            background = UiKit.oval(UiKit.SOFT)
        }, LinearLayout.LayoutParams(px(38), px(38)))
        row.addView(
            UiKit.tv(this, student.name, 14f, UiKit.NAVY, true).apply {
                maxLines = 2
                setOnLongClickListener { confirmRemove(student); true }
            },
            UiKit.params(this, 0, UiKit.WRAP, start = 10, end = 4, weight = 1f)
        )

        val buttons = mutableMapOf<String, TextView>()
        fun refreshStatus() {
            val current = AttendanceStore.manualStatus(this, attendanceClassCode, attendanceMeetingId, student.id)
            buttons.forEach { (key, button) ->
                button.setTextColor(if (key == current) Color.WHITE else UiKit.MUTED)
                button.background = if (key == current) UiKit.oval(statusColor(key))
                else UiKit.rounded(this, Color.WHITE, 16, UiKit.BORDER)
            }
        }
        listOf(AttendanceStore.HADIR, AttendanceStore.IZIN, AttendanceStore.SAKIT, AttendanceStore.ALPHA).forEach { key ->
            val button = UiKit.tv(this, key, 12.5f, UiKit.MUTED, true).apply {
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    val current = AttendanceStore.manualStatus(this@PengajarPresensiManualInstitusiActivity, attendanceClassCode, attendanceMeetingId, student.id)
                    AttendanceStore.setManualStatus(
                        this@PengajarPresensiManualInstitusiActivity,
                        attendanceClassCode,
                        attendanceMeetingId,
                        student.id,
                        if (current == key) "" else key
                    )
                    refreshStatus()
                    refreshSummary()
                }
            }
            buttons[key] = button
            row.addView(button, UiKit.params(this, px(32), px(32), start = 6))
        }
        refreshStatus()
        return row
    }

    private fun statusColor(status: String): Int = when (status) {
        AttendanceStore.HADIR -> UiKit.SUCCESS
        AttendanceStore.IZIN -> UiKit.PRIMARY
        AttendanceStore.SAKIT -> Color.rgb(255, 152, 0)
        else -> UiKit.DANGER
    }

    private fun refreshSummary() {
        val counts = AttendanceStore.manualCounts(this, attendanceClassCode, attendanceMeetingId)
        summaryNumbers.forEach { (status, view) -> view.text = "${counts[status] ?: 0}" }
    }

    private fun confirmRemove(student: com.example.projectmobile.RosterStudent) {
        AlertDialog.Builder(this)
            .setTitle("Hapus pelajar?")
            .setMessage("\"${student.name}\" akan dihapus dari daftar presensi kelas ini.")
            .setNegativeButton("Batal", null)
            .setPositiveButton("Hapus") { _, _ ->
                AttendanceStore.removeStudent(this, attendanceClassCode, student.id)
                render()
            }
            .show()
    }
}
