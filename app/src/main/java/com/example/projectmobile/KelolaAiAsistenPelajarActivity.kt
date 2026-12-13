package com.example.projectmobile

import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ui.pengajar.institusi.KelasRepository
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import com.example.projectmobile.ui.pengajar.institusi.PesanChatAi
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class KelolaAiAsistenPelajarActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KELAS_ID = "extra_kelas_id"
    }

    private val kelasRepo: KelasRepository = PengajarRepositoryProvider.provideKelasRepo()

    private lateinit var tvKonteksBelajar: TextView
    private lateinit var rvChat: RecyclerView
    private lateinit var etPesan: EditText
    private lateinit var btnKirim: ImageView
    private lateinit var btnAttach: ImageView
    private lateinit var cardAttachmentPopup: CardView
    private lateinit var adapter: PelajarChatAiAdapter

    private var kelasId: String = ""
    private var role: String = PilihPeranActivity.ROLE_PELAJAR

    private val sesiKey: String
        get() = AiChatInstitusi.scopeKey(role, kelasId)

    private val sapaanAwal: PesanChatAi
        get() = PesanChatAi(
            id = "sapaan_awal",
            teks = AiChatInstitusi.greeting(role),
            isDariUser = false,
            waktu = System.currentTimeMillis() - 60_000L
        )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        kelasId = intent.getStringExtra(EXTRA_KELAS_ID) ?: ""
        role = UiKit.roleOf(intent)
        AiChatInstitusi.hydrate(this, sesiKey, role)

        setContentView(R.layout.activity_kelola_ai_asisten_pelajar)

        bindViews()
        setupRecyclerView()
        setupBottomNav()
        setupListeners()
        loadKonteksDanChat()
    }

    private fun setupBottomNav() {
        val bottomNavContainer = findViewById<FrameLayout>(R.id.bottomNavContainer)
        bottomNavContainer.addView(PelajarBottomNavHelper.create(this, "AI"))
    }

    private fun bindViews() {
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<ImageView>(R.id.btnHistory).apply {
            setOnClickListener {
                AiHistorySheet.show(
                    activity = this@KelolaAiAsistenPelajarActivity,
                    role = role,
                    mode = ModePembelajaranActivity.MODE_INSTITUSI,
                    onNewChat = { AiChatInstitusi.reset(this@KelolaAiAsistenPelajarActivity, sesiKey, role) }
                ) { selected ->
                    val pesan = selected.messages.map { m ->
                        PesanChatAi(
                            id = m.time.toString(),
                            teks = m.text,
                            isDariUser = m.role == "user",
                            waktu = m.time
                        )
                    }
                    AiChatInstitusi.useSession(this@KelolaAiAsistenPelajarActivity, sesiKey, selected.id)
                    AiChatInstitusi.replace(this@KelolaAiAsistenPelajarActivity, sesiKey, pesan, role)
                    Toast.makeText(
                        this@KelolaAiAsistenPelajarActivity,
                        "Riwayat dimuat: ${selected.title}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        tvKonteksBelajar = findViewById(R.id.tvKonteksBelajar)
        rvChat = findViewById(R.id.rvChat)
        etPesan = findViewById(R.id.etPesan)
        btnKirim = findViewById(R.id.btnKirim)
        btnAttach = findViewById(R.id.btnAttach)
        cardAttachmentPopup = findViewById(R.id.cardAttachmentPopup)
    }

    private fun setupRecyclerView() {
        rvChat.layoutManager = LinearLayoutManager(this).apply {
            stackFromEnd = true
        }
        adapter = PelajarChatAiAdapter()
        rvChat.adapter = adapter
    }

    private fun setupListeners() {
        btnAttach.setOnClickListener {
            if (cardAttachmentPopup.visibility == View.VISIBLE) {
                cardAttachmentPopup.visibility = View.GONE
            } else {
                cardAttachmentPopup.visibility = View.VISIBLE
            }
        }

        findViewById<View>(R.id.btnAttachFoto).setOnClickListener {
            cardAttachmentPopup.visibility = View.GONE
            Toast.makeText(this, "Lampirkan Foto (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnAttachDokumen).setOnClickListener {
            cardAttachmentPopup.visibility = View.GONE
            Toast.makeText(this, "Lampirkan Dokumen (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnAttachKamera).setOnClickListener {
            cardAttachmentPopup.visibility = View.GONE
            Toast.makeText(this, "Ambil Foto (TODO)", Toast.LENGTH_SHORT).show()
        }
        findViewById<View>(R.id.btnPilihPerangkat).setOnClickListener {
            cardAttachmentPopup.visibility = View.GONE
            Toast.makeText(this, "Pilih dari perangkat (TODO)", Toast.LENGTH_SHORT).show()
        }

        val saranList = listOf(
            findViewById<TextView>(R.id.btnSaran1),
            findViewById<TextView>(R.id.btnSaran2),
            findViewById<TextView>(R.id.btnSaran3),
            findViewById<TextView>(R.id.btnSaran4)
        )

        for (saran in saranList) {
            saran.setOnClickListener {
                etPesan.setText(saran.text)
                etPesan.setSelection(etPesan.text.length)
            }
        }

        btnKirim.setOnClickListener {
            val teks = etPesan.text.toString().trim()
            if (teks.isBlank()) {
                Toast.makeText(this, "Pesan tidak boleh kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            cardAttachmentPopup.visibility = View.GONE
            val result = AiChatInstitusi.send(this, sesiKey, role, teks)
            if (result.isSuccess) {
                etPesan.setText("")
            } else {
                Toast.makeText(this@KelolaAiAsistenPelajarActivity, "Gagal mengirim pesan", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadKonteksDanChat() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // 1. Load Context
                if (kelasId.isNotBlank()) {
                    launch {
                        kelasRepo.kelasById(kelasId).collectLatest { kelas ->
                            if (kelas != null) {
                                tvKonteksBelajar.text = "${kelas.namaMataKuliah} — Pertemuan ${kelas.pertemuanKe}"
                            } else {
                                tvKonteksBelajar.text = "Belum memilih materi"
                            }
                        }
                    }
                } else {
                    tvKonteksBelajar.text = "Belum memilih materi"
                }

                // 2. Observe chat messages reactively
                launch {
                    AiChatInstitusi.observable(sesiKey, role).collectLatest { pesanList ->
                        val punyaSapaan = pesanList.any { !it.isDariUser && it.teks == sapaanAwal.teks }
                        val tampil = if (punyaSapaan || pesanList.isEmpty()) pesanList else listOf(sapaanAwal) + pesanList
                        adapter.submitList(tampil) {
                            if (tampil.isNotEmpty()) {
                                rvChat.scrollToPosition(tampil.size - 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
