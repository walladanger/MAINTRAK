package com.maintrak.app.presentation.log

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.maintrak.app.databinding.FragmentEventLogBinding
import com.maintrak.app.domain.repository.EventRepository
import com.maintrak.app.presentation.detail.EventAdapter
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class EventLogFragment : Fragment() {

    private var _binding: FragmentEventLogBinding? = null
    private val binding get() = _binding!!

    @Inject lateinit var eventRepo: EventRepository
    private val adapter = EventAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEventLogBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerEvents.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@EventLogFragment.adapter
        }
        viewLifecycleOwner.lifecycleScope.launch {
            eventRepo.getRecentEvents(100).collectLatest { events ->
                adapter.submitList(events)
                binding.tvEmpty.visibility = if (events.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
