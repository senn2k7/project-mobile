package com.example.projectmobile

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.ui.pengajar.institusi.AktivitasItemUi
import com.example.projectmobile.ui.pengajar.institusi.FormatTanggal
import com.example.projectmobile.ui.pengajar.institusi.JenisAktivitas
import com.example.projectmobile.ui.pengajar.institusi.StatusAktivitas

sealed class AktivitasRow {
    data class Header(val title: String) : AktivitasRow()
    data class Item(val item: AktivitasItemUi) : AktivitasRow()
}

class PelajarAktivitasAdapter(
    private val onItemClick: (AktivitasItemUi) -> Unit
) : ListAdapter<AktivitasRow, RecyclerView.ViewHolder>(DiffCallback()) {

    companion object {
        private const val VIEW_TYPE_HEADER = 1
        private const val VIEW_TYPE_ITEM = 2
    }

    class DiffCallback : DiffUtil.ItemCallback<AktivitasRow>() {
        override fun areItemsTheSame(oldItem: AktivitasRow, newItem: AktivitasRow): Boolean {
            return when {
                oldItem is AktivitasRow.Header && newItem is AktivitasRow.Header -> oldItem.title == newItem.title
                oldItem is AktivitasRow.Item && newItem is AktivitasRow.Item -> oldItem.item.id == newItem.item.id
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: AktivitasRow, newItem: AktivitasRow): Boolean = oldItem == newItem
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is AktivitasRow.Header -> VIEW_TYPE_HEADER
            is AktivitasRow.Item -> VIEW_TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_HEADER) {
            HeaderViewHolder(inflater.inflate(R.layout.item_aktivitas_group_header, parent, false))
        } else {
            ItemViewHolder(inflater.inflate(R.layout.item_aktivitas_pelajar_institusi, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = getItem(position)
        if (holder is HeaderViewHolder && row is AktivitasRow.Header) {
            holder.tvHeaderTitle.text = row.title
        } else if (holder is ItemViewHolder && row is AktivitasRow.Item) {
            holder.bind(row.item, onItemClick)
        }
    }

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvHeaderTitle: TextView = itemView.findViewById(R.id.tvHeaderTitle)
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val badgeContainer: FrameLayout = itemView.findViewById(R.id.badgeContainer)
        private val ivBadgeIcon: ImageView = itemView.findViewById(R.id.ivBadgeIcon)
        private val tvJudul: TextView = itemView.findViewById(R.id.tvJudul)
        private val tvMataKuliah: TextView = itemView.findViewById(R.id.tvMataKuliah)
        private val tvKeterangan: TextView = itemView.findViewById(R.id.tvKeterangan)
        private val tvStatusChip: TextView = itemView.findViewById(R.id.tvStatusChip)

        fun bind(item: AktivitasItemUi, onClick: (AktivitasItemUi) -> Unit) {
            val ctx = itemView.context
            tvJudul.text = item.judul
            tvMataKuliah.text = item.mataKuliah

            // Badge color & icon mapping
            val (badgeColorRes, iconRes) = when (item.jenisTampil) {
                JenisAktivitas.TUGAS -> Pair(R.color.inst_primary, R.drawable.ic_description)
                JenisAktivitas.KUIS -> Pair(R.color.inst_purple, R.drawable.ic_assignment_check)
                JenisAktivitas.MATERI -> Pair(R.color.inst_orange, R.drawable.ic_book)
                JenisAktivitas.NILAI -> Pair(R.color.inst_success, R.drawable.ic_assignment_check) // TAFSIRAN
            }
            badgeContainer.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, badgeColorRes))
            ivBadgeIcon.setImageResource(iconRes)

            // Deadline / Keterangan (hanya untuk item belum selesai dengan tenggat)
            val belumSelesai = when (item.statusItem) {
                StatusAktivitas.BELUM_DIKERJAKAN,
                StatusAktivitas.TERLAMBAT,
                StatusAktivitas.BELUM_DIPELAJARI -> true
                StatusAktivitas.MENUNGGU_PENILAIAN,
                StatusAktivitas.SELESAI,
                StatusAktivitas.SUDAH_DIPELAJARI,
                StatusAktivitas.NILAI -> false
            }
            if (belumSelesai && item.tenggat > 0L) {
                tvKeterangan.visibility = View.VISIBLE
                tvKeterangan.text = ctx.getString(R.string.aktivitas_tenggat_format, FormatTanggal.formatLengkap(item.tenggat))
            } else {
                tvKeterangan.visibility = View.GONE
            }

            // Status chip mapping
            val (bgRes, textColRes, statusText) = when (item.statusItem) {
                StatusAktivitas.BELUM_DIKERJAKAN -> Triple(R.drawable.inst_bg_chip_status_red, R.color.inst_status_red, ctx.getString(R.string.aktivitas_status_belum_dikerjakan))
                StatusAktivitas.TERLAMBAT -> Triple(R.drawable.inst_bg_chip_status_red, R.color.inst_status_red, ctx.getString(R.string.aktivitas_status_terlambat))
                StatusAktivitas.MENUNGGU_PENILAIAN -> Triple(R.drawable.inst_bg_chip_status_wait, R.color.inst_status_wait, ctx.getString(R.string.aktivitas_status_menunggu))
                StatusAktivitas.SELESAI -> Triple(R.drawable.inst_bg_chip_status_done, R.color.inst_success, ctx.getString(R.string.aktivitas_status_selesai))
                StatusAktivitas.BELUM_DIPELAJARI -> Triple(R.drawable.inst_bg_chip_status_muted, R.color.inst_muted, ctx.getString(R.string.aktivitas_status_belum_dipelajari))
                StatusAktivitas.SUDAH_DIPELAJARI -> Triple(R.drawable.inst_bg_chip_status_done, R.color.inst_success, ctx.getString(R.string.aktivitas_status_sudah_dipelajari))
                StatusAktivitas.NILAI -> Triple(R.drawable.inst_bg_chip_info, R.color.inst_primary, ctx.getString(R.string.aktivitas_nilai_format, item.nilai ?: 0))
            }

            tvStatusChip.setBackgroundResource(bgRes)
            tvStatusChip.setTextColor(ContextCompat.getColor(ctx, textColRes))
            tvStatusChip.text = statusText

            itemView.setOnClickListener { onClick(item) }
        }
    }
}
