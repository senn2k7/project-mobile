package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ui.pengajar.institusi.KelasRepository
import com.example.projectmobile.ui.pengajar.institusi.PengajarKelas
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class KelasPelajarInstitusiActivity : AppCompatActivity() {

    private val kelasRepo: KelasRepository = PengajarRepositoryProvider.provideKelasRepo()

    private lateinit var rvKelasPelajar: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var etSearchKelas: EditText
    private lateinit var btnGabungKelas: TextView
    private lateinit var chipSemua: TextView
    private lateinit var chipInstitusi: TextView
    private lateinit var chipMandiri: TextView
    private lateinit var adapter: PelajarKelasAdapter

    private var currentFilter = "SEMUA"
    private var currentQuery = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245, 250, 255)
        window.navigationBarColor = Color.rgb(245, 250, 255)

        setContentView(R.layout.activity_kelas_pelajar_institusi)

        bindViews()
        setupRecyclerView()
        setupTabs()
        setupBottomNav()
        refreshKelas()
    }

    override fun onResume() {
        super.onResume()
        refreshKelas()
    }

    private fun bindViews() {
        rvKelasPelajar = findViewById(R.id.rvKelasPelajar)
        tvEmpty = findViewById(R.id.tvEmpty)
        etSearchKelas = findViewById(R.id.etSearchKelas)
        btnGabungKelas = findViewById(R.id.btnGabungKelas)
        chipSemua = findViewById(R.id.chipSemua)
        chipInstitusi = findViewById(R.id.chipInstitusi)
        chipMandiri = findViewById(R.id.chipMandiri)

        etSearchKelas.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                currentQuery = s?.toString().orEmpty()
                refreshKelas()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        btnGabungKelas.setOnClickListener {
            val intent = Intent(this, GabungKelasActivity::class.java).apply {
                putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PELAJAR)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
                putExtra("EXTRA_TITLE", "Gabung Kelas")
            }
            startActivity(intent)
        }
    }

    private fun setupTabs() {
        chipSemua.setOnClickListener {
            setActiveTab("SEMUA")
        }
        chipInstitusi.setOnClickListener {
            setActiveTab("INSTITUSI")
        }
        chipMandiri.setOnClickListener {
            setActiveTab("MANDIRI")
        }
    }

    private fun setActiveTab(filter: String) {
        currentFilter = filter
        
        val activeColor = Color.parseColor("#1D5EFF")
        val inactiveColor = Color.parseColor("#758BA9")
        val activeBg = resources.getDrawable(R.drawable.inst_bg_chip_filter_active, null)
        val inactiveBg = resources.getDrawable(R.drawable.inst_bg_chip_filter_inactive, null)
        
        chipSemua.apply {
            background = if (filter == "SEMUA") activeBg else inactiveBg
            setTextColor(if (filter == "SEMUA") Color.WHITE else inactiveColor)
        }
        chipInstitusi.apply {
            background = if (filter == "INSTITUSI") activeBg else inactiveBg
            setTextColor(if (filter == "INSTITUSI") Color.WHITE else inactiveColor)
        }
        chipMandiri.apply {
            background = if (filter == "MANDIRI") activeBg else inactiveBg
            setTextColor(if (filter == "MANDIRI") Color.WHITE else inactiveColor)
        }
        
        refreshKelas()
    }

    private fun setupRecyclerView() {
        rvKelasPelajar.layoutManager = LinearLayoutManager(this)
        adapter = PelajarKelasAdapter { item ->
            val intent = Intent(this, DetailKelasPelajarInstitusiActivity::class.java).apply {
                putExtra(DetailKelasPelajarInstitusiActivity.EXTRA_KELAS_ID, item.id)
                putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PELAJAR)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
            }
            startActivity(intent)
        }
        rvKelasPelajar.adapter = adapter
    }

    private fun setupBottomNav() {
        val bottomNavContainer = findViewById<FrameLayout>(R.id.bottomNavContainer)
        bottomNavContainer.addView(PelajarBottomNavHelper.create(this, "Kelas"))
    }

    private fun refreshKelas() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                kelasRepo.getKelasDiikuti(currentQuery, PelajarSession.uid()).collectLatest { list ->
                    val filtered = list.filter { kelas ->
                        when (currentFilter) {
                            "INSTITUSI" -> kelas.jenisInstitusi.isNotBlank() && kelas.jenisInstitusi != "Mandiri"
                            "MANDIRI" -> kelas.jenisInstitusi == "Mandiri" || kelas.jenisInstitusi == ""
                            else -> true
                        }
                    }
                    val uiModels = filtered.keUiModel(kelasRepo)
                    if (uiModels.isEmpty()) {
                        rvKelasPelajar.visibility = View.GONE
                        tvEmpty.visibility = View.VISIBLE
                    } else {
                        rvKelasPelajar.visibility = View.VISIBLE
                        tvEmpty.visibility = View.GONE
                        adapter.submitList(uiModels)
                    }
                }
            }
        }
    }

    private fun px(dp: Int): Int = (dp * resources.displayMetrics.density).toInt()
}
