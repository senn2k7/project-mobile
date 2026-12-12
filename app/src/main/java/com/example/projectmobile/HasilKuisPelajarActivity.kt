package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.projectmobile.ui.pengajar.institusi.HasilKuis
import com.example.projectmobile.ui.pengajar.institusi.HasilKuisRepository
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HasilKuisPelajarActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_HASIL_ID = "extra_hasil_id"
        const val EXTRA_QUIZ_TITLE = "extra_quiz_title"
        const val EXTRA_KUIS_ID = "extra_kuis_id"
    }

    private val hasilRepo: HasilKuisRepository = PengajarRepositoryProvider.provideHasilKuisRepo()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hasil_kuis_pelajar)

        val hasilId = intent.getStringExtra(EXTRA_HASIL_ID)
        if (hasilId.isNullOrBlank()) {
            Toast.makeText(this, R.string.msg_data_kosong, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        lifecycleScope.launch {
            val hasil = hasilRepo.hasilById(hasilId).first()
            if (hasil == null) {
                Toast.makeText(this@HasilKuisPelajarActivity, R.string.msg_data_kosong, Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            renderHasil(hasil)
        }
    }

    private fun renderHasil(h: HasilKuis) {
        val total = h.jawaban.size
        val benar = h.jawaban.count { it.benar }
        val nilai = h.nilai ?: 0
        findViewById<TextView>(R.id.tvSkorBesar).text = getString(R.string.kuis_nilai_format, benar, total, nilai)
        val tvBadge = findViewById<TextView>(R.id.tvBadgeLulus)
        val lulus = h.lulus
        tvBadge.text = if (lulus) getString(R.string.kuis_lulus) else getString(R.string.kuis_belum_lulus)
        tvBadge.setBackgroundResource(if (lulus) R.drawable.inst_bg_stat_success else R.drawable.inst_bg_stat_danger)
        findViewById<TextView>(R.id.tvJawabanBenar).text = getString(R.string.kuis_benar_format, benar)
        findViewById<TextView>(R.id.tvJawabanSalah).text = getString(R.string.kuis_salah_format, total - benar)
        findViewById<TextView>(R.id.btnLihatPembahasan).setOnClickListener { Toast.makeText(this, R.string.msg_pembahasan_tidak_tersedia, Toast.LENGTH_SHORT).show() }
        findViewById<TextView>(R.id.btnKembaliBeranda).setOnClickListener { finish() }
    }
}
