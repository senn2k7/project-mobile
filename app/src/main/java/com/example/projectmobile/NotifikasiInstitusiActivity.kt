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
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.NotifFilter
import com.example.projectmobile.ui.pengajar.institusi.NotifUiModel
import com.example.projectmobile.ui.pengajar.institusi.PelajarNotifikasiViewModel
import com.example.projectmobile.ui.pengajar.institusi.PelajarNotifikasiViewModelFactory
import com.example.projectmobile.ui.pengajar.institusi.PengajarUiState
import com.example.projectmobile.ui.pengajar.institusi.TipeGrupNotif
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class NotifikasiInstitusiActivity : AppCompatActivity() {

    private val viewModel: PelajarNotifikasiViewModel by viewModels { PelajarNotifikasiViewModelFactory() }

    private lateinit var tvBelumDibacaCount: TextView
    private lateinit var btnTandaiSemuaDibaca: TextView
    private lateinit var chipSemua: TextView
    private lateinit var chipBelumDibaca: TextView
    private lateinit var chipDibaca: TextView
    private lateinit var rvNotifikasi: RecyclerView
    private lateinit var layoutLoading: View
    private lateinit var tvEmpty: TextView
    private lateinit var tvError: TextView
    private lateinit var bottomNavContainer: FrameLayout

    private lateinit var adapter: PelajarNotifikasiAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        setContentView(R.layout.activity_pelajar_notifikasi_institusi)

        bindViews()
        setupRecyclerView()
        setupBottomNav()
        setupListeners()
        observeState()
    }

    private fun bindViews() {
        tvBelumDibacaCount = findViewById(R.id.tvBelumDibacaCount)
        btnTandaiSemuaDibaca = findViewById(R.id.btnTandaiSemuaDibaca)
        chipSemua = findViewById(R.id.chipSemua)
        chipBelumDibaca = findViewById(R.id.chipBelumDibaca)
        chipDibaca = findViewById(R.id.chipDibaca)
        rvNotifikasi = findViewById(R.id.rvNotifikasi)
        layoutLoading = findViewById(R.id.layoutLoading)
        tvEmpty = findViewById(R.id.tvEmpty)
        tvError = findViewById(R.id.tvError)
        bottomNavContainer = findViewById(R.id.bottomNavContainer)
    }

    private fun setupRecyclerView() {
        rvNotifikasi.layoutManager = LinearLayoutManager(this)
        adapter = PelajarNotifikasiAdapter { item ->
            if (!item.sudahDibaca) {
                viewModel.tandaiDibaca(item.id)
            }
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val intent = Intent(this, NotifikasiDetailInstitusiActivity::class.java).apply {
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_ID, item.id)
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_TITLE, item.judul)
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_BODY, item.isi)
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_TYPE, item.tipe.name)
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_TIME, item.createdAt)
                putExtra(NotifikasiDetailInstitusiActivity.EXTRA_NOTIF_READ, item.sudahDibaca)
                putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
            }
            startActivity(intent)
        }
        rvNotifikasi.adapter = adapter
    }

    private fun setupBottomNav() {
        bottomNavContainer.addView(PelajarBottomNavHelper.create(this, "Beranda"))
    }

    private fun setupListeners() {
        chipSemua.setOnClickListener { viewModel.setFilter(NotifFilter.SEMUA) }
        chipBelumDibaca.setOnClickListener { viewModel.setFilter(NotifFilter.BELUM_DIBACA) }
        chipDibaca.setOnClickListener { viewModel.setFilter(NotifFilter.DIBACA) }
        btnTandaiSemuaDibaca.setOnClickListener { viewModel.tandaiSemuaDibaca() }
    }

    private fun updateFilterUI(activeFilter: NotifFilter) {
        val all = listOf(chipSemua, chipBelumDibaca, chipDibaca)
        val active = when (activeFilter) {
            NotifFilter.SEMUA -> chipSemua
            NotifFilter.BELUM_DIBACA -> chipBelumDibaca
            NotifFilter.DIBACA -> chipDibaca
        }
        for (chip in all) {
            val isActive = chip === active
            chip.setBackgroundResource(
                if (isActive) R.drawable.inst_bg_chip_filter_active else R.drawable.inst_bg_chip_filter_inactive
            )
            chip.setTextColor(ContextCompat.getColor(this, if (isActive) R.color.inst_white else R.color.inst_muted))
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collectLatest { state ->
                    when (state) {
                        is PengajarUiState.Loading -> {
                            layoutLoading.visibility = View.VISIBLE
                            rvNotifikasi.visibility = View.GONE
                            tvEmpty.visibility = View.GONE
                            tvError.visibility = View.GONE
                            tvBelumDibacaCount.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.Empty -> {
                            layoutLoading.visibility = View.GONE
                            rvNotifikasi.visibility = View.GONE
                            tvEmpty.visibility = View.VISIBLE
                            tvError.visibility = View.GONE
                            tvEmpty.text = getString(R.string.notifikasi_empty)
                            tvBelumDibacaCount.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.CustomEmpty -> {
                            layoutLoading.visibility = View.GONE
                            rvNotifikasi.visibility = View.GONE
                            tvEmpty.visibility = View.VISIBLE
                            tvError.visibility = View.GONE
                            tvEmpty.text = state.message
                            tvBelumDibacaCount.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.Error -> {
                            layoutLoading.visibility = View.GONE
                            rvNotifikasi.visibility = View.GONE
                            tvEmpty.visibility = View.GONE
                            tvError.visibility = View.VISIBLE
                            tvBelumDibacaCount.text = "0"
                            adapter.submitList(emptyList())
                        }
                        is PengajarUiState.Success<*> -> {
                            layoutLoading.visibility = View.GONE
                            tvError.visibility = View.GONE

                            val model = state.data as NotifUiModel
                            tvBelumDibacaCount.text = model.unreadCount.toString()
                            updateFilterUI(model.activeFilter)

                            if (model.groups.isEmpty()) {
                                rvNotifikasi.visibility = View.GONE
                                tvEmpty.visibility = View.VISIBLE
                                tvEmpty.text = getString(R.string.notifikasi_empty_filter)
                                adapter.submitList(emptyList())
                            } else {
                                tvEmpty.visibility = View.GONE
                                rvNotifikasi.visibility = View.VISIBLE

                                val rows = mutableListOf<NotifikasiRow>()
                                for (group in model.groups) {
                                    val groupTitle = when (group.tipeGrup) {
                                        TipeGrupNotif.HARI_INI -> getString(R.string.notifikasi_group_hari_ini)
                                        TipeGrupNotif.KEMARIN -> getString(R.string.notifikasi_group_kemarin)
                                        TipeGrupNotif.TANGGAL -> FormatTanggal.formatTanggalOnly(group.dateStartMillis)
                                    }
                                    rows.add(NotifikasiRow.Header(groupTitle, group.dateStartMillis.toString()))
                                    for (item in group.items) {
                                        rows.add(NotifikasiRow.Item(item))
                                    }
                                }
                                adapter.submitList(rows)
                            }
                        }
                    }
                }
            }
        }
    }
}
