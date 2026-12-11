package com.example.projectmobile

import android.os.Bundle
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.PelajarNotifikasiLogic
import com.example.projectmobile.ui.pengajar.institusi.TipeNotifikasiPelajar

class NotifikasiDetailInstitusiActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val EXTRA_NOTIF_TITLE = "extra_notif_title"
        const val EXTRA_NOTIF_BODY = "extra_notif_body"
        const val EXTRA_NOTIF_TYPE = "extra_notif_type"
        const val EXTRA_NOTIF_TIME = "extra_notif_time"
        const val EXTRA_NOTIF_READ = "extra_notif_read"
    }

    private lateinit var tvHeaderTitle: TextView
    private lateinit var btnBack: ImageView
    private lateinit var tvJudul: TextView
    private lateinit var tvWaktu: TextView
    private lateinit var tvBody: TextView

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
        bindViews()
        bindData()
    }

    private fun bindViews() {
        tvHeaderTitle = findViewById(R.id.tvHeaderTitle)
        btnBack = findViewById(R.id.btnBack)
        tvJudul = findViewById(R.id.tvJudul)
        tvWaktu = findViewById(R.id.tvWaktu)
        tvBody = findViewById(R.id.tvBody)

        btnBack.setOnClickListener { finish() }
    }

    private fun bindData() {
        val title = intent.getStringExtra(EXTRA_NOTIF_TITLE) ?: ""
        val body = intent.getStringExtra(EXTRA_NOTIF_BODY) ?: ""
        val time = intent.getLongExtra(EXTRA_NOTIF_TIME, 0L)
        val type = intent.getStringExtra(EXTRA_NOTIF_TYPE) ?: ""

        tvJudul.text = title
        tvHeaderTitle.text = title
        tvBody.text = body

        // Metadata: label grup waktu + jam format "HH.mm"
        val now = System.currentTimeMillis()
        val createdStart = PelajarNotifikasiLogic.startOfDay(time)
        val todayStart = PelajarNotifikasiLogic.startOfDay(now)
        val yesterdayStart = PelajarNotifikasiLogic.startOfDayMinusDays(todayStart, 1)
        val groupLabel = when (createdStart) {
            todayStart -> getString(R.string.notifikasi_group_hari_ini)
            yesterdayStart -> getString(R.string.notifikasi_group_kemarin)
            else -> FormatTanggal.formatTanggalOnly(time)
        }

        val jam = java.text.SimpleDateFormat("HH.mm", java.util.Locale("id", "ID"))
            .format(java.util.Date(time))
        tvWaktu.text = getString(R.string.notifikasi_meta_format, groupLabel, jam)

        // Warna ikon per tipe (enum, bukan cek string judul)
        val notifType = runCatching { TipeNotifikasiPelajar.valueOf(type) }.getOrNull()
        val iconBox = findViewById<FrameLayout>(R.id.iconBox)
        val ivIcon = findViewById<ImageView>(R.id.ivIcon)
        val iconRes = when (notifType) {
            TipeNotifikasiPelajar.TUGAS_BARU -> R.drawable.ic_description
            TipeNotifikasiPelajar.PENGINGAT_DEADLINE -> R.drawable.ic_calendar_clock
            TipeNotifikasiPelajar.NILAI_KELUAR -> R.drawable.ic_check_circle
            TipeNotifikasiPelajar.KUIS_BARU -> R.drawable.ic_nav_clipboard
            TipeNotifikasiPelajar.PENGUMUMAN_KELAS -> R.drawable.ic_megaphone
            TipeNotifikasiPelajar.MATERI_BARU -> R.drawable.ic_book
            null -> R.drawable.ic_description
        }
        val colorRes = when (notifType) {
            TipeNotifikasiPelajar.TUGAS_BARU -> R.color.inst_primary
            TipeNotifikasiPelajar.PENGINGAT_DEADLINE -> R.color.inst_orange
            TipeNotifikasiPelajar.NILAI_KELUAR -> R.color.inst_success
            TipeNotifikasiPelajar.KUIS_BARU -> R.color.inst_purple
            TipeNotifikasiPelajar.PENGUMUMAN_KELAS -> R.color.inst_navy
            TipeNotifikasiPelajar.MATERI_BARU -> R.color.inst_primary
            null -> R.color.inst_primary
        }
        ivIcon.setImageResource(iconRes)
        iconBox.backgroundTintList =
            android.content.res.ColorStateList.valueOf(ContextCompat.getColor(this, colorRes))
        ivIcon.imageTintList =
            android.content.res.ColorStateList.valueOf(ContextCompat.getColor(this, R.color.inst_white))
    }
}
