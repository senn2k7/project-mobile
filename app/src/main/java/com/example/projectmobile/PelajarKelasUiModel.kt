package com.example.projectmobile

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.KelasRepository
import com.example.projectmobile.ui.pengajar.institusi.PengajarKelas
import kotlinx.coroutines.flow.firstOrNull

data class PelajarKelasUiModel(
    val id: String = "",
    val namaMataKuliah: String = "",
    val warna: String = "#1D5EFF",
    val dosen: String = "",
    val pertemuanKe: Int = 0,
    val tanggalPertemuan: Long = 0L
)

suspend fun List<PengajarKelas>.keUiModel(repo: KelasRepository): List<PelajarKelasUiModel> {
    return this.map { pengajarKelas ->
        val kelasObj = repo.kelasById(pengajarKelas.id).firstOrNull()
        PelajarKelasUiModel(
            id = pengajarKelas.id,
            namaMataKuliah = pengajarKelas.namaMataKuliah,
            warna = pengajarKelas.warna,
            dosen = kelasObj?.dosenPengampu.orEmpty(),
            pertemuanKe = kelasObj?.pertemuanKe ?: 0,
            tanggalPertemuan = kelasObj?.tanggalPertemuan ?: 0L
        )
    }
}

fun bindPelajarKelasCard(
    cardView: View,
    item: PelajarKelasUiModel,
    onClick: () -> Unit
) {
    val tvNamaMataKuliah = cardView.findViewById<TextView>(R.id.tvNamaMataKuliah)
    val tvDosen = cardView.findViewById<TextView>(R.id.tvDosen)
    val tvPertemuan = cardView.findViewById<TextView>(R.id.tvPertemuan)
    val tvJadwal = cardView.findViewById<TextView>(R.id.tvJadwal)
    val flIconContainer = cardView.findViewById<FrameLayout>(R.id.flIconContainer)
    val ivKelasIcon = cardView.findViewById<ImageView>(R.id.ivKelasIcon)

    tvNamaMataKuliah.text = item.namaMataKuliah

    if (item.dosen.isNotBlank()) {
        tvDosen.visibility = View.VISIBLE
        tvDosen.text = item.dosen
    } else {
        tvDosen.visibility = View.GONE
    }

    if (item.pertemuanKe > 0) {
        tvPertemuan.visibility = View.VISIBLE
        tvPertemuan.text = cardView.context.getString(R.string.pertemuan_format, item.pertemuanKe)
    } else {
        tvPertemuan.visibility = View.GONE
    }

    if (item.tanggalPertemuan > 0L) {
        tvJadwal.visibility = View.VISIBLE
        tvJadwal.text = FormatTanggal.formatTanpaTahun(item.tanggalPertemuan)
        val density = cardView.resources.displayMetrics.density
        val clockDrawable = ContextCompat.getDrawable(cardView.context, R.drawable.ic_clock)?.mutate()
        clockDrawable?.setBounds(0, 0, (14 * density).toInt(), (14 * density).toInt())
        if (clockDrawable != null) {
            DrawableCompat.setTint(clockDrawable, Color.parseColor("#7186A5"))
        }
        tvJadwal.setCompoundDrawables(clockDrawable, null, null, null)
        tvJadwal.compoundDrawablePadding = (4 * density).toInt()
    } else {
        tvJadwal.visibility = View.GONE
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
