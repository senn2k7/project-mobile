package com.example.projectmobile.ui.pengajar.institusi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.projectmobile.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PengajarDiskusiAdapter(
    private val currentUserId: String
) : ListAdapter<PesanDiskusi, RecyclerView.ViewHolder>(DiffCallback) {

    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    companion object DiffCallback : DiffUtil.ItemCallback<PesanDiskusi>() {
        override fun areItemsTheSame(oldItem: PesanDiskusi, newItem: PesanDiskusi): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PesanDiskusi, newItem: PesanDiskusi): Boolean {
            return oldItem == newItem
        }
    }

    private fun inisial(nama: String): String {
        return nama.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
    }

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).pengirimId == currentUserId) {
            R.layout.item_pesan_diskusi_pengajar_saya
        } else {
            R.layout.item_pesan_diskusi_pengajar_orang_lain
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        return if (viewType == R.layout.item_pesan_diskusi_pengajar_saya) {
            PesanSayaViewHolder(view)
        } else {
            PesanOrangLainViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val pesan = getItem(position)
        when (holder) {
            is PesanSayaViewHolder -> holder.bind(pesan)
            is PesanOrangLainViewHolder -> holder.bind(pesan)
        }
    }

    inner class PesanSayaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvPesan: TextView = itemView.findViewById(R.id.tvPesan)
        private val tvKodeSnippet: TextView = itemView.findViewById(R.id.tvKodeSnippet)
        private val tvWaktu: TextView = itemView.findViewById(R.id.tvWaktu)

        fun bind(model: PesanDiskusi) {
            tvPesan.text = model.teks
            if (model.isKode) {
                tvKodeSnippet.visibility = View.VISIBLE
                tvKodeSnippet.text = model.teks
            } else {
                tvKodeSnippet.visibility = View.GONE
            }
            tvWaktu.text = timeFormat.format(Date(model.waktu))
        }
    }

    inner class PesanOrangLainViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvAvatar: TextView = itemView.findViewById(R.id.tvAvatar)
        private val tvNamaPengirim: TextView = itemView.findViewById(R.id.tvNamaPengirim)
        private val tvPesan: TextView = itemView.findViewById(R.id.tvPesan)
        private val tvKodeSnippet: TextView = itemView.findViewById(R.id.tvKodeSnippet)
        private val tvWaktu: TextView = itemView.findViewById(R.id.tvWaktu)

        fun bind(model: PesanDiskusi) {
            tvAvatar.text = inisial(model.namaPengirim)
            tvNamaPengirim.text = model.namaPengirim
            tvPesan.text = model.teks
            if (model.isKode) {
                tvKodeSnippet.visibility = View.VISIBLE
                tvKodeSnippet.text = model.teks
            } else {
                tvKodeSnippet.visibility = View.GONE
            }
            tvWaktu.text = timeFormat.format(Date(model.waktu))
        }
    }
}
