package com.example.projectmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class PelajarKelasAdapter(
    private val onItemClick: (PelajarKelasUiModel) -> Unit
) : ListAdapter<PelajarKelasUiModel, PelajarKelasAdapter.ViewHolder>(DiffCallback()) {

    class DiffCallback : DiffUtil.ItemCallback<PelajarKelasUiModel>() {
        override fun areItemsTheSame(oldItem: PelajarKelasUiModel, newItem: PelajarKelasUiModel): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: PelajarKelasUiModel, newItem: PelajarKelasUiModel): Boolean = oldItem == newItem
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_kelas_pelajar, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), onItemClick)
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(item: PelajarKelasUiModel, onItemClick: (PelajarKelasUiModel) -> Unit) {
            bindPelajarKelasCard(itemView, item) {
                onItemClick(item)
            }
        }
    }
}
