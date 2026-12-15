package com.example.projectmobile.ui.pengajar.institusi

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ClassActionSheet
import com.example.projectmobile.DetailKelasActivity
import com.example.projectmobile.R
import androidx.core.content.ContextCompat
import com.example.projectmobile.UiKit
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PengajarKelasSayaActivity : AppCompatActivity() {

    private val viewModel: PengajarKelasSayaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_bg)

        setContentView(R.layout.activity_pengajar_kelas_saya)

        val bottomNavContainer = findViewById<FrameLayout>(R.id.bottomNavContainer)
        bottomNavContainer.addView(PengajarBottomNavHelper.create(this, "Kelas"))

        findViewById<View>(R.id.btnBack).setOnClickListener { finish() }

        val rvKelas = findViewById<RecyclerView>(R.id.rvKelasSaya)
        rvKelas.layoutManager = LinearLayoutManager(this)
        val adapter = PengajarKelasAdapter(
            isBeranda = false,
            onItemClick = { kelas ->
                val intent = Intent(this, PengajarDetailKelasActivity::class.java).apply {
                    putExtra(PengajarDetailKelasActivity.EXTRA_KELAS_ID, kelas.id)
                }
                startActivity(intent)
            },
            onMenuClick = { kelas, _ ->
                ClassActionSheet.showForInstitusiKelas(
                    this,
                    kelas,
                    onOpen = {
                        startActivity(
                            Intent(this, PengajarDetailKelasActivity::class.java).apply {
                                putExtra(PengajarDetailKelasActivity.EXTRA_KELAS_ID, kelas.id)
                            }
                        )
                    },
                    onDelete = { ClassActionSheet.hapusKelasInstitusi(this, kelas) }
                )
            }
        )
        rvKelas.adapter = adapter

        val etSearch = findViewById<EditText>(R.id.etSearchKelas)
        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.setSearchQuery(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        val tabSemua = findViewById<TextView>(R.id.tabSemua)
        val tabInstitusi = findViewById<TextView>(R.id.tabInstitusi)
        val tabSemester = findViewById<TextView>(R.id.tabSemester)

        tabSemua.setOnClickListener {
            tabSemua.background = UiKit.rounded(this, ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_primary), 10)
            tabSemua.setTextColor(ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_white))
            tabInstitusi.background = UiKit.rounded(this, ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_soft), 10)
            tabInstitusi.setTextColor(ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_muted))
            viewModel.setFilterInstitusi(false)
        }

        tabInstitusi.setOnClickListener {
            tabInstitusi.background = UiKit.rounded(this, ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_primary), 10)
            tabInstitusi.setTextColor(ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_white))
            tabSemua.background = UiKit.rounded(this, ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_soft), 10)
            tabSemua.setTextColor(ContextCompat.getColor(this@PengajarKelasSayaActivity, R.color.inst_muted))
            viewModel.setFilterInstitusi(true)
        }

        tabSemester.setOnClickListener {
            val current = viewModel.selectedSemester.value
            val next = if (current == "Semester 1") "Semester 2" else "Semester 1"
            tabSemester.text = "$next ▾"
            viewModel.setSemester(next)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.kelasState.collectLatest { state ->
                    val emptyLayout = findViewById<View>(R.id.layoutEmpty)
                    val emptyTitle = findViewById<TextView>(R.id.tvEmptyTitle)
                    val emptySubtitle = findViewById<TextView>(R.id.tvEmptySubtitle)

                    when (state) {
                        is PengajarUiState.Success<*> -> {
                            val data = state.data as List<PengajarKelas>
                            adapter.submitList(data)
                            rvKelas.visibility = View.VISIBLE
                            emptyLayout.visibility = View.GONE
                        }
                        is PengajarUiState.Empty -> {
                            // Fallback demo: repositori kosong, pakai daftar kelas institusi dari Fake.
                            val fallback = FakePengajarKelasRepository().getKelasList(
                                searchQuery = etSearch.text.toString(),
                                semester = viewModel.selectedSemester.value
                            ).first()
                            if (fallback.isNotEmpty()) {
                                adapter.submitList(fallback)
                                rvKelas.visibility = View.VISIBLE
                                emptyLayout.visibility = View.GONE
                                return@collectLatest
                            }
                            adapter.submitList(emptyList())
                            rvKelas.visibility = View.GONE
                            emptyLayout.visibility = View.VISIBLE
                            if (etSearch.text.toString().isNotBlank()) {
                                emptyTitle.text = getString(R.string.empty_kelas_tidak_ditemukan)
                                emptySubtitle.text = "Coba kata kunci lain."
                            } else {
                                emptyTitle.text = getString(R.string.empty_belum_ada_kelas)
                                emptySubtitle.text = getString(R.string.empty_kelas_subtitle)
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}
