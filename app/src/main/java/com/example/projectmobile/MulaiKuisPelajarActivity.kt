package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import android.graphics.drawable.GradientDrawable
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ui.pengajar.institusi.OpsiSoal
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.util.Locale

class MulaiKuisPelajarActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KUIS_ID = "extra_kuis_id"
        const val EXTRA_QUIZ_TITLE = "extra_quiz_title"
    }

    private val kuisId: String = ""
    private val viewModel: KuisPengerjaanViewModel by viewModels {
        KuisPengerjaanViewModelFactory(intent.getStringExtra(EXTRA_KUIS_ID) ?: kuisId)
    }

    private lateinit var tvProgressSoal: TextView
    private lateinit var tvTimer: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvPertanyaan: TextView
    private lateinit var etIsian: EditText
    private lateinit var rvOpsi: RecyclerView
    private lateinit var btnSebelumnya: TextView
    private lateinit var btnSelanjutnya: TextView

    private var submitted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mulai_kuis_pelajar)

        val kuisIdIntent = intent.getStringExtra(EXTRA_KUIS_ID)
        if (kuisIdIntent.isNullOrBlank()) {
            Toast.makeText(this, R.string.msg_kuis_tidak_ditemukan, Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { onBackPress() }
        tvProgressSoal = findViewById(R.id.tvProgressSoal)
        tvTimer = findViewById(R.id.tvTimer)
        progressBar = findViewById(R.id.progressBar)
        tvPertanyaan = findViewById(R.id.tvPertanyaan)
        etIsian = findViewById(R.id.etIsian)
        rvOpsi = findViewById(R.id.rvOpsi)
        rvOpsi.layoutManager = LinearLayoutManager(this)
        btnSebelumnya = findViewById(R.id.btnSebelumnya)
        btnSebelumnya.setOnClickListener { commitIsianToVm(); viewModel.previous() }
        btnSelanjutnya = findViewById(R.id.btnSelanjutnya)
        btnSelanjutnya.setOnClickListener {
            commitIsianToVm()
            val s = viewModel.state.value
            if (s.currentIndex < s.soalList.lastIndex) viewModel.next()
            else requestKumpulkan()
        }

        viewModel.state.onEach { renderState(it) }.launchIn(lifecycleScope)
    }

    private fun renderState(s: KuisPengerjaanViewModel.PengerjaanState) {
        when {
            s.isLoading -> {
                tvProgressSoal.text = getString(R.string.kembali)
                tvPertanyaan.text = ""
            }
            s.error != null -> {
                val msg = s.error ?: ""
                tvProgressSoal.text = getString(R.string.kembali)
                if (msg == getString(R.string.msg_soal_kosong)) tvPertanyaan.text = msg
                else Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
            }
            s.isFinished -> {
                if (!submitted) {
                    submitted = true
                    val hasilId = s.hasilId
                    if (hasilId.isNullOrBlank()) Toast.makeText(this, R.string.msg_gagal_simpan, Toast.LENGTH_SHORT).show()
                    else openHasil(hasilId)
                }
            }
            else -> {
                val total = s.soalList.size
                val index = s.currentIndex
                tvProgressSoal.text = getString(R.string.kuis_progres_soal, index + 1, total)
                progressBar.progress = ((index + 1) * 100) / total
                tvTimer.text = formatWaktu(s.waktuTersisaDetik)
                val soal = s.soalList[index]
                tvPertanyaan.text = getString(R.string.kuis_pertanyaan_format, index + 1, soal.pertanyaan)
                val isIsian = soal.tipe == "isian"
                etIsian.visibility = if (isIsian) View.VISIBLE else View.GONE
                rvOpsi.visibility = if (isIsian) View.GONE else View.VISIBLE
                if (isIsian) {
                    val j = s.jawabanList[index]
                    etIsian.setText(j.kodeDipilih)
                    etIsian.setSelection(j.kodeDipilih.length)
                    rvOpsi.adapter = null
                } else {
                    etIsian.setText("")
                    val j = s.jawabanList[index]
                    rvOpsi.adapter = OpsiAdapter(soal.opsi, j.kodeDipilih) { kode -> viewModel.pilihJawaban(kode) }
                }
                btnSebelumnya.visibility = if (index > 0) View.VISIBLE else View.INVISIBLE
                btnSelanjutnya.text = if (index == total - 1) getString(R.string.kuis_kumpulkan) else getString(R.string.kuis_selanjutnya)
            }
        }
    }

    private fun commitIsianToVm() {
        val s = viewModel.state.value
        if (s.soalList.isEmpty() || s.isFinished) return
        val soal = s.soalList[s.currentIndex]
        if (soal.tipe == "isian") {
            val teks = etIsian.text.toString().trim()
            if (teks != s.jawabanList[s.currentIndex].kodeDipilih) viewModel.pilihJawaban(teks)
        }
    }

    private fun requestKumpulkan() {
        val s = viewModel.state.value
        if (s.isFinished) return
        if (s.belumDijawab > 0) {
            AlertDialog.Builder(this)
                .setTitle(R.string.kuis_dialog_soal_kosong_judul)
                .setMessage(getString(R.string.kuis_dialog_soal_kosong_pesan, s.belumDijawab))
                .setPositiveButton(R.string.kuis_dialog_kumpulkan) { _, _ -> viewModel.submit() }
                .setNegativeButton(R.string.batal, null)
                .show()
        } else {
            viewModel.submit()
        }
    }

    private fun onBackPress() {
        val s = viewModel.state.value
        if (s.isFinished || s.error != null) { finish(); return }
        AlertDialog.Builder(this)
            .setTitle(R.string.kuis_dialog_keluar_judul)
            .setMessage(R.string.kuis_dialog_keluar_pesan)
            .setPositiveButton(R.string.kuis_kembali) { _, _ -> viewModel.simpanProgres(); finish() }
            .setNegativeButton(R.string.batal, null)
            .show()
    }

    private fun openHasil(hasilId: String) {
        val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
        val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
        val quizTitle = intent.getStringExtra(EXTRA_QUIZ_TITLE) ?: ""
        val i = UiKit.withProfile(Intent(this, HasilKuisPelajarActivity::class.java), role, mode)
        i.putExtra(HasilKuisPelajarActivity.EXTRA_HASIL_ID, hasilId)
        i.putExtra(HasilKuisPelajarActivity.EXTRA_QUIZ_TITLE, quizTitle)
        i.putExtra(HasilKuisPelajarActivity.EXTRA_KUIS_ID, kuisId)
        startActivity(i)
        finish()
    }

    private fun formatWaktu(detik: Int): String {
        return String.format(Locale.getDefault(), "%02d:%02d", detik / 60, detik % 60)
    }

    private class OpsiAdapter(
        private val opsiList: List<OpsiSoal>,
        private val selectedKode: String,
        private val onPilih: (String) -> Unit
    ) : RecyclerView.Adapter<OpsiAdapter.VH>() {

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val tvKode: TextView = v.findViewById(R.id.tvKodeOpsi)
            val tvTeks: TextView = v.findViewById(R.id.tvTeksOpsi)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = android.view.LayoutInflater.from(parent.context).inflate(R.layout.item_opsi_jawaban_pelajar, parent, false)
            return VH(v)
        }

        override fun getItemCount(): Int = opsiList.size

        override fun onBindViewHolder(holder: VH, position: Int) {
            val o = opsiList[position]
            holder.tvKode.text = o.kode
            holder.tvTeks.text = o.teks
            val selected = o.kode == selectedKode
            val ctx = holder.itemView.context

            val cardDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (12 * ctx.resources.displayMetrics.density).toFloat()
                if (selected) {
                    setColor(ctx.getColor(R.color.inst_soft))
                    setStroke((2 * ctx.resources.displayMetrics.density).toInt(), ctx.getColor(R.color.inst_primary))
                } else {
                    setColor(ctx.getColor(R.color.inst_white))
                    setStroke((1 * ctx.resources.displayMetrics.density).toInt(), ctx.getColor(R.color.inst_border))
                }
            }
            holder.itemView.background = cardDrawable

            val badgeDrawable = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = (8 * ctx.resources.displayMetrics.density).toFloat()
                setColor(if (selected) ctx.getColor(R.color.inst_primary) else ctx.getColor(R.color.inst_soft))
            }
            holder.tvKode.background = badgeDrawable
            holder.tvKode.setTextColor(if (selected) Color.WHITE else ctx.getColor(R.color.inst_primary))
            holder.itemView.setOnClickListener { onPilih(o.kode) }
        }
    }
}
