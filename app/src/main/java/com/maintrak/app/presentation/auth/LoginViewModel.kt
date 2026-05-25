package com.maintrak.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maintrak.app.domain.model.User
import com.maintrak.app.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val userRepo: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<LoginEvent>()
    val events: SharedFlow<LoginEvent> = _events.asSharedFlow()

    fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = LoginUiState.Error("Email and password are required")
            return
        }
        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            userRepo.signIn(email, password)
                .onSuccess { user ->
                    _uiState.value = LoginUiState.Success(user)
                    _events.emit(LoginEvent.NavigateToDashboard)
                }
                .onFailure { error ->
                    _uiState.value = LoginUiState.Error(error.message ?: "Login failed")
                }
        }
    }

    fun checkExistingSession() {
        if (userRepo.isLoggedIn()) {
            viewModelScope.launch { _events.emit(LoginEvent.NavigateToDashboard) }
        }
    }
}

sealed class LoginUiState {
    object Idle : LoginUiState()
    object Loading : LoginUiState()
    data class Success(val user: User) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
}

sealed class LoginEvent {
    object NavigateToDashboard : LoginEvent()
}
