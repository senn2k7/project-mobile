package com.example.projectmobile

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.ViewModelProvider
import com.example.projectmobile.ui.pengajar.institusi.DaftarKuisPelajarViewModel
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import com.example.projectmobile.ui.pengajar.institusi.PengajarUiState
import com.example.projectmobile.ui.pengajar.institusi.Kuis
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DetailKuisPelajarInstitusiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KUIS_ID = "extra_kuis_id"
        const val EXTRA_QUIZ_TITLE = "extra_quiz_title"
        const val EXTRA_MEETING = "extra_meeting"
        const val EXTRA_KELAS_ID = "extra_kelas_id"
    }

    private var quizTitle: String = ""
    private var meetingText: String = ""
    private var kelasId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        quizTitle = intent.getStringExtra(EXTRA_QUIZ_TITLE) ?: getString(R.string.kuis_detail_judul)
        meetingText = intent.getStringExtra(EXTRA_MEETING) ?: getString(R.string.pertemuan_format, 1)
        kelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: ""

        setContentView(R.layout.activity_detail_kuis_pelajar_institusi)

        bindViews()
    }

    private fun bindViews() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<TextView>(R.id.tvTopTitle).text = quizTitle
        findViewById<TextView>(R.id.tvTopSubTitle).text = meetingText

        val tvTitleEmpty = findViewById<TextView>(R.id.tvTitleEmpty)
        val rvDaftarKuis = findViewById<RecyclerView>(R.id.rvDaftarKuis)
        val adapter = PelajarDaftarKuisAdapter { kuis ->
            startActivity(Intent(this, MulaiKuisPelajarActivity::class.java).apply {
                putExtra(MulaiKuisPelajarActivity.EXTRA_KUIS_ID, kuis.id)
                putExtra(MulaiKuisPelajarActivity.EXTRA_QUIZ_TITLE, kuis.judul)
            })
        }
        rvDaftarKuis.layoutManager = LinearLayoutManager(this)
        rvDaftarKuis.adapter = adapter

        val viewModel = ViewModelProvider(this).get(DaftarKuisPelajarViewModel::class.java)
        if (kelasId.isNotBlank()) {
            viewModel.load(kelasId)
            lifecycleScope.launch {
                viewModel.state.collectLatest { state ->
                    if (state is PengajarUiState.Success<*>) {
                        val list = state.data as List<Kuis>
                        adapter.submitList(list)
                        tvTitleEmpty.visibility = TextView.GONE
                        rvDaftarKuis.visibility = RecyclerView.VISIBLE
                    } else if (state is PengajarUiState.Empty) {
                        tvTitleEmpty.visibility = TextView.VISIBLE
                        rvDaftarKuis.visibility = RecyclerView.GONE
                    } else {
                        tvTitleEmpty.visibility = TextView.GONE
                        rvDaftarKuis.visibility = RecyclerView.GONE
                    }
                }
            }
        } else {
            tvTitleEmpty.visibility = TextView.VISIBLE
            rvDaftarKuis.visibility = RecyclerView.GONE
        }
    }
}
