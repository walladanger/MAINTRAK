package com.maintrak.app.presentation.hotel

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.chip.Chip
import com.maintrak.app.R
import com.maintrak.app.databinding.FragmentHotelRoomGridBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HotelRoomGridFragment : Fragment() {

    private var _binding: FragmentHotelRoomGridBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HotelViewModel by viewModels()
    private lateinit var adapter: RoomGridAdapter

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHotelRoomGridBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        adapter = RoomGridAdapter { room ->
            findNavController().navigate(
                R.id.action_hotelRoomGridFragment_to_roomDetailFragment,
                bundleOf("roomNumber" to (room.roomNumber ?: room.id))
            )
        }
        binding.recyclerRooms.apply {
            layoutManager = GridLayoutManager(requireContext(), 3)
            adapter = this@HotelRoomGridFragment.adapter
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE
                updateFloorChips(state.floors, state.selectedFloor)
                adapter.submitList(state.rooms)
            }
        }
    }

    private fun updateFloorChips(floors: List<Int>, selectedFloor: Int?) {
        if (binding.chipGroupFloors.childCount == floors.size) return
        binding.chipGroupFloors.removeAllViews()
        floors.forEach { floor ->
            val chip = Chip(requireContext()).apply {
                text = "Floor $floor"
                isCheckable = true
                isChecked = floor == selectedFloor
                setOnCheckedChangeListener { _, checked ->
                    if (checked) viewModel.selectFloor(floor)
                }
            }
            binding.chipGroupFloors.addView(chip)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
