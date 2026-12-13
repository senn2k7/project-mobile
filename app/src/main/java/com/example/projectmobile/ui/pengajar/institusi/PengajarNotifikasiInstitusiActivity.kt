package com.example.projectmobile.ui.pengajar.institusi

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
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
            }
            startActivity(intent)
        }
        findViewById<RecyclerView>(R.id.rvNotifikasi).apply {
            layoutManager = LinearLayoutManager(this@PengajarNotifikasiInstitusiActivity)
            adapter = this@PengajarNotifikasiInstitusiActivity.adapter
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            viewModel.notifikasi.collectLatest {
                adapter.updateData(it)
            }
        }
    }
}
