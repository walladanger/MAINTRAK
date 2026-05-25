package com.maintrak.app.presentation.detail

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.maintrak.app.R
import com.maintrak.app.databinding.ItemMaintenanceEventBinding
import com.maintrak.app.domain.model.EventType
import com.maintrak.app.domain.model.MaintenanceEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EventAdapter : ListAdapter<MaintenanceEvent, EventAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(private val binding: ItemMaintenanceEventBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(event: MaintenanceEvent) {
            binding.tvEventType.text = event.type.displayName()
            binding.tvDescription.text = event.description
            binding.tvPerformedBy.text = event.performedByName.ifBlank { event.performedByUid }
            binding.tvTimestamp.text = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                .format(Date(event.timestamp))
            binding.ivSignature.visibility =
                if (event.signaturePayload != null) android.view.View.VISIBLE else android.view.View.GONE

            val dotColor = when (event.type) {
                EventType.FAULT_REPORTED, EventType.CHIEF_REJECTED -> R.color.status_fault
                EventType.CHIEF_APPROVED -> R.color.status_operational
                EventType.COMPLETION_SUBMITTED, EventType.REPAIR_STARTED -> R.color.status_pending
                else -> R.color.md_theme_outline
            }
            binding.viewDot.setBackgroundColor(
                ContextCompat.getColor(binding.root.context, dotColor)
            )
        }

        private fun EventType.displayName(): String = when (this) {
            EventType.FAULT_REPORTED -> "Fault Reported"
            EventType.REPAIR_STARTED -> "Repair Started"
            EventType.COMPLETION_SUBMITTED -> "Completion Submitted"
            EventType.CHIEF_APPROVED -> "Approved by Chief Engineer"
            EventType.CHIEF_REJECTED -> "Rejected by Chief Engineer"
            EventType.ROUTINE_INSPECTION -> "Routine Inspection"
            EventType.DECOMMISSION -> "Decommissioned"
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemMaintenanceEventBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<MaintenanceEvent>() {
            override fun areItemsTheSame(a: MaintenanceEvent, b: MaintenanceEvent) = a.eventId == b.eventId
            override fun areContentsTheSame(a: MaintenanceEvent, b: MaintenanceEvent) = a == b
        }
    }
}
