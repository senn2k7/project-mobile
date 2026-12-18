package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.PertemuanJadwal
import com.example.projectmobile.ui.pengajar.institusi.DetailKelasViewModel
import com.example.projectmobile.ui.pengajar.institusi.DetailKelasViewModelFactory
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.Kelas
import com.example.projectmobile.ui.pengajar.institusi.Materi
import com.example.projectmobile.ui.pengajar.institusi.NameUtils
import com.example.projectmobile.ui.pengajar.institusi.PengajarPertemuanAdapter
import com.example.projectmobile.ui.pengajar.institusi.PengajarUiState
import com.example.projectmobile.ui.pengajar.institusi.PertemuanPresensi
import com.example.projectmobile.TeacherClassStore
import com.example.projectmobile.susunPertemuanTampil

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DetailKelasPelajarInstitusiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_kelas_id"
    }

    private val viewModel: DetailKelasViewModel by viewModels {
        val kelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: ""
        DetailKelasViewModelFactory(kelasId)
    }

    private lateinit var tvJudulMateri: TextView
    private lateinit var tvChipPertemuan: TextView
    private lateinit var tvDosenAvatar: TextView
    private lateinit var tvDosenNama: TextView
    private lateinit var tvTanggal: TextView
    private lateinit var tabMateri: TextView
    private lateinit var tabTugas: TextView
    private lateinit var tabKuis: TextView
    private lateinit var tabDiskusi: TextView
    private lateinit var rvPertemuan: RecyclerView
    private lateinit var tvEmptyPertemuan: TextView

    private lateinit var pertemuanAdapter: PengajarPertemuanAdapter
    private var currentKelasId: String = ""
    private var currentKelas: Kelas? = null
    private var currentClassName: String = "Pengenalan Android Studio"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245, 250, 255)
        window.navigationBarColor = Color.rgb(245, 250, 255)

        currentKelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: ""
        if (currentKelasId.isBlank()) {
            Toast.makeText(this, "Kelas tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContentView(R.layout.activity_detail_kelas_pelajar_institusi)

        bindViews()
        setupRecyclerView()
        setupListeners()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.kelasState.collectLatest { state ->
                        if (state is PengajarUiState.Success<*>) {
                            val kelas = state.data as Kelas
                            currentKelas = kelas
                            currentClassName = kelas.namaMataKuliah
                            tvJudulMateri.text = kelas.namaMataKuliah
                            tvChipPertemuan.text = "Pertemuan ${kelas.pertemuanJadwal.size.takeIf { it > 0 } ?: kelas.jumlahPertemuan}"
                            tvDosenNama.text = kelas.dosenPengampu
                            tvDosenAvatar.text = NameUtils.getInisial(kelas.dosenPengampu)
                            tvDosenAvatar.background = UiKit.rounded(this@DetailKelasPelajarInstitusiActivity, NameUtils.getWarnaAvatar(this@DetailKelasPelajarInstitusiActivity, kelas.dosenPengampu), 20)
                            tvTanggal.text = FormatTanggal.formatTanpaTahun(kelas.tanggalPertemuan)
                            renderPertemuan(kelas)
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

        tvJudulMateri = findViewById(R.id.tvJudulMateri)
        tvChipPertemuan = findViewById(R.id.tvChipPertemuan)
        tvDosenAvatar = findViewById(R.id.tvDosenAvatar)
        tvDosenNama = findViewById(R.id.tvDosenNama)
        tvTanggal = findViewById(R.id.tvTanggal)

        tabMateri = findViewById(R.id.tabMateri)
        tabTugas = findViewById(R.id.tabTugas)
        tabKuis = findViewById(R.id.tabKuis)
        tabDiskusi = findViewById(R.id.tabDiskusi)

        rvPertemuan = findViewById(R.id.rvPertemuan)
        tvEmptyPertemuan = findViewById(R.id.tvEmptyPertemuan)
    }

    private fun renderPertemuan(kelas: Kelas) {
        val lokal = TeacherClassStore.byCode(this, kelas.kodeKelas.ifBlank { kelas.id })
            ?.pertemuanJadwal.orEmpty()
        val list = susunPertemuanTampil(
            jumlah = kelas.jumlahPertemuan,
            cloud = kelas.pertemuanJadwal,
            lokal = lokal,
            jadwalMulai = kelas.jadwalMulai,
            jadwalSelesai = kelas.jadwalSelesai
        )
        val cloudByKe = kelas.pertemuanJadwal.associateBy { it.ke }
        val lokalByKe = lokal.associateBy { it.ke }
        val merged = list.map { p ->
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
        if (merged.isEmpty()) {
            rvPertemuan.visibility = View.GONE
            tvEmptyPertemuan.visibility = View.VISIBLE
        } else {
            rvPertemuan.visibility = View.VISIBLE
            tvEmptyPertemuan.visibility = View.GONE
            tvChipPertemuan.text = "Pertemuan ${merged.size}"
            pertemuanAdapter.submitList(merged)
        }
    }

    private fun setupRecyclerView() {
        rvPertemuan.layoutManager = LinearLayoutManager(this)
        pertemuanAdapter = PengajarPertemuanAdapter(
            { p -> 
                val kelas = currentKelas
                val intent = Intent(this, DetailMateriActivity::class.java).apply {
                    putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PELAJAR)
                    putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
                    putExtra(DetailMateriActivity.EXTRA_KELAS_ID, kelas?.id ?: currentKelasId)
                    putExtra(DetailMateriActivity.EXTRA_CODE, kelas?.kodeKelas?.ifBlank { currentKelasId } ?: currentKelasId)
                    putExtra(DetailMateriActivity.EXTRA_NUMBER, p.ke)
                    putExtra(DetailMateriActivity.EXTRA_TITLE, p.topik.ifBlank { "Pertemuan ${p.ke}" })
                    putExtra(DetailMateriActivity.EXTRA_DATE, if (p.mulai > 0L) TeacherClassStore.formatDate(p.mulai) else "")
                    putExtra(DetailMateriActivity.EXTRA_CLASS_NAME, kelas?.namaMataKuliah.orEmpty())
                    putExtra(DetailMateriActivity.EXTRA_TEACHER, kelas?.dosenPengampu.orEmpty())
                    putExtra(DetailMateriActivity.EXTRA_FILE_NAME, p.lampiranNama)
                }
                startActivity(intent)
            },
            R.layout.item_pertemuan_pelajar_institusi
        )
        rvPertemuan.adapter = pertemuanAdapter
    }

    private fun setupListeners() {
        tabTugas.setOnClickListener {
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val intent = UiKit.withProfile(Intent(this, TugasPelajarInstitusiActivity::class.java), role, mode)
            startActivity(intent)
        }

        tabKuis.setOnClickListener {
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val intent = UiKit.withProfile(Intent(this, DetailKuisPelajarInstitusiActivity::class.java), role, mode).apply {
                putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_KELAS_ID, currentKelasId)
                putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_QUIZ_TITLE, "Kuis $currentClassName")
                putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_MEETING, "Pertemuan 1")
            }
            startActivity(intent)
        }

        tabDiskusi.setOnClickListener {
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val intent = UiKit.withProfile(Intent(this, DiskusiPelajarInstitusiActivity::class.java), role, mode).apply {
                putExtra(DiskusiPelajarInstitusiActivity.EXTRA_KELAS_ID, currentKelasId)
            }
            startActivity(intent)
        }
    }
}
