package com.maintrak.app.presentation.dashboard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.maintrak.app.R
import com.maintrak.app.databinding.ItemEquipmentCardBinding
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.UserRole

class EquipmentAdapter(
    private val currentRole: UserRole,
    private val onCardClick: (Equipment) -> Unit,
    private val onQrClick: (Equipment) -> Unit,
    private val onToggle: (Equipment) -> Unit
) : ListAdapter<Equipment, EquipmentAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(private val binding: ItemEquipmentCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(equipment: Equipment) {
            binding.tvEquipmentName.text = equipment.name
            binding.tvEquipmentId.text = equipment.id
            binding.tvLocation.text = equipment.roomNumber
                ?.let { "Room $it" } ?: equipment.location
            binding.tvCategory.text = equipment.category.name.replace("_", " ")
            binding.tvComment.text = equipment.lastKnownComment.ifBlank { "No comments" }

            val (color, label) = statusDisplay(equipment.status)
            binding.chipStatus.text = label
            binding.chipStatus.chipBackgroundColor =
                android.content.res.ColorStateList.valueOf(ContextCompat.getColor(binding.root.context, color))

            val canToggle = currentRole != UserRole.GENERAL_MANAGER
            binding.switchFault.visibility = if (canToggle) android.view.View.VISIBLE else android.view.View.GONE
            binding.switchFault.isChecked = equipment.status != EquipmentStatus.OPERATIONAL

            binding.switchFault.setOnClickListener {
                if (canToggle) onToggle(equipment)
            }
            binding.btnQr.setOnClickListener { onQrClick(equipment) }
            binding.root.setOnClickListener { onCardClick(equipment) }
        }

        private fun statusDisplay(status: EquipmentStatus): Pair<Int, String> = when (status) {
            EquipmentStatus.OPERATIONAL -> R.color.status_operational to "Operational"
            EquipmentStatus.NEEDS_REPAIR -> R.color.status_fault to "Fault"
            EquipmentStatus.PENDING_CHIEF_APPROVAL -> R.color.status_pending to "Pending Approval"
            EquipmentStatus.COMPLETED -> R.color.status_operational to "Completed"
            EquipmentStatus.DECOMMISSIONED -> R.color.status_decommissioned to "Decommissioned"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemEquipmentCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Equipment>() {
            override fun areItemsTheSame(a: Equipment, b: Equipment) = a.id == b.id
            override fun areContentsTheSame(a: Equipment, b: Equipment) = a == b
        }
    }
}
