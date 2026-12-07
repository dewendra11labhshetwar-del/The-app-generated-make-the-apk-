package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CropCatalog
import com.example.data.ensureFirebaseInitialized
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiAdvisorVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class GeminiConversationTurn(
    val id: String,
    val isUser: Boolean,
    val promptLabel: String,
    val text: String,
    val isStreaming: Boolean = false
)

data class GeminiAdvisorUiState(
    val activeCrop: CropGuide? = null,
    val activeSection: CropSection = CropSection.FULL_CYCLE,
    val activePointText: String = "",
    val turns: List<GeminiConversationTurn> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isImpactSheetOpen: Boolean = false
)

class GeminiAdvisorViewModel(application: Application) : AndroidViewModel(application) {

    private val systemPrompt: Content = content {
        text(
            """
            You are an expert agricultural advisor assisting a farmer with their personal crop notebook.
            Your advice is read-only and never auto-saved, so write clearly and cleanly for reading and copying.
            Do NOT use markdown formatting like **, ##, or backticks. Use clean numbered headings and plain dashes.
            Whenever evaluating a farmer's crop point or action, always cover:
            1. VERDICT: Beneficial, Caution Needed, or Not Recommended — with a 1-2 line summary.
            2. EFFECT ON CROP: Exact impact on plant growth, roots, leaves, flowering, grain/pod set, soil, and yield.
            3. CAUSE & WHY IT HAPPENS: Clear agricultural reason behind that effect.
            4. BENEFITS (IF APPLIED PROPERLY): Upsides and ideal conditions.
            5. RISKS & PRECAUTIONS: Possible harm, wrong timing/dosage warnings, and what to avoid.
            6. SUGGESTED ACTION (COPY-READY): Practical steps or safe adjustments the farmer can copy into their notebook.
            For follow-up questions, give direct, practical, honest answers tailored to the crop, season, and stage.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow(GeminiAdvisorUiState())
    val uiState: StateFlow<GeminiAdvisorUiState> = _uiState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private var activeJob: Job? = null
    private var turnCounter = 0

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun inspectPointInSheet(
        crop: CropGuide,
        section: CropSection,
        pointText: String,
        plan: CropPlanRecord?
    ) {
        val cleanPoint = pointText.trim()
        if (cleanPoint.isEmpty()) {
            _uiState.update {
                it.copy(
                    activeCrop = crop,
                    activeSection = section,
                    activePointText = "",
                    turns = emptyList(),
                    isLoading = false,
                    errorMessage = "Write a crop point or select a saved note first so Gemini can check its impact.",
                    isImpactSheetOpen = true
                )
            }
            return
        }
        _uiState.update { it.copy(isImpactSheetOpen = true) }
        askPointImpact(crop = crop, section = section, pointText = cleanPoint, plan = plan)
    }

    fun closeImpactSheet() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isImpactSheetOpen = false,
                isLoading = false
            )
        }
    }

    fun clearConversation() {
        activeJob?.cancel()
        chatHistory.clear()
        _uiState.update {
            it.copy(
                turns = emptyList(),
                isLoading = false,
                errorMessage = null
            )
        }
    }

    fun askPointImpact(
        crop: CropGuide,
        section: CropSection,
        pointText: String,
        plan: CropPlanRecord?
    ) {
        val cleanPoint = pointText.trim()
        if (cleanPoint.isEmpty()) {
            _uiState.update {
                it.copy(
                    activeCrop = crop,
                    activeSection = section,
                    errorMessage = "Enter a farming point or question first."
                )
            }
            return
        }

        if (!ensureFirebaseInitialized(getApplication())) {
            _uiState.update {
                it.copy(
                    activeCrop = crop,
                    activeSection = section,
                    activePointText = cleanPoint,
                    isLoading = false,
                    errorMessage = "Firebase is not configured in this APK build (google-services.json was missing when compiled). Download the APK from AI Studio or include app/google-services.json in your GitHub repository."
                )
            }
            return
        }

        activeJob?.cancel()
        chatHistory.clear()

        val plotDetails = buildPlotContext(plan)
        val prompt = """
            Crop: ${crop.name}${if (crop.localName.isNotBlank()) " (${crop.localName})" else ""}
            Season: ${crop.season.label} (${crop.season.periodLabel})
            Cross-Section: ${section.label}
            $plotDetails
            Farmer's Point / Action / Question:
            "$cleanPoint"

            Evaluate what impact and effect this action will have on the ${crop.name} crop, what causes that effect, whether it is beneficial or risky, and provide a practical copy-ready suggestion.
        """.trimIndent()

        val userTurn = GeminiConversationTurn(
            id = "u_${++turnCounter}",
            isUser = true,
            promptLabel = "${crop.name} · ${section.label}",
            text = cleanPoint
        )
        val modelTurnId = "m_${++turnCounter}"

        _uiState.update {
            it.copy(
                activeCrop = crop,
                activeSection = section,
                activePointText = cleanPoint,
                turns = listOf(userTurn),
                isLoading = true,
                errorMessage = null
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val fullReply = runWithFallback { model ->
                    val buffer = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val partial = buffer.toString()
                            _uiState.update { state ->
                                val withoutPlaceholder = state.turns.filterNot { it.id == modelTurnId }
                                state.copy(
                                    isLoading = false,
                                    turns = withoutPlaceholder + GeminiConversationTurn(
                                        id = modelTurnId,
                                        isUser = false,
                                        promptLabel = "Gemini Impact & Advice",
                                        text = partial,
                                        isStreaming = true
                                    )
                                )
                            }
                        }
                    }
                    buffer.toString()
                }

                if (fullReply.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Gemini returned an empty response. Please try again."
                        )
                    }
                } else {
                    chatHistory.add(content("user") { text(prompt) })
                    chatHistory.add(content("model") { text(fullReply) })
                    _uiState.update { state ->
                        val updatedTurns = state.turns.filterNot { it.id == modelTurnId } + GeminiConversationTurn(
                            id = modelTurnId,
                            isUser = false,
                            promptLabel = "Gemini Impact & Advice",
                            text = fullReply,
                            isStreaming = false
                        )
                        state.copy(
                            isLoading = false,
                            turns = updatedTurns,
                            errorMessage = null
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini impact request timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Gemini request timed out. Please check your connection and try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini impact request failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to get Gemini suggestion."
                    )
                }
            }
        }
    }

    fun sendFollowUp(
        followUpQuestion: String,
        crop: CropGuide?,
        section: CropSection,
        plan: CropPlanRecord?
    ) {
        val cleanQuestion = followUpQuestion.trim()
        if (cleanQuestion.isEmpty()) return

        if (!ensureFirebaseInitialized(getApplication())) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = "Firebase is not configured in this APK build (google-services.json was missing when compiled). Download the APK from AI Studio or include app/google-services.json in your GitHub repository."
                )
            }
            return
        }

        if (chatHistory.isEmpty() && crop != null) {
            askPointImpact(crop = crop, section = section, pointText = cleanQuestion, plan = plan)
            return
        }

        activeJob?.cancel()
        val userTurn = GeminiConversationTurn(
            id = "u_${++turnCounter}",
            isUser = true,
            promptLabel = "Follow-up Question",
            text = cleanQuestion
        )
        val modelTurnId = "m_${++turnCounter}"
        val snapshotHistory = chatHistory.toList()

        _uiState.update {
            it.copy(
                turns = it.turns + userTurn,
                isLoading = true,
                errorMessage = null
            )
        }

        activeJob = viewModelScope.launch {
            try {
                val fullReply = runWithFallback { model ->
                    val chat = model.startChat(history = snapshotHistory)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(cleanQuestion).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            val partial = buffer.toString()
                            _uiState.update { state ->
                                val withoutPlaceholder = state.turns.filterNot { it.id == modelTurnId }
                                state.copy(
                                    isLoading = false,
                                    turns = withoutPlaceholder + GeminiConversationTurn(
                                        id = modelTurnId,
                                        isUser = false,
                                        promptLabel = "Gemini Reply",
                                        text = partial,
                                        isStreaming = true
                                    )
                                )
                            }
                        }
                    }
                    buffer.toString()
                }

                if (fullReply.isBlank()) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Gemini returned an empty reply. Please try again."
                        )
                    }
                } else {
                    chatHistory.add(content("user") { text(cleanQuestion) })
                    chatHistory.add(content("model") { text(fullReply) })
                    _uiState.update { state ->
                        val updatedTurns = state.turns.filterNot { it.id == modelTurnId } + GeminiConversationTurn(
                            id = modelTurnId,
                            isUser = false,
                            promptLabel = "Gemini Reply",
                            text = fullReply,
                            isStreaming = false
                        )
                        state.copy(
                            isLoading = false,
                            turns = updatedTurns,
                            errorMessage = null
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini follow-up timed out after fallback", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Gemini request timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini follow-up failed", e)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.localizedMessage ?: "Failed to get Gemini reply."
                    )
                }
            }
        }
    }

    private fun buildPlotContext(plan: CropPlanRecord?): String {
        if (plan == null) return "Plot Context: Not specified"
        val parts = mutableListOf<String>()
        if (plan.sowingDateMillis > 0L) {
            val days = CropCatalog.daysSinceSowing(plan.sowingDateMillis)
            val dateStr = CropCatalog.formatDate(plan.sowingDateMillis)
            parts.add(
                if (plan.sown && days >= 0) "Sown on $dateStr (Day $days)"
                else "Planned sowing date: $dateStr"
            )
        }
        if (plan.areaAcres > 0.0) {
            parts.add("Plot area: ${plan.areaAcres} acres")
        }
        if (plan.varietyNote.isNotBlank()) {
            parts.add("Farmer variety/plot note: ${plan.varietyNote}")
        }
        return if (parts.isEmpty()) "Plot Context: Not specified" else "Plot Context: ${parts.joinToString(" · ")}"
    }
}
