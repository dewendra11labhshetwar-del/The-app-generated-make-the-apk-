package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.CropActionPointEntity
import com.example.data.local.CropPlanDao
import com.example.data.local.CropPlanEntity
import com.example.data.local.CustomCropEntity
import com.example.data.local.FarmerProfileEntity
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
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
    private val dao: CropPlanDao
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
        val cleanFarm = farmName.trim().ifBlank { "My Farm Notebook" }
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

    fun observeActionPoints(): Flow<List<CropActionPoint>> =
        dao.observeActionPoints().map { list ->
            list.map { entity ->
                val normalizedDecision = when (entity.userDecision) {
                    "APPLIED", "DONE" -> "DONE"
                    "PLANNED", "ALTERNATIVE", "REVIEW" -> "PLANNED"
                    else -> "NOTE"
                }
                CropActionPoint(
                    id = entity.id.toString(),
                    cropId = entity.cropId,
                    sectionName = entity.sectionName,
                    pointText = entity.pointText,
                    userDecision = normalizedDecision,
                    createdAtMillis = entity.createdAtMillis
                )
            }
        }

    suspend fun addCustomCrop(
        name: String,
        localName: String,
        season: Season,
        logoPath: String,
        initialNote: String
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
            val cleanNote = initialNote.trim().take(1000)

            val entity = CustomCropEntity(
                cropId = cropId,
                name = cleanName.take(50),
                localName = localName.trim().take(50),
                seasonName = season.name,
                durationDays = 110,
                sowingWindow = "",
                recommendedVarieties = "",
                seedRatePerAcre = "",
                spacing = "",
                npkRatioPerAcre = "",
                logoPath = logoPath,
                notes = cleanNote
            )
            dao.insertCustomCrop(entity)

            if (cleanNote.isNotBlank()) {
                dao.insertActionPoint(
                    CropActionPointEntity(
                        cropId = cropId,
                        sectionName = CropSection.FULL_CYCLE.name,
                        pointText = cleanNote,
                        bestOption = "",
                        plantEffect = "",
                        upsideHelps = "",
                        downsideRisks = "",
                        possibleCauses = "",
                        verdict = "",
                        alternativeSuggestion = "",
                        userDecision = "NOTE",
                        createdAtMillis = System.currentTimeMillis()
                    )
                )
            }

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
                    areaAcres = areaAcres.coerceIn(0.0, 500.0),
                    varietyNote = varietyNote.trim().take(200),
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

    suspend fun saveMindNote(
        cropId: String,
        section: CropSection,
        pointText: String,
        status: String = "NOTE"
    ): Result<Long> {
        return try {
            val cleanPoint = pointText.trim().take(1000)
            require(cleanPoint.isNotEmpty()) { "Write something in your mind note first." }

            val now = System.currentTimeMillis()
            val id = dao.insertActionPoint(
                CropActionPointEntity(
                    cropId = cropId,
                    sectionName = section.name,
                    pointText = cleanPoint,
                    bestOption = "",
                    plantEffect = "",
                    upsideHelps = "",
                    downsideRisks = "",
                    possibleCauses = "",
                    verdict = "",
                    alternativeSuggestion = "",
                    userDecision = status,
                    createdAtMillis = now
                )
            )
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun editMindNote(
        pointId: String,
        section: CropSection,
        pointText: String
    ): Result<Unit> {
        return try {
            val numericId = pointId.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid note ID"))
            val cleanPoint = pointText.trim().take(1000)
            require(cleanPoint.isNotEmpty()) { "Note text cannot be empty." }
            dao.updateActionPointContent(numericId, section.name, cleanPoint)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateMindNoteStatus(pointId: String, status: String): Result<Unit> {
        return try {
            val numericId = pointId.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid note ID"))
            dao.updateActionPointDecision(numericId, status)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteMindNote(pointId: String): Result<Unit> {
        return try {
            val numericId = pointId.toLongOrNull()
                ?: return Result.failure(IllegalArgumentException("Invalid note ID"))
            dao.deleteActionPoint(numericId)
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
