package com.maintrak.app.presentation.email

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ListView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.maintrak.app.databinding.FragmentEmailLogBinding
import com.maintrak.app.domain.model.EmailNotification
import com.maintrak.app.domain.repository.NotificationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class EmailLogFragment : Fragment() {

    private var _binding: FragmentEmailLogBinding? = null
    private val binding get() = _binding!!

    @Inject lateinit var notificationRepo: NotificationRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEmailLogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerEmails.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerEmails.adapter = EmailLogAdapter()

        viewLifecycleOwner.lifecycleScope.launch {
            notificationRepo.getAllNotifications().collectLatest { notifications ->
                (binding.recyclerEmails.adapter as EmailLogAdapter).submitList(notifications)
                binding.tvEmpty.visibility = if (notifications.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

class EmailLogAdapter : androidx.recyclerview.widget.ListAdapter<EmailNotification, EmailLogAdapter.VH>(
    object : androidx.recyclerview.widget.DiffUtil.ItemCallback<EmailNotification>() {
        override fun areItemsTheSame(a: EmailNotification, b: EmailNotification) = a.notificationId == b.notificationId
        override fun areContentsTheSame(a: EmailNotification, b: EmailNotification) = a == b
    }
) {
    inner class VH(val binding: com.maintrak.app.databinding.ItemEmailLogBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(com.maintrak.app.databinding.ItemEmailLogBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val n = getItem(position)
        holder.binding.tvSubject.text = n.subject
        holder.binding.tvRecipients.text = n.recipients.joinToString(", ")
        holder.binding.tvStatus.text = n.status.name
        holder.binding.tvDate.text = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
            .format(Date(n.createdAt))
    }
}
