package com.maintrak.app.presentation.fault

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.NotificationRepository
import com.maintrak.app.domain.repository.UserRepository
import com.maintrak.app.domain.usecase.ReportFaultUseCase
import com.maintrak.app.domain.usecase.SubmitCompletionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

@HiltViewModel
class FaultViewModel @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val userRepo: UserRepository,
    private val reportFaultUseCase: ReportFaultUseCase,
    private val submitCompletionUseCase: SubmitCompletionUseCase
) : ViewModel() {

    private val _equipment = MutableStateFlow<Equipment?>(null)
    val equipment: StateFlow<Equipment?> = _equipment.asStateFlow()

    private val _faultState = MutableStateFlow<FaultState>(FaultState.Idle)
    val faultState: StateFlow<FaultState> = _faultState.asStateFlow()

    fun loadEquipment(equipmentId: String) {
        viewModelScope.launch {
            equipmentRepo.getEquipmentById(equipmentId).collect { _equipment.value = it }
        }
    }

    fun reportFault(equipmentId: String, description: String, imageUris: List<Uri>) {
        _faultState.value = FaultState.Loading
        viewModelScope.launch {
            val equipment = equipmentRepo.getEquipmentByIdOnce(equipmentId)
                ?: run { _faultState.value = FaultState.Error("Equipment not found"); return@launch }
            val user = userRepo.getCurrentUserOnce()
                ?: run { _faultState.value = FaultState.Error("Not logged in"); return@launch }
            reportFaultUseCase(
                equipment = equipment,
                reporter = user,
                description = description,
                imageUrls = imageUris.map { it.toString() },
                gmEmail = "gm@facility.com",
                chiefEmail = "chief@facility.com"
            ).onSuccess { _faultState.value = FaultState.Success }
             .onFailure { _faultState.value = FaultState.Error(it.message ?: "Failed to report fault") }
        }
    }

    fun submitCompletion(equipmentId: String, notes: String, imageUris: List<Uri>) {
        _faultState.value = FaultState.Loading
        viewModelScope.launch {
            val equipment = equipmentRepo.getEquipmentByIdOnce(equipmentId)
                ?: run { _faultState.value = FaultState.Error("Equipment not found"); return@launch }
            val user = userRepo.getCurrentUserOnce()
                ?: run { _faultState.value = FaultState.Error("Not logged in"); return@launch }
            submitCompletionUseCase(equipment, user, notes, imageUris.map { it.toString() })
                .onSuccess { _faultState.value = FaultState.Success }
                .onFailure { _faultState.value = FaultState.Error(it.message ?: "Failed to submit completion") }
        }
    }

    fun createImageUri(context: Context): Uri {
        val file = File(context.cacheDir, "img_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}

sealed class FaultState {
    object Idle : FaultState()
    object Loading : FaultState()
    object Success : FaultState()
    data class Error(val message: String) : FaultState()
}
