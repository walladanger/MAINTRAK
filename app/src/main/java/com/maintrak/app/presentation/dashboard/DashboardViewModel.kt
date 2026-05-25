package com.maintrak.app.presentation.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.AssetLayer
import com.maintrak.app.domain.model.Equipment
import com.maintrak.app.domain.model.EquipmentStatus
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.EquipmentRepository
import com.maintrak.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val equipmentRepo: EquipmentRepository,
    private val userRepo: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private val _selectedLayer = MutableStateFlow(AssetLayer.FACILITY)
    private val _searchQuery = MutableStateFlow("")

    init {
        loadCurrentUser()
        observeEquipment()
        observeStats()
    }

    private fun loadCurrentUser() {
        viewModelScope.launch {
            userRepo.getCurrentUser().collect { user ->
                _uiState.value = _uiState.value.copy(currentUser = user)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeEquipment() {
        viewModelScope.launch {
            combine(_selectedLayer, _searchQuery) { layer, query -> Pair(layer, query) }
                .flatMapLatest { (layer, query) ->
                    if (query.isBlank()) equipmentRepo.getEquipmentByLayer(layer)
                    else equipmentRepo.searchEquipment(query)
                }
                .collect { list ->
                    _uiState.value = _uiState.value.copy(equipment = list, isLoading = false)
                }
        }
    }

    private fun observeStats() {
        viewModelScope.launch {
            combine(
                equipmentRepo.countAll(),
                equipmentRepo.countByStatus(EquipmentStatus.OPERATIONAL),
                equipmentRepo.countByStatus(EquipmentStatus.NEEDS_REPAIR),
                equipmentRepo.countByStatus(EquipmentStatus.PENDING_CHIEF_APPROVAL)
            ) { total, operational, repair, pending ->
                DashboardStats(total, operational, repair, pending)
            }.collect { stats ->
                _uiState.value = _uiState.value.copy(stats = stats)
            }
        }
    }

    fun setLayer(layer: AssetLayer) {
        _selectedLayer.value = layer
        _uiState.value = _uiState.value.copy(selectedLayer = layer)
    }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            runCatching {
                equipmentRepo.syncFromFirestore()
            }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }
}

data class DashboardUiState(
    val currentUser: User? = null,
    val equipment: List<Equipment> = emptyList(),
    val stats: DashboardStats = DashboardStats(),
    val selectedLayer: AssetLayer = AssetLayer.FACILITY,
    val isLoading: Boolean = true
)

data class DashboardStats(
    val total: Int = 0,
    val operational: Int = 0,
    val needsRepair: Int = 0,
    val pendingApproval: Int = 0
)
