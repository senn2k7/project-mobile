package com.example.projectmobile.ui.pengajar.institusi

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.app.Activity
import android.util.Log
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.View
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import com.example.projectmobile.FirebaseAuthManager
import com.example.projectmobile.FirebaseManager
import com.example.projectmobile.UiKit
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ModePembelajaranActivity
import com.example.projectmobile.PertemuanJadwal
import com.example.projectmobile.PilihPeranActivity
import com.example.projectmobile.ProfileStore
import com.example.projectmobile.R
import com.example.projectmobile.TeacherClass
import com.example.projectmobile.TeacherClassStore
import com.example.projectmobile.generatePertemuan
import com.example.projectmobile.susunPertemuanTampil
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PengajarDetailKelasActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_kelas_id"
    }

    private val viewModel: DetailKelasViewModel by viewModels {
        val kelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: "1"
        DetailKelasViewModelFactory(kelasId)
    }

    private lateinit var tabMateri: TextView
    private lateinit var tabTugas: TextView
    private lateinit var tabLihatHasilKuis: TextView
    private lateinit var tabBuatKuis: TextView
    private lateinit var tabDiskusi: TextView

    private lateinit var tvNamaKuliah: TextView
    private lateinit var tvInstitusiKelas: TextView
    private lateinit var tvKodeKelas: TextView
    private lateinit var tvNamaPengajar: TextView
    private lateinit var tvDeskripsi: TextView

    private lateinit var tvSectionTitle: TextView
    private lateinit var rvDetailKelas: RecyclerView
    private lateinit var tvEmptyDetail: TextView
    private lateinit var btnBottomAction: TextView

    private lateinit var tugasAdapter: PengajarTugasAdapter
    private lateinit var pertemuanAdapter: PengajarPertemuanAdapter

    private var currentKelasId: String = "1"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this@PengajarDetailKelasActivity, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this@PengajarDetailKelasActivity, R.color.inst_bg)

        currentKelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: "1"

        setContentView(R.layout.activity_pengajar_detail_kelas)

        bindViews()
        setupListeners()
        setupRecyclerView()

        lifecycleScope.launch {
            PertemuanPresensi.seedRosterIfEmpty(this@PengajarDetailKelasActivity, currentKelasId)
            lastKelas?.let { if (viewModel.selectedTab.value == 0) renderPertemuan(it) }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.kelasState.collectLatest { state ->
                        if (state is PengajarUiState.Success<*>) {
                            val kelas = state.data as Kelas
                            lastKelas = kelas
                            tvNamaKuliah.text = kelas.namaMataKuliah
                            tvInstitusiKelas.text = if (kelas.prodi.isBlank()) {
                                "${kelas.jenisInstitusi} • ${kelas.namaKelas}"
                            } else {
                                "${kelas.jenisInstitusi} • ${kelas.namaKelas} • ${kelas.prodi}"
                            }
                            tvKodeKelas.text = "Kode Kelas: ${kelas.kodeKelas}"
                            tvDeskripsi.text = detailKelasText(kelas)

                            val namaPengajar = kelas.dosenPengampu.ifBlank {
                                ProfileStore.get(
                                    this@PengajarDetailKelasActivity,
                                    PilihPeranActivity.ROLE_PENGAJAR,
                                    ModePembelajaranActivity.MODE_INSTITUSI,
                                    ProfileStore.NAMA
                                )
                            }
                            tvNamaPengajar.text = if (namaPengajar.isNotBlank()) namaPengajar else "Pengajar"

                            if (viewModel.selectedTab.value == 0) {
                                renderPertemuan(kelas)
                            }
                        }
                    }
                }

                launch {
                    viewModel.selectedTab.collectLatest { tab ->
                        updateTabSelection(tab)
                        when (tab) {
                            0 -> (viewModel.kelasState.value as? PengajarUiState.Success<*>)?.let {
                                renderPertemuan(it.data as Kelas)
                            }
                            1 -> renderTugas(viewModel.tugasState.value)
                        }
                    }
                }

                launch {
                    viewModel.tugasState.collectLatest { state ->
                        if (viewModel.selectedTab.value == 1) {
                            renderTugas(state)
                        }
                    }
                }
            }
        }
    }

    private fun bindViews() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnMenu).setOnClickListener {
            Toast.makeText(this, "Menu Kelas", Toast.LENGTH_SHORT).show()
        }

        tvNamaKuliah = findViewById(R.id.tvNamaKuliah)
        tvInstitusiKelas = findViewById(R.id.tvInstitusiKelas)
        tvKodeKelas = findViewById(R.id.tvKodeKelas)
        tvNamaPengajar = findViewById(R.id.tvNamaPengajar)
        tvDeskripsi = findViewById(R.id.tvDeskripsi)

        tabMateri = findViewById(R.id.tabMateri)
        tabTugas = findViewById(R.id.tabTugas)
        tabLihatHasilKuis = findViewById(R.id.tabLihatHasilKuis)
        tabBuatKuis = findViewById(R.id.tabBuatKuis)
        tabDiskusi = findViewById(R.id.tabDiskusi)

        tvSectionTitle = findViewById(R.id.tvSectionTitle)
        rvDetailKelas = findViewById(R.id.rvDetailKelas)
        tvEmptyDetail = findViewById(R.id.tvEmptyDetail)
        btnBottomAction = findViewById(R.id.btnBottomAction)
    }

    // Fungsi menampilkan dialog edit kelas ke cloud Firestore
    private fun showEditKelasDialog() {
        val kelas = (viewModel.kelasState.value as? PengajarUiState.Success<*>)?.data as? Kelas
        if (kelas == null) {
            Toast.makeText(this, "Data kelas tidak ditemukan", Toast.LENGTH_SHORT).show()
            return
        }

        // Pastikan user login untuk update cloud
        val uid = FirebaseAuthManager.currentUser?.uid
        if (uid.isNullOrBlank()) {
            Toast.makeText(this, "Silakan login kembali", Toast.LENGTH_SHORT).show()
            return
        }

        // Dialog dengan field yang bisa diedit
        val etNama = EditText(this).apply {
            setText(kelas.namaKelas)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        val etRuang = EditText(this).apply {
            setText(kelas.ruang)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        val etJenjang = EditText(this).apply {
            setText(kelas.jenjang)
            inputType = InputType.TYPE_TEXT_VARIATION_NORMAL
            setSingleLine(true)
        }
        val etProdi = EditText(this).apply {
            setText(kelas.prodi)
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
        }
        val etJumlah = EditText(this).apply {
            setText(kelas.jumlahPertemuan.toString())
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
            addView(UiKit.fieldLabel(this@PengajarDetailKelasActivity, "Semester", required = false))
            addView(etNama)
            addView(UiKit.fieldLabel(this@PengajarDetailKelasActivity, "Ruang", required = false))
            addView(etRuang)
            addView(UiKit.fieldLabel(this@PengajarDetailKelasActivity, "Jenjang", required = false))
            addView(etJenjang)
            addView(UiKit.fieldLabel(this@PengajarDetailKelasActivity, "Prodi atau Fakultas", required = false))
            addView(etProdi)
            addView(UiKit.fieldLabel(this@PengajarDetailKelasActivity, "Jumlah Pertemuan", required = false))
            addView(etJumlah)
        }

        AlertDialog.Builder(this)
            .setTitle("Edit Kelas")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                val newNama = etNama.text.toString().trim()
                val newRuang = etRuang.text.toString().trim()
                val newJenjang = etJenjang.text.toString().trim()
                val newProdi = etProdi.text.toString().trim()
                val newJumlahStr = etJumlah.text.toString().trim().toIntOrNull()

                if (newNama.isEmpty() || newRuang.isEmpty() || newJenjang.isEmpty() || newJumlahStr !in 1..100) {
                    Toast.makeText(this, "Data tidak lengkap atau jumlah 1-100", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // Bangun TeacherClass untuk update (semua field val, pakai copy)
                val jumlahFinal = newJumlahStr!!
                val jadwalBaru = if (jumlahFinal == kelas.pertemuanJadwal.size) {
                    kelas.pertemuanJadwal
                } else if (kelas.jadwalMulai > 0 && kelas.jadwalSelesai > kelas.jadwalMulai) {
                    generatePertemuan(kelas.jadwalMulai, kelas.jadwalSelesai, jumlahFinal)
                } else emptyList()

                val updated = TeacherClass(
                    code = kelas.kodeKelas,
                    name = newNama,
                    description = kelas.deskripsi,
                    topic = kelas.jenjang,
                    mataKulih = kelas.namaMataKuliah,
                    category = kelas.jenisInstitusi,
                    level = kelas.semester,
                    capacity = 30,
                    createdAt = System.currentTimeMillis(),
                    ownerUid = uid,
                    jenjang = newJenjang,
                    ruang = newRuang,
                    prodi = newProdi,
                    mode = "INSTITUSI",
                    jumlahPertemuan = jumlahFinal,
                    pertemuan = (1..jumlahFinal).map { "P$it" },
                    jadwalMulai = kelas.jadwalMulai,
                    jadwalSelesai = kelas.jadwalSelesai,
                    pertemuanJadwal = jadwalBaru
                )

                FirebaseManager.updateTeacherClass(
                    updated,
                    onSuccess = {
                        Toast.makeText(this, "Kelas berhasil diupdate", Toast.LENGTH_SHORT).show()
                        viewModel.loadData()
                    },
                    onFailure = { message ->
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    }
                )
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun setupRecyclerView() {
        rvDetailKelas.layoutManager = LinearLayoutManager(this)
        pertemuanAdapter = PengajarPertemuanAdapter(
            onItemClick = { pertemuan ->
                startActivity(Intent(this, PengajarDetailPertemuanActivity::class.java).apply {
                    putExtra(PengajarDetailPertemuanActivity.EXTRA_KELAS_ID, currentKelasId)
                    putExtra(PengajarDetailPertemuanActivity.EXTRA_PERTEMUAN, pertemuan.ke)
                })
            }
        )
        tugasAdapter = PengajarTugasAdapter(
            onItemClick = { tugas ->
                val intent = Intent(this, PengajarDetailTugasActivity::class.java).apply {
                    putExtra(PengajarDetailTugasActivity.EXTRA_TUGAS_ID, tugas.id)
                }
                startActivity(intent)
            },
            onMenuClick = { _, _ ->
                Toast.makeText(this, "Menu Tugas", Toast.LENGTH_SHORT).show()
            }
        )
    }

    private fun setupListeners() {
        tabMateri.setOnClickListener { viewModel.setSelectedTab(0) }
        tabTugas.setOnClickListener { viewModel.setSelectedTab(1) }
        tabLihatHasilKuis.setOnClickListener {
            val intent = Intent(this, PengajarNilaiHasilKuisActivity::class.java).apply {
                putExtra(PengajarNilaiHasilKuisActivity.EXTRA_KELAS_ID, currentKelasId)
            }
            startActivity(intent)
        }
        tabBuatKuis.setOnClickListener {
            val intent = Intent(this, PengajarBuatKuisActivity::class.java).apply {
                putExtra(PengajarBuatKuisActivity.EXTRA_KELAS_ID, currentKelasId)
            }
            startActivity(intent)
        }
        tabDiskusi.setOnClickListener {
            startActivity(Intent(this, PengajarDiskusiActivity::class.java).apply {
                putExtra(PengajarDiskusiActivity.EXTRA_KELAS_ID, currentKelasId)
                putExtra(PengajarDiskusiActivity.EXTRA_NAMA_KELAS, tvNamaKuliah.text.toString())
                putExtra(PengajarDiskusiActivity.EXTRA_NAMA_PENGAJAR, tvNamaPengajar.text.toString())
                putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PENGAJAR)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
            })
        }

        findViewById<View>(R.id.btnMenu).setOnClickListener { anchor ->
                val popup = PopupMenu(this, anchor)
                popup.menu.add("Edit Kelas")
                popup.setOnMenuItemClickListener { item ->
                    when (item.title.toString()) {
                        "Edit Kelas" -> { showEditKelasDialog(); true }
                        else -> true
                    }
                }
                popup.show()
            }

        findViewById<TextView>(R.id.btnPresensiManual).setOnClickListener {
            startActivity(Intent(this, PengajarPresensiManualInstitusiActivity::class.java).apply {
                putExtra(PengajarPresensiManualInstitusiActivity.EXTRA_KELAS_ID, currentKelasId)
                putExtra(PengajarPresensiManualInstitusiActivity.EXTRA_NAMA_KELAS, tvNamaKuliah.text.toString())
            })
        }

        btnBottomAction.setOnClickListener {
            when (viewModel.selectedTab.value) {
                0 -> showTambahPertemuanDialog()
                1 -> {
                    val intent = Intent(this, PengajarTambahKontenActivity::class.java).apply {
                        putExtra(PengajarTambahKontenActivity.EXTRA_TAB_INDEX, 1)
                        putExtra(PengajarTambahKontenActivity.EXTRA_KELAS_ID, currentKelasId)
                    }
                    startActivity(intent)
                }
            }
        }
    }

    private fun updateTabSelection(tab: Int) {
        val activeBg = AppCompatResources.getDrawable(this, R.drawable.bg_tab_selected)
        val inactiveBg = AppCompatResources.getDrawable(this, R.drawable.bg_tab_unselected)
        val activeColor = ContextCompat.getColor(this@PengajarDetailKelasActivity, R.color.inst_white)
        val inactiveColor = ContextCompat.getColor(this@PengajarDetailKelasActivity, R.color.inst_muted)

        val tabs = listOf(tabMateri, tabTugas, tabLihatHasilKuis, tabBuatKuis, tabDiskusi)
        tabs.forEachIndexed { idx, tv ->
            if (idx == tab) {
                tv.background = activeBg
                tv.setTextColor(activeColor)
                tv.setTypeface(null, Typeface.BOLD)
            } else {
                tv.background = inactiveBg
                tv.setTextColor(inactiveColor)
                tv.setTypeface(null, Typeface.NORMAL)
            }
        }

        if (tab == 0) {
            tvSectionTitle.text = ""
            btnBottomAction.text = "+ Tambah Pertemuan"
            btnBottomAction.visibility = View.VISIBLE
        } else if (tab == 1) {
            tvSectionTitle.text = "Daftar Tugas"
            btnBottomAction.text = "+ Buat Tugas"
            btnBottomAction.visibility = View.VISIBLE
        } else {
            tvSectionTitle.text = ""
            btnBottomAction.visibility = View.GONE
        }
    }

    private fun renderPertemuan(kelas: Kelas) {
        val list = daftarPertemuan(kelas)
        if (list.isEmpty()) {
            rvDetailKelas.visibility = View.GONE
            tvEmptyDetail.visibility = View.VISIBLE
            tvEmptyDetail.text = "Belum ada pertemuan"
        } else {
            rvDetailKelas.adapter = pertemuanAdapter
            pertemuanAdapter.submitList(list)
            rvDetailKelas.visibility = View.VISIBLE
            tvEmptyDetail.visibility = View.GONE
        }
    }

    /**
     * Jumlah/list pertemuan selalu mengikuti input pengajar (jumlahPertemuan dari cloud),
     * bukan jumlah entry yang tersimpan di pertemuanJadwal. Jika entry cloud sudah sesuai
     * jumlahPertemuan pakai jadwalnya; jika tidak (lebih sedikit/lebih banyak/stale) regenerate
     * dari jadwal kelas atau pad agar semua jumlahPertemuan tampil.
     */
    private fun daftarPertemuan(kelas: Kelas): List<PertemuanJadwal> {
        Log.d("DEBUG_PERTEMUAN", "Kelas: ${kelas.kodeKelas}, JumlahInput: ${kelas.jumlahPertemuan}, CloudJadwal: ${kelas.pertemuanJadwal.size}")
        val lokal = TeacherClassStore.byCode(this, kelas.kodeKelas.ifBlank { kelas.id })
            ?.pertemuanJadwal.orEmpty()
        val hasil = susunPertemuanTampil(
            jumlah = kelas.jumlahPertemuan,
            cloud = kelas.pertemuanJadwal,
            lokal = lokal,
            jadwalMulai = kelas.jadwalMulai,
            jadwalSelesai = kelas.jadwalSelesai
        )
        val cloudByKe = kelas.pertemuanJadwal.associateBy { it.ke }
        val lokalByKe = lokal.associateBy { it.ke }
        val merged = hasil.map { p ->
            val c = cloudByKe[p.ke]
            val l = lokalByKe[p.ke]
            p.copy(
                topik = c?.topik?.ifBlank { l?.topik.orEmpty() } ?: l?.topik.orEmpty(),
                lampiranNama = c?.lampiranNama?.ifBlank { l?.lampiranNama.orEmpty() } ?: l?.lampiranNama.orEmpty(),
                lampiranUrl = c?.lampiranUrl?.ifBlank { l?.lampiranUrl.orEmpty() } ?: l?.lampiranUrl.orEmpty(),
                sudahPresensi = c?.sudahPresensi == true || l?.sudahPresensi == true ||
                    PertemuanPresensi.penuh(this, kelas.id, p.ke)
            )
        }
        Log.d("DEBUG_PERTEMUAN", "Hasil Susun: ${merged.size}")
        return merged
    }

    private var lastKelas: Kelas? = null

    override fun onResume() {
        super.onResume()
        if (::pertemuanAdapter.isInitialized && viewModel.selectedTab.value == 0) {
            lastKelas?.let { renderPertemuan(it) }
        }
    }

    private fun showTambahPertemuanDialog() {
        val kalender = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        var mulai = kalender.timeInMillis
        var selesai = mulai + 60 * 60 * 1000L

        val fmt = SimpleDateFormat("EEE, d MMM yyyy HH:mm", Locale("id", "ID"))
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 8)
        }
        val tvMulai = TextView(this)
        val tvSelesai = TextView(this)

        fun refresh() {
            tvMulai.text = "Mulai: ${fmt.format(Date(mulai))}"
            tvSelesai.text = "Selesai: ${fmt.format(Date(selesai))}"
        }

        fun pick(target: Long, apply: (Long) -> Unit) {
            val cal = Calendar.getInstance().apply { timeInMillis = target }
            DatePickerDialog(
                this,
                { _, tahun, bulan, hari ->
                    val hasil = Calendar.getInstance().apply {
                        timeInMillis = target
                        set(Calendar.YEAR, tahun)
                        set(Calendar.MONTH, bulan)
                        set(Calendar.DAY_OF_MONTH, hari)
                    }
                    TimePickerDialog(
                        this,
                        { _, jam, menit ->
                            hasil.set(Calendar.HOUR_OF_DAY, jam)
                            hasil.set(Calendar.MINUTE, menit)
                            hasil.set(Calendar.SECOND, 0)
                            apply(hasil.timeInMillis)
                            refresh()
                        },
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE),
                        true
                    ).show()
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        tvMulai.setOnClickListener {
            pick(mulai) {
                mulai = it
                if (selesai <= mulai) selesai = mulai + 60 * 60 * 1000L
            }
        }
        tvSelesai.setOnClickListener { pick(selesai) { selesai = it } }

        container.addView(tvMulai)
        container.addView(tvSelesai)
        refresh()

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Tambah Pertemuan")
            .setView(container)
            .setPositiveButton("Simpan") { _, _ ->
                if (selesai <= mulai) {
                    Toast.makeText(this, "Selesai harus setelah mulai", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                viewModel.tambahPertemuan(mulai, selesai) { hasil ->
                    Toast.makeText(
                        this,
                        hasil.fold(
                                    { "Pertemuan ke-$it ditambahkan" },
                                    { "Gagal: ${it.message}" }
),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    /** Rincian kelas institusi yang diisi lewat form "Buat Kelas". */
    private fun detailKelasText(kelas: Kelas): String {
        val jadwal = if (kelas.jadwalMulai > 0L) {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = kelas.jadwalMulai }
            val hari = arrayOf("Ahad", "Sen", "Sel", "Rab", "Kamis", "Jumat", "Sabtu")[cal.get(java.util.Calendar.DAY_OF_WEEK) - 1]
            val mulai = android.text.format.DateFormat.format("HH:mm", kelas.jadwalMulai).toString()
            val selesai = android.text.format.DateFormat.format("HH:mm", kelas.jadwalSelesai).toString()
            "$hari $mulai - $selesai"
        } else ""
        val baris = listOf(
            "Kelas" to kelas.namaKelas,
            "Jenjang" to kelas.jenjang,
            "Prodi/Fakultas" to kelas.prodi,
            "Ruang" to kelas.ruang,
            "Jumlah Pertemuan" to if (kelas.jumlahPertemuan > 0) "${kelas.jumlahPertemuan} pertemuan" else "",
            "Jadwal" to jadwal
        ).filter { it.second.isNotBlank() }
        return if (baris.isEmpty()) "Belum ada detail kelas"
        else baris.joinToString("\n") { "${it.first}: ${it.second}" }
    }

    private fun renderTugas(state: PengajarUiState<List<Tugas>>) {
        if (state is PengajarUiState.Success<*>) {
            @Suppress("UNCHECKED_CAST")
            val list = state.data as List<Tugas>
            if (list.isEmpty()) {
                rvDetailKelas.visibility = View.GONE
                tvEmptyDetail.visibility = View.VISIBLE
                tvEmptyDetail.text = "Belum ada tugas"
            } else {
                rvDetailKelas.adapter = tugasAdapter
                tugasAdapter.submitList(list)
                rvDetailKelas.visibility = View.VISIBLE
                tvEmptyDetail.visibility = View.GONE
            }
        } else {
            rvDetailKelas.visibility = View.GONE
            tvEmptyDetail.visibility = View.VISIBLE
            tvEmptyDetail.text = "Belum ada tugas"
        }
    }
}
