package com.maintrak.app.presentation.hotel

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.maintrak.app.R
import com.maintrak.app.databinding.ItemRoomCellBinding
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus

class RoomGridAdapter(
    private val onClick: (Equipment) -> Unit
) : ListAdapter<Equipment, RoomGridAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(private val binding: ItemRoomCellBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(room: Equipment) {
            binding.tvRoomNumber.text = room.roomNumber ?: room.id
            val bgColor = when (room.status) {
                EquipmentStatus.OPERATIONAL -> R.color.status_operational
                EquipmentStatus.NEEDS_REPAIR -> R.color.status_fault
                EquipmentStatus.PENDING_CHIEF_APPROVAL -> R.color.status_pending
                else -> R.color.status_decommissioned
            }
            binding.root.setCardBackgroundColor(ContextCompat.getColor(binding.root.context, bgColor))
            binding.root.setOnClickListener { onClick(room) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemRoomCellBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Equipment>() {
            override fun areItemsTheSame(a: Equipment, b: Equipment) = a.id == b.id
            override fun areContentsTheSame(a: Equipment, b: Equipment) = a == b
        }
    }
}
