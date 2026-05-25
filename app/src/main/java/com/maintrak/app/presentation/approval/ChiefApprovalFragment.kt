package com.maintrak.app.presentation.approval

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.maintrak.app.R
import com.maintrak.app.databinding.FragmentChiefApprovalBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ChiefApprovalFragment : Fragment() {

    private var _binding: FragmentChiefApprovalBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ChiefApprovalViewModel by viewModels()
    private lateinit var adapter: PendingApprovalAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentChiefApprovalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = PendingApprovalAdapter { equipment ->
            findNavController().navigate(
                R.id.action_chiefApprovalFragment_to_chiefApprovalDetailFragment,
                bundleOf("equipmentId" to equipment.id)
            )
        }
        binding.recyclerPending.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@ChiefApprovalFragment.adapter
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                adapter.submitList(state.pendingItems)
                binding.tvEmpty.visibility = if (!state.isLoading && state.pendingItems.isEmpty())
                    View.VISIBLE else View.GONE
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
