package com.maintrak.app.presentation.approval

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.UserRepository
import com.maintrak.app.domain.usecase.ChiefApproveUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChiefApprovalViewModel @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val userRepo: UserRepository,
    private val chiefApproveUseCase: ChiefApproveUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ApprovalUiState())
    val uiState: StateFlow<ApprovalUiState> = _uiState.asStateFlow()

    init {
        loadPendingItems()
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            userRepo.getCurrentUser().collect { user ->
                _uiState.value = _uiState.value.copy(currentUser = user)
            }
        }
    }

    private fun loadPendingItems() {
        viewModelScope.launch {
            equipmentRepo.getEquipmentByStatus(EquipmentStatus.PENDING_CHIEF_APPROVAL).collect { list ->
                _uiState.value = _uiState.value.copy(pendingItems = list, isLoading = false)
            }
        }
    }

    fun reAuthenticate(email: String, password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            userRepo.reAuthenticate(email, password)
                .onSuccess { onResult(true) }
                .onFailure { onResult(false) }
        }
    }

    fun approve(
        equipment: Equipment,
        signOffNote: String,
        signaturePayload: String?,
        onResult: (Boolean) -> Unit
    ) {
        val chief = _uiState.value.currentUser ?: return
        _uiState.value = _uiState.value.copy(isProcessing = true)
        viewModelScope.launch {
            chiefApproveUseCase.approve(
                equipment = equipment,
                chief = chief,
                signOffNote = signOffNote,
                signaturePayload = signaturePayload,
                allStaffEmails = listOf("staff@facility.com"),
                gmEmail = "gm@facility.com"
            ).onSuccess {
                _uiState.value = _uiState.value.copy(isProcessing = false)
                onResult(true)
            }.onFailure {
                _uiState.value = _uiState.value.copy(isProcessing = false)
                onResult(false)
            }
        }
    }

    fun reject(equipment: Equipment, reason: String, onResult: (Boolean) -> Unit) {
        val chief = _uiState.value.currentUser ?: return
        _uiState.value = _uiState.value.copy(isProcessing = true)
        viewModelScope.launch {
            chiefApproveUseCase.reject(equipment, chief, reason)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isProcessing = false)
                    onResult(true)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(isProcessing = false)
                    onResult(false)
                }
        }
    }
}

data class ApprovalUiState(
    val currentUser: User? = null,
    val pendingItems: List<Equipment> = emptyList(),
    val isLoading: Boolean = true,
    val isProcessing: Boolean = false
)
