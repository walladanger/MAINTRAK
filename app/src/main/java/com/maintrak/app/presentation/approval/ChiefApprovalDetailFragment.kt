package com.maintrak.app.presentation.approval

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.util.Base64
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.maintrak.app.databinding.FragmentChiefApprovalDetailBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

@AndroidEntryPoint
class ChiefApprovalDetailFragment : Fragment() {

    private var _binding: FragmentChiefApprovalDetailBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ChiefApprovalViewModel by viewModels()

    private var signatureBitmap: Bitmap? = null
    private var signatureCanvas: Canvas? = null
    private val paint = Paint().apply {
        isAntiAlias = true; color = android.graphics.Color.BLACK
        strokeWidth = 5f; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }
    private var lastX = 0f; private var lastY = 0f

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentChiefApprovalDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val equipmentId = arguments?.getString("equipmentId") ?: return

        setupSignaturePad()

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.uiState.collectLatest { state ->
                val eq = state.pendingItems.find { it.id == equipmentId } ?: return@collectLatest
                binding.tvEquipmentName.text = eq.name
                binding.tvEquipmentId.text = eq.id
                binding.tvLocation.text = eq.roomNumber?.let { "Room $it" } ?: eq.location
                binding.tvLastComment.text = eq.lastKnownComment
            }
        }

        binding.btnClearSignature.setOnClickListener {
            signatureBitmap?.eraseColor(android.graphics.Color.WHITE)
            binding.signaturePad.invalidate()
        }

        binding.btnApprove.setOnClickListener {
            showReAuthDialog { approved ->
                if (!approved) {
                    Snackbar.make(requireView(), "Authentication failed. Approval blocked.", Snackbar.LENGTH_LONG).show()
                    return@showReAuthDialog
                }
                val notes = binding.etSignOffNotes.text?.toString()?.trim() ?: ""
                if (notes.isBlank()) {
                    binding.tilSignOffNotes.error = "Sign-off notes required"
                    return@showReAuthDialog
                }
                val equipment = viewModel.uiState.value.pendingItems.find { it.id == equipmentId } ?: return@showReAuthDialog
                val signature = encodeSignature()
                viewModel.approve(equipment, notes, signature) { success ->
                    if (success) {
                        Snackbar.make(requireView(), "Approved. Completion email dispatched.", Snackbar.LENGTH_SHORT).show()
                        findNavController().popBackStack()
                    } else {
                        Snackbar.make(requireView(), "Approval failed. Try again.", Snackbar.LENGTH_LONG).show()
                    }
                }
            }
        }

        binding.btnReject.setOnClickListener {
            showRejectDialog(equipmentId)
        }
    }

    private fun setupSignaturePad() {
        binding.signaturePad.post {
            val w = binding.signaturePad.width.coerceAtLeast(1)
            val h = binding.signaturePad.height.coerceAtLeast(200)
            signatureBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                .also { it.eraseColor(android.graphics.Color.WHITE) }
            signatureCanvas = Canvas(signatureBitmap!!)
            binding.signaturePad.setImageBitmap(signatureBitmap)
        }
        binding.signaturePad.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> { lastX = event.x; lastY = event.y }
                MotionEvent.ACTION_MOVE -> {
                    signatureCanvas?.drawLine(lastX, lastY, event.x, event.y, paint)
                    lastX = event.x; lastY = event.y
                    binding.signaturePad.invalidate()
                }
            }
            true
        }
    }

    private fun encodeSignature(): String? {
        val bmp = signatureBitmap ?: return null
        return ByteArrayOutputStream().use { bos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, bos)
            Base64.encodeToString(bos.toByteArray(), Base64.DEFAULT)
        }
    }

    private fun showReAuthDialog(onResult: (Boolean) -> Unit) {
        val dialogView = layoutInflater.inflate(com.maintrak.app.R.layout.dialog_reauth, null)
        val etEmail = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(com.maintrak.app.R.id.etReauthEmail)
        val etPassword = dialogView.findViewById<com.google.android.material.textfield.TextInputEditText>(com.maintrak.app.R.id.etReauthPassword)
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Confirm Identity")
            .setMessage("Re-enter your credentials to approve this repair.")
            .setView(dialogView)
            .setPositiveButton("Confirm") { _, _ ->
                val email = etEmail?.text?.toString() ?: ""
                val password = etPassword?.text?.toString() ?: ""
                viewModel.reAuthenticate(email, password, onResult)
            }
            .setNegativeButton("Cancel") { _, _ -> onResult(false) }
            .show()
    }

    private fun showRejectDialog(equipmentId: String) {
        val input = com.google.android.material.textfield.TextInputEditText(requireContext())
        input.hint = "Reason for rejection"
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Reject Completion")
            .setView(input)
            .setPositiveButton("Reject") { _, _ ->
                val reason = input.text?.toString()?.trim() ?: ""
                if (reason.isBlank()) { Snackbar.make(requireView(), "Reason required", Snackbar.LENGTH_SHORT).show(); return@setPositiveButton }
                val equipment = viewModel.uiState.value.pendingItems.find { it.id == equipmentId } ?: return@setPositiveButton
                viewModel.reject(equipment, reason) { success ->
                    if (success) findNavController().popBackStack()
                    else Snackbar.make(requireView(), "Rejection failed", Snackbar.LENGTH_LONG).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
