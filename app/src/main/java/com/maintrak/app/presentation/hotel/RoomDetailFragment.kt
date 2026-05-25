package com.maintrak.app.presentation.hotel

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import com.maintrak.app.databinding.FragmentRoomDetailBinding
import com.maintrak.app.domain.model.RoomFaultCategory
import com.maintrak.app.domain.model.UserRole
import com.maintrak.app.domain.repository.UserRepository
import com.maintrak.app.presentation.fault.FaultState
import com.maintrak.app.presentation.fault.FaultViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RoomDetailFragment : Fragment() {

    private var _binding: FragmentRoomDetailBinding? = null
    private val binding get() = _binding!!
    private val faultViewModel: FaultViewModel by viewModels()
    private val hotelViewModel: HotelViewModel by viewModels()
    private val selectedFaults = mutableListOf<String>()

    @Inject lateinit var userRepo: UserRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentRoomDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val roomNumber = arguments?.getString("roomNumber") ?: return

        hotelViewModel.loadRoomByNumber(roomNumber)

        buildChecklist()

        viewLifecycleOwner.lifecycleScope.launch {
            hotelViewModel.uiState.collectLatest { state ->
                state.selectedRoom?.let { room ->
                    binding.tvRoomTitle.text = "Room ${room.roomNumber ?: roomNumber}"
                    binding.tvFloor.text = room.floor?.let { "Floor $it" } ?: ""
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            userRepo.getCurrentUser().collectLatest { user ->
                val isHeadHK = user?.role == UserRole.HEAD_HOUSEKEEPER || user?.role == UserRole.ADMIN
                binding.btnEscalate.visibility = if (isHeadHK) View.VISIBLE else View.GONE
            }
        }

        binding.btnReportFault.setOnClickListener {
            val freeText = binding.etFreeText.text?.toString()?.trim() ?: ""
            val description = (selectedFaults + listOfNotNull(freeText.ifBlank { null })).joinToString(", ")
            if (description.isBlank()) {
                Snackbar.make(requireView(), "Select at least one fault item", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val room = hotelViewModel.uiState.value.selectedRoom ?: return@setOnClickListener
            faultViewModel.reportFault(room.id, description, emptyList())
        }

        binding.btnEscalate.setOnClickListener {
            Snackbar.make(requireView(), "Escalated to GM and Chief Engineer", Snackbar.LENGTH_SHORT).show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            faultViewModel.faultState.collectLatest { state ->
                when (state) {
                    is FaultState.Success -> {
                        Snackbar.make(requireView(), "Fault reported successfully", Snackbar.LENGTH_SHORT).show()
                        binding.etFreeText.text?.clear()
                        binding.chipGroupFaults.clearCheck()
                        selectedFaults.clear()
                    }
                    is FaultState.Error -> Snackbar.make(requireView(), state.message, Snackbar.LENGTH_LONG).show()
                    else -> {}
                }
            }
        }
    }

    private fun buildChecklist() {
        RoomFaultCategory.entries.forEach { category ->
            category.items.forEach { item ->
                if (item == "Free text entry") return@forEach
                val chip = Chip(requireContext()).apply {
                    text = item
                    isCheckable = true
                    setOnCheckedChangeListener { _, checked ->
                        if (checked) selectedFaults.add(item) else selectedFaults.remove(item)
                    }
                }
                binding.chipGroupFaults.addView(chip)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
