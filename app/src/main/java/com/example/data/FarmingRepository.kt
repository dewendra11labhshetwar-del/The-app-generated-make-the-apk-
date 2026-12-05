package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.CompletedStepEntity
import com.example.data.local.CropActionPointEntity
import com.example.data.local.CropPlanDao
import com.example.data.local.CropPlanEntity
import com.example.data.local.CustomCropEntity
import com.example.data.local.DiagnosisRecordEntity
import com.example.data.local.FarmerProfileEntity
import com.example.data.local.SearchHistoryEntity
import com.example.model.ActionImpactAnalysis
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSearchAnswer
import com.example.model.CropSearchRecord
import com.example.model.CropSection
import com.example.model.DiagnosisRecord
import com.example.model.PlantDiagnosisResult
import com.example.model.Season
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class ActiveFarmerSession(
    val uid: String,
    val displayName: String,
    val farmLabel: String
)

class FarmingRepository(
    private val dao: CropPlanDao,
    private val aiRepository: PlantDiagnosisAiRepository
) {
    suspend fun getExistingProfile(): FarmerProfileEntity? = dao.getFarmerProfile()

    suspend fun createOrResetProfile(
        farmerName: String,
        farmName: String,
        pin: String
    ): Result<ActiveFarmerSession> {
        val cleanName = farmerName.trim()
        if (cleanName.length < 2) {
            return Result.failure(IllegalArgumentException("Enter your name (at least 2 characters)."))
        }
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter a 4-digit numeric PIN."))
        }
        val cleanFarm = farmName.trim().ifBlank { "My 2027–28 Farm" }
        val salt = PasswordHasher.generateSaltBase64()
        val hash = PasswordHasher.hashPinBase64(pin, salt)
        val profile = FarmerProfileEntity(
            profileId = 1,
            farmerName = cleanName,
            farmName = cleanFarm,
            pinSaltBase64 = salt,
            pinHashBase64 = hash
        )
        dao.saveFarmerProfile(profile)
        return Result.success(
            ActiveFarmerSession(
                uid = PRIMARY_FARMER_UID,
                displayName = profile.farmerName,
                farmLabel = profile.farmName
            )
        )
    }

    suspend fun verifyPin(pin: String): Result<ActiveFarmerSession> {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("Enter your 4-digit numeric PIN."))
        }
        val profile = dao.getFarmerProfile()
            ?: return Result.failure(IllegalStateException("No farmer profile found. Please set up your details first."))
        if (!PasswordHasher.verifyPin(pin, profile.pinSaltBase64, profile.pinHashBase64)) {
            return Result.failure(IllegalArgumentException("Incorrect 4-digit PIN. Please try again."))
        }
        return Result.success(
            ActiveFarmerSession(
                uid = PRIMARY_FARMER_UID,
                displayName = profile.farmerName,
                farmLabel = profile.farmName
            )
        )
    }

    fun observeAllCrops(): Flow<List<CropGuide>> =
        dao.observeCustomCrops().map { customEntities ->
            val customGuides = customEntities.map { entity ->
                val season = if (entity.seasonName == Season.RABI.name) Season.RABI else Season.KHARIF
                CropCatalog.buildCustomCropGuide(
                    cropId = entity.cropId,
                    name = entity.name,
                    localName = entity.localName,
                    season = season,
                    durationDays = entity.durationDays,
                    sowingWindow = entity.sowingWindow,
                    recommendedVarieties = entity.recommendedVarieties,
                    seedRatePerAcre = entity.seedRatePerAcre,
                    spacing = entity.spacing,
                    npkRatioPerAcre = entity.npkRatioPerAcre,
                    logoPath = entity.logoPath,
                    notes = entity.notes
                )
            }
            CropCatalog.allCrops + customGuides
        }

    fun observeAllPlans(): Flow<Map<String, CropPlanRecord>> =
        dao.observeAllPlans().map { list ->
            list.associate { entity ->
                entity.cropId to CropPlanRecord(
                    id = entity.cropId,
                    cropId = entity.cropId,
                    sowingDateMillis = entity.sowingDateMillis,
                    sown = entity.sown,
                    areaAcres = entity.areaAcres,
                    varietyNote = entity.varietyNote
                )
            }
        }

    fun observeCompletedStepIds(): Flow<Set<String>> =
        dao.observeCompletedSteps().map { steps ->
            steps.map { "${it.cropId}_${it.stepId}" }.toSet()
        }

    fun observeActionPoints(): Flow<List<CropActionPoint>> =
        dao.observeActionPoints().map { list ->
            list.map { entity ->
                CropActionPoint(
                    id = entity.id.toString(),
                    cropId = entity.cropId,
                    sectionName = entity.sectionName,
                    pointText = entity.pointText,
                    bestOption = entity.bestOption.ifBlank { entity.alternativeSuggestion },
                    plantEffect = entity.plantEffect,
                    upsideHelps = entity.upsideHelps,
                    downsideRisks = entity.downsideRisks,
                    possibleCauses = entity.possibleCauses,
                    verdict = entity.verdict,
                    alternativeSuggestion = entity.alternativeSuggestion,
                    userDecision = entity.userDecision,
                    createdAtMillis = entity.createdAtMillis
                )
            }
        }

    fun observeDiagnosisHistory(): Flow<List<DiagnosisRecord>> =
        dao.observeDiagnosisHistory().map { list ->
            list.map { entity ->
                DiagnosisRecord(
                    id = entity.id.toString(),
                    cropName = entity.cropName,
                    symptomQuery = entity.symptomQuery,
                    photoUri = entity.photoUri,
                    deficiencyTitle = entity.deficiencyTitle,
                    nutrientOrCause = entity.nutrientOrCause,
                    severity = entity.severity,
                    description = entity.description,
                    remedySteps = entity.remedySteps,
                    precautions = entity.precautions,
                    createdAtMillis = entity.createdAtMillis
                )
            }
        }

    fun observeSearchHistory(): Flow<List<CropSearchRecord>> =
        dao.observeSearchHistory().map { list ->
            list.map { entity ->
                CropSearchRecord(
                    id = entity.id.toString(),
                    cropId = entity.cropId,
                    cropName = entity.cropName,
                    queryText = entity.queryText,
                    resultSummary = entity.resultSummary,
                    plannedAction = entity.plannedAction,
                    sourceType = entity.sourceType,
                    searchedAtMillis = entity.searchedAtMillis,
                    addedToPlan = entity.addedToPlan
                )
            }
        }

    suspend fun addCustomCrop(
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
        notes: String
    ): Result<String> {
        return try {
            val cleanName = name.trim()
            if (cleanName.length < 2) {
                return Result.failure(IllegalArgumentException("Enter crop name (at least 2 characters)."))
            }
            if (logoPath.isBlank()) {
                return Result.failure(IllegalArgumentException("Select a crop picture for the crop logo."))
            }
            val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "crop" }
            val cropId = "custom_${slug}_${UUID.randomUUID().toString().take(6)}"
            val entity = CustomCropEntity(
                cropId = cropId,
                name = cleanName.take(50),
                localName = localName.trim().take(50),
                seasonName = season.name,
                durationDays = durationDays.coerceIn(45, 365),
                sowingWindow = sowingWindow.trim().take(80),
                recommendedVarieties = recommendedVarieties.trim().take(120),
                seedRatePerAcre = seedRatePerAcre.trim().take(80),
                spacing = spacing.trim().take(80),
                npkRatioPerAcre = npkRatioPerAcre.trim().take(100),
                logoPath = logoPath,
                notes = notes.trim().take(300)
            )
            dao.insertCustomCrop(entity)
            val starterGuide = CropCatalog.buildCustomCropGuide(
                cropId = cropId,
                name = entity.name,
                localName = entity.localName,
                season = season,
                durationDays = entity.durationDays,
                sowingWindow = entity.sowingWindow,
                recommendedVarieties = entity.recommendedVarieties,
                seedRatePerAcre = entity.seedRatePerAcre,
                spacing = entity.spacing,
                npkRatioPerAcre = entity.npkRatioPerAcre,
                logoPath = entity.logoPath,
                notes = entity.notes
            )
            dao.upsertPlan(
                CropPlanEntity(
                    cropId = cropId,
                    sowingDateMillis = CropCatalog.defaultSowingMillis(starterGuide),
                    sown = false,
                    areaAcres = 2.0,
                    varietyNote = starterGuide.recommendedVarieties
                )
            )
            Result.success(cropId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteCustomCrop(cropId: String): Result<Unit> {
        return try {
            dao.deleteCustomCrop(cropId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun persistPickedLogoToAppStorage(context: Context, sourceUriString: String): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(sourceUriString)
                val logoDir = File(context.applicationContext.filesDir, "crop_logos").apply { mkdirs() }
                val destFile = File(logoDir, "crop_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                context.applicationContext.contentResolver.openInputStream(uri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext Result.failure(IllegalStateException("Could not read selected picture."))
                Result.success(destFile.absolutePath)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun saveSowingDetails(
        cropId: String,
        sowingDateMillis: Long,
        sown: Boolean,
        areaAcres: Double,
        varietyNote: String
    ): Result<Unit> {
        return try {
            dao.upsertPlan(
                CropPlanEntity(
                    cropId = cropId,
                    sowingDateMillis = sowingDateMillis.coerceAtLeast(0L),
                    sown = sown,
                    areaAcres = areaAcres.coerceIn(0.25, 500.0),
                    varietyNote = varietyNote.take(120),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleStepCompletion(
        cropId: String,
        stepId: String,
        stepType: String,
        currentlyCompleted: Boolean
    ): Result<Unit> {
        return try {
            val key = "${cropId}_${stepId}"
            if (currentlyCompleted) {
                dao.unmarkStepCompleted(key)
            } else {
                dao.markStepCompleted(
                    CompletedStepEntity(
                        stepKey = key,
                        cropId = cropId,
                        stepId = stepId,
                        stepType = stepType
                    )
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun analyzeAndSaveActionPoint(
        crop: CropGuide,
        section: CropSection,
        pointText: String
    ): Result<ActionImpactAnalysis> {
        return try {
            val cleanPoint = pointText.trim().take(400)
            require(cleanPoint.isNotEmpty()) { "Action point cannot be empty." }

            val analysis = aiRepository.analyzeActionImpact(
                cropName = crop.name,
                seasonLabel = crop.season.label,
                section = section,
                actionPoint = cleanPoint
            )

            val now = System.currentTimeMillis()
            dao.insertActionPoint(
                CropActionPointEntity(
                    cropId = crop.id,
                    sectionName = section.name,
                    pointText = cleanPoint,
                    bestOption = analysis.bestOption,
                    plantEffect = analysis.plantEffect,
                    upsideHelps = analysis.upsideHelps,
                    downsideRisks = analysis.downsideRisks,
                    possibleCauses = analysis.possibleCauses,
                    verdict = analysis.verdict,
                    alternativeSuggestion = analysis.alternativeSuggestion,
                    userDecision = if (analysis.verdict == "Avoid / Modify") "REVIEW" else "PLANNED",
                    createdAtMillis = now
                )
            )
            dao.insertSearchHistory(
                SearchHistoryEntity(
                    cropId = crop.id,
                    cropName = crop.name,
                    queryText = "[${section.label}] $cleanPoint",
                    resultSummary = "${analysis.verdict}: ${analysis.plantEffect}",
                    plannedAction = analysis.bestOption,
                    sourceType = "MIND_PLAN",
                    searchedAtMillis = now,
                    addedToPlan = true
                )
            )
            Result.success(analysis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchAndSaveCropGuidance(
        crop: CropGuide,
        query: String
    ): Result<CropSearchAnswer> {
        return try {
            val cleanQuery = query.trim().take(400)
            require(cleanQuery.isNotEmpty()) { "Enter what you want to search for ${crop.name}." }

            val answer = aiRepository.searchCropGuidance(
                cropId = crop.id,
                cropName = crop.name,
                seasonLabel = crop.season.label,
                query = cleanQuery
            )

            val planWithPrecaution = buildString {
                append(answer.bestOptionPlan)
                if (answer.precautions.isNotEmpty()) {
                    append("\nPrecautions: ")
                    append(answer.precautions.joinToString("; "))
                }
            }

            dao.insertSearchHistory(
                SearchHistoryEntity(
                    cropId = crop.id,
                    cropName = crop.name,
                    queryText = cleanQuery,
                    resultSummary = answer.resultSummary,
                    plannedAction = planWithPrecaution.take(1200),
                    sourceType = "SEARCH",
                    searchedAtMillis = answer.searchedAtMillis,
                    addedToPlan = false
                )
            )
            Result.success(answer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun promoteSearchToMindPlan(record: CropSearchRecord, crop: CropGuide): Result<Unit> {
        return try {
            val numericId = record.id.toLongOrNull()
            val cleanPoint = record.plannedAction.lineSequence().firstOrNull().orEmpty()
                .ifBlank { record.queryText }
                .take(400)

            dao.insertActionPoint(
                CropActionPointEntity(
                    cropId = crop.id,
                    sectionName = CropSection.FULL_CYCLE.name,
                    pointText = cleanPoint,
                    bestOption = record.plannedAction.take(1000),
                    plantEffect = record.resultSummary.take(1000),
                    upsideHelps = "Saved from ${CropCatalog.formatDateTime(record.searchedAtMillis)} search result for ${crop.name}.",
                    downsideRisks = "Verify soil moisture and recommended dosage before field execution.",
                    possibleCauses = "Over-application or wrong timing reduces response.",
                    verdict = "Recommended",
                    alternativeSuggestion = record.plannedAction.take(1000),
                    userDecision = "APPLIED",
                    createdAtMillis = System.currentTimeMillis()
                )
            )
            if (numericId != null) {
                dao.markSearchAddedToPlan(numericId)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistory(searchId: String): Result<Unit> {
        return try {
            val numericId = searchId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid search ID"))
            dao.deleteSearchHistory(numericId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateActionPointDecision(pointId: String, decision: String): Result<Unit> {
        return try {
            val numericId = pointId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid point ID"))
            dao.updateActionPointDecision(numericId, decision)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteActionPoint(pointId: String): Result<Unit> {
        return try {
            val numericId = pointId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid point ID"))
            dao.deleteActionPoint(numericId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun diagnoseAndSave(
        crop: CropGuide,
        symptomQuery: String,
        photoUri: String?
    ): Result<PlantDiagnosisResult> {
        return try {
            val result = aiRepository.diagnosePlantDeficiency(
                cropName = crop.name,
                seasonLabel = crop.season.label,
                symptomQuery = symptomQuery,
                photoUri = photoUri
            )

            val now = System.currentTimeMillis()
            dao.insertDiagnosis(
                DiagnosisRecordEntity(
                    cropName = result.cropName,
                    symptomQuery = result.symptomQuery,
                    photoUri = result.photoUri,
                    deficiencyTitle = result.deficiencyTitle,
                    nutrientOrCause = result.nutrientOrCause,
                    severity = result.severity,
                    description = result.description,
                    remedySteps = result.remedySteps.joinToString("\n"),
                    precautions = result.precautions.joinToString("\n"),
                    createdAtMillis = now
                )
            )
            dao.insertSearchHistory(
                SearchHistoryEntity(
                    cropId = crop.id,
                    cropName = crop.name,
                    queryText = "Leaf/Voice Scan: ${result.symptomQuery}",
                    resultSummary = "${result.deficiencyTitle} (${result.severity}) — ${result.description}",
                    plannedAction = result.remedySteps.joinToString(" | "),
                    sourceType = "SCAN",
                    searchedAtMillis = now,
                    addedToPlan = false
                )
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteDiagnosis(diagnosisId: String): Result<Unit> {
        return try {
            val numericId = diagnosisId.toLongOrNull() ?: return Result.failure(IllegalArgumentException("Invalid diagnosis ID"))
            dao.deleteDiagnosis(numericId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        private const val PRIMARY_FARMER_UID = "farmer_primary"
        private const val PREFS_NAME = "krishi_pin_session_prefs"
        private const val KEY_UNLOCKED = "session_unlocked"

        fun isSessionUnlocked(context: Context): Boolean {
            return context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_UNLOCKED, false)
        }

        fun setSessionUnlocked(context: Context, unlocked: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_UNLOCKED, unlocked)
                .apply()
        }
    }
}
