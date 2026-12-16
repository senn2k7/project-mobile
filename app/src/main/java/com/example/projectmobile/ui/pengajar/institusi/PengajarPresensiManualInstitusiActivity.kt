package com.example.projectmobile.ui.pengajar.institusi

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.AttendanceStore
import com.example.projectmobile.R
import androidx.core.content.ContextCompat
import com.example.projectmobile.RosterStudent
import com.example.projectmobile.UiKit
import com.example.projectmobile.px
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Presensi manual untuk kelas Pengajar Mode Institusi, dengan catatan lokal di AttendanceStore. */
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
    private var searchQuery = ""
    private lateinit var content: LinearLayout
    private lateinit var rosterContainer: LinearLayout
    private lateinit var rosterHeader: TextView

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

        window.statusBarColor = ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_bg)
        render()
        loadInstitutionRosterIfNeeded()
        lifecycleScope.launch {
            val providerMateri = PengajarRepositoryProvider.provideMateriRepo()
                .materiPerKelas(kelasId).first()
            // Fallback demo: bila repositori kosong, pertemuan diambil dari FakeMateriRepository.
            val materi = providerMateri.ifEmpty {
                FakeMateriRepository().materiPerKelas(kelasId).first()
            }
            pertemuanTersedia = (materi.map { it.pertemuanKe } + 1).distinct().sorted()
            if (pertemuanDipilih == 0 || pertemuanDipilih !in pertemuanTersedia) {
                pertemuanDipilih = pertemuanTersedia.lastOrNull() ?: 1
            }
            render()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(EXTRA_PERTEMUAN, pertemuanDipilih)
        super.onSaveInstanceState(outState)
    }

    /** Seed the local attendance roster from the selected class's institution repositories once. */
    private fun loadInstitutionRosterIfNeeded() {
        lifecycleScope.launch {
            if (AttendanceStore.roster(this@PengajarPresensiManualInstitusiActivity, attendanceClassCode).isNotEmpty()) {
                return@launch
            }
            val tugas = PengajarRepositoryProvider.provideTugasRepo()
                .tugasPerKelas(kelasId).first()
                .firstOrNull { it.kelasId == kelasId }
            val providerData = tugas?.let {
                PengajarRepositoryProvider.providePengumpulanRepo().statusPengumpulan(it.id).first()
            }
            // Bila provider kosong (useFakeData=false) atau kelas belum punya tugas,
            // daftar 25 pelajar institusi diambil langsung dari FakePengumpulanRepository.
            val data = if (providerData == null ||
                (providerData.sudahMengumpulkan.isEmpty() && providerData.belumMengumpulkan.isEmpty())
            ) {
                FakePengumpulanRepository().statusPengumpulan(kelasId).first()
            } else {
                providerData
            }
            val students = (data.sudahMengumpulkan.map {
                RosterStudent(it.pelajarId, it.namaPelajar)
            } + data.belumMengumpulkan.map {
                RosterStudent(it.uid, it.nama)
            }).distinctBy { it.id }.filter { it.name.isNotBlank() }

            students.forEach { AttendanceStore.addStudent(this@PengajarPresensiManualInstitusiActivity, attendanceClassCode, it.name) }
            renderRoster()
        }
    }

    private fun render() {
        val root = UiKit.root(this)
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
            background = UiKit.rounded(this@PengajarPresensiManualInstitusiActivity, ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_white), 12, UiKit.BORDER)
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

        val searchRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@PengajarPresensiManualInstitusiActivity, ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_white), 12, UiKit.BORDER)
            setPadding(px(14), 0, px(14), 0)
        }
        searchRow.addView(UiKit.icon(this, R.drawable.ic_search, 20, UiKit.MUTED))
        val searchInput = EditText(this).apply {
            hint = "Cari nama pelajar..."
            setTextColor(UiKit.NAVY)
            setHintTextColor(UiKit.MUTED)
            textSize = 14f
            maxLines = 1
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS
            background = null
            setPadding(px(10), 0, 0, 0)
            setText(searchQuery)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    searchQuery = s?.toString().orEmpty()
                    renderRoster()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        searchRow.addView(searchInput, UiKit.params(this, 0, UiKit.MATCH, weight = 1f))
        content.addView(searchRow, UiKit.params(this, UiKit.MATCH, px(48), top = 16))

        content.addView(buildLegend(), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 16))
        rosterHeader = UiKit.tv(
            this,
            "Daftar Pelajar (${AttendanceStore.roster(this, attendanceClassCode).size})",
            16f,
            UiKit.NAVY,
            true
        )
        content.addView(rosterHeader, UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 4, bottom = 4))
        rosterContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        content.addView(rosterContainer, UiKit.params(this, UiKit.MATCH, UiKit.WRAP))
        renderRoster()

        root.addView(scroll, UiKit.scrollParams())
        root.addView(
            UiKit.bottomBar(this, UiKit.primaryButton(this, "Akhiri Presensi") {
                UiKit.toast(this, "Presensi berhasil disimpan")
                finish()
            })
        )
        setContentView(root)
    }

    private fun buildLegend(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(px(8), px(10), px(8), px(10))
        }
        listOf(
            Triple(AttendanceStore.HADIR, "Hadir", ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_primary)),
            Triple(AttendanceStore.ALPHA, "Alasan", ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_status_red)),
            Triple(AttendanceStore.SAKIT, "Sakit", ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_success)),
            Triple(AttendanceStore.IZIN, "Izin", ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_purple))
        ).forEach { (key, label, color) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            item.addView(UiKit.tv(this, key, 12f, ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_white), true).apply {
                gravity = Gravity.CENTER
                background = UiKit.oval(color)
            }, LinearLayout.LayoutParams(px(24), px(24)))
            item.addView(UiKit.tv(this, label, 11f, UiKit.MUTED).apply { setPadding(px(5), 0, 0, 0) })
            row.addView(item, UiKit.params(this, 0, UiKit.WRAP, weight = 1f))
        }
        return row
    }

    private fun renderRoster() {
        if (!::rosterContainer.isInitialized) return
        rosterHeader.text = "Daftar Pelajar (${AttendanceStore.roster(this, attendanceClassCode).size})"
        rosterContainer.removeAllViews()
        val students = AttendanceStore.roster(this, attendanceClassCode)
            .filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
        if (students.isEmpty()) {
            rosterContainer.addView(
                UiKit.infoBox(
                    this,
                    if (searchQuery.isBlank()) "Daftar pelajar belum tersedia untuk kelas ini."
                    else "Nama pelajar tidak ditemukan."
                ),
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 10)
            )
        } else {
            students.forEach { student ->
                rosterContainer.addView(studentRow(student), UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 8))
            }
        }
    }

    private fun studentRow(student: RosterStudent): View {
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
            UiKit.tv(this, student.name, 14f, UiKit.NAVY, true).apply { maxLines = 2 },
            UiKit.params(this, 0, UiKit.WRAP, start = 10, end = 4, weight = 1f)
        )

        val buttons = mutableMapOf<String, TextView>()
        fun refreshStatus() {
            val current = AttendanceStore.manualStatus(this, attendanceClassCode, attendanceMeetingId, student.id)
            buttons.forEach { (status, button) ->
                val selected = status == current
                button.setTextColor(if (selected) ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_white) else UiKit.MUTED)
                button.background = if (selected) UiKit.oval(statusColor(status))
                else UiKit.rounded(this, ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_white), 16, UiKit.BORDER)
            }
        }
        listOf(AttendanceStore.HADIR, AttendanceStore.ALPHA, AttendanceStore.SAKIT, AttendanceStore.IZIN)
            .forEach { status ->
                val button = UiKit.tv(this, status, 12.5f, UiKit.MUTED, true).apply {
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        val current = AttendanceStore.manualStatus(
                            this@PengajarPresensiManualInstitusiActivity,
                            attendanceClassCode,
                            attendanceMeetingId,
                            student.id
                        )
                        AttendanceStore.setManualStatus(
                            this@PengajarPresensiManualInstitusiActivity,
                            attendanceClassCode,
                            attendanceMeetingId,
                            student.id,
                            if (current == status) "" else status
                        )
                        refreshStatus()
                        val penuh = PertemuanPresensi.penuh(
                            this@PengajarPresensiManualInstitusiActivity, kelasId, pertemuanDipilih
                        )
                        lifecycleScope.launch {
                            PengajarRepositoryProvider.provideKelasRepo().updatePertemuan(
                                kelasId, pertemuanDipilih, sudahPresensi = penuh
                            )
                        }
                    }
                }
                buttons[status] = button
                row.addView(button, UiKit.params(this, px(32), px(32), start = 6))
            }
        refreshStatus()
        return row
    }

    private fun statusColor(status: String): Int = when (status) {
        AttendanceStore.HADIR -> ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_primary)
        AttendanceStore.ALPHA -> ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_status_red)
        AttendanceStore.SAKIT -> ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_success)
        else -> ContextCompat.getColor(this@PengajarPresensiManualInstitusiActivity, R.color.inst_purple)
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
}
