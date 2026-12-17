package com.example.projectmobile

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.example.projectmobile.ui.pengajar.institusi.KelasRepository
import com.example.projectmobile.ui.pengajar.institusi.MateriRepository
import com.example.projectmobile.ui.pengajar.institusi.PengajarKelas
import com.example.projectmobile.ui.pengajar.institusi.PengajarRepositoryProvider
import com.example.projectmobile.ui.pengajar.institusi.TugasRepository
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class PelajarKelasUiModel(
    val id: String = "",
    val namaMataKuliah: String = "",
    val namaKelas: String = "",
    val ruang: String = "",
    val warna: String = "#1D5EFF",
    val dosen: String = "",
    val pertemuanKe: Int = 0,
    val tanggalPertemuan: Long = 0L,
    val topikPertemuan: String = "",
    val progresPersen: Int = -1,
    val jenisInstitusi: String = ""
)

suspend fun List<PengajarKelas>.keUiModel(
    repo: KelasRepository,
    tugasRepo: TugasRepository = PengajarRepositoryProvider.provideTugasRepo(),
    materiRepo: MateriRepository = PengajarRepositoryProvider.provideMateriRepo()
): List<PelajarKelasUiModel> {
    return this.map { pengajarKelas ->
        val kelasObj = repo.kelasById(pengajarKelas.id).firstOrNull()

        // Progress calculation
        val tugasList = tugasRepo.tugasPerKelas(pengajarKelas.id).firstOrNull() ?: emptyList()
        val totalPelajar = pengajarKelas.jumlahPelajar
        val progres = if (tugasList.isEmpty() || totalPelajar <= 0) {
            -1
        } else {
            val totalMengumpulkan = tugasList.sumOf { it.jumlahMengumpulkan }
            val totalMax = tugasList.size * totalPelajar
            if (totalMax > 0) (totalMengumpulkan * 100 / totalMax).coerceIn(0, 100) else -1
        }

        // Topic matching
        val materiList = materiRepo.materiPerKelas(pengajarKelas.id).firstOrNull() ?: emptyList()
        val pKe = kelasObj?.pertemuanKe ?: 0

        val now = System.currentTimeMillis()
        val nextJadwal = kelasObj?.pertemuanJadwal
            ?.filter { it.mulai > 0L }
            ?.minByOrNull { p ->
                when {
                    p.selesai >= now -> p.mulai                 // sedang/akan datang
                    else -> Long.MAX_VALUE / 2 + p.mulai        // sudah lewat
                }
            }
        val jadwalTampil = nextJadwal?.mulai ?: (kelasObj?.tanggalPertemuan ?: 0L)
        val pertemuanLabel = nextJadwal?.ke ?: pKe
        val topik = nextJadwal?.topik?.ifBlank { null }
            ?: materiList.find { it.pertemuanKe == pertemuanLabel }?.judul.orEmpty()

        PelajarKelasUiModel(
            id = pengajarKelas.id,
            namaMataKuliah = pengajarKelas.namaMataKuliah,
            namaKelas = pengajarKelas.namaKelas.ifBlank { pengajarKelas.namaMataKuliah },
            ruang = kelasObj?.ruang.orEmpty().ifBlank { pengajarKelas.ruang },
            warna = pengajarKelas.warna,
            dosen = kelasObj?.dosenPengampu.orEmpty(),
            pertemuanKe = pertemuanLabel,
            tanggalPertemuan = jadwalTampil,
            topikPertemuan = topik,
            progresPersen = progres,
            jenisInstitusi = pengajarKelas.jenisInstitusi
        )
    }
}

fun formatTanggalDenganTahun(timestamp: Long): String {
    if (timestamp <= 0L) return "-"
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
    return sdf.format(Date(timestamp))
}

fun formatJadwalRelatif(context: android.content.Context, timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }

    val isSameDay = now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)

    val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
    val isTomorrow = tomorrow.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            tomorrow.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)

    val timeSdf = SimpleDateFormat("HH:mm", Locale("id", "ID"))
    val timeStr = timeSdf.format(Date(timestamp))

    return when {
        isSameDay -> "${context.getString(R.string.hari_ini)}, $timeStr"
        isTomorrow -> "${context.getString(R.string.besok)}, $timeStr"
        else -> {
            val diffDays = (target.timeInMillis - now.timeInMillis) / (1000 * 60 * 60 * 24)
            if (diffDays in 2..6) {
                val daySdf = SimpleDateFormat("EEEE", Locale("id", "ID"))
                "${daySdf.format(Date(timestamp))}, $timeStr"
            } else {
                val dateSdf = SimpleDateFormat("dd MMM", Locale("id", "ID"))
                "${dateSdf.format(Date(timestamp))}, $timeStr"
            }
        }
    }
}

fun bindPelajarKelasCard(
    cardView: View,
    item: PelajarKelasUiModel,
    onClick: () -> Unit
) {
    val tvNamaMataKuliah = cardView.findViewById<TextView>(R.id.tvNamaMataKuliah)
    val tvDosen = cardView.findViewById<TextView>(R.id.tvDosen)
    val layoutProgress = cardView.findViewById<View>(R.id.layoutProgress)
    val pbPengumpulan = cardView.findViewById<ProgressBar>(R.id.pbPengumpulan)
    val tvPersen = cardView.findViewById<TextView>(R.id.tvPersen)
    val layoutPertemuan = cardView.findViewById<View>(R.id.layoutPertemuan)
    val tvPertemuan = cardView.findViewById<TextView>(R.id.tvPertemuan)
    val layoutJadwal = cardView.findViewById<View>(R.id.layoutJadwal)
    val tvJadwal = cardView.findViewById<TextView>(R.id.tvJadwal)
    val flIconContainer = cardView.findViewById<FrameLayout>(R.id.flIconContainer)
    val ivKelasIcon = cardView.findViewById<ImageView>(R.id.ivKelasIcon)

    tvNamaMataKuliah.text = if (item.jenisInstitusi.isNotBlank() && item.jenisInstitusi != "Mandiri") {
        "${item.namaMataKuliah} ${item.namaKelas}"
    } else {
        item.namaKelas
    }

    val dosenRuang = listOf(item.ruang, item.dosen)
        .filter { it.isNotBlank() }
        .joinToString(" • ")
    if (dosenRuang.isNotBlank()) {
        tvDosen.visibility = View.VISIBLE
        tvDosen.text = dosenRuang
    } else {
        tvDosen.visibility = View.GONE
    }

    if (item.progresPersen >= 0) {
        layoutProgress?.visibility = View.VISIBLE
        pbPengumpulan?.progress = item.progresPersen
        tvPersen?.text = cardView.context.getString(R.string.persen_format, item.progresPersen)
    } else {
        layoutProgress?.visibility = View.GONE
    }

    // Jadwal pertemuan (langsung dari input pengajar di kelas)
    val jamPertemuan = if (item.tanggalPertemuan > 0L) {
        if (item.topikPertemuan.isNotBlank()) {
            cardView.context.getString(R.string.pertemuan_topik_format, item.pertemuanKe, item.topikPertemuan)
        } else {
            cardView.context.getString(R.string.pertemuan_format, item.pertemuanKe)
        }
    } else ""
    if (jamPertemuan.isNotBlank()) {
        layoutPertemuan?.visibility = View.VISIBLE
        tvPertemuan.text = jamPertemuan
    } else {
        layoutPertemuan?.visibility = View.GONE
    }

    if (item.tanggalPertemuan > 0L) {
        layoutJadwal?.visibility = View.VISIBLE
        tvJadwal.text = formatJadwalRelatif(cardView.context, item.tanggalPertemuan)
    } else {
        layoutJadwal?.visibility = View.GONE
    }

    val warnaStr = item.warna.ifBlank { "#1D5EFF" }
    val color = try {
        Color.parseColor(warnaStr)
    } catch (_: Exception) {
        Color.parseColor("#1D5EFF")
    }
    val bg = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 12f * cardView.resources.displayMetrics.density
        setColor(color)
    }
    flIconContainer.background = bg
    ivKelasIcon.setImageResource(R.drawable.ic_book)

    cardView.setOnClickListener { onClick() }
}
