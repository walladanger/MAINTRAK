package com.maintrak.app.presentation.dashboard

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.maintrak.app.databinding.FragmentAddEquipmentBinding
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Department
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentCategory
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.repository.EquipmentRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class AddEquipmentFragment : Fragment() {

    private var _binding: FragmentAddEquipmentBinding? = null
    private val binding get() = _binding!!

    @Inject lateinit var equipmentRepo: EquipmentRepository

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentAddEquipmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnSave.setOnClickListener {
            val name = binding.etName.text?.toString()?.trim() ?: ""
            val location = binding.etLocation.text?.toString()?.trim() ?: ""
            val roomNumber = binding.etRoomNumber.text?.toString()?.trim()?.ifBlank { null }
            val floor = binding.etFloor.text?.toString()?.trim()?.toIntOrNull()

            if (name.isBlank() || location.isBlank()) {
                Snackbar.make(requireView(), "Name and location are required", Snackbar.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val isHotel = binding.radioHotel.isChecked
            val layer = if (isHotel) AssetLayer.HOTEL_ROOM else AssetLayer.FACILITY
            val deptPrefix = if (isHotel) "HSK" else "FAC"
            val id = "EQ-$deptPrefix-${UUID.randomUUID().toString().take(6).uppercase()}"

            val equipment = Equipment(
                id = id,
                name = name,
                category = EquipmentCategory.OTHER,
                department = if (isHotel) Department.HOUSEKEEPING else Department.MAINTENANCE,
                location = location,
                floor = floor,
                roomNumber = roomNumber,
                status = EquipmentStatus.OPERATIONAL,
                qrPayload = "maintrak://eq/$id",
                layer = layer,
                isSynced = false
            )

            viewLifecycleOwner.lifecycleScope.launch {
                runCatching { equipmentRepo.saveEquipment(equipment) }
                    .onSuccess {
                        Snackbar.make(requireView(), "Equipment added: $id", Snackbar.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    }
                    .onFailure {
                        Snackbar.make(requireView(), "Failed: ${it.message}", Snackbar.LENGTH_LONG).show()
                    }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
