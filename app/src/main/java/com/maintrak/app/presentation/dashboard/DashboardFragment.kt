package com.maintrak.app.presentation.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SearchView
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.maintrak.app.R
import com.maintrak.app.databinding.FragmentDashboardBinding
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.UserRole
import com.maintrak.app.presentation.fault.ReportFaultBottomSheet
import com.maintrak.app.presentation.fault.SubmitCompletionBottomSheet
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var adapter: EquipmentAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupLayerToggle()
        setupSearch()
        setupFab()
        observeState()
    }

    private fun setupRecyclerView() {
        adapter = EquipmentAdapter(
            currentRole = UserRole.REPORTER,
            onCardClick = { equipment ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_equipmentDetailFragment,
                    bundleOf("equipmentId" to equipment.id)
                )
            },
            onQrClick = { equipment ->
                findNavController().navigate(
                    R.id.action_dashboardFragment_to_qrViewerFragment,
                    bundleOf("equipmentId" to equipment.id)
                )
            },
            onToggle = { equipment -> handleToggle(equipment) }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@DashboardFragment.adapter
        }
        binding.swipeRefresh.setOnRefreshListener { viewModel.refresh() }
    }

    private fun setupLayerToggle() {
        binding.toggleLayer.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            val layer = if (checkedId == R.id.btnFacility) AssetLayer.FACILITY else AssetLayer.HOTEL_ROOM
            viewModel.setLayer(layer)
        }
    }

    private fun setupSearch() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                viewModel.search(query ?: ""); return true
            }
            override fun onQueryTextChange(newText: String?): Boolean {
                viewModel.search(newText ?: ""); return true
            }
        })
    }

    private fun setupFab() {
        binding.fabAdd.setOnClickListener {
            findNavController().navigate(R.id.action_dashboardFragment_to_addEquipmentFragment)
        }
    }

    private fun observeState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                binding.swipeRefresh.isRefreshing = state.isLoading

                state.currentUser?.let { user ->
                    val isAdmin = user.role == UserRole.ADMIN
                    binding.fabAdd.visibility = if (isAdmin) View.VISIBLE else View.GONE
                    val layerAccess = determineLayerAccess(user.role)
                    binding.toggleLayer.visibility = if (layerAccess == LayerAccess.BOTH) View.VISIBLE else View.GONE
                    adapter = EquipmentAdapter(
                        currentRole = user.role,
                        onCardClick = { eq ->
                            findNavController().navigate(
                                R.id.action_dashboardFragment_to_equipmentDetailFragment,
                                bundleOf("equipmentId" to eq.id)
                            )
                        },
                        onQrClick = { eq ->
                            findNavController().navigate(
                                R.id.action_dashboardFragment_to_qrViewerFragment,
                                bundleOf("equipmentId" to eq.id)
                            )
                        },
                        onToggle = { eq -> handleToggle(eq) }
                    )
                    binding.recyclerView.adapter = adapter
                }

                adapter.submitList(state.equipment)

                binding.tvStatOperational.text = state.stats.operational.toString()
                binding.tvStatRepair.text = state.stats.needsRepair.toString()
                binding.tvStatPending.text = state.stats.pendingApproval.toString()
                binding.tvStatTotal.text = state.stats.total.toString()
            }
        }
    }

    private fun handleToggle(equipment: Equipment) {
        when (equipment.status) {
            EquipmentStatus.OPERATIONAL -> {
                ReportFaultBottomSheet.newInstance(equipment.id)
                    .show(childFragmentManager, ReportFaultBottomSheet.TAG)
            }
            EquipmentStatus.NEEDS_REPAIR -> {
                SubmitCompletionBottomSheet.newInstance(equipment.id)
                    .show(childFragmentManager, SubmitCompletionBottomSheet.TAG)
            }
            else -> { }
        }
    }

    private fun determineLayerAccess(role: UserRole): LayerAccess = when (role) {
        UserRole.REPORTER -> LayerAccess.FACILITY
        UserRole.HOUSEKEEPER, UserRole.HEAD_HOUSEKEEPER -> LayerAccess.HOTEL
        UserRole.CHIEF_ENGINEER, UserRole.GENERAL_MANAGER, UserRole.ADMIN -> LayerAccess.BOTH
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private enum class LayerAccess { FACILITY, HOTEL, BOTH }
}
