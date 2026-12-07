package com.example.model

enum class PlantPartScope(val label: String) {
    WHOLE_PLANT("Whole Plant"),
    OLDER_LEAVES("Lower / Older Leaves"),
    NEW_LEAVES("Upper / New Leaves"),
    STEM_ROOTS("Stem / Collar / Roots"),
    FLOWER_POD("Flowers / Fruits / Pods")
}

data class PlantDiagnosisResult(
    val identifiedCondition: String,
    val deficiencyElement: String,
    val confidenceLevel: String,
    val severity: String,
    val visualSymptomsObserved: List<String>,
    val scientificCause: String,
    val differentialCheck: String,
    val immediateFoliarSolution: String,
    val soilAndLongTermSolution: String,
    val researchConsensus: String,
    val researchSearchQueries: List<String>,
    val copyReadyNote: String
)

data class PlantFollowUpTurn(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

data class PlantDiagnosisUiState(
    val selectedPhotoUri: String? = null,
    val isPreparingPhoto: Boolean = false,
    val isAnalyzing: Boolean = false,
    val isFollowUpLoading: Boolean = false,
    val statusNote: String? = null,
    val errorMessage: String? = null,
    val result: PlantDiagnosisResult? = null,
    val followUpTurns: List<PlantFollowUpTurn> = emptyList(),
    val lastCropName: String? = null
)
