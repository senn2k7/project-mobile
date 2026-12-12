package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.projectmobile.ui.pengajar.institusi.Kuis

class PelajarDaftarKuisAdapter(
    private val onItemClick: (Kuis) -> Unit
) : ListAdapter<Kuis, PelajarDaftarKuisAdapter.ViewHolder>(DiffCallback()) {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvJudul: TextView = view.findViewById(R.id.tvItemKuisJudul)
        val tvMeta: TextView = view.findViewById(R.id.tvItemKuisMeta)
        val tvJadwal: TextView = view.findViewById(R.id.tvItemKuisJadwal)
        val tvStatus: TextView = view.findViewById(R.id.tvItemKuisStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_daftar_kuis_pelajar, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val ctx = holder.itemView.context

        holder.tvJudul.text = item.judul
        holder.tvMeta.text = ctx.getString(R.string.kuis_meta_format, item.jumlahSoal, item.durasiMenit)

        if (item.jadwalMulai > 0L && item.jadwalSelesai > 0L) {
            holder.tvJadwal.visibility = TextView.VISIBLE
            val sdf = SimpleDateFormat("dd MMM, HH.mm", Locale("id", "ID"))
            val mulai = sdf.format(Date(item.jadwalMulai))
            val selesai = sdf.format(Date(item.jadwalSelesai))
            holder.tvJadwal.text = "${ctx.getString(R.string.kuis_jadwal_mulai, mulai)} • ${ctx.getString(R.string.kuis_jadwal_selesai, selesai)}"
        } else {
            holder.tvJadwal.visibility = TextView.GONE
        }

        holder.tvStatus.text = ctx.getString(R.string.kuis_belum_dikerjakan)

        holder.itemView.setOnClickListener { onItemClick(item) }
    }

    class DiffCallback : DiffUtil.ItemCallback<Kuis>() {
        override fun areItemsTheSame(old: Kuis, new: Kuis) = old.id == new.id
        override fun areContentsTheSame(old: Kuis, new: Kuis) = old == new
    }
}
