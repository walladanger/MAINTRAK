package com.maintrak.app.presentation.qr

import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.maintrak.app.databinding.FragmentQrViewerBinding
import com.maintrak.app.presentation.detail.EquipmentDetailViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@AndroidEntryPoint
class QRViewerFragment : Fragment() {

    private var _binding: FragmentQrViewerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: EquipmentDetailViewModel by viewModels()
    private var currentBitmap: Bitmap? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQrViewerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                val eq = state.equipment ?: return@collectLatest
                binding.tvEquipmentName.text = eq.name
                binding.tvEquipmentId.text = eq.id
                val bitmap = generateQR(eq.qrPayload)
                currentBitmap = bitmap
                binding.imgQr.setImageBitmap(bitmap)
            }
        }

        binding.btnShare.setOnClickListener {
            currentBitmap?.let { bmp -> shareQR(bmp) }
        }
    }

    private fun generateQR(payload: String): Bitmap {
        val hints = mapOf(EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H)
        val size = 1024
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, size, size, hints)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).apply {
            for (x in 0 until size)
                for (y in 0 until size)
                    setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }

    private fun shareQR(bitmap: Bitmap) {
        val file = File(requireContext().cacheDir, "qr_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.fileprovider", file)
        startActivity(Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"; putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Share QR Code"
        ))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
