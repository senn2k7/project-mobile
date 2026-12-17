package com.example.projectmobile.ui.pengajar.institusi

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.DialogInterface
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

import androidx.core.content.ContextCompat
import com.example.projectmobile.FirebaseAuthManager
import com.example.projectmobile.FirebaseManager
import com.example.projectmobile.ModePembelajaranActivity
import com.example.projectmobile.PilihPeranActivity
import com.example.projectmobile.ProfileStore
import com.example.projectmobile.R
import com.example.projectmobile.TeacherClass
import com.example.projectmobile.TeacherClassStore
import com.example.projectmobile.TeacherClassStore.createInstitusiPending
import com.example.projectmobile.UiKit
import com.example.projectmobile.generatePertemuan
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PengajarBuatKelasActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KODE = "extra_kode"
    }

    private var isSubmitting = false
    private lateinit var etNamaKelas: EditText
    private lateinit var etRuang: EditText
    private lateinit var etProdi: EditText
    private lateinit var etPertemuan: EditText
    private lateinit var etMataKulih: EditText
    private lateinit var ddJenjang: UiKit.DropdownHandle
    private lateinit var tvJadwalKelas: TextView
    private lateinit var tvInfoPertemuan: TextView
    private lateinit var btnSimpan: TextView

    private var jadwalMulai = 0L
    private var jadwalSelesai = 0L
    private var jumlahPertemuan = 0

    private val jenjangOptions = listOf("D1", "D2", "D3", "D4", "S1", "S2", "S3")
    private val fmtRingkasan = SimpleDateFormat("EEE, dd MMM yyyy HH:mm", Locale("id", "ID"))
    private val fmtJam = SimpleDateFormat("HH:mm", Locale("id", "ID"))
    private val fmtTanggal = SimpleDateFormat("dd MMM", Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.inst_bg)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(this@PengajarBuatKelasActivity, R.color.inst_bg))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(12))
        }
        val btnBack = UiKit.circleIcon(
            this,
            R.drawable.ic_back,
            ContextCompat.getColor(this, R.color.inst_navy),
            Color.WHITE,
            40,
            22
        )
        btnBack.setOnClickListener { finish() }
        header.addView(btnBack, LinearLayout.LayoutParams(dp(40), dp(40)))
        header.addView(
            UiKit.tv(this, getString(R.string.inst_pengajar_buat_kelas), 20f, ContextCompat.getColor(this, R.color.inst_navy), bold = true)
                .apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).also {
                        it.marginStart = dp(12)
                    }
                }
        )
        root.addView(header)

        val editKode = intent.getStringExtra(EXTRA_KODE)
        
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), 0, dp(16), dp(16))
        }

form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_nama), required = true))
        etNamaKelas = UiKit.input(this, getString(R.string.inst_pengajar_kelas_nama_hint), "")
        form.addView(etNamaKelas)

        // Tambah input mata kuliah di atas semester
        val labelMataKulih = UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_mata_kulih_label), required = true)
        etMataKulih = UiKit.input(this, getString(R.string.inst_pengajar_kelas_mata_kulih_hint), "")
        form.addView(labelMataKulih)
        form.addView(etMataKulih)

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_jenjang), required = true))
        ddJenjang = UiKit.dropdown(this, getString(R.string.inst_pengajar_kelas_jenjang_hint), "", jenjangOptions)
        form.addView(ddJenjang.view)

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_prodi), required = true))
        etProdi = UiKit.input(this, getString(R.string.inst_pengajar_kelas_prodi_hint), "")
        form.addView(etProdi)

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_ruang), required = true))
        etRuang = UiKit.input(this, getString(R.string.inst_pengajar_kelas_ruang_hint), "")
        form.addView(etRuang)

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_pertemuan), required = true))
        etPertemuan = UiKit.input(this, getString(R.string.inst_pengajar_kelas_pertemuan_hint), "", InputType.TYPE_CLASS_NUMBER)
        form.addView(etPertemuan)
        form.addView(hintText(getString(R.string.inst_pengajar_kelas_pertemuan_info)))

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_jadwal_kelas), required = true))
        tvJadwalKelas = pickerBox(getString(R.string.inst_pengajar_kelas_jadwal_hint)) { pilihJadwalKelas() }
        form.addView(tvJadwalKelas)

        tvInfoPertemuan = hintText("").apply { visibility = View.GONE }
        form.addView(tvInfoPertemuan)

        form.addView(UiKit.fieldLabel(this, getString(R.string.inst_pengajar_kelas_kapasitas_label)))
        val kapasitas = UiKit.readOnlyBox(this, getString(R.string.inst_pengajar_kelas_kapasitas, "30"))
        kapasitas.isClickable = false
        form.addView(kapasitas)
        form.addView(hintText(getString(R.string.inst_pengajar_kelas_kapasitas_hint)))

        val scroll = ScrollView(this).apply { isFillViewport = true }
        scroll.addView(form)
        root.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        btnSimpan = UiKit.primaryButton(this, getString(R.string.inst_pengajar_simpan_kelas), ::submit).apply {
            textSize = 18f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(64)
            ).also { it.setMargins(dp(16), dp(8), dp(16), dp(16)) }
        }
        root.addView(btnSimpan)

        setContentView(root)
        supportActionBar?.hide()

        clearErrorOnType(etNamaKelas)
        clearErrorOnType(etMataKulih)
        clearErrorOnType(etRuang)
        clearErrorOnType(etProdi)
        clearErrorOnType(etPertemuan)

        etPertemuan.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                jumlahPertemuan = s?.toString()?.trim()?.toIntOrNull() ?: 0
                perbaruiInfoPertemuan()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun hintText(value: String): TextView =
        UiKit.tv(this, value, 12f, ContextCompat.getColor(this, R.color.inst_muted)).apply {
            setPadding(0, dp(4), 0, 0)
        }

    private fun pickerBox(hint: String, onClick: () -> Unit): TextView =
        UiKit.tv(this, hint, 15f, Color.parseColor("#9AABC4")).apply {
            background = UiKit.rounded(this@PengajarBuatKelasActivity, Color.WHITE, 12, Color.parseColor("#D8E2F0"))
            setPadding(dp(16), 0, dp(16), 0)
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).also {
                it.topMargin = 0
            }
            setOnClickListener { onClick() }
        }

    private fun pickerBar(label: String, value: String): TextView =
        UiKit.tv(this, "$label: $value", 15f, Color.parseColor("#1B2A44")).apply {
            setPadding(dp(16), 0, dp(16), 0)
            gravity = Gravity.CENTER_VERTICAL
            background = UiKit.rounded(this@PengajarBuatKelasActivity, Color.WHITE, 12, Color.parseColor("#D8E2F0"))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).also { it.topMargin = dp(6) }
            setOnClickListener { }
        }

    private fun pilihJadwalKelas() {
        val awal = if (jadwalMulai > 0) {
            Calendar.getInstance().apply { timeInMillis = jadwalMulai }
        } else {
            Calendar.getInstance().apply {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 9)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        var tanggal = awal.apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        var jamMulai = if (jadwalMulai > 0) awal.get(Calendar.HOUR_OF_DAY) else 9
        var menitMulai = if (jadwalMulai > 0) awal.get(Calendar.MINUTE) else 0
        var jamSelesai = if (jadwalSelesai > 0) jamDari(jadwalSelesai) else 10
        var menitSelesai = if (jadwalSelesai > 0) ((jadwalSelesai / 60000) % 60).toInt() else 0

        fun millisTanggalKeJam(hh: Int, mm: Int): Long {
            val c = Calendar.getInstance()
            val t = Calendar.getInstance().apply { timeInMillis = tanggal }
            c.clear()
            c.set(t.get(Calendar.YEAR), t.get(Calendar.MONTH), t.get(Calendar.DAY_OF_MONTH), hh, mm, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(4))
        }

        val rowTanggal = pickerBar(getString(R.string.inst_pengajar_kelas_jadwal_tanggal), fmtTanggal.format(Date(tanggal)))
        val rowJamMulai = pickerBar(getString(R.string.inst_pengajar_kelas_jadwal_jam_mulai), String.format(Locale("id", "ID"), "%02d:%02d", jamMulai, menitMulai))
        val rowJamSelesai = pickerBar(getString(R.string.inst_pengajar_kelas_jadwal_jam_selesai), String.format(Locale("id", "ID"), "%02d:%02d", jamSelesai, menitSelesai))
        container.addView(rowTanggal)
        container.addView(rowJamMulai)
        container.addView(rowJamSelesai)

        val dialog = AlertDialog.Builder(this)
            .setTitle(getString(R.string.inst_pengajar_kelas_jadwal_kelas))
            .setView(container)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(R.string.batal, null)
            .create()

        dialog.setOnShowListener {
            rowTanggal.setOnClickListener {
                DatePickerDialog(
                    this,
                    { _, y, m, d ->
                        val c = Calendar.getInstance()
                        val t = Calendar.getInstance().apply { timeInMillis = tanggal }
                        c.set(t.get(Calendar.YEAR), t.get(Calendar.MONTH), t.get(Calendar.DAY_OF_MONTH), 0, 0, 0)
                        c.set(y, m, d, 0, 0, 0)
                        c.set(Calendar.MILLISECOND, 0)
                        tanggal = c.timeInMillis
                        rowTanggal.text = fmtTanggal.format(Date(tanggal))
                    },
                    awal.get(Calendar.YEAR),
                    awal.get(Calendar.MONTH),
                    awal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }
            rowJamMulai.setOnClickListener {
                TimePickerDialog(this, { _, hh, mm ->
                    jamMulai = hh
                    menitMulai = mm
                    rowJamMulai.text = String.format(Locale("id", "ID"), "%02d:%02d", hh, mm)
                }, jamMulai, menitMulai, true).show()
            }
            rowJamSelesai.setOnClickListener {
                TimePickerDialog(this, { _, hh, mm ->
                    jamSelesai = hh
                    menitSelesai = mm
                    rowJamSelesai.text = String.format(Locale("id", "ID"), "%02d:%02d", hh, mm)
                }, jamSelesai, menitSelesai, true).show()
            }
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val mulai = millisTanggalKeJam(jamMulai, menitMulai)
                val selesai = millisTanggalKeJam(jamSelesai, menitSelesai)
                if (mulai <= System.currentTimeMillis()) {
                    UiKit.toast(this, getString(R.string.inst_pengajar_jadwal_masa_depan))
                    return@setOnClickListener
                }
                if (selesai <= mulai) {
                    UiKit.toast(this, getString(R.string.inst_pengajar_jadwal_urutan))
                    return@setOnClickListener
                }
                jadwalMulai = mulai
                jadwalSelesai = selesai
                tvJadwalKelas.text = ringkasanJadwal(jadwalMulai, jadwalSelesai)
                tvJadwalKelas.setTextColor(ContextCompat.getColor(this, R.color.inst_navy))
                perbaruiInfoPertemuan()
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun jamDari(millis: Long): Int =
        Calendar.getInstance().apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    private fun ringkasanJadwal(mulai: Long, selesai: Long): String {
        val tanggal = fmtRingkasan.format(Date(mulai)).substringBeforeLast(' ')
        return "$tanggal ${fmtJam.format(Date(mulai))} - ${fmtJam.format(Date(selesai))}"
    }

    private fun ringkasanPertemuan(mulai: Long, selesai: Long): String {
        if (jumlahPertemuan !in 1..100) return getString(R.string.inst_pengajar_info_pertemuan_kosong)
        val daftar = generatePertemuan(mulai, selesai, jumlahPertemuan)
        val tanggal = daftar.take(4).joinToString(", ") { fmtTanggal.format(Date(it.mulai)) }
        val sisanya = if (daftar.size > 4) ", ..." else ""
        return getString(R.string.inst_pengajar_info_pertemuan_terbentuk, daftar.size) + ": " + tanggal + sisanya
    }

    private fun perbaruiInfoPertemuan() {
        if (jadwalMulai <= 0 || jadwalSelesai <= jadwalMulai || jumlahPertemuan !in 1..100) {
            tvInfoPertemuan.visibility = View.GONE
            tvInfoPertemuan.text = ""
            return
        }
        tvInfoPertemuan.visibility = View.VISIBLE
        tvInfoPertemuan.text = ringkasanPertemuan(jadwalMulai, jadwalSelesai)
    }

    private fun clearErrorOnType(et: EditText) {
        et.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                et.error = null
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun submit() {
        if (isSubmitting) return

        val name = etNamaKelas.text.toString().trim()
        val ruang = etRuang.text.toString().trim()
        val prodi = etProdi.text.toString().trim()
        val jenjang = ddJenjang.selected
        val pertemuan = etPertemuan.text.toString().trim().toIntOrNull()

        when {
            name.isEmpty() -> {
                etNamaKelas.error = getString(R.string.inst_pengajar_kelas_nama_wajib)
                etNamaKelas.requestFocus()
                return
            }
            jenjang.isEmpty() -> {
                UiKit.toast(this, getString(R.string.inst_pengajar_kelas_jenjang_wajib))
                return
            }
            prodi.isEmpty() -> {
                etProdi.error = getString(R.string.inst_pengajar_kelas_prodi_wajib)
                etProdi.requestFocus()
                return
            }
            ruang.isEmpty() -> {
                etRuang.error = getString(R.string.inst_pengajar_kelas_ruang_wajib)
                etRuang.requestFocus()
                return
            }
            pertemuan == null || pertemuan !in 1..100 -> {
                etPertemuan.error = getString(R.string.inst_pengajar_kelas_pertemuan_wajib)
                etPertemuan.requestFocus()
                return
            }
            jadwalMulai <= System.currentTimeMillis() -> {
                UiKit.toast(this, getString(R.string.inst_pengajar_jadwal_masa_depan))
                return
            }
            jadwalSelesai <= jadwalMulai -> {
                UiKit.toast(this, getString(R.string.inst_pengajar_jadwal_urutan))
                return
            }
        }

        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            UiKit.toast(this, getString(R.string.inst_pengajar_login_ulang))
            return
        }

        val pending = TeacherClassStore.createInstitusiPending(
            this,
            name,
            "",
            jenjang,
            ruang,
            prodi,
            pertemuan!!,
            jadwalMulai,
            jadwalSelesai,
            uid,
            etMataKulih.text.toString().trim()
        )

        isSubmitting = true
        btnSimpan.isEnabled = false

        val cachedName = ProfileStore.get(
            this,
            PilihPeranActivity.ROLE_PENGAJAR,
            ModePembelajaranActivity.MODE_INSTITUSI,
            ProfileStore.NAMA
        )

        // Profil cache bisa kosong (mis. pengguna belum pernah membuka Profil di mode institusi).
        // Muat ulang dari Firestore; fallback ke displayName dari akun login.
        if (cachedName.isNotBlank()) {
            saveKelas(pending, cachedName)
            return
        }

        ProfileStore.refresh(this, PilihPeranActivity.ROLE_PENGAJAR, ModePembelajaranActivity.MODE_INSTITUSI) { ok ->
            if (isFinishing || isDestroyed) return@refresh

            val refreshed = ProfileStore.get(
                this,
                PilihPeranActivity.ROLE_PENGAJAR,
                ModePembelajaranActivity.MODE_INSTITUSI,
                ProfileStore.NAMA
            )
            val teacherName = refreshed.ifBlank {
                FirebaseAuthManager.currentUser?.displayName.orEmpty()
            }

            if (teacherName.isBlank()) {
                isSubmitting = false
                btnSimpan.isEnabled = true
                UiKit.toast(this, getString(R.string.inst_pengajar_kelas_nama_wajib))
                return@refresh
            }
            if (!ok) {
                UiKit.toast(this, "Gagal memuat profil, nama dari akun login dipakai.")
            }
            saveKelas(pending, teacherName)
        }
    }

    private fun saveKelas(pending: TeacherClass, teacherName: String) {
        isSubmitting = true
        btnSimpan.isEnabled = false

        FirebaseManager.saveTeacherClass(
            pending,
            teacherName = teacherName,
            onSuccess = {
                if (isFinishing || isDestroyed) return@saveTeacherClass

                TeacherClassStore.cacheCreated(this, pending)
                UiKit.toast(this, getString(R.string.inst_pengajar_kelas_dibuat))
                startActivity(
                    Intent(this, PengajarKelasDibuatActivity::class.java).apply {
                        putExtra(PengajarKelasDibuatActivity.EXTRA_KODE, pending.code)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_NAMA, pending.name)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_JENJANG, pending.jenjang)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_RUANG, pending.ruang)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_PRODI, pending.prodi)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_JUMLAH, pending.jumlahPertemuan)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_JADWAL_MULAI, pending.jadwalMulai)
                        putExtra(PengajarKelasDibuatActivity.EXTRA_JADWAL_SELESAI, pending.jadwalSelesai)
                        putExtra(
                            PengajarKelasDibuatActivity.EXTRA_PERTEMUAN_MULAI,
                            pending.pertemuanJadwal.map { it.mulai }.toLongArray()
                        )
                        putExtra(
                            PengajarKelasDibuatActivity.EXTRA_PERTEMUAN_SELESAI,
                            pending.pertemuanJadwal.map { it.selesai }.toLongArray()
                        )
                    }
                )
                finish()
            },
            onFailure = { message ->
                if (isFinishing || isDestroyed) return@saveTeacherClass
                isSubmitting = false
                btnSimpan.isEnabled = true
                UiKit.toast(this, message)
            }
        )
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}