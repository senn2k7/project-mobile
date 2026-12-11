package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.DetailKelasPelajarInstitusiActivity
import com.example.projectmobile.DetailKuisPelajarInstitusiActivity
import com.example.projectmobile.DetailTugasPelajarInstitusiActivity
import com.example.projectmobile.HasilKuisPelajarActivity
import com.example.projectmobile.ModePembelajaranActivity
import com.example.projectmobile.PilihPeranActivity
import com.example.projectmobile.UiKit
import com.example.projectmobile.ui.pengajar.institusi.AktivitasPelajarViewModel
import com.example.projectmobile.ui.pengajar.institusi.AktivitasPelajarViewModelFactory
import com.example.projectmobile.ui.pengajar.institusi.AktivitasUiModel
import com.example.projectmobile.ui.pengajar.institusi.FilterAktivitas
import com.example.projectmobile.ui.pengajar.institusi.JenisAktivitas
import com.example.projectmobile.ui.pengajar.institusi.PengajarUiState
import com.example.projectmobile.ui.pengajar.institusi.StatusAktivitas
import com.example.projectmobile.ui.pengajar.institusi.TipeGrup
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AktivitasPelajarInstitusiActivity : AppCompatActivity() {

    private val viewModel: AktivitasPelajarViewModel by viewModels { AktivitasPelajarViewModelFactory() }

    private lateinit var tvStatBelum: TextView
    private lateinit var tvStatMenunggu: TextView
    private lateinit var tvStatSelesai: TextView

    private lateinit var chipSemua: TextView
    private lateinit var chipTugas: TextView
    private lateinit var chipKuis: TextView
    private lateinit var chipMateri: TextView
    private lateinit var chipNilai: TextView

    private lateinit var rvAktivitas: RecyclerView
    private lateinit var layoutLoading: View
    private lateinit var tvEmpty: TextView
    private lateinit var tvError: TextView
    private lateinit var bottomNavContainer: FrameLayout

    private lateinit var adapter: PelajarAktivitasAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        setContentView(R.layout.activity_aktivitas_pelajar_institusi)

        bindViews()
        setupRecyclerView()
        setupBottomNav()
        setupListeners()
        observeState()
    }

    private fun bindViews() {
        tvStatBelum = findViewById(R.id.tvStatBelum)
        tvStatMenunggu = findViewById(R.id.tvStatMenunggu)
        tvStatSelesai = findViewById(R.id.tvStatSelesai)

        chipSemua = findViewById(R.id.chipSemua)
        chipTugas = findViewById(R.id.chipTugas)
        chipKuis = findViewById(R.id.chipKuis)
        chipMateri = findViewById(R.id.chipMateri)
        chipNilai = findViewById(R.id.chipNilai)

        rvAktivitas = findViewById(R.id.rvAktivitas)
        layoutLoading = findViewById(R.id.layoutLoading)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvError = findViewById(R.id.tvError)
        bottomNavContainer = findViewById(R.id.bottomNavContainer)
    }

    private fun setupRecyclerView() {
        rvAktivitas.layoutManager = LinearLayoutManager(this)
        adapter = PelajarAktivitasAdapter { item ->
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            when (item.jenisTampil) {
                JenisAktivitas.TUGAS -> {
                    val intent = Intent(this, DetailTugasPelajarInstitusiActivity::class.java).apply {
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_TUGAS_ID, item.sumberId)
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_TASK_TITLE, item.judul)
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_COURSE_NAME, item.mataKuliah)
                        putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                        putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                    }
                    startActivity(intent)
                }
                JenisAktivitas.KUIS -> {
                    val isSelesai = item.statusItem == StatusAktivitas.SELESAI || item.statusItem == StatusAktivitas.SUDAH_DIPELAJARI
                    if (isSelesai) {
                        val intent = Intent(this, HasilKuisPelajarActivity::class.java).apply {
                            putExtra(HasilKuisPelajarActivity.EXTRA_QUIZ_TITLE, item.judul)
                            putExtra(HasilKuisPelajarActivity.EXTRA_NILAI, item.nilai ?: 0)
                            putExtra(HasilKuisPelajarActivity.EXTRA_BENAR, item.benar)
                            putExtra(HasilKuisPelajarActivity.EXTRA_TOTAL, item.total)
                            putExtra(HasilKuisPelajarActivity.EXTRA_LULUS, item.lulus)
                            putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                            putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                        }
                        startActivity(intent)
                    } else {
                        val intent = Intent(this, DetailKuisPelajarInstitusiActivity::class.java).apply {
                            putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_KUIS_ID, item.sumberId)
                            putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_QUIZ_TITLE, item.judul)
                            putExtra(DetailKuisPelajarInstitusiActivity.EXTRA_MEETING, "Pertemuan ${item.pertemuanKe}")
                            putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                            putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                        }
                        startActivity(intent)
                    }
                }
                JenisAktivitas.MATERI -> {
                    val intent = Intent(this, DetailKelasPelajarInstitusiActivity::class.java).apply {
                        putExtra(DetailKelasPelajarInstitusiActivity.EXTRA_KELAS_ID, item.kelasId)
                        putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                        putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                    }
                    startActivity(intent)
                }
                JenisAktivitas.NILAI -> {
                    // NILAI tugas dinilai fallback ke DetailTugasPelajarInstitusiActivity
                    val intent = Intent(this, DetailTugasPelajarInstitusiActivity::class.java).apply {
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_TUGAS_ID, item.sumberId)
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_TASK_TITLE, item.judul)
                        putExtra(DetailTugasPelajarInstitusiActivity.EXTRA_COURSE_NAME, item.mataKuliah)
                        putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                        putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                    }
                    startActivity(intent)
                }
            }
        }
        rvAktivitas.adapter = adapter
    }

    private fun setupBottomNav() {
        bottomNavContainer.addView(PelajarBottomNavHelper.create(this, "Aktivitas"))
    }

    private fun setupListeners() {
        chipSemua.setOnClickListener { viewModel.setFilter(FilterAktivitas.SEMUA) }
        chipTugas.setOnClickListener { viewModel.setFilter(FilterAktivitas.TUGAS) }
        chipKuis.setOnClickListener { viewModel.setFilter(FilterAktivitas.KUIS) }
        chipMateri.setOnClickListener { viewModel.setFilter(FilterAktivitas.MATERI) }
        chipNilai.setOnClickListener { viewModel.setFilter(FilterAktivitas.NILAI) }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collectLatest { state ->
                    when (state) {
                        is PengajarUiState.Loading -> {
                            layoutLoading.visibility = View.VISIBLE
                            rvAktivitas.visibility = View.GONE
                            tvEmpty.visibility = View.GONE
                            tvError.visibility = View.GONE
                            tvStatBelum.text = "0"
                            tvStatMenunggu.text = "0"
                            tvStatSelesai.text = "0"
                        }
                        is PengajarUiState.Empty -> {
                            layoutLoading.visibility = View.GONE
                            rvAktivitas.visibility = View.GONE
                            tvEmpty.visibility = View.VISIBLE
                            tvError.visibility = View.GONE
                            tvEmpty.text = getString(R.string.aktivitas_empty_total)
                            tvStatBelum.text = "0"
                            tvStatMenunggu.text = "0"
                            tvStatSelesai.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.Error -> {
                            layoutLoading.visibility = View.GONE
                            rvAktivitas.visibility = View.GONE
                            tvEmpty.visibility = View.GONE
                            tvError.visibility = View.VISIBLE
                            tvStatBelum.text = "0"
                            tvStatMenunggu.text = "0"
                            tvStatSelesai.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.Success<*> -> {
                            layoutLoading.visibility = View.GONE
                            tvError.visibility = View.GONE

                            val model = state.data as AktivitasUiModel
                            tvStatBelum.text = model.ringkasan.belumSelesai.toString()
                            tvStatMenunggu.text = model.ringkasan.menungguPenilaian.toString()
                            tvStatSelesai.text = model.ringkasan.selesai.toString()

                            updateFilterUI(model.activeFilter)

                            val rows = mutableListOf<AktivitasRow>()
                            for (group in model.groups) {
                                val groupTitle = when (group.tipeGrup) {
                                    TipeGrup.BESOK -> getString(R.string.aktivitas_group_besok)
                                    TipeGrup.HARI_INI -> getString(R.string.aktivitas_group_hari_ini)
                                    TipeGrup.KEMARIN -> getString(R.string.aktivitas_group_kemarin)
                                    TipeGrup.TANPA_TANGGAL -> getString(R.string.aktivitas_group_tanpa_tanggal)
                                    TipeGrup.TANGGAL -> FormatTanggal.formatTanggalOnly(group.dateStartMillis)
                                }
                                rows.add(AktivitasRow.Header(groupTitle))
                                for (item in group.items) {
                                    rows.add(AktivitasRow.Item(item))
                                }
                            }

                            if (rows.isEmpty()) {
                                rvAktivitas.visibility = View.GONE
                                tvEmpty.visibility = View.VISIBLE
                                tvEmpty.text = getString(R.string.aktivitas_empty_filter)
                            } else {
                                tvEmpty.visibility = View.GONE
                                rvAktivitas.visibility = View.VISIBLE
                            }

                            adapter.submitList(rows)
                        }
                        is PengajarUiState.CustomEmpty -> {
                            layoutLoading.visibility = View.GONE
                            rvAktivitas.visibility = View.GONE
                            tvEmpty.visibility = View.VISIBLE
                            tvError.visibility = View.GONE
                            tvEmpty.text = state.message
                        }
                    }
                }
            }
        }
    }

    private fun updateFilterUI(activeFilter: FilterAktivitas) {
        val chips = listOf(
            Pair(chipSemua, FilterAktivitas.SEMUA),
            Pair(chipTugas, FilterAktivitas.TUGAS),
            Pair(chipKuis, FilterAktivitas.KUIS),
            Pair(chipMateri, FilterAktivitas.MATERI),
            Pair(chipNilai, FilterAktivitas.NILAI)
        )

        for ((chip, filter) in chips) {
            val isActive = filter == activeFilter
            if (isActive) {
                chip.setBackgroundResource(R.drawable.inst_bg_chip_filter_active)
                chip.setTextColor(ContextCompat.getColor(this, R.color.inst_white))
            } else {
                chip.setBackgroundResource(R.drawable.inst_bg_chip_filter_inactive)
                chip.setTextColor(ContextCompat.getColor(this, R.color.inst_muted))
            }
        }
    }
}
