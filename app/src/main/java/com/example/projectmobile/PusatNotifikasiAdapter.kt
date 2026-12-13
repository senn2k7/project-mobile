package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class PusatNotifikasiAdapter(private val onClick: (NotifikasiItem) -> Unit) :
    ListAdapter<NotifikasiItem, PusatNotifikasiAdapter.Holder>(Diff) {
    object Diff : DiffUtil.ItemCallback<NotifikasiItem>() {
        override fun areItemsTheSame(a: NotifikasiItem, b: NotifikasiItem) = a.id == b.id
        override fun areContentsTheSame(a: NotifikasiItem, b: NotifikasiItem) = a == b
    }
    inner class Holder(v: View) : RecyclerView.ViewHolder(v) {
        private val icon: ImageView = v.findViewById(R.id.ivKategori)
        private val title: TextView = v.findViewById(R.id.tvJudul)
        private val desc: TextView = v.findViewById(R.id.tvDeskripsi)
        private val time: TextView = v.findViewById(R.id.tvWaktu)
        private val dot: View = v.findViewById(R.id.viewDotBelumDibaca)
        private val iconBox: View = v.findViewById(R.id.flIconBox)
        fun bind(item: NotifikasiItem) {
            title.text = item.judul; desc.text = item.deskripsi
            time.text = NotificationStore.relativeTime(item.waktuMillis)
            title.setTypeface(null, if (item.sudahDibaca) android.graphics.Typeface.NORMAL else android.graphics.Typeface.BOLD)
            dot.visibility = if (item.sudahDibaca) View.GONE else View.VISIBLE
            val (res, color) = when (item.kategori) {
                "tugas" -> R.drawable.ic_description to androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_primary)
                "deadline" -> R.drawable.ic_assignment_check to androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_orange)
                "nilai" -> R.drawable.ic_assignment_check to androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_success)
                "materi" -> R.drawable.ic_book to androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_primary)
                else -> R.drawable.ic_bell to androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_primary)
            }
            iconBox.setBackgroundResource(when (item.kategori) {
                "tugas" -> R.drawable.inst_bg_icon_r14
                "deadline" -> R.drawable.inst_bg_icon_r14
                "nilai" -> R.drawable.inst_bg_icon_r14
                "materi" -> R.drawable.inst_bg_icon_r14
                else -> R.drawable.inst_bg_icon_r14
            })
            // Manual tinting since we want to apply tint per background for iconBox too
            (iconBox.background as? android.graphics.drawable.GradientDrawable)?.setColor(color)
            icon.setImageResource(res); icon.setColorFilter(androidx.core.content.ContextCompat.getColor(itemView.context, R.color.inst_white))
            itemView.setOnClickListener { onClick(item) }
        }
    }
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_pusat_notifikasi, parent, false))
    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))
}
