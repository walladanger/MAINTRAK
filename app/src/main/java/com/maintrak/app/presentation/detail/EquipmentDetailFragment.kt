package com.maintrak.app.presentation.detail

import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import coil.load
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.maintrak.app.R
import com.maintrak.app.databinding.FragmentEquipmentDetailBinding
import com.maintrak.app.domain.model.EquipmentStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class EquipmentDetailFragment : Fragment() {

    private var _binding: FragmentEquipmentDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: EquipmentDetailViewModel by viewModels()
    private val eventAdapter = EventAdapter()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentEquipmentDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.recyclerEvents.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = eventAdapter
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                val eq = state.equipment ?: return@collectLatest
                binding.tvName.text = eq.name
                binding.tvId.text = eq.id
                binding.tvLocation.text = eq.location
                binding.tvCategory.text = eq.category.name.replace("_", " ")
                binding.tvDepartment.text = eq.department.name
                binding.tvComment.text = eq.lastKnownComment.ifBlank { "No recent comments" }

                val (color, label) = when (eq.status) {
                    EquipmentStatus.OPERATIONAL -> R.color.status_operational to "Operational"
                    EquipmentStatus.NEEDS_REPAIR -> R.color.status_fault to "Needs Repair"
                    EquipmentStatus.PENDING_CHIEF_APPROVAL -> R.color.status_pending to "Pending Approval"
                    EquipmentStatus.COMPLETED -> R.color.status_operational to "Completed"
                    EquipmentStatus.DECOMMISSIONED -> R.color.status_decommissioned to "Decommissioned"
                }
                binding.tvStatus.text = label
                binding.tvStatus.setTextColor(ContextCompat.getColor(requireContext(), color))

                binding.imgQr.setImageBitmap(generateQR(eq.qrPayload))
                eventAdapter.submitList(state.events)
            }
        }
    }

    private fun generateQR(payload: String): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H)
        val size = 512
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until size)
                for (y in 0 until size)
                    setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
