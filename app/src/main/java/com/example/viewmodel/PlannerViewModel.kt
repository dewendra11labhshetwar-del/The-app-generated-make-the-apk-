package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CropCatalog
import com.example.data.FarmingRepository
import com.example.model.ActionImpactAnalysis
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSearchAnswer
import com.example.model.CropSearchRecord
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
    val completedStepKeys: Set<String> = emptySet(),
    val actionPoints: List<CropActionPoint> = emptyList(),
    val searchHistory: List<CropSearchRecord> = emptyList(),
    val selectedSpraySeasonFilter: Season? = null,
    val syncErrorMessage: String? = null
)

sealed interface ActionImpactUiState {
    data object Idle : ActionImpactUiState
    data object Analyzing : ActionImpactUiState
    data class Ready(val analysis: ActionImpactAnalysis) : ActionImpactUiState
    data class Error(val message: String) : ActionImpactUiState
}

sealed interface CropSearchUiState {
    data object Idle : CropSearchUiState
    data object Searching : CropSearchUiState
    data class Success(val answer: CropSearchAnswer) : CropSearchUiState
    data class Error(val message: String) : CropSearchUiState
}

class PlannerViewModel(
    private val repository: FarmingRepository
) : ViewModel() {

    private val _selectedSeason = MutableStateFlow(Season.KHARIF)
    private val _spraySeasonFilter = MutableStateFlow<Season?>(null)
    private val _mutationError = MutableStateFlow<String?>(null)

    private val _actionImpactState = MutableStateFlow<ActionImpactUiState>(ActionImpactUiState.Idle)
    val actionImpactState: StateFlow<ActionImpactUiState> = _actionImpactState.asStateFlow()

    private val _cropSearchState = MutableStateFlow<CropSearchUiState>(CropSearchUiState.Idle)
    val cropSearchState: StateFlow<CropSearchUiState> = _cropSearchState.asStateFlow()

    val uiState: StateFlow<PlannerUiState> = combine(
        _selectedSeason,
        repository.observeAllCrops(),
        repository.observeAllPlans(),
        repository.observeCompletedStepIds(),
        repository.observeActionPoints(),
        repository.observeSearchHistory(),
        _spraySeasonFilter,
        _mutationError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val season = values[0] as Season
        @Suppress("UNCHECKED_CAST")
        val allCrops = values[1] as List<CropGuide>
        @Suppress("UNCHECKED_CAST")
        val rawPlans = values[2] as Map<String, CropPlanRecord>
        @Suppress("UNCHECKED_CAST")
        val completedKeys = values[3] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val points = values[4] as List<CropActionPoint>
        @Suppress("UNCHECKED_CAST")
        val searches = values[5] as List<CropSearchRecord>
        val sprayFilter = values[6] as Season?
        val mutationErr = values[7] as String?

        val plansByCrop = allCrops.associate { crop ->
            val saved = rawPlans[crop.id]
            val record = saved ?: CropPlanRecord(
                id = crop.id,
                cropId = crop.id,
                sowingDateMillis = CropCatalog.defaultSowingMillis(crop),
                sown = false,
                areaAcres = 2.0,
                varietyNote = crop.recommendedVarieties.substringBefore(",")
            )
            crop.id to record
        }

        PlannerUiState(
            selectedSeason = season,
            crops = allCrops,
            plansByCropId = plansByCrop,
            completedStepKeys = completedKeys,
            actionPoints = points,
            searchHistory = searches,
            selectedSpraySeasonFilter = sprayFilter,
            syncErrorMessage = mutationErr
        )
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.w(TAG, "Error observing planner data", error)
        emit(
            PlannerUiState(
                selectedSeason = _selectedSeason.value,
                selectedSpraySeasonFilter = _spraySeasonFilter.value,
                syncErrorMessage = error.localizedMessage ?: "Failed to load crop planner data."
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

    fun selectSpraySeasonFilter(season: Season?) {
        _spraySeasonFilter.value = season
    }

    fun clearSyncError() {
        _mutationError.value = null
    }

    fun clearSearchResult() {
        _cropSearchState.value = CropSearchUiState.Idle
    }

    suspend fun persistLogoUri(context: Context, uriString: String): Result<String> =
        repository.persistPickedLogoToAppStorage(context, uriString)

    fun addCustomCrop(
        name: String,
        localName: String,
        season: Season,
        durationDays: Int,
        sowingWindow: String,
        recommendedVarieties: String,
        seedRatePerAcre: String,
        spacing: String,
        npkRatioPerAcre: String,
        logoPath: String,
        notes: String,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.addCustomCrop(
                name = name,
                localName = localName,
                season = season,
                durationDays = durationDays,
                sowingWindow = sowingWindow,
                recommendedVarieties = recommendedVarieties,
                seedRatePerAcre = seedRatePerAcre,
                spacing = spacing,
                npkRatioPerAcre = npkRatioPerAcre,
                logoPath = logoPath,
                notes = notes
            ).fold(
                onSuccess = { newId ->
                    _selectedSeason.value = season
                    onCreated(newId)
                },
                onFailure = { error ->
                    _mutationError.value = error.localizedMessage ?: "Unable to add custom crop."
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
                _mutationError.value = error.localizedMessage ?: "Failed to save sowing details."
            }
        }
    }

    fun toggleStepCompletion(cropId: String, stepId: String, stepType: String) {
        viewModelScope.launch {
            _mutationError.value = null
            val key = "${cropId}_$stepId"
            val isDone = uiState.value.completedStepKeys.contains(key)
            repository.toggleStepCompletion(cropId, stepId, stepType, isDone)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to update step status."
                }
        }
    }

    fun addAndAnalyzeActionPoint(
        cropId: String,
        section: CropSection,
        pointText: String
    ) {
        val clean = pointText.trim()
        if (clean.isBlank()) {
            _actionImpactState.value = ActionImpactUiState.Error(
                "Enter your planned farm action or point from sowing to harvesting first."
            )
            return
        }
        viewModelScope.launch {
            _actionImpactState.value = ActionImpactUiState.Analyzing
            val crop = CropCatalog.byId(cropId, uiState.value.crops)
            val result = repository.analyzeAndSaveActionPoint(
                crop = crop,
                section = section,
                pointText = clean
            )
            result.fold(
                onSuccess = { analysis ->
                    _actionImpactState.value = ActionImpactUiState.Ready(analysis)
                },
                onFailure = { error ->
                    Log.e(TAG, "Action impact analysis failed", error)
                    _actionImpactState.value = ActionImpactUiState.Error(
                        error.localizedMessage ?: "Could not evaluate action plan."
                    )
                }
            )
        }
    }

    fun searchCropInfo(cropId: String, query: String) {
        val clean = query.trim()
        if (clean.isBlank()) {
            _cropSearchState.value = CropSearchUiState.Error("Enter what you want to search first.")
            return
        }
        viewModelScope.launch {
            _cropSearchState.value = CropSearchUiState.Searching
            val crop = CropCatalog.byId(cropId, uiState.value.crops)
            repository.searchAndSaveCropGuidance(crop, clean).fold(
                onSuccess = { answer ->
                    _cropSearchState.value = CropSearchUiState.Success(answer)
                },
                onFailure = { error ->
                    Log.e(TAG, "Crop search failed", error)
                    _cropSearchState.value = CropSearchUiState.Error(
                        error.localizedMessage ?: "Unable to fetch search result right now."
                    )
                }
            )
        }
    }

    fun promoteSearchToPlan(record: CropSearchRecord) {
        viewModelScope.launch {
            _mutationError.value = null
            val crop = CropCatalog.byId(record.cropId, uiState.value.crops)
            repository.promoteSearchToMindPlan(record, crop)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to save search to crop plan."
                }
        }
    }

    fun deleteSearchHistory(searchId: String) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.deleteSearchHistory(searchId)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to delete search entry."
                }
        }
    }

    fun updateActionPointDecision(pointId: String, decision: String) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.updateActionPointDecision(pointId, decision)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to update action decision."
                }
        }
    }

    fun deleteActionPoint(pointId: String) {
        viewModelScope.launch {
            _mutationError.value = null
            repository.deleteActionPoint(pointId)
                .onFailure { error ->
                    _mutationError.value = error.localizedMessage ?: "Failed to delete action point."
                }
        }
    }

    fun clearImpactPreview() {
        _actionImpactState.value = ActionImpactUiState.Idle
    }

    private companion object {
        const val TAG = "PlannerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
