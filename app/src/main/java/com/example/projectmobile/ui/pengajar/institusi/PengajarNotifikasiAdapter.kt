package com.example.projectmobile.ui.pengajar.institusi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.R

class PengajarNotifikasiAdapter(
    private var items: List<NotifikasiPengajar> = emptyList(),
    private val onClick: (NotifikasiPengajar) -> Unit
) : RecyclerView.Adapter<PengajarNotifikasiAdapter.ViewHolder>() {

    fun updateData(newItems: List<NotifikasiPengajar>) {
        items = newItems
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_notifikasi_pengajar, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvJudul.text = item.judul
        holder.tvIsi.text = item.isi
        holder.tvWaktu.text = "1 jam yang lalu" // ponytail: use FormatTanggal
        holder.dotUnread.visibility = if (item.sudahDibaca) View.GONE else View.VISIBLE
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount() = items.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvJudul: TextView = view.findViewById(R.id.tvJudul)
        val tvIsi: TextView = view.findViewById(R.id.tvIsi)
        val tvWaktu: TextView = view.findViewById(R.id.tvWaktu)
        val dotUnread: View = view.findViewById(R.id.dotUnread)
    }
}
