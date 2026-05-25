package com.maintrak.app.presentation.qr

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.snackbar.Snackbar
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.maintrak.app.R
import com.maintrak.app.databinding.FragmentQrScannerBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class QRScannerFragment : Fragment() {

    private var _binding: FragmentQrScannerBinding? = null
    private val binding get() = _binding!!

    private val requestPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startScanning() else {
            Snackbar.make(requireView(), "Camera permission required for QR scanning", Snackbar.LENGTH_LONG).show()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQrScannerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED) {
            startScanning()
        } else {
            requestPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startScanning() {
        binding.barcodeView.decodeContinuous(object : BarcodeCallback {
            override fun barcodeResult(result: BarcodeResult?) {
                val raw = result?.text ?: return
                binding.barcodeView.pause()
                handleScanResult(raw)
            }
        })
    }

    private fun handleScanResult(raw: String) {
        val uri = android.net.Uri.parse(raw)
        if (uri.scheme != "maintrak") {
            Snackbar.make(requireView(), "Not a valid MAINTRAK QR code", Snackbar.LENGTH_SHORT).show()
            binding.barcodeView.resume()
            return
        }
        when (uri.host) {
            "eq" -> {
                val equipmentId = uri.lastPathSegment ?: return
                findNavController().navigate(
                    R.id.action_qrScannerFragment_to_equipmentDetailFragment,
                    Bundle().apply { putString("equipmentId", equipmentId) }
                )
            }
            "room" -> {
                val roomNumber = uri.lastPathSegment ?: return
                findNavController().navigate(
                    R.id.action_qrScannerFragment_to_roomDetailFragment,
                    Bundle().apply { putString("roomNumber", roomNumber) }
                )
            }
            else -> {
                Snackbar.make(requireView(), "Unrecognised QR code", Snackbar.LENGTH_SHORT).show()
                binding.barcodeView.resume()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        binding.barcodeView.resume()
    }

    override fun onPause() {
        super.onPause()
        binding.barcodeView.pause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
