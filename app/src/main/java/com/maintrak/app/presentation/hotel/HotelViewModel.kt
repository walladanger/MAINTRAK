package com.maintrak.app.presentation.hotel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.repository.EquipmentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HotelViewModel @Inject constructor(
    private val equipmentRepo: EquipmentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HotelUiState())
    val uiState: StateFlow<HotelUiState> = _uiState.asStateFlow()

    init {
        loadFloors()
    }

    private fun loadFloors() {
        viewModelScope.launch {
            equipmentRepo.getDistinctFloors().collect { floors ->
                val selectedFloor = _uiState.value.selectedFloor ?: floors.firstOrNull()
                _uiState.value = _uiState.value.copy(floors = floors, selectedFloor = selectedFloor)
                selectedFloor?.let { loadRoomsForFloor(it) }
            }
        }
    }

    fun selectFloor(floor: Int) {
        _uiState.value = _uiState.value.copy(selectedFloor = floor)
        loadRoomsForFloor(floor)
    }

    private fun loadRoomsForFloor(floor: Int) {
        viewModelScope.launch {
            equipmentRepo.getEquipmentByFloor(floor).collect { rooms ->
                _uiState.value = _uiState.value.copy(rooms = rooms, isLoading = false)
            }
        }
    }

    fun loadRoomByNumber(roomNumber: String) {
        viewModelScope.launch {
            equipmentRepo.getEquipmentByLayer(AssetLayer.HOTEL_ROOM).collect { list ->
                val room = list.find { it.roomNumber == roomNumber }
                _uiState.value = _uiState.value.copy(selectedRoom = room)
            }
        }
    }
}

data class HotelUiState(
    val floors: List<Int> = emptyList(),
    val selectedFloor: Int? = null,
    val rooms: List<Equipment> = emptyList(),
    val selectedRoom: Equipment? = null,
    val isLoading: Boolean = true
)
