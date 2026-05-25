package com.maintrak.app.presentation.fault

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.snackbar.Snackbar
import com.maintrak.app.databinding.BottomSheetReportFaultBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ReportFaultBottomSheet : BottomSheetDialogFragment() {

    private var _binding: BottomSheetReportFaultBinding? = null
    private val binding get() = _binding!!
    private val viewModel: FaultViewModel by viewModels()
    private val capturedImages = mutableListOf<Uri>()

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) capturedImages.lastOrNull()?.let {
            binding.tvPhotoCount.text = "${capturedImages.size} photo(s) attached"
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = BottomSheetReportFaultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val equipmentId = arguments?.getString(ARG_EQUIPMENT_ID) ?: return

        viewModel.loadEquipment(equipmentId)

        binding.btnAttachPhoto.setOnClickListener {
            val uri = viewModel.createImageUri(requireContext())
            capturedImages.add(uri)
            takePicture.launch(uri)
        }

        binding.btnConfirm.setOnClickListener {
            val description = binding.etFaultDescription.text?.toString()?.trim() ?: ""
            if (description.isBlank()) {
                binding.tilFaultDescription.error = "Description is required"
                return@setOnClickListener
            }
            viewModel.reportFault(equipmentId, description, capturedImages)
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.faultState.collectLatest { state ->
                when (state) {
                    is FaultState.Loading -> binding.btnConfirm.isEnabled = false
                    is FaultState.Success -> {
                        Snackbar.make(requireView(), "Fault reported successfully", Snackbar.LENGTH_SHORT).show()
                        dismiss()
                    }
                    is FaultState.Error -> {
                        binding.btnConfirm.isEnabled = true
                        Snackbar.make(requireView(), state.message, Snackbar.LENGTH_LONG).show()
                    }
                    else -> binding.btnConfirm.isEnabled = true
                }
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.equipment.collectLatest { eq ->
                eq ?: return@collectLatest
                binding.tvEquipmentName.text = eq.name
                binding.tvEquipmentId.text = eq.id
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ReportFaultBottomSheet"
        private const val ARG_EQUIPMENT_ID = "equipmentId"
        fun newInstance(equipmentId: String) = ReportFaultBottomSheet().apply {
            arguments = Bundle().apply { putString(ARG_EQUIPMENT_ID, equipmentId) }
        }
    }
}
