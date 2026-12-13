package com.example.projectmobile.ui.pengajar.institusi

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.projectmobile.R
import com.example.projectmobile.UiKit
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PengajarPenilaianTugasActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PENGUMPULAN_ID = "extra_pengumpulan_id"
    }

    private val pengumpulanId: String by lazy {
        intent.getStringExtra(EXTRA_PENGUMPULAN_ID).orEmpty()
    }

    private val viewModel: PenilaianTugasViewModel by viewModels {
        PenilaianTugasViewModelFactory(pengumpulanId)
    }

    private lateinit var tvAvatar: TextView
    private lateinit var tvNamaPelajar: TextView
    private lateinit var tvWaktuKumpul: TextView
    private lateinit var tvStatusBadge: TextView
    private lateinit var tvJawabanText: TextView
    private lateinit var layoutFile: LinearLayout
    private lateinit var ivFileIcon: ImageView
    private lateinit var tvNamaFile: TextView
    private lateinit var etNilai: EditText
    private lateinit var etCatatan: EditText
    private lateinit var btnSimpanPenilaian: Button

    private var formInitialized = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        setContentView(R.layout.activity_pengajar_penilaian_tugas)

        if (pengumpulanId.isBlank()) {
            finish()
            return
        }

        bindViews()
        setupListeners()
        observeData()
    }

    private fun bindViews() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        tvAvatar = findViewById(R.id.tvAvatar)
        tvNamaPelajar = findViewById(R.id.tvNamaPelajar)
        tvWaktuKumpul = findViewById(R.id.tvWaktuKumpul)
        tvStatusBadge = findViewById(R.id.tvStatusBadge)
        tvJawabanText = findViewById(R.id.tvJawabanText)
        layoutFile = findViewById(R.id.layoutFile)
        ivFileIcon = findViewById(R.id.ivFileIcon)
        tvNamaFile = findViewById(R.id.tvNamaFile)
        etNilai = findViewById(R.id.etNilai)
        etCatatan = findViewById(R.id.etCatatan)
        btnSimpanPenilaian = findViewById(R.id.btnSimpanPenilaian)
    }

    private fun setupListeners() {
        btnSimpanPenilaian.setOnClickListener {
            val nilaiStr = etNilai.text.toString().trim()
            val nilai = nilaiStr.toIntOrNull()
            if (nilai == null || nilai !in 0..100) {
                etNilai.error = getString(R.string.penilaian_err_nilai)
                etNilai.requestFocus()
                return@setOnClickListener
            }
            val catatan = etCatatan.text.toString().trim()
            viewModel.simpanPenilaian(nilai, catatan)
        }
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.pengumpulan.collectLatest { item ->
                        if (item != null) bindPengumpulan(item)
                    }
                }
                launch {
                    viewModel.simpanState.collectLatest { state ->
                        when (state) {
                            is PengajarUiState.Loading -> btnSimpanPenilaian.isEnabled = false
                            is PengajarUiState.Success<*> -> {
                                btnSimpanPenilaian.isEnabled = true
                                Toast.makeText(this@PengajarPenilaianTugasActivity, getString(R.string.penilaian_sukses), Toast.LENGTH_SHORT).show()
                                finish()
                            }
                            is PengajarUiState.Error -> {
                                btnSimpanPenilaian.isEnabled = true
                                Toast.makeText(this@PengajarPenilaianTugasActivity, state.message, Toast.LENGTH_SHORT).show()
                            }
                            else -> btnSimpanPenilaian.isEnabled = true
                        }
                    }
                }
            }
        }
    }

    private fun bindPengumpulan(item: Pengumpulan) {
        tvNamaPelajar.text = item.namaPelajar
        tvAvatar.text = NameUtils.getInisial(item.namaPelajar)
        tvAvatar.background = UiKit.rounded(this, NameUtils.getWarnaAvatar(this@PengajarPenilaianTugasActivity, item.namaPelajar), 22)
        tvWaktuKumpul.text = "Dikumpulkan ${FormatTanggal.formatTanpaTahun(item.waktuKumpul)}"

        if (item.nilai != null) {
            tvStatusBadge.text = getString(R.string.penilaian_nilai_badge, item.nilai)
            tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.inst_success))
            tvStatusBadge.setBackgroundResource(R.drawable.inst_bg_chip_status_done)
        } else {
            tvStatusBadge.text = getString(R.string.penilaian_status_belum)
            tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.inst_status_wait))
            tvStatusBadge.setBackgroundResource(R.drawable.inst_bg_chip_status_wait)
        }

        if (item.jawabanText.isNotBlank()) {
            tvJawabanText.text = item.jawabanText
            tvJawabanText.setTextColor(ContextCompat.getColor(this, R.color.inst_navy))
        } else {
            tvJawabanText.text = getString(R.string.penilaian_jawaban_kosong)
            tvJawabanText.setTextColor(ContextCompat.getColor(this, R.color.inst_muted))
        }

        if (item.namaFile.isNotBlank()) {
            layoutFile.visibility = View.VISIBLE
            tvNamaFile.text = item.namaFile
            val iconInfo = FileIconMapper.getInfo(this@PengajarPenilaianTugasActivity, item.namaFile, item.tipeFile)
            ivFileIcon.setImageResource(iconInfo.iconRes)
            ivFileIcon.setColorFilter(iconInfo.backgroundColor)
        } else {
            layoutFile.visibility = View.GONE
        }

        if (!formInitialized) {
            formInitialized = true
            item.nilai?.let { etNilai.setText(it.toString()) }
            if (item.catatanPengajar.isNotBlank()) {
                etCatatan.setText(item.catatanPengajar)
            }
        }
    }
}
