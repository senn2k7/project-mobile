package com.example.projectmobile.ui.pengajar.institusi

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.projectmobile.R
import com.example.projectmobile.UiKit
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Halaman hasil pembuatan kelas institusi.
 * Menampilkan ringkasan kelas, kode kelas untuk pelajar, dan daftar pertemuan.
 */
class PengajarKelasDibuatActivity : AppCompatActivity() {

    private val fmtTanggal = SimpleDateFormat("EEE, dd MMM yyyy", Locale("id", "ID"))
    private val fmtJam = SimpleDateFormat("HH:mm", Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ContextCompat.getColor(this, R.color.inst_bg)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.inst_bg)

        val kode = intent.getStringExtra(EXTRA_KODE).orEmpty()
        val nama = intent.getStringExtra(EXTRA_NAMA).orEmpty()
        val jenjang = intent.getStringExtra(EXTRA_JENJANG).orEmpty()
        val ruang = intent.getStringExtra(EXTRA_RUANG).orEmpty()
        val prodi = intent.getStringExtra(EXTRA_PRODI).orEmpty()
        val jumlah = intent.getIntExtra(EXTRA_JUMLAH, 0)
        val jadwalMulai = intent.getLongExtra(EXTRA_JADWAL_MULAI, 0L)
        val jadwalSelesai = intent.getLongExtra(EXTRA_JADWAL_SELESAI, 0L)
        val pertemuanMulai = intent.getLongArrayExtra(EXTRA_PERTEMUAN_MULAI) ?: LongArray(0)
        val pertemuanSelesai = intent.getLongArrayExtra(EXTRA_PERTEMUAN_SELESAI) ?: LongArray(0)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(ContextCompat.getColor(this@PengajarKelasDibuatActivity, R.color.inst_bg))
        }

        root.addView( UiKit.topBar(this, getString(R.string.inst_pengajar_kelas_dibuat), { finish() }) )

        val (scroll, content) = UiKit.scroll(this, padH = 16, padTop = 8)

        // Sukses
        content.addView(
            UiKit.card(this).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(20), dp(20), dp(20), dp(20))
                addView(
                    UiKit.circleIcon(this@PengajarKelasDibuatActivity, R.drawable.ic_check, Color.WHITE, UiKit.SUCCESS, 64, 30)
                )
                addView(
                    UiKit.tv(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_berhasil), 18f, UiKit.NAVY, true).apply {
                        gravity = Gravity.CENTER
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP, top = 12)
                )
                addView(
                    UiKit.tv(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_berhasil_sub), 13f, UiKit.MUTED).apply {
                        gravity = Gravity.CENTER
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP, top = 6)
                )
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP)
        )

        // Kode kelas
        content.addView(
            UiKit.card(this).apply {
                setPadding(dp(20), dp(20), dp(20), dp(20))
                addView(
                    UiKit.tv(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kode_kelas), 13f, UiKit.MUTED, true).apply {
                        gravity = Gravity.CENTER
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP)
                )
                addView(
                    UiKit.tv(this@PengajarKelasDibuatActivity, kode, 30f, UiKit.NAVY, true).apply {
                        gravity = Gravity.CENTER
                        letterSpacing = 0.18f
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP, top = 8)
                )
                addView(
                    UiKit.tv(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kode_kelas_sub), 12f, UiKit.MUTED).apply {
                        gravity = Gravity.CENTER
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP, top = 6)
                )
                addView(
                    UiKit.outlineButton(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_salin_kode)) {
                        copyCode(kode)
                    }.apply {
                        textSize = 16f
                        layoutParams = LinearLayout.LayoutParams(UiKit.MATCH, dp(64)).also {
                            it.topMargin = dp(14)
                            setPadding(dp(24), 0, dp(24), 0)
                        }
                    },
                    UiKit.params(this@PengajarKelasDibuatActivity, UiKit.MATCH, UiKit.WRAP, top = 12)
                )
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
        )

        // Rincian kelas
        content.addView(
            UiKit.card(this).apply {
                addView(UiKit.sectionBand(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_rincian_kelas)))
                addView(
                    baris(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_nama), nama)
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_jenjang), jenjang)
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_ruang), ruang)
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_kelas_prodi), prodi)
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(
                        this@PengajarKelasDibuatActivity,
                        getString(R.string.inst_pengajar_kelas_jadwal_kelas),
                        if (jadwalMulai > 0) "${fmtTanggal.format(Date(jadwalMulai))} • ${fmtJam.format(Date(jadwalMulai))} - ${fmtJam.format(Date(jadwalSelesai))}" else "-"
                    ).also { tvJadwalKelas = it.getChildAt(1) as TextView }
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(
                        this@PengajarKelasDibuatActivity,
                        getString(R.string.inst_pengajar_kelas_pertemuan),
                        getString(R.string.inst_pengajar_info_pertemuan_terbentuk, jumlah)
                    ).also { tvJumlahPertemuan = it.getChildAt(1) as TextView }
                )
                addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                addView(
                    baris(
                        this@PengajarKelasDibuatActivity,
                        getString(R.string.inst_pengajar_kelas_kapasitas_label),
                        getString(R.string.inst_pengajar_kelas_kapasitas, "30")
                    ).also { tvKapasitas = it.getChildAt(1) as TextView }
                )
            },
            UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
        )

        // Daftar pertemuan
        if (pertemuanMulai.isNotEmpty()) {
            content.addView(
                UiKit.card(this).apply {
                    addView(UiKit.sectionBand(this@PengajarKelasDibuatActivity, getString(R.string.inst_pengajar_daftar_pertemuan)))
                    for (i in pertemuanMulai.indices) {
                        val selesai = if (i < pertemuanSelesai.size) pertemuanSelesai[i] else 0L
                        addView(
                            baris(
                                this@PengajarKelasDibuatActivity,
                                getString(R.string.inst_pengajar_pertemuan_ke, i + 1),
                                "${fmtTanggal.format(Date(pertemuanMulai[i]))} • ${fmtJam.format(Date(pertemuanMulai[i]))} - ${fmtJam.format(Date(selesai))}"
                            )
                        )
                        if (i < pertemuanMulai.lastIndex) addView(UiKit.divider(this@PengajarKelasDibuatActivity))
                    }
                },
                UiKit.params(this, UiKit.MATCH, UiKit.WRAP, top = 12)
            )
        }

        root.addView(scroll, UiKit.scrollParams())

        root.addView(
            UiKit.bottomBar(
                this,
                UiKit.primaryButton(this, getString(R.string.inst_pengajar_selesai) ) { finish() }
            )
        )

        setContentView(root)
        supportActionBar?.hide()
        pantauKelas(kode)
    }

    private var listenerKelas: ListenerRegistration? = null
    private var tvJadwalKelas: TextView? = null
    private var tvJumlahPertemuan: TextView? = null
    private var tvKapasitas: TextView? = null

    /** Jalur cloud → aplikasi: rincian kelas mengikuti perubahan dokumen di Firestore. */
    private fun pantauKelas(kode: String) {
        if (kode.isBlank()) return
        listenerKelas = FirebaseFirestore.getInstance()
            .collection("kelas_institusi")
            .document(kode)
            .addSnapshotListener { snap, _ ->
                if (snap == null || !snap.exists()) return@addSnapshotListener
                val jumlah = (snap.getLong("jumlahPertemuan") ?: 0L).toInt()
                if (jumlah > 0) {
                    tvJumlahPertemuan?.text = getString(R.string.inst_pengajar_info_pertemuan_terbentuk, jumlah)
                }
                val kapasitas = (snap.getLong("capacity") ?: 0L).toInt()
                if (kapasitas > 0) {
                    tvKapasitas?.text = getString(R.string.inst_pengajar_kelas_kapasitas, kapasitas.toString())
                }
                val mulai = snap.getLong("jadwalMulai") ?: 0L
                val selesai = snap.getLong("jadwalSelesai") ?: 0L
                if (mulai > 0 && selesai > mulai) {
                    tvJadwalKelas?.text =
                        "${fmtTanggal.format(Date(mulai))} • ${fmtJam.format(Date(mulai))} - ${fmtJam.format(Date(selesai))}"
                }
            }
    }

    override fun onDestroy() {
        listenerKelas?.remove()
        listenerKelas = null
        super.onDestroy()
    }

    private fun baris(ctx: Context, label: String, value: String): LinearLayout =
        LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            addView(
                UiKit.tv(ctx, label, 13f, UiKit.MUTED),
                UiKit.params(ctx, 0, UiKit.WRAP, weight = 1f)
            )
            addView(
                UiKit.tv(ctx, value, 14f, UiKit.NAVY, true).apply {
                    gravity = Gravity.END
                    maxWidth = dp(200)
                },
                UiKit.params(ctx, UiKit.WRAP, UiKit.WRAP, start = 12)
            )
        }

    private fun copyCode(code: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Kode kelas", code))
        UiKit.toast(this, getString(R.string.inst_pengajar_kode_tersalin))
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        const val EXTRA_KODE = "extra_kode"
        const val EXTRA_NAMA = "extra_nama"
        const val EXTRA_JENJANG = "extra_jenjang"
        const val EXTRA_RUANG = "extra_ruang"
        const val EXTRA_PRODI = "extra_prodi"
        const val EXTRA_JUMLAH = "extra_jumlah"
        const val EXTRA_JADWAL_MULAI = "extra_jadwal_mulai"
        const val EXTRA_JADWAL_SELESAI = "extra_jadwal_selesai"
        const val EXTRA_PERTEMUAN_MULAI = "extra_pertemuan_mulai"
        const val EXTRA_PERTEMUAN_SELESAI = "extra_pertemuan_selesai"
    }
}
