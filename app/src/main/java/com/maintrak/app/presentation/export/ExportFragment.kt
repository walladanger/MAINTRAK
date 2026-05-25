package com.maintrak.app.presentation.export

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.maintrak.app.databinding.FragmentExportBinding
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@AndroidEntryPoint
class ExportFragment : Fragment() {

    private var _binding: FragmentExportBinding? = null
    private val binding get() = _binding!!
    private val viewModel: ExportViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentExportBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnExport.setOnClickListener { viewModel.export() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collectLatest { state ->
                when (state) {
                    is ExportState.Loading -> {
                        binding.progressBar.visibility = View.VISIBLE
                        binding.btnExport.isEnabled = false
                        binding.tvStatus.text = "Generating export…"
                    }
                    is ExportState.Success -> {
                        binding.progressBar.visibility = View.GONE
                        binding.btnExport.isEnabled = true
                        binding.tvStatus.text = "Export ready"
                        shareFile(state.uri)
                    }
                    is ExportState.Error -> {
                        binding.progressBar.visibility = View.GONE
                        binding.btnExport.isEnabled = true
                        binding.tvStatus.text = "Export failed"
                        Snackbar.make(requireView(), state.message, Snackbar.LENGTH_LONG).show()
                    }
                    is ExportState.Idle -> {
                        binding.progressBar.visibility = View.GONE
                        binding.btnExport.isEnabled = true
                        binding.tvStatus.text = "Tap to generate Excel report"
                    }
                }
            }
        }
    }

    private fun shareFile(uri: android.net.Uri) {
        startActivity(Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }, "Share MAINTRAK Report"
        ))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
