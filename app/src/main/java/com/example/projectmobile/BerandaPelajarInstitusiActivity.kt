package com.example.projectmobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.KelasRepository
import com.example.projectmobile.ui.pengajar.institusi.KuisRepository
import com.example.projectmobile.ui.pengajar.institusi.NameUtils
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import com.example.projectmobile.ui.pengajar.institusi.ProfilPelajarRepository
import com.example.projectmobile.ui.pengajar.institusi.TugasRepository
import com.example.projectmobile.KelolaAiAsistenPelajarActivity
import com.example.projectmobile.PelajarSession
import com.example.projectmobile.ProfileStore
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class AgendaUiModel(
    val title: String,
    val dateText: String,
    val timestamp: Long,
    val isKuis: Boolean
)

class BerandaPelajarInstitusiActivity : AppCompatActivity() {

    private val kelasRepo: KelasRepository = PengajarRepositoryProvider.provideKelasRepo()
    private val tugasRepo: TugasRepository = PengajarRepositoryProvider.provideTugasRepo()
    private val kuisRepo: KuisRepository = PengajarRepositoryProvider.provideKuisRepo()
    private val profilRepo: ProfilPelajarRepository = PengajarRepositoryProvider.provideProfilPelajarRepo()

    private lateinit var tvAvatarInisial: TextView
    private lateinit var tvSapaan: TextView
    private lateinit var tvStatKelas: TextView
    private lateinit var tvStatTugas: TextView
    private lateinit var tvStatKuis: TextView
    private lateinit var containerKelasPreview: LinearLayout
    private lateinit var containerAgendaPreview: LinearLayout
    private lateinit var tvLihatSemuaKelas: TextView
    private lateinit var btnGabungKelas: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(245, 250, 255)
        window.navigationBarColor = Color.rgb(245, 250, 255)

        setContentView(R.layout.activity_beranda_pelajar_institusi)

        bindViews()
        setupBottomNav()
        setupListeners()
        loadStatsAndClasses()
        updateProfilHeader()
    }

    private fun updateProfilHeader() {
        val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
        val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
        lifecycleScope.launch {
            profilRepo.getProfilPelajar().collect { profil ->
                val nama = profil?.nama?.takeIf { it.isNotBlank() }
                    ?: ProfileStore.get(this@BerandaPelajarInstitusiActivity, role, mode, ProfileStore.NAMA)
                if (nama.isNotBlank()) {
                    tvSapaan.text = getString(R.string.halo_sapaan, nama)
                    tvAvatarInisial.text = NameUtils.getInisial(nama)
                } else {
                    tvSapaan.text = "Halo! 👋"
                    tvAvatarInisial.text = "?"
                }
            }
        }
    }

    private fun bindViews() {
        tvAvatarInisial = findViewById(R.id.tvAvatarInisial)
        tvSapaan = findViewById(R.id.tvSapaan)
        tvStatKelas = findViewById(R.id.tvStatKelas)
        tvStatTugas = findViewById(R.id.tvStatTugas)
        tvStatKuis = findViewById(R.id.tvStatKuis)
        containerKelasPreview = findViewById(R.id.containerKelasPreview)
        containerAgendaPreview = findViewById(R.id.containerAgendaPreview)
        tvLihatSemuaKelas = findViewById(R.id.tvLihatSemuaKelas)
        btnGabungKelas = findViewById(R.id.btnGabungKelas)
    }
    private fun setupBottomNav() {
        val bottomNavContainer = findViewById<FrameLayout>(R.id.bottomNavContainer)
        bottomNavContainer.addView(PelajarBottomNavHelper.create(this, "Beranda"))
    }

    private fun setupListeners() {
        tvLihatSemuaKelas.setOnClickListener {
            val intent = Intent(this, KelasPelajarInstitusiActivity::class.java).apply {
                putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PELAJAR)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
            }
            startActivity(intent)
        }
        btnGabungKelas.setOnClickListener {
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val gabungIntent = Intent(this, GabungKelasActivity::class.java).apply {
                putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
                putExtra("EXTRA_TITLE", "Gabung Kelas")
            }
            startActivity(gabungIntent)
        }
        findViewById<ImageView>(R.id.btnNotif).setOnClickListener {
            val role = intent.getStringExtra(PilihPeranActivity.EXTRA_ROLE) ?: PilihPeranActivity.ROLE_PELAJAR
            val mode = intent.getStringExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN) ?: ModePembelajaranActivity.MODE_INSTITUSI
            val notifIntent = Intent(this, NotifikasiInstitusiActivity::class.java).apply {
                putExtra(PilihPeranActivity.EXTRA_ROLE, role)
                putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, mode)
            }
            startActivity(notifIntent)
        }
    }

    private fun loadStatsAndClasses() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // 1. Load Kelas
                launch {
                    kelasRepo.getKelasDiikuti("", PelajarSession.uid()).collectLatest { list ->
                        tvStatKelas.text = list.size.toString()

                        containerKelasPreview.removeAllViews()
                        if (list.isEmpty()) {
                            val emptyTv = TextView(this@BerandaPelajarInstitusiActivity).apply {
                                text = "Belum ada kelas yang diikuti"
                                textSize = 14f
                                setTextColor(Color.parseColor("#7186A5"))
                                gravity = Gravity.CENTER
                                setPadding(0, dp(16), 0, dp(16))
                            }
                            containerKelasPreview.addView(emptyTv)
                        } else {
                            val uiModels = list.take(3).keUiModel(kelasRepo)
                            for (item in uiModels) {
                                val card = layoutInflater.inflate(R.layout.item_kelas_pelajar, containerKelasPreview, false)
                                bindPelajarKelasCard(card, item) {
                                    val intent = Intent(this@BerandaPelajarInstitusiActivity, DetailKelasPelajarInstitusiActivity::class.java).apply {
                                        putExtra(DetailKelasPelajarInstitusiActivity.EXTRA_KELAS_ID, item.id)
                                        putExtra(PilihPeranActivity.EXTRA_ROLE, PilihPeranActivity.ROLE_PELAJAR)
                                        putExtra(ModePembelajaranActivity.EXTRA_MODE_PEMBELAJARAN, ModePembelajaranActivity.MODE_INSTITUSI)
                                    }
                                    startActivity(intent)
                                }
                                containerKelasPreview.addView(card)
                            }
                        }
                    }
                }

                // 2. Load Tugas & Kuis for Stats & Agenda
                launch {
                    combine(
                        tugasRepo.tugasMendatang(PelajarSession.uid()),
                        kuisRepo.kuisMendatang(PelajarSession.uid())
                    ) { tugasList, kuisList ->
                        tvStatTugas.text = tugasList.size.toString()
                        tvStatKuis.text = kuisList.size.toString()

                        val agendas = mutableListOf<AgendaUiModel>()
                        for (t in tugasList) {
                            agendas.add(AgendaUiModel("Tugas: ${t.judul}", formatTanggalDenganTahun(t.tenggat), t.tenggat, false))
                        }
                        for (k in kuisList) {
                            agendas.add(AgendaUiModel("Kuis: ${k.judul}", formatTanggalDenganTahun(k.tenggat), k.tenggat, true))
                        }
                        agendas.sortedBy { it.timestamp }
                    }.collectLatest { agendaList ->
                        containerAgendaPreview.removeAllViews()
                        if (agendaList.isEmpty()) {
                            val emptyAgendaTv = TextView(this@BerandaPelajarInstitusiActivity).apply {
                                text = "Belum ada agenda mendatang"
                                textSize = 14f
                                setTextColor(Color.parseColor("#7186A5"))
                                gravity = Gravity.CENTER
                                setPadding(0, dp(16), 0, dp(16))
                            }
                            containerAgendaPreview.addView(emptyAgendaTv)
                        } else {
                            for (agenda in agendaList.take(2)) {
                                val card = createAgendaCard(agenda.title, agenda.dateText, agenda.isKuis)
                                containerAgendaPreview.addView(card)
                            }
                        }
                    }
                }
            }
        }
    }

    private fun createAgendaCard(title: String, date: String, isKuis: Boolean): View {
        val card = androidx.cardview.widget.CardView(this).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(6)
            }
            radius = dp(10).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(Color.TRANSPARENT)
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(40))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(10).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1), Color.parseColor("#DCE7F4"))
            }
        }

        val iconBox = FrameLayout(this).apply {
            minimumWidth = dp(24)
            minimumHeight = dp(24)
            layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(6).toFloat()
                setColor(Color.parseColor(if (isKuis) "#168FF6" else "#FF6171"))
            }
        }
        val icon = ImageView(this).apply {
            setImageResource(if (isKuis) R.drawable.ic_code else R.drawable.ic_description)
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        iconBox.addView(icon, LinearLayout.LayoutParams(dp(12), dp(12)).apply { gravity = Gravity.CENTER })
        layout.addView(iconBox)

        val titleTv = TextView(this).apply {
            text = title
            textSize = 11f
            setTextColor(Color.parseColor("#19365F"))
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        layout.addView(titleTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(8) })

        val dateTv = TextView(this).apply {
            text = date
            textSize = 11f
            setTextColor(Color.parseColor("#7186A5"))
        }
        layout.addView(dateTv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        card.addView(layout)
        return card
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
