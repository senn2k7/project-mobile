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
    private val onItemClick: (PertemuanJadwal) -> Unit = {}
) : ListAdapter<PertemuanJadwal, PengajarPertemuanAdapter.PertemuanViewHolder>(DiffCallback()) {

    class DiffCallback : DiffUtil.ItemCallback<PertemuanJadwal>() {
        override fun areItemsTheSame(oldItem: PertemuanJadwal, newItem: PertemuanJadwal): Boolean = oldItem.ke == newItem.ke
        override fun areContentsTheSame(oldItem: PertemuanJadwal, newItem: PertemuanJadwal): Boolean = oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PertemuanViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_pertemuan_pengajar, parent, false)
        return PertemuanViewHolder(view)
    }

    override fun onBindViewHolder(holder: PertemuanViewHolder, position: Int) {
        holder.bind(getItem(position), onItemClick)
    }

    class PertemuanViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvPertemuanTitle)
        private val tvJadwal: TextView = itemView.findViewById(R.id.tvPertemuanJadwal)

        fun bind(pertemuan: PertemuanJadwal, onItemClick: (PertemuanJadwal) -> Unit) {
            tvTitle.text = "Pertemuan ${pertemuan.ke}"
            tvJadwal.text = if (pertemuan.mulai > 0) {
                "${formatTanggal(pertemuan.mulai)} • ${formatJam(pertemuan.mulai)}-${formatJam(pertemuan.selesai)}"
            } else {
                "Jadwal belum diisi"
            }
            itemView.setOnClickListener { onItemClick(pertemuan) }
        }

        private fun formatTanggal(millis: Long): String =
            SimpleDateFormat("EEE, d MMM yyyy", Locale("id", "ID")).format(Date(millis))

        private fun formatJam(millis: Long): String =
            SimpleDateFormat("HH:mm", Locale("id", "ID")).format(Date(millis))
    }
}
