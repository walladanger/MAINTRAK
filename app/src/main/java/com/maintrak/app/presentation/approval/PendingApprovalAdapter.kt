package com.maintrak.app.presentation.approval

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.maintrak.app.databinding.ItemApprovalPendingBinding
import com.maintrak.app.domain.model.Equipment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PendingApprovalAdapter(
    private val onClick: (Equipment) -> Unit
) : ListAdapter<Equipment, PendingApprovalAdapter.ViewHolder>(DIFF) {

    inner class ViewHolder(private val binding: ItemApprovalPendingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(eq: Equipment) {
            binding.tvName.text = eq.name
            binding.tvId.text = eq.id
            binding.tvLocation.text = eq.roomNumber?.let { "Room $it" } ?: eq.location
            binding.tvComment.text = eq.lastKnownComment
            binding.tvReportedAt.text = eq.reportedAt?.let {
                SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(it))
            } ?: ""
            binding.root.setOnClickListener { onClick(eq) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
        ViewHolder(ItemApprovalPendingBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Equipment>() {
            override fun areItemsTheSame(a: Equipment, b: Equipment) = a.id == b.id
            override fun areContentsTheSame(a: Equipment, b: Equipment) = a == b
        }
    }
}
