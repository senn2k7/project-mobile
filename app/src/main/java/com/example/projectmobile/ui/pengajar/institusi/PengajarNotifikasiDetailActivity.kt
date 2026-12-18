package com.example.projectmobile.ui.pengajar.institusi

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.projectmobile.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PengajarNotifikasiDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_NOTIF_TITLE = "extra_notif_title"
        const val EXTRA_NOTIF_BODY = "extra_notif_body"
        const val EXTRA_NOTIF_TYPE = "extra_notif_type"
        const val EXTRA_NOTIF_TIME = "extra_notif_time"
        const val EXTRA_NOTIF_SUMBER_ID = "extra_notif_sumber_id"
        const val EXTRA_NOTIF_KELAS_ID = "extra_notif_kelas_id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bg = ContextCompat.getColor(this, R.color.inst_bg)
        window.statusBarColor = bg
        window.navigationBarColor = bg

        val notifId = intent.getStringExtra(EXTRA_NOTIF_ID)
        if (notifId.isNullOrBlank()) {
            finish()
            return
        }

        setContentView(R.layout.activity_notifikasi_detail_institusi)

        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        val title = intent.getStringExtra(EXTRA_NOTIF_TITLE).orEmpty()
        val body = intent.getStringExtra(EXTRA_NOTIF_BODY).orEmpty()
        val time = intent.getLongExtra(EXTRA_NOTIF_TIME, 0L)
        val type = intent.getStringExtra(EXTRA_NOTIF_TYPE).orEmpty()

        findViewById<TextView>(R.id.tvHeaderTitle).text = title
        findViewById<TextView>(R.id.tvJudul).text = title
        findViewById<TextView>(R.id.tvBody).text = body

        val now = System.currentTimeMillis()
        val createdStart = PelajarNotifikasiLogic.startOfDay(time)
        val todayStart = PelajarNotifikasiLogic.startOfDay(now)
        val yesterdayStart = PelajarNotifikasiLogic.startOfDayMinusDays(todayStart, 1)
        val groupLabel = when (createdStart) {
            todayStart -> getString(R.string.notifikasi_group_hari_ini)
            yesterdayStart -> getString(R.string.notifikasi_group_kemarin)
            else -> FormatTanggal.formatTanggalOnly(time)
        }
        val jam = SimpleDateFormat("HH.mm", Locale("id", "ID")).format(Date(time))
        findViewById<TextView>(R.id.tvWaktu).text = getString(R.string.notifikasi_meta_format, groupLabel, jam)

        val notifType = runCatching { TipeNotifikasiPengajar.valueOf(type) }.getOrNull()
        val sumberId = intent.getStringExtra(EXTRA_NOTIF_SUMBER_ID).orEmpty()
        val kelasId = intent.getStringExtra(EXTRA_NOTIF_KELAS_ID).orEmpty()

        val iconRes = when (notifType) {
            TipeNotifikasiPengajar.TUGAS_BARU -> R.drawable.ic_description
            TipeNotifikasiPengajar.PENGINGAT_DEADLINE -> R.drawable.ic_calendar_clock
            TipeNotifikasiPengajar.TUGAS_DIKUMPULKAN -> R.drawable.ic_assignment_check
            TipeNotifikasiPengajar.NILAI_DIBUTUHKAN -> R.drawable.ic_check_circle
            TipeNotifikasiPengajar.PENGUMUMAN_KELAS -> R.drawable.ic_megaphone
            TipeNotifikasiPengajar.MATERI_BARU -> R.drawable.ic_book
            null -> R.drawable.ic_description
        }
        val colorRes = when (notifType) {
            TipeNotifikasiPengajar.TUGAS_BARU -> R.color.inst_primary
            TipeNotifikasiPengajar.PENGINGAT_DEADLINE -> R.color.inst_orange
            TipeNotifikasiPengajar.TUGAS_DIKUMPULKAN -> R.color.inst_purple
            TipeNotifikasiPengajar.NILAI_DIBUTUHKAN -> R.color.inst_success
            TipeNotifikasiPengajar.PENGUMUMAN_KELAS -> R.color.inst_navy
            TipeNotifikasiPengajar.MATERI_BARU -> R.color.inst_primary
            null -> R.color.inst_primary
        }

        val iconBox = findViewById<FrameLayout>(R.id.iconBox)
        val ivIcon = findViewById<ImageView>(R.id.ivIcon)
        ivIcon.setImageResource(iconRes)
        iconBox.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, colorRes))
        ivIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.inst_white))

        setupContextualActions(notifType, sumberId, kelasId)
    }

    private fun setupContextualActions(notifType: TipeNotifikasiPengajar?, sumberId: String, kelasId: String) {
        if (sumberId.isBlank() && notifType != TipeNotifikasiPengajar.PENGUMUMAN_KELAS) return

        val btnBukaTugas = findViewById<TextView>(R.id.btnBukaTugas)
        val btnLihatPengumpulan = findViewById<TextView>(R.id.btnLihatPengumpulan)
        val btnLihatNilai = findViewById<TextView>(R.id.btnLihatNilai)
        val btnBukaKelas = findViewById<TextView>(R.id.btnBukaKelas)

        when (notifType) {
            TipeNotifikasiPengajar.PENGUMUMAN_KELAS -> {
                btnBukaKelas.visibility = View.VISIBLE
                btnBukaKelas.text = getString(R.string.notifikasi_buka_pengumuman)
                btnBukaKelas.setOnClickListener {
                    startActivity(
                        Intent(this, PengajarDetailPengumumanActivity::class.java).apply {
                            putExtra(PengajarDetailPengumumanActivity.EXTRA_PENGUMUMAN_ID, sumberId)
                            putExtra(PengajarDetailPengumumanActivity.EXTRA_JUDUL, intent.getStringExtra(EXTRA_NOTIF_TITLE))
                            putExtra(PengajarDetailPengumumanActivity.EXTRA_ISI, intent.getStringExtra(EXTRA_NOTIF_BODY))
                            putExtra(PengajarDetailPengumumanActivity.EXTRA_TANGGAL, intent.getLongExtra(EXTRA_NOTIF_TIME, 0L))
                        }
                    )
                }
            }

            TipeNotifikasiPengajar.TUGAS_BARU,
            TipeNotifikasiPengajar.PENGINGAT_DEADLINE -> {
                btnBukaTugas.visibility = View.VISIBLE
                btnBukaTugas.setOnClickListener {
                    startActivity(
                        Intent(this, PengajarDetailTugasActivity::class.java).apply {
                            putExtra(PengajarDetailTugasActivity.EXTRA_TUGAS_ID, sumberId)
                            putExtra(PengajarDetailTugasActivity.EXTRA_KELAS_ID, kelasId)
                        }
                    )
                }
            }

            TipeNotifikasiPengajar.TUGAS_DIKUMPULKAN -> {
                btnLihatPengumpulan.visibility = View.VISIBLE
                btnLihatPengumpulan.setOnClickListener {
                    startActivity(
                        Intent(this, PengajarPengumpulanTugasActivity::class.java).apply {
                            putExtra(PengajarPengumpulanTugasActivity.EXTRA_TUGAS_ID, sumberId)
                        }
                    )
                }
            }

            TipeNotifikasiPengajar.NILAI_DIBUTUHKAN -> {
                if (kelasId.isNotBlank()) {
                    btnLihatNilai.visibility = View.VISIBLE
                    btnLihatNilai.setOnClickListener {
                        startActivity(
                            Intent(this, PengajarNilaiHasilKuisActivity::class.java).apply {
                                putExtra(PengajarNilaiHasilKuisActivity.EXTRA_KELAS_ID, kelasId)
                                putExtra(PengajarNilaiHasilKuisActivity.EXTRA_KUIS_ID, sumberId)
                            }
                        )
                    }
                }
            }

            TipeNotifikasiPengajar.MATERI_BARU -> {
                if (kelasId.isNotBlank()) {
                    btnBukaKelas.text = getString(R.string.notifikasi_buka_materi)
                    btnBukaKelas.visibility = View.VISIBLE
                    btnBukaKelas.setOnClickListener {
                        val materiId = sumberId.split("_").lastOrNull() ?: sumberId
                        startActivity(
                            Intent(this, PengajarDetailMateriActivity::class.java).apply {
                                putExtra(PengajarDetailMateriActivity.EXTRA_KELAS_ID, kelasId)
                                putExtra(PengajarDetailMateriActivity.EXTRA_MATERI_ID, materiId)
                            }
                        )
                    }
                }
            }

            else -> Unit
        }
    }
}
