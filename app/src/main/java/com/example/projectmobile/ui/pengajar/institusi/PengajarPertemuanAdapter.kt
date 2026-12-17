package com.example.projectmobile.ui.pengajar.institusi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.PertemuanJadwal
import com.example.projectmobile.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PengajarPertemuanAdapter(
    private val onItemClick: (PertemuanJadwal) -> Unit,
    private val layoutRes: Int = R.layout.item_pertemuan_pengajar
) : ListAdapter<PertemuanJadwal, PengajarPertemuanAdapter.PertemuanViewHolder>(DiffCallback()) {

    private class DiffCallback : DiffUtil.ItemCallback<PertemuanJadwal>() {
        override fun areItemsTheSame(oldItem: PertemuanJadwal, newItem: PertemuanJadwal): Boolean =
            oldItem.ke == newItem.ke

        override fun areContentsTheSame(oldItem: PertemuanJadwal, newItem: PertemuanJadwal): Boolean =
            oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PertemuanViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(layoutRes, parent, false)
        return PertemuanViewHolder(view)
    }

    override fun onBindViewHolder(holder: PertemuanViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PertemuanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvPertemuanTitle)
        private val tvJadwal: TextView = itemView.findViewById(R.id.tvPertemuanJadwal)
        private val tvPresensi: TextView = itemView.findViewById(R.id.tvPertemuanPresensi)
        private val tvTopik: TextView = itemView.findViewById(R.id.tvPertemuanTopik)

        fun bind(pertemuan: PertemuanJadwal) {
            tvTitle.text = "Pertemuan ${pertemuan.ke}"
            tvJadwal.text = if (pertemuan.mulai > 0) {
                "${formatTanggal(pertemuan.mulai)} • ${formatJam(pertemuan.mulai)}-${formatJam(pertemuan.selesai)}"
            } else {
                "Jadwal belum diisi"
            }
            tvPresensi.text = if (pertemuan.sudahPresensi) "Sudah presensi" else "Belum presensi"
            tvTopik.text = when {
                pertemuan.topik.isNotBlank() -> "Topik: ${pertemuan.topik}"
                pertemuan.lampiranNama.isNotBlank() -> pertemuan.lampiranNama
                else -> ""
            }
            itemView.setOnClickListener { onItemClick(pertemuan) }
        }

        private fun formatTanggal(millis: Long): String =
            SimpleDateFormat("EEE, d MMM yyyy", Locale("id", "ID")).format(Date(millis))

        private fun formatJam(millis: Long): String =
            SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(millis))
    }
}
