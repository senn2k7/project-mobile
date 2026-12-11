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
import com.example.projectmobile.ui.pengajar.institusi.NotifikasiPelajar
import com.example.projectmobile.ui.pengajar.institusi.TipeNotifikasiPelajar
import java.text.SimpleDateFormat
import java.util.Locale

sealed class NotifikasiRow {
    data class Header(val title: String, val key: String) : NotifikasiRow()
    data class Item(val notification: NotifikasiPelajar) : NotifikasiRow()
}

class PelajarNotifikasiAdapter(
    private val onItemClick: (NotifikasiPelajar) -> Unit
) : ListAdapter<NotifikasiRow, RecyclerView.ViewHolder>(DiffCallback()) {

    companion object {
        private const val VIEW_TYPE_HEADER = 1
        private const val VIEW_TYPE_ITEM = 2
        private val JAM_FORMAT = SimpleDateFormat("HH.mm", Locale("id", "ID"))
    }

    class DiffCallback : DiffUtil.ItemCallback<NotifikasiRow>() {
        override fun areItemsTheSame(oldItem: NotifikasiRow, newItem: NotifikasiRow): Boolean {
            return when {
                oldItem is NotifikasiRow.Header && newItem is NotifikasiRow.Header -> oldItem.key == newItem.key
                oldItem is NotifikasiRow.Item && newItem is NotifikasiRow.Item -> oldItem.notification.id == newItem.notification.id
                else -> false
            }
        }

        override fun areContentsTheSame(oldItem: NotifikasiRow, newItem: NotifikasiRow): Boolean = oldItem == newItem
    }

    override fun getItemViewType(position: Int): Int {
        return when (getItem(position)) {
            is NotifikasiRow.Header -> VIEW_TYPE_HEADER
            is NotifikasiRow.Item -> VIEW_TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_HEADER) {
            HeaderViewHolder(inflater.inflate(R.layout.item_notifikasi_group_header, parent, false))
        } else {
            ItemViewHolder(inflater.inflate(R.layout.item_notifikasi_pelajar, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = getItem(position)
        if (holder is HeaderViewHolder && row is NotifikasiRow.Header) {
            holder.tvHeaderTitle.text = row.title
        } else if (holder is ItemViewHolder && row is NotifikasiRow.Item) {
            holder.bind(row.notification, onItemClick)
        }
    }

    class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvHeaderTitle: TextView = itemView.findViewById(R.id.tvHeaderTitle)
    }

    class ItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val rootContent: View = itemView
        private val iconBox: FrameLayout = itemView.findViewById(R.id.iconBox)
        private val ivIcon: ImageView = itemView.findViewById(R.id.ivIcon)
        private val tvJudul: TextView = itemView.findViewById(R.id.tvJudul)
        private val tvWaktu: TextView = itemView.findViewById(R.id.tvWaktu)
        private val viewDot: View = itemView.findViewById(R.id.viewDot)
        private val tvBody: TextView = itemView.findViewById(R.id.tvBody)

        fun bind(item: NotifikasiPelajar, onClick: (NotifikasiPelajar) -> Unit) {
            val ctx = itemView.context

            tvJudul.text = item.judul
            tvBody.text = item.isi
            tvWaktu.text = JAM_FORMAT.format(java.util.Date(item.createdAt))

            val iconRes = when (item.tipe) {
                TipeNotifikasiPelajar.TUGAS_BARU -> R.drawable.ic_description
                TipeNotifikasiPelajar.PENGINGAT_DEADLINE -> R.drawable.ic_calendar_clock
                TipeNotifikasiPelajar.NILAI_KELUAR -> R.drawable.ic_check_circle
                TipeNotifikasiPelajar.KUIS_BARU -> R.drawable.ic_nav_clipboard
                TipeNotifikasiPelajar.PENGUMUMAN_KELAS -> R.drawable.ic_megaphone
                TipeNotifikasiPelajar.MATERI_BARU -> R.drawable.ic_book
            }

            val colorRes = when (item.tipe) {
                TipeNotifikasiPelajar.TUGAS_BARU -> R.color.inst_primary
                TipeNotifikasiPelajar.PENGINGAT_DEADLINE -> R.color.inst_orange
                TipeNotifikasiPelajar.NILAI_KELUAR -> R.color.inst_success
                TipeNotifikasiPelajar.KUIS_BARU -> R.color.inst_purple
                TipeNotifikasiPelajar.PENGUMUMAN_KELAS -> R.color.inst_navy
                TipeNotifikasiPelajar.MATERI_BARU -> R.color.inst_primary
            }

            ivIcon.setImageResource(iconRes)
            iconBox.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, colorRes))
            // ikon putih di atas latar berwarna
            ivIcon.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.inst_white))

            if (item.sudahDibaca) {
                rootContent.setBackgroundResource(R.drawable.inst_bg_notif_card_read)
                viewDot.visibility = View.GONE
                tvJudul.setTextColor(ContextCompat.getColor(ctx, R.color.inst_muted))
                tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.inst_hint))
            } else {
                rootContent.setBackgroundResource(R.drawable.inst_bg_notif_card_unread)
                viewDot.visibility = View.VISIBLE
                tvJudul.setTextColor(ContextCompat.getColor(ctx, R.color.inst_navy))
                tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.inst_muted))
            }

            itemView.setOnClickListener { onClick(item) }
        }
    }
}
