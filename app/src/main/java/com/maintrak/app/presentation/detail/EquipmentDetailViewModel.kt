package com.maintrak.app.presentation.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.MaintenanceEvent
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.EventRepository
import com.maintrak.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class EquipmentDetailViewModel @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val eventRepo: EventRepository,
    private val userRepo: UserRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val equipmentId: String = savedStateHandle["equipmentId"] ?: ""

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            userRepo.getCurrentUser().collect { user ->
                _uiState.value = _uiState.value.copy(currentUser = user)
            }
        }
        viewModelScope.launch {
            combine(
                equipmentRepo.getEquipmentById(equipmentId),
                eventRepo.getEventsByEquipment(equipmentId)
            ) { equipment, events -> Pair(equipment, events) }
                .collect { (equipment, events) ->
                    _uiState.value = _uiState.value.copy(
                        equipment = equipment,
                        events = events,
                        isLoading = false
                    )
                }
        }
    }
}

data class DetailUiState(
    val currentUser: User? = null,
    val equipment: Equipment? = null,
    val events: List<MaintenanceEvent> = emptyList(),
    val isLoading: Boolean = true
)
