package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CropCatalog
import com.example.data.FarmingRepository
import com.example.model.CropGuide
import com.example.model.DiagnosisRecord
import com.example.model.PlantDiagnosisResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data object Analyzing : ScannerUiState
    data class Success(val result: PlantDiagnosisResult) : ScannerUiState
    data class Error(val message: String) : ScannerUiState
}

sealed interface DiagnosisHistoryUiState {
    data object Loading : DiagnosisHistoryUiState
    data class Success(val records: List<DiagnosisRecord>) : DiagnosisHistoryUiState
    data class Error(val message: String) : DiagnosisHistoryUiState
}

class ScannerViewModel(
    private val repository: FarmingRepository
) : ViewModel() {

    private val _selectedCropId = MutableStateFlow("soybean")
    val selectedCropId: StateFlow<String> = _selectedCropId.asStateFlow()

    private val _symptomQuery = MutableStateFlow("")
    val symptomQuery: StateFlow<String> = _symptomQuery.asStateFlow()

    private val _selectedPhotoUri = MutableStateFlow<String?>(null)
    val selectedPhotoUri: StateFlow<String?> = _selectedPhotoUri.asStateFlow()

    private val _isListeningVoice = MutableStateFlow(false)
    val isListeningVoice: StateFlow<Boolean> = _isListeningVoice.asStateFlow()

    private val _voiceHintMessage = MutableStateFlow<String?>(null)
    val voiceHintMessage: StateFlow<String?> = _voiceHintMessage.asStateFlow()

    private val _scannerState = MutableStateFlow<ScannerUiState>(ScannerUiState.Idle)
    val scannerState: StateFlow<ScannerUiState> = _scannerState.asStateFlow()

    val availableCrops: StateFlow<List<CropGuide>> =
        repository.observeAllCrops()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(CropCatalog.allCrops)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = CropCatalog.allCrops
            )

    val historyState: StateFlow<DiagnosisHistoryUiState> =
        repository.observeDiagnosisHistory()
            .map<List<DiagnosisRecord>, DiagnosisHistoryUiState> { DiagnosisHistoryUiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Error observing diagnosis history", error)
                emit(DiagnosisHistoryUiState.Error(error.localizedMessage ?: "Failed to load diagnosis history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DiagnosisHistoryUiState.Loading
            )

    fun selectCrop(cropId: String) {
        _selectedCropId.value = cropId
    }

    fun updateSymptomQuery(query: String) {
        _symptomQuery.value = query
        _voiceHintMessage.value = null
    }

    fun setPhotoUri(uri: String?) {
        _selectedPhotoUri.value = uri
    }

    fun setListeningVoice(listening: Boolean) {
        _isListeningVoice.value = listening
    }

    fun setVoiceHint(message: String?) {
        _voiceHintMessage.value = message
    }

    fun analyzePlantDeficiency() {
        val crop = CropCatalog.byId(_selectedCropId.value, availableCrops.value)
        val query = _symptomQuery.value.trim()
        val photo = _selectedPhotoUri.value

        if (query.isBlank() && photo.isNullOrBlank()) {
            _scannerState.value = ScannerUiState.Error(
                "Please upload a plant photo or describe symptoms using voice or text."
            )
            return
        }

        viewModelScope.launch {
            _scannerState.value = ScannerUiState.Analyzing
            val result = repository.diagnoseAndSave(
                crop = crop,
                symptomQuery = query,
                photoUri = photo
            )
            result.fold(
                onSuccess = { diagnosis ->
                    _scannerState.value = ScannerUiState.Success(diagnosis)
                },
                onFailure = { error ->
                    Log.e(TAG, "Plant deficiency scan failed", error)
                    _scannerState.value = ScannerUiState.Error(
                        error.localizedMessage ?: "Unable to complete plant deficiency analysis."
                    )
                }
            )
        }
    }

    fun deleteHistoryItem(diagnosisId: String) {
        viewModelScope.launch {
            repository.deleteDiagnosis(diagnosisId)
                .onFailure { error ->
                    _scannerState.value = ScannerUiState.Error(
                        error.localizedMessage ?: "Failed to delete diagnosis entry."
                    )
                }
        }
    }

    fun clearResult() {
        _scannerState.value = ScannerUiState.Idle
    }

    private companion object {
        const val TAG = "ScannerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
