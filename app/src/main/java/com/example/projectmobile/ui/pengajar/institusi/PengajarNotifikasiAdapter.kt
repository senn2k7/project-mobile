package com.example.projectmobile.ui.pengajar.institusi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.R

class PengajarNotifikasiAdapter(
    private val onClick: (NotifikasiPengajar) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed class Row {
        data class Header(val title: String, val key: Long) : Row()
        data class Item(val notification: NotifikasiPengajar) : Row()
    }

    private var rows: List<Row> = emptyList()

    fun updateData(groups: List<PengajarNotifGroup>) {
        val newRows = mutableListOf<Row>()
        for (group in groups) {
            val title = when (group.tipeGrup) {
                TipeGrupNotif.HARI_INI -> "Hari Ini"
                TipeGrupNotif.KEMARIN -> "Kemarin"
                TipeGrupNotif.TANGGAL -> FormatTanggal.formatTanggalOnly(group.dateStartMillis)
            }
            newRows.add(Row.Header(title, group.dateStartMillis))
            newRows.addAll(group.items.map { Row.Item(it) })
        }
        this.rows = newRows
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is Row.Header -> 0
        is Row.Item -> 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            0 -> HeaderViewHolder(inflater.inflate(R.layout.item_notifikasi_group_header, parent, false))
            else -> ItemViewHolder(inflater.inflate(R.layout.item_notifikasi_pengajar, parent, false), onClick)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Header -> (holder as HeaderViewHolder).bind(row)
            is Row.Item -> (holder as ItemViewHolder).bind(row.notification)
        }
    }

    override fun getItemCount() = rows.size

    class HeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val tvTitle: TextView = view.findViewById(R.id.tvHeaderTitle)
        fun bind(header: Row.Header) { tvTitle.text = header.title }
    }

    class ItemViewHolder(
        view: View,
        private val onClick: (NotifikasiPengajar) -> Unit
    ) : RecyclerView.ViewHolder(view) {
        val tvJudul: TextView = view.findViewById(R.id.tvJudul)
        val tvIsi: TextView = view.findViewById(R.id.tvIsi)
        val tvWaktu: TextView = view.findViewById(R.id.tvWaktu)
        val dotUnread: View = view.findViewById(R.id.dotUnread)
        fun bind(item: NotifikasiPengajar) {
            tvJudul.text = item.judul
            tvIsi.text = item.isi
            tvWaktu.text = "1 jam yang lalu" // ponytail: use FormatTanggal
            dotUnread.visibility = if (item.sudahDibaca) View.GONE else View.VISIBLE
            itemView.setOnClickListener { onClick(item) }
        }
    }
}
