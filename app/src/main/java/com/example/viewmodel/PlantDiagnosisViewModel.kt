package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PlantPhotoHelper
import com.example.data.ensureFirebaseInitialized
import com.example.model.CropGuide
import com.example.model.PlantDiagnosisResult
import com.example.model.PlantDiagnosisUiState
import com.example.model.PlantFollowUpTurn
import com.example.model.PlantPartScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val PLANT_AI_TAG = "PlantDiagnosisVM"
private const val PLANT_PRIMARY_TIMEOUT_MS = 25_000L
private const val PLANT_FALLBACK_TIMEOUT_MS = 35_000L

private val PLANT_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val PLANT_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val PLANT_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class PlantDiagnosisViewModel(application: Application) : AndroidViewModel(application) {

    private val diagnosisSystemInstruction: Content = content {
        text(
            """
            You are Krishi AI, an agricultural plant nutritionist, soil scientist, and plant pathologist.
            Analyze the uploaded plant/leaf/stem/root photograph by cross-referencing peer-reviewed farming research (ICAR, KVK, FAO, CGIAR, and state agricultural university extension manuals).
            Carefully distinguish mobile vs. immobile nutrient deficiencies (e.g., N, P, K, Mg on older lower leaves vs. Fe, Zn, B, Ca, S on young upper leaves), toxicity symptoms, water stress, or biotic fungal/bacterial/viral/pest damage if the photo indicates a non-nutritional issue.
            Be scientifically honest: if image focus, lighting, or angle limits certainty, state Moderate or Low confidence and explain what close-up check resolves it.
            Provide practical, research-backed foliar spray concentrations, soil pH/amendment steps, and targeted scientific search queries for deeper verification.
            Keep text clean without markdown asterisks or hash headers.
            """.trimIndent()
        )
    }

    private val followUpSystemInstruction: Content = content {
        text(
            """
            You are Krishi AI, a read-only agricultural research advisor answering follow-up questions about the farmer's diagnosed plant photograph.
            Give clear, scientific, field-practical advice grounded in agronomy research (nutrient interactions, spray tank compatibility, soil pH effects, and safe dosages).
            Do not use markdown formatting like **, ##, or backticks; use clean numbered points and plain dashes so farmers can copy text easily into their notebook.
            """.trimIndent()
        )
    }

    private val diagnosisSchema = Schema.obj(
        properties = mapOf(
            "identifiedCondition" to Schema.string(
                description = "Exact primary plant nutrient deficiency, toxicity, or disease identified (e.g. 'Zinc (Zn) Deficiency' or 'Nitrogen (N) Deficiency')."
            ),
            "deficiencyElement" to Schema.string(
                description = "Nutrient symbol and mobility or category (e.g. 'Zn · Micronutrient (Immobile)' or 'N · Macronutrient (Mobile)')."
            ),
            "confidenceLevel" to Schema.enumeration(
                values = listOf("High", "Moderate", "Low"),
                description = "Diagnostic confidence based on photo clarity and symptom specificity."
            ),
            "severity" to Schema.enumeration(
                values = listOf("Mild", "Moderate", "Severe", "Uncertain"),
                description = "Observed crop stress severity."
            ),
            "visualSymptomsObserved" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 specific visual leaf/stem/color/pattern symptoms observed in the photo."
            ),
            "scientificCause" to Schema.string(
                description = "Plant physiology and soil chemistry cause (nutrient mobility, soil pH lockup, moisture, or antagonism)."
            ),
            "differentialCheck" to Schema.string(
                description = "Similar look-alike deficiencies or diseases to rule out and how the farmer can verify in the field."
            ),
            "immediateFoliarSolution" to Schema.string(
                description = "Research-backed immediate foliar spray or rapid rescue action with exact salt/chelate compound, dosage (% or g/L), and timing."
            ),
            "soilAndLongTermSolution" to Schema.string(
                description = "Basal/soil nutrient correction, pH target, organic matter, and prevention for next stages."
            ),
            "researchConsensus" to Schema.string(
                description = "Synthesis of ICAR, KVK, FAO, and university extension research trials supporting this diagnosis and remedy."
            ),
            "researchSearchQueries" to Schema.array(
                items = Schema.string(),
                description = "3 concise scientific web search queries for ICAR, Google Scholar, or extension research verification."
            ),
            "copyReadyNote" to Schema.string(
                description = "A clean 2-3 line plain-text summary the farmer can copy into their crop notebook."
            )
        )
    )

    private fun structuredConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diagnosisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun followUpConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = diagnosisSystemInstruction,
            generationConfig = structuredConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStructuredModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = diagnosisSystemInstruction,
            generationConfig = structuredConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryFollowUpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = followUpSystemInstruction,
            generationConfig = followUpConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackFollowUpModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = followUpSystemInstruction,
            generationConfig = followUpConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val _uiState = MutableStateFlow(PlantDiagnosisUiState())
    val uiState: StateFlow<PlantDiagnosisUiState> = _uiState.asStateFlow()

    private val followUpHistory = mutableListOf<Content>()
    private var activeBitmap: Bitmap? = null
    private var activeAnalysisJob: Job? = null
    private var activeFollowUpJob: Job? = null
    private var turnSeq = 0

    fun setSelectedPhoto(uriString: String?) {
        activeAnalysisJob?.cancel()
        activeFollowUpJob?.cancel()
        followUpHistory.clear()
        activeBitmap = null
        _uiState.update {
            it.copy(
                selectedPhotoUri = uriString,
                result = null,
                followUpTurns = emptyList(),
                errorMessage = null,
                statusNote = null,
                isAnalyzing = false,
                isFollowUpLoading = false
            )
        }
    }

    fun clearDiagnosis() {
        activeAnalysisJob?.cancel()
        activeFollowUpJob?.cancel()
        followUpHistory.clear()
        activeBitmap = null
        _uiState.value = PlantDiagnosisUiState()
    }

    fun analyzePlantPhoto(
        crop: CropGuide?,
        plantPart: PlantPartScope,
        fieldNote: String
    ) {
        val uriString = _uiState.value.selectedPhotoUri
        if (uriString.isNullOrBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Upload or take a clear photo of the affected plant leaf first.")
            }
            return
        }

        if (!ensureFirebaseInitialized(getApplication())) {
            _uiState.update {
                it.copy(
                    isPreparingPhoto = false,
                    isAnalyzing = false,
                    errorMessage = "Krishi AI photo diagnosis is unavailable in this build because google-services.json was missing when compiled. Use 'Search Research Online' below or build the APK from AI Studio."
                )
            }
            return
        }

        activeAnalysisJob?.cancel()
        activeFollowUpJob?.cancel()
        followUpHistory.clear()

        val cropLabel = crop?.let {
            if (it.localName.isNotBlank()) "${it.name} (${it.localName}, ${it.season.label})"
            else "${it.name} (${it.season.label})"
        } ?: "Auto-detect crop species from image"

        val promptText = buildString {
            appendLine("Identify the exact plant nutrient deficiency (or disease/stress if non-nutritional) from this uploaded plant photo.")
            appendLine("Crop: $cropLabel")
            appendLine("Plant Part Photographed: ${plantPart.label}")
            if (fieldNote.isNotBlank()) {
                appendLine("Farmer's Field Observation: ${fieldNote.trim()}")
            }
            append("Analyze across agricultural research (ICAR, FAO, university extension trials) and return a complete scientific diagnosis, exact foliar & soil dosage recommendations, differential checks, and research queries.")
        }

        _uiState.update {
            it.copy(
                isPreparingPhoto = true,
                isAnalyzing = false,
                errorMessage = null,
                statusNote = "Preparing high-clarity plant image...",
                result = null,
                followUpTurns = emptyList(),
                lastCropName = crop?.name
            )
        }

        activeAnalysisJob = viewModelScope.launch {
            try {
                val bitmapResult = PlantPhotoHelper.decodeDiagnosisBitmap(getApplication(), uriString)
                val bitmap = bitmapResult.getOrElse { err ->
                    _uiState.update {
                        it.copy(
                            isPreparingPhoto = false,
                            isAnalyzing = false,
                            statusNote = null,
                            errorMessage = err.localizedMessage ?: "Could not read the selected photo."
                        )
                    }
                    return@launch
                }
                activeBitmap = bitmap

                _uiState.update {
                    it.copy(
                        isPreparingPhoto = false,
                        isAnalyzing = true,
                        statusNote = "Krishi AI is scanning leaf symptoms & farming research..."
                    )
                }

                val multimodalPrompt = content {
                    image(bitmap)
                    text(promptText)
                }

                val rawJson = runWithFallback(
                    primary = primaryStructuredModel,
                    fallback = fallbackStructuredModel
                ) { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(multimodalPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                        }
                    }
                    buffer.toString()
                }

                if (rawJson.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isAnalyzing = false,
                            statusNote = null,
                            errorMessage = "Krishi AI returned an empty analysis. Please try again with a clearer leaf photo."
                        )
                    }
                    return@launch
                }

                val parsed = parseDiagnosisJson(rawJson)
                followUpHistory.add(content("user") {
                    image(bitmap)
                    text(promptText)
                })
                followUpHistory.add(content("model") {
                    text(
                        """
                        Identified Condition: ${parsed.identifiedCondition} (${parsed.deficiencyElement})
                        Confidence: ${parsed.confidenceLevel} | Severity: ${parsed.severity}
                        Cause: ${parsed.scientificCause}
                        Immediate Foliar Solution: ${parsed.immediateFoliarSolution}
                        Soil & Long-Term Solution: ${parsed.soilAndLongTermSolution}
                        Research Basis: ${parsed.researchConsensus}
                        """.trimIndent()
                    )
                })

                _uiState.update {
                    it.copy(
                        isPreparingPhoto = false,
                        isAnalyzing = false,
                        statusNote = null,
                        errorMessage = null,
                        result = parsed
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PLANT_AI_TAG, "Plant diagnosis timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        isPreparingPhoto = false,
                        isAnalyzing = false,
                        statusNote = null,
                        errorMessage = "Plant photo analysis timed out. Check your internet connection and retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PLANT_AI_TAG, "Plant diagnosis failed", e)
                _uiState.update {
                    it.copy(
                        isPreparingPhoto = false,
                        isAnalyzing = false,
                        statusNote = null,
                        errorMessage = e.localizedMessage ?: "Failed to analyze plant photo."
                    )
                }
            }
        }
    }

    fun sendFollowUp(question: String) {
        val cleanQuestion = question.trim()
        if (cleanQuestion.isEmpty()) return

        if (!ensureFirebaseInitialized(getApplication())) {
            _uiState.update {
                it.copy(errorMessage = "Krishi AI is not initialized in this APK build.")
            }
            return
        }

        if (followUpHistory.isEmpty()) {
            _uiState.update {
                it.copy(errorMessage = "Run a plant photo diagnosis first before asking a follow-up.")
            }
            return
        }

        activeFollowUpJob?.cancel()
        val userTurn = PlantFollowUpTurn(
            id = "pfu_${++turnSeq}",
            isUser = true,
            text = cleanQuestion
        )
        val modelTurnId = "pfm_${++turnSeq}"
        val snapshotHistory = followUpHistory.toList()

        _uiState.update {
            it.copy(
                followUpTurns = it.followUpTurns + userTurn,
                isFollowUpLoading = true,
                errorMessage = null
            )
        }

        activeFollowUpJob = viewModelScope.launch {
            try {
                val reply = runWithFallback(
                    primary = primaryFollowUpModel,
                    fallback = fallbackFollowUpModel
                ) { model ->
                    val chat = model.startChat(history = snapshotHistory)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(cleanQuestion).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val partial = buffer.toString()
                            _uiState.update { state ->
                                val base = state.followUpTurns.filterNot { it.id == modelTurnId }
                                state.copy(
                                    isFollowUpLoading = false,
                                    followUpTurns = base + PlantFollowUpTurn(
                                        id = modelTurnId,
                                        isUser = false,
                                        text = partial,
                                        isStreaming = true
                                    )
                                )
                            }
                        }
                    }
                    buffer.toString()
                }

                if (reply.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isFollowUpLoading = false,
                            errorMessage = "Krishi AI returned an empty follow-up reply."
                        )
                    }
                } else {
                    followUpHistory.add(content("user") { text(cleanQuestion) })
                    followUpHistory.add(content("model") { text(reply) })
                    _uiState.update { state ->
                        val base = state.followUpTurns.filterNot { it.id == modelTurnId }
                        state.copy(
                            isFollowUpLoading = false,
                            followUpTurns = base + PlantFollowUpTurn(
                                id = modelTurnId,
                                isUser = false,
                                text = reply,
                                isStreaming = false
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(PLANT_AI_TAG, "Follow-up timed out", e)
                _uiState.update {
                    it.copy(
                        isFollowUpLoading = false,
                        errorMessage = "Follow-up timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(PLANT_AI_TAG, "Follow-up failed", e)
                _uiState.update {
                    it.copy(
                        isFollowUpLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to answer follow-up question."
                    )
                }
            }
        }
    }

    private fun parseDiagnosisJson(rawJson: String): PlantDiagnosisResult {
        val json = JSONObject(rawJson)
        val symptoms = json.optStringList("visualSymptomsObserved")
        val queries = json.optStringList("researchSearchQueries")
        return PlantDiagnosisResult(
            identifiedCondition = json.optString("identifiedCondition", "Undetermined Plant Stress"),
            deficiencyElement = json.optString("deficiencyElement", "Nutrient / Stress Assessment"),
            confidenceLevel = json.optString("confidenceLevel", "Moderate"),
            severity = json.optString("severity", "Uncertain"),
            visualSymptomsObserved = symptoms,
            scientificCause = json.optString("scientificCause", ""),
            differentialCheck = json.optString("differentialCheck", ""),
            immediateFoliarSolution = json.optString("immediateFoliarSolution", ""),
            soilAndLongTermSolution = json.optString("soilAndLongTermSolution", ""),
            researchConsensus = json.optString("researchConsensus", ""),
            researchSearchQueries = queries,
            copyReadyNote = json.optString("copyReadyNote", "")
        )
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val array: JSONArray = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || PLANT_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return PLANT_TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                PLANT_TRANSIENT_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PLANT_PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(PLANT_AI_TAG, "Primary model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(PLANT_AI_TAG, "Primary model transient failure; failing over to flash-lite", e)
        }
        return withTimeout(PLANT_FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
