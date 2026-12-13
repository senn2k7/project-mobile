package com.example.projectmobile.ui.pengajar.institusi

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PengajarNotifikasiInstitusiActivity : AppCompatActivity() {
    private val viewModel: PengajarNotifikasiViewModel by viewModels()
    private lateinit var adapter: PengajarNotifikasiAdapter
    private lateinit var chipSemua: TextView
    private lateinit var chipBelumDibaca: TextView
    private lateinit var chipDibaca: TextView
    private lateinit var tvBelumDibacaCount: TextView
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        setContentView(R.layout.activity_pengajar_notifikasi_institusi)

        setupUI()
        observeData()
    }

    private fun setupUI() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        chipSemua = findViewById(R.id.chipSemua)
        chipBelumDibaca = findViewById(R.id.chipBelumDibaca)
        chipDibaca = findViewById(R.id.chipDibaca)
        tvBelumDibacaCount = findViewById(R.id.tvBelumDibacaCount)
        tvEmpty = findViewById(R.id.tvEmpty)

        chipSemua.setOnClickListener { viewModel.setFilter(NotifFilter.SEMUA) }
        chipBelumDibaca.setOnClickListener { viewModel.setFilter(NotifFilter.BELUM_DIBACA) }
        chipDibaca.setOnClickListener { viewModel.setFilter(NotifFilter.DIBACA) }

        findViewById<TextView>(R.id.btnTandaiSemuaDibaca).setOnClickListener {
            viewModel.tandaiSemuaDibaca()
        }

        adapter = PengajarNotifikasiAdapter { notif ->
            if (!notif.sudahDibaca) {
                viewModel.tandaiDibaca(notif.id)
            }
            val intent = Intent(this, PengajarNotifikasiDetailActivity::class.java).apply {
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_ID, notif.id)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_TITLE, notif.judul)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_BODY, notif.isi)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_TYPE, notif.tipe.name)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_TIME, notif.createdAt)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_SUMBER_ID, notif.sumberId)
                putExtra(PengajarNotifikasiDetailActivity.EXTRA_NOTIF_KELAS_ID, notif.kelasId)
            }
            startActivity(intent)
        }
        findViewById<RecyclerView>(R.id.rvNotifikasi).apply {
            layoutManager = LinearLayoutManager(this@PengajarNotifikasiInstitusiActivity)
            adapter = this@PengajarNotifikasiInstitusiActivity.adapter
        }
    }

    private fun updateChips(activeFilter: NotifFilter) {
        val activeBg = R.drawable.inst_bg_chip_filter_active
        val inactiveBg = R.drawable.inst_bg_chip_filter_inactive
        val activeText = ContextCompat.getColor(this, R.color.inst_white)
        val inactiveText = ContextCompat.getColor(this, R.color.inst_muted)

        listOf(
            chipSemua to NotifFilter.SEMUA,
            chipBelumDibaca to NotifFilter.BELUM_DIBACA,
            chipDibaca to NotifFilter.DIBACA
        ).forEach { (chip, filter) ->
            val isActive = filter == activeFilter
            chip.setBackgroundResource(if (isActive) activeBg else inactiveBg)
            chip.setTextColor(if (isActive) activeText else inactiveText)
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                if (state is PengajarUiState.Success<*>) {
                    val model = state.data as PengajarNotifUiModel
                    adapter.updateData(model.groups)
                    tvBelumDibacaCount.text = model.unreadCount.toString()
                    tvEmpty.visibility = if (model.groups.isEmpty()) View.VISIBLE else View.GONE
                    updateChips(model.activeFilter)
                }
            }
        }
    }
}
