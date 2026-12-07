package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CropCatalog
import com.example.data.FarmingRepository
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.example.model.Season
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PlannerUiState(
    val selectedSeason: Season = Season.KHARIF,
    val crops: List<CropGuide> = CropCatalog.allCrops,
    val plansByCropId: Map<String, CropPlanRecord> = emptyMap(),
    val notes: List<CropActionPoint> = emptyList(),
    val selectedTaskFilter: Season? = null,
    val syncErrorMessage: String? = null
)

sealed interface NoteSaveUiState {
    data object Idle : NoteSaveUiState
    data object Saving : NoteSaveUiState
    data class Saved(val sectionLabel: String) : NoteSaveUiState
    data class Error(val message: String) : NoteSaveUiState
}

class PlannerViewModel(
    private val repository: FarmingRepository
) : ViewModel() {

    private val _selectedSeason = MutableStateFlow(Season.KHARIF)
    private val _taskSeasonFilter = MutableStateFlow<Season?>(null)
    private val _mutationError = MutableStateFlow<String?>(null)
    private val _noteSaveState = MutableStateFlow<NoteSaveUiState>(NoteSaveUiState.Idle)
    val noteSaveState: StateFlow<NoteSaveUiState> = _noteSaveState.asStateFlow()

    val uiState: StateFlow<PlannerUiState> = combine(
        _selectedSeason,
        repository.observeAllCrops(),
        repository.observeAllPlans(),
        repository.observeActionPoints(),
        _taskSeasonFilter,
        _mutationError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val season = values[0] as Season
        @Suppress("UNCHECKED_CAST")
        val allCrops = values[1] as List<CropGuide>
        @Suppress("UNCHECKED_CAST")
        val rawPlans = values[2] as Map<String, CropPlanRecord>
        @Suppress("UNCHECKED_CAST")
        val savedNotes = values[3] as List<CropActionPoint>
        val taskFilter = values[4] as Season?
        val mutationErr = values[5] as String?

        val plansByCrop = allCrops.associate { crop ->
            val saved = rawPlans[crop.id]
            val record = saved ?: CropPlanRecord(
                id = crop.id,
                cropId = crop.id,
                sowingDateMillis = 0L,
                sown = false,
                areaAcres = 0.0,
                varietyNote = ""
            )
            crop.id to record
        }

        PlannerUiState(
            selectedSeason = season,
            crops = allCrops,
            plansByCropId = plansByCrop,
            notes = savedNotes,
            selectedTaskFilter = taskFilter,
            syncErrorMessage = mutationErr
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing notebook data", error)
        emit(
            PlannerUiState(
                selectedSeason = _selectedSeason.value,
                selectedTaskFilter = _taskSeasonFilter.value,
                syncErrorMessage = error.localizedMessage ?: "Failed to load crop notebook."
            )
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PlannerUiState()
    )

    fun selectSeason(season: Season) {
        _selectedSeason.value = season
    }

    fun selectTaskSeasonFilter(season: Season?) {
        _taskSeasonFilter.value = season
    }

    fun clearSyncError() {
        _mutationError.value = null
    }

    fun clearNoteSaveState() {
        _noteSaveState.value = NoteSaveUiState.Idle
    }

    suspend fun persistLogoUri(context: Context, uriString: String): Result<String> =
        repository.persistPickedLogoToAppStorage(context, uriString)

    fun addCustomCrop(
        name: String,
        localName: String,
        season: Season,
        logoPath: String,
        initialNote: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.addCustomCrop(
                name = name,
                localName = localName,
                season = season,
                logoPath = logoPath,
                initialNote = initialNote
            ).fold(
                onSuccess = { newId ->
                    _selectedSeason.value = season
                    onCreated(newId)
                },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Unable to add crop."
                }
            )
        }
    }

    fun deleteCustomCrop(cropId: String, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.deleteCustomCrop(cropId)
                .onSuccess { onDeleted() }
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to remove custom crop."
                }
        }
    }

    fun saveSowingDetails(
        cropId: String,
        sowingDateMillis: Long,
        sown: Boolean,
        areaAcres: Double,
        varietyNote: String
    ) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.saveSowingDetails(
                cropId = cropId,
                sowingDateMillis = sowingDateMillis,
                sown = sown,
                areaAcres = areaAcres,
                varietyNote = varietyNote
            ).onFailure { error ->
                _mutationError.value = error.localizedMessage ?: "Failed to save plot details."
            }
        }
    }

    fun saveMindNote(
        cropId: String,
        section: CropSection,
        pointText: String,
        status: String = "NOTE",
        onSaved: () -> Unit = {}
    ) {
        val clean = pointText.trim()
        if (clean.isBlank()) {
            _noteSaveState.value = NoteSaveUiState.Error("Write your mind point before saving.")
            return
        }
        viewModelScope.launch {
            _noteSaveState.value = NoteSaveUiState.Saving
            repository.saveMindNote(
                cropId = cropId,
                section = section,
                pointText = clean,
                status = status
            ).fold(
                onSuccess = {
                    _noteSaveState.value = NoteSaveUiState.Saved(section.label)
                    onSaved()
                },
                onFailure = { error ->
                    _noteSaveState.value = NoteSaveUiState.Error(
                        error.localizedMessage ?: "Unable to save note."
                    )
                }
            )
        }
    }

    fun editMindNote(
        pointId: String,
        section: CropSection,
        pointText: String
    ) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.editMindNote(pointId, section, pointText)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to update note."
                }
        }
    }

    fun updateNoteStatus(pointId: String, status: String) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.updateMindNoteStatus(pointId, status)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to update note status."
                }
        }
    }

    fun deleteNote(pointId: String) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.deleteMindNote(pointId)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to delete note."
                }
        }
    }

    private companion object {
        const val TAG = "PlannerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
