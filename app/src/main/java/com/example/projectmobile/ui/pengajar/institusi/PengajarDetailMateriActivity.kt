package com.example.projectmobile.ui.pengajar.institusi

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PengajarDetailMateriActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_kelas_id"
        const val EXTRA_MATERI_ID = "extra_materi_id"
    }

    private val viewModel: PengajarDetailMateriViewModel by viewModels {
        PengajarDetailMateriViewModelFactory(
            intent.getStringExtra(EXTRA_KELAS_ID).orEmpty(),
            intent.getStringExtra(EXTRA_MATERI_ID).orEmpty()
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_materi_pengajar)

        val tvJudul = findViewById<TextView>(R.id.tvMateriJudul)
        val tvPertemuan = findViewById<TextView>(R.id.tvMateriPertemuan)
        val tvFileName = findViewById<TextView>(R.id.tvFileName)
        val tvFileSize = findViewById<TextView>(R.id.tvFileSize)
        val tvDeskripsi = findViewById<TextView>(R.id.tvMateriDeskripsi)
        val btnUnduh = findViewById<Button>(R.id.btnUnduhMateri)

        lifecycleScope.launch {
            viewModel.uiState.collectLatest { result ->
                result.onSuccess { materi ->
                    if (materi != null) {
                        tvJudul.text = materi.judul
                        tvPertemuan.text = getString(R.string.pertemuan_format, materi.pertemuanKe)
                        tvFileName.text = materi.namaFile
                        tvFileSize.text = FormatUkuran.format(materi.ukuranByte)
                        tvDeskripsi.text = materi.deskripsi
                        
                        if (materi.url.isNotBlank()) {
                            btnUnduh.visibility = View.VISIBLE
                        }
                    } else {
                        tvJudul.text = getString(R.string.detail_materi_tidak_ditemukan)
                    }
                }.onFailure {
                    tvJudul.text = getString(R.string.detail_materi_tidak_ditemukan)
                }
            }
        }
    }
}