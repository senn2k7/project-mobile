package com.example.projectmobile.ui.pengajar.institusi

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ModePembelajaranActivity
import com.example.projectmobile.PilihPeranActivity
import com.example.projectmobile.ProfileStore
import com.example.projectmobile.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class PengajarDiskusiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "EXTRA_KELAS_ID"
        const val EXTRA_NAMA_KELAS = "EXTRA_NAMA_KELAS"
        const val EXTRA_NAMA_PENGAJAR = "EXTRA_NAMA_PENGAJAR"
    }

    private lateinit var rvDiskusi: RecyclerView
    private lateinit var emptyDiskusi: LinearLayout
    private lateinit var etPesan: EditText
    private lateinit var diskusiRepository: DiskusiRepository
    private lateinit var adapter: PengajarDiskusiAdapter

    private var kelasId: String = ""
    private var namaKelas: String = ""
    private var senderId: String = ""
    private var senderName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pengajar_diskusi)

        kelasId = intent.getStringExtra(EXTRA_KELAS_ID).orEmpty()
        namaKelas = intent.getStringExtra(EXTRA_NAMA_KELAS).orEmpty()

        if (kelasId.isBlank()) {
            Toast.makeText(this, getString(R.string.msg_kelas_tidak_ditemukan), Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        diskusiRepository = PengajarRepositoryProvider.provideDiskusiRepo()
        val kelasRepository = PengajarRepositoryProvider.provideKelasRepo()

        val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PENGAJAR
        val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
        val namaDariIntent = intent.getStringExtra(EXTRA_NAMA_PENGAJAR).orEmpty()
        senderId = PengajarSession.uid()
        senderName = PengajarSession.nama(this, role, mode)
            .ifBlank { namaDariIntent }
            .ifBlank { getString(R.string.diskusi_judul) }

        // Header: judul tetap "Diskusi Kelas" (samakan mandiri), subjudul nama mata kuliah.
        val tvJudulDiskusi = findViewById<TextView>(R.id.tvJudulDiskusi)
        val tvSubjudulDiskusi = findViewById<TextView>(R.id.tvSubjudulDiskusi)
        tvJudulDiskusi.text = getString(R.string.diskusi_judul)
        tvSubjudulDiskusi.text = namaKelas

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        rvDiskusi = findViewById(R.id.rvDiskusi)
        emptyDiskusi = findViewById(R.id.emptyDiskusi)
        etPesan = findViewById(R.id.etPesan)
        adapter = PengajarDiskusiAdapter(senderId)

        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        rvDiskusi.layoutManager = layoutManager
        rvDiskusi.adapter = adapter

        findViewById<ImageView>(R.id.btnKirim).setOnClickListener { kirimPesan() }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    if (tvSubjudulDiskusi.text.isNullOrBlank()) {
                        kelasRepository.kelasById(kelasId).collectLatest { kelas ->
                            val nama = kelas?.namaMataKuliah.orEmpty()
                            if (nama.isNotBlank()) {
                                tvSubjudulDiskusi.text = nama
                            }
                        }
                    }
                }
                launch {
                    diskusiRepository.pesanPerKelas(kelasId).collect { daftar ->
                        adapter.submitList(daftar)
                        emptyDiskusi.visibility = if (daftar.isEmpty()) View.VISIBLE else View.GONE
                        if (daftar.isNotEmpty()) {
                            rvDiskusi.scrollToPosition(daftar.lastIndex)
                        }
                    }
                }
            }
        }
    }

    private fun kirimPesan() {
        val teks = etPesan.text.toString().trim()
        if (teks.isEmpty()) {
            Toast.makeText(this, getString(R.string.diskusi_pesan_kosong), Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            val result = diskusiRepository.kirimPesan(
                kelasId = kelasId,
                pengirimId = senderId,
                namaPengirim = senderName,
                teks = teks
            )
            result.onSuccess {
                etPesan.setText("")
            }.onFailure {
                Toast.makeText(this@PengajarDiskusiActivity, getString(R.string.diskusi_gagal_kirim), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
