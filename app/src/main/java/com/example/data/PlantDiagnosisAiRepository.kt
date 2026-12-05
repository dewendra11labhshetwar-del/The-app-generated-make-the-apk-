package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.model.ActionImpactAnalysis
import com.example.model.CropSearchAnswer
import com.example.model.CropSection
import com.example.model.PlantDiagnosisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "PlantDiagnosisAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_IMAGE_EDGE_PX = 1024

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

interface PlantDiagnosisAiRepository {
    suspend fun diagnosePlantDeficiency(
        cropName: String,
        seasonLabel: String,
        symptomQuery: String,
        photoUri: String?
    ): PlantDiagnosisResult

    suspend fun analyzeActionImpact(
        cropName: String,
        seasonLabel: String,
        section: CropSection,
        actionPoint: String
    ): ActionImpactAnalysis

    suspend fun searchCropGuidance(
        cropId: String,
        cropName: String,
        seasonLabel: String,
        query: String
    ): CropSearchAnswer
}

class FirebaseAiPlantRepository(context: Context) : PlantDiagnosisAiRepository {

    private val appContext = context.applicationContext

    private val diagnosisSchema = Schema.obj(
        properties = mapOf(
            "deficiencyTitle" to Schema.string(description = "Concise title of the nutrient deficiency, disease, or pest issue."),
            "nutrientOrCause" to Schema.string(description = "Primary nutrient deficit or causal pest/pathogen."),
            "severity" to Schema.enumeration(
                values = listOf("Mild", "Moderate", "High Watch"),
                description = "Severity level of the issue."
            ),
            "description" to Schema.string(description = "Detailed agronomic explanation of the visible leaf/plant symptoms."),
            "remedySteps" to Schema.array(
                items = Schema.string(),
                description = "3 to 4 actionable corrective spray or soil remedies with dosages."
            ),
            "precautions" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 important spraying or field precautions."
            )
        )
    )

    private val actionImpactSchema = Schema.obj(
        properties = mapOf(
            "bestOption" to Schema.string(description = "Clear, direct recommendation of the single best option the farmer should follow for this planned step."),
            "plantEffect" to Schema.string(description = "How this planned action affects crop physiology and field performance."),
            "upsideHelps" to Schema.string(description = "Front-side benefit: how this action helps increase yield or plant vigor."),
            "downsideRisks" to Schema.string(description = "Downside risk: how this action could harm the plant, roots, flowers, or soil."),
            "possibleCauses" to Schema.string(description = "Agronomic causes behind potential harm or failure."),
            "verdict" to Schema.enumeration(
                values = listOf("Recommended", "Proceed with Caution", "Avoid / Modify"),
                description = "Overall recommendation verdict."
            ),
            "alternativeSuggestion" to Schema.string(description = "Safer, better-timed, or higher-efficiency alternative practice.")
        )
    )

    private val searchGuidanceSchema = Schema.obj(
        properties = mapOf(
            "resultSummary" to Schema.string(description = "Clear, practical agronomic answer to the farmer's search question."),
            "bestOptionPlan" to Schema.string(description = "Concrete step-by-step action plan the farmer should save and follow for this crop."),
            "precautions" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 key precautions to avoid plant harm or yield loss."
            )
        )
    )

    private val agronomySystemInstruction = content {
        text(
            "You are a senior Indian agronomy specialist advising farmers for the 2027-2028 Kharif and Rabi seasons. " +
                "Provide practical, concise, dosage-accurate guidance for Soybean, Cotton, Turmeric, Gram (Chickpea), Wheat, Jowar, and custom farm crops. " +
                "Keep advice safe, grounded in balanced nutrient and integrated pest management, and never invent chemical names."
        )
    }

    private fun diagnosisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = diagnosisSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun actionImpactConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = actionImpactSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun searchConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = searchGuidanceSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryDiagnosisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = diagnosisConfig(ThinkingLevel.LOW),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val fallbackDiagnosisModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = diagnosisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val primaryActionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = actionImpactConfig(ThinkingLevel.LOW),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val fallbackActionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = actionImpactConfig(ThinkingLevel.MINIMAL),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = searchConfig(ThinkingLevel.LOW),
            systemInstruction = agronomySystemInstruction
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = searchConfig(ThinkingLevel.MINIMAL),
            systemInstruction = agronomySystemInstruction
        )
    }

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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back to $FALLBACK_MODEL", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    override suspend fun diagnosePlantDeficiency(
        cropName: String,
        seasonLabel: String,
        symptomQuery: String,
        photoUri: String?
    ): PlantDiagnosisResult {
        val cleanSymptom = symptomQuery.trim().ifBlank { "Visual leaf inspection from uploaded photo" }
        val leafBitmap = photoUri?.let { loadScaledBitmap(it) }

        val prompt = content {
            leafBitmap?.let { image(it) }
            text(
                buildString {
                    appendLine("Crop: $cropName ($seasonLabel)")
                    appendLine("Farmer's voice/text symptom description: $cleanSymptom")
                    if (leafBitmap != null) {
                        appendLine("A leaf/plant photo is attached. Inspect color, chlorosis patterns, necrosis, curling, and pest signs in the image alongside the described symptoms.")
                    } else {
                        appendLine("No photo was provided; diagnose based on the crop, season, and described symptoms.")
                    }
                    append("Identify the deficiency or pest/disease issue and return the structured JSON.")
                }
            )
        }

        val jsonString = runWithFallback(primaryDiagnosisModel, fallbackDiagnosisModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty plant diagnosis response.")
        }

        val json = JSONObject(jsonString)
        val remediesArray = json.optJSONArray("remedySteps")
        val remedies = if (remediesArray != null) {
            (0 until remediesArray.length())
                .mapNotNull { remediesArray.optString(it)?.takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }.ifEmpty {
            listOf("Consult local krishi center with a fresh leaf sample before applying heavy sprays.")
        }

        val precautionsArray = json.optJSONArray("precautions")
        val precautions = if (precautionsArray != null) {
            (0 until precautionsArray.length())
                .mapNotNull { precautionsArray.optString(it)?.takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }.ifEmpty {
            listOf("Spray during cool morning or evening hours and verify field drainage.")
        }

        return PlantDiagnosisResult(
            cropName = cropName.take(80),
            symptomQuery = cleanSymptom.take(500),
            photoUri = photoUri?.take(1000),
            deficiencyTitle = json.getString("deficiencyTitle").take(160),
            nutrientOrCause = json.getString("nutrientOrCause").take(160),
            severity = json.optString("severity", "Moderate").take(60),
            description = json.getString("description").take(2000),
            remedySteps = remedies,
            precautions = precautions,
            isSampleResponse = false
        )
    }

    override suspend fun analyzeActionImpact(
        cropName: String,
        seasonLabel: String,
        section: CropSection,
        actionPoint: String
    ): ActionImpactAnalysis {
        val cleanAction = actionPoint.trim().take(400)
        val prompt = buildString {
            appendLine("Crop: $cropName ($seasonLabel)")
            appendLine("Crop Plan Segment: ${section.label}")
            appendLine("Farmer's Mind / Planned Step (Sowing to Harvesting): \"$cleanAction\"")
            append(
                "Tell the farmer clearly what is the BEST OPTION to do (bestOption), how this step affects the plant and farm (plantEffect), " +
                    "front-side yield benefit (upsideHelps), downside/harm risk (downsideRisks), agronomic causes (possibleCauses), " +
                    "verdict (Recommended, Proceed with Caution, or Avoid / Modify), and an alternativeSuggestion."
            )
        }

        val jsonString = runWithFallback(primaryActionModel, fallbackActionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty impact analysis response.")
        }

        val json = JSONObject(jsonString)
        val alt = json.getString("alternativeSuggestion").take(1000)
        val bestOption = json.optString("bestOption", "").ifBlank { alt }.take(1000)

        return ActionImpactAnalysis(
            actionPoint = cleanAction,
            section = section,
            cropName = cropName,
            bestOption = bestOption,
            plantEffect = json.getString("plantEffect").take(1000),
            upsideHelps = json.getString("upsideHelps").take(1000),
            downsideRisks = json.getString("downsideRisks").take(1000),
            possibleCauses = json.getString("possibleCauses").take(1000),
            verdict = json.optString("verdict", "Proceed with Caution").take(60),
            alternativeSuggestion = alt,
            isSampleResponse = false
        )
    }

    override suspend fun searchCropGuidance(
        cropId: String,
        cropName: String,
        seasonLabel: String,
        query: String
    ): CropSearchAnswer {
        val cleanQuery = query.trim().take(400)
        val prompt = buildString {
            appendLine("Crop: $cropName ($seasonLabel)")
            appendLine("Farmer's Search Query: \"$cleanQuery\"")
            append(
                "Give a direct, practical answer (resultSummary), a concrete step-by-step action plan for this crop " +
                    "(bestOptionPlan), and key field precautions (precautions) so the farmer can track and execute it later."
            )
        }

        val jsonString = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty search guidance response.")
        }

        val json = JSONObject(jsonString)
        val precautionsArray = json.optJSONArray("precautions")
        val precautions = if (precautionsArray != null) {
            (0 until precautionsArray.length())
                .mapNotNull { precautionsArray.optString(it)?.takeIf { s -> s.isNotBlank() } }
        } else {
            emptyList()
        }

        return CropSearchAnswer(
            cropId = cropId,
            cropName = cropName,
            queryText = cleanQuery,
            resultSummary = json.getString("resultSummary").take(1500),
            bestOptionPlan = json.getString("bestOptionPlan").take(1000),
            precautions = precautions,
            searchedAtMillis = System.currentTimeMillis()
        )
    }

    private suspend fun loadScaledBitmap(uriString: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val uri = Uri.parse(uriString)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext null
            }

            var sampleSize = 1
            var maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sampleSize > MAX_IMAGE_EDGE_PX) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to decode photo URI for Gemini Vision: $uriString", e)
            null
        }
    }
}
