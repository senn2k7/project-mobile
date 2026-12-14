package com.example.projectmobile.ui.pengajar.institusi

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.projectmobile.R

class PengajarDetailPengumumanActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_PENGUMUMAN_ID = "extra_pengumuman_id"
        const val EXTRA_JUDUL = "extra_judul"
        const val EXTRA_ISI = "extra_isi"
        const val EXTRA_TANGGAL = "extra_tanggal"
        const val EXTRA_KELAS_ID = "extra_kelas_id"
        const val EXTRA_KELAS_NAMA = "extra_kelas_nama"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_pengumuman_pengajar)

        val judul = intent.getStringExtra(EXTRA_JUDUL).orEmpty()
        val isi = intent.getStringExtra(EXTRA_ISI).orEmpty()
        val tanggal = intent.getLongExtra(EXTRA_TANGGAL, 0L)
        val kelasNama = intent.getStringExtra(EXTRA_KELAS_NAMA).orEmpty()

        findViewById<TextView>(R.id.tvDetailPengumumanJudul).text = judul
        findViewById<TextView>(R.id.tvDetailPengumumanIsi).text = isi
        findViewById<TextView>(R.id.tvDetailPengumumanTanggal).text = FormatTanggal.formatTanggalOnly(tanggal)
        findViewById<TextView>(R.id.tvDetailPengumumanKelas).text = kelasNama
    }
}
