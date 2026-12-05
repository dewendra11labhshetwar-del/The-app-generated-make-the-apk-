package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveFarmerSession
import com.example.data.FarmingRepository
import com.example.data.FirebaseAiPlantRepository
import com.example.data.local.KrishiDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data class SetupRequired(
        val canReturnToPin: Boolean = false,
        val initialFarmerName: String = "",
        val initialFarmName: String = "",
        val errorMessage: String? = null
    ) : AuthUiState
    data class PinRequired(
        val farmerName: String,
        val farmName: String,
        val errorMessage: String? = null
    ) : AuthUiState
    data class Authenticated(val session: ActiveFarmerSession) : AuthUiState
}

class AuthViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FarmingRepository(
        dao = KrishiDatabase.getInstance(application).cropPlanDao(),
        aiRepository = FirebaseAiPlantRepository(application)
    )

    private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Loading)
    val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    init {
        restoreOrPromptPin()
    }

    private fun restoreOrPromptPin() {
        viewModelScope.launch {
            val profile = repository.getExistingProfile()
            if (profile == null) {
                FarmingRepository.setSessionUnlocked(getApplication(), false)
                _authState.value = AuthUiState.SetupRequired(canReturnToPin = false)
                return@launch
            }
            if (FarmingRepository.isSessionUnlocked(getApplication())) {
                _authState.value = AuthUiState.Authenticated(
                    ActiveFarmerSession(
                        uid = "farmer_primary",
                        displayName = profile.farmerName,
                        farmLabel = profile.farmName
                    )
                )
            } else {
                _authState.value = AuthUiState.PinRequired(
                    farmerName = profile.farmerName,
                    farmName = profile.farmName
                )
            }
        }
    }

    fun setupProfile(farmerName: String, farmName: String, pin: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createOrResetProfile(farmerName, farmName, pin)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { session ->
                    FarmingRepository.setSessionUnlocked(getApplication(), true)
                    _authState.value = AuthUiState.Authenticated(session)
                },
                onFailure = { error ->
                    val existing = repository.getExistingProfile() != null
                    _authState.value = AuthUiState.SetupRequired(
                        canReturnToPin = existing,
                        initialFarmerName = farmerName,
                        initialFarmName = farmName,
                        errorMessage = error.message ?: "Unable to save farmer profile."
                    )
                }
            )
        }
    }

    fun unlockWithPin(pin: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.verifyPin(pin)
            _isSubmitting.value = false
            result.fold(
                onSuccess = { session ->
                    FarmingRepository.setSessionUnlocked(getApplication(), true)
                    _authState.value = AuthUiState.Authenticated(session)
                },
                onFailure = { error ->
                    val profile = repository.getExistingProfile()
                    if (profile == null) {
                        _authState.value = AuthUiState.SetupRequired(
                            errorMessage = error.message ?: "Please set up your profile."
                        )
                    } else {
                        _authState.value = AuthUiState.PinRequired(
                            farmerName = profile.farmerName,
                            farmName = profile.farmName,
                            errorMessage = error.message ?: "Incorrect 4-digit PIN."
                        )
                    }
                }
            )
        }
    }

    fun switchToSetup() {
        viewModelScope.launch {
            val existing = repository.getExistingProfile()
            _authState.value = AuthUiState.SetupRequired(
                canReturnToPin = existing != null,
                initialFarmerName = existing?.farmerName.orEmpty(),
                initialFarmName = existing?.farmName.orEmpty()
            )
        }
    }

    fun returnToPinUnlock() {
        viewModelScope.launch {
            val profile = repository.getExistingProfile()
            if (profile != null) {
                _authState.value = AuthUiState.PinRequired(
                    farmerName = profile.farmerName,
                    farmName = profile.farmName
                )
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            FarmingRepository.setSessionUnlocked(getApplication(), false)
            val profile = repository.getExistingProfile()
            _authState.value = if (profile != null) {
                AuthUiState.PinRequired(
                    farmerName = profile.farmerName,
                    farmName = profile.farmName
                )
            } else {
                AuthUiState.SetupRequired(canReturnToPin = false)
            }
        }
    }

    fun clearError() {
        when (val current = _authState.value) {
            is AuthUiState.SetupRequired -> if (current.errorMessage != null) {
                _authState.value = current.copy(errorMessage = null)
            }
            is AuthUiState.PinRequired -> if (current.errorMessage != null) {
                _authState.value = current.copy(errorMessage = null)
            }
            else -> Unit
        }
    }
}
