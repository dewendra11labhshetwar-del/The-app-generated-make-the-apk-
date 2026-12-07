package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "farmer_profile")
data class FarmerProfileEntity(
    @PrimaryKey val profileId: Int = 1,
    val farmerName: String,
    val farmName: String,
    val pinSaltBase64: String,
    val pinHashBase64: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_crops")
data class CustomCropEntity(
    @PrimaryKey val cropId: String,
    val name: String,
    val localName: String,
    val seasonName: String,
    val durationDays: Int,
    val sowingWindow: String,
    val recommendedVarieties: String,
    val seedRatePerAcre: String,
    val spacing: String,
    val npkRatioPerAcre: String,
    val logoPath: String,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "crop_plans")
data class CropPlanEntity(
    @PrimaryKey val cropId: String,
    val sowingDateMillis: Long,
    val sown: Boolean = false,
    val areaAcres: Double = 2.0,
    val varietyNote: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "completed_steps")
data class CompletedStepEntity(
    @PrimaryKey val stepKey: String,
    val cropId: String,
    val stepId: String,
    val stepType: String,
    val completedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "crop_action_points")
data class CropActionPointEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropId: String,
    val sectionName: String,
    val pointText: String,
    val bestOption: String = "",
    val plantEffect: String,
    val upsideHelps: String,
    val downsideRisks: String,
    val possibleCauses: String,
    val verdict: String,
    val alternativeSuggestion: String,
    val userDecision: String = "PLANNED",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "diagnosis_records")
data class DiagnosisRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val symptomQuery: String,
    val photoUri: String?,
    val deficiencyTitle: String,
    val nutrientOrCause: String,
    val severity: String,
    val description: String,
    val remedySteps: String,
    val precautions: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropId: String,
    val cropName: String,
    val queryText: String,
    val resultSummary: String,
    val plannedAction: String,
    val sourceType: String = "SEARCH",
    val searchedAtMillis: Long = System.currentTimeMillis(),
    val addedToPlan: Boolean = false
)

@Dao
interface CropPlanDao {
    @Query("SELECT * FROM farmer_profile WHERE profileId = 1 LIMIT 1")
    suspend fun getFarmerProfile(): FarmerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFarmerProfile(profile: FarmerProfileEntity)

    @Query("SELECT * FROM custom_crops ORDER BY createdAtMillis DESC")
    fun observeCustomCrops(): Flow<List<CustomCropEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomCrop(crop: CustomCropEntity)

    @Query("UPDATE custom_crops SET logoPath = :logoPath WHERE cropId = :cropId")
    suspend fun updateCustomCropLogo(cropId: String, logoPath: String)

    @Query("DELETE FROM custom_crops WHERE cropId = :cropId")
    suspend fun deleteCustomCrop(cropId: String)

    @Query("SELECT * FROM crop_plans")
    fun observeAllPlans(): Flow<List<CropPlanEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: CropPlanEntity)

    @Query("SELECT * FROM completed_steps")
    fun observeCompletedSteps(): Flow<List<CompletedStepEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markStepCompleted(step: CompletedStepEntity)

    @Query("DELETE FROM completed_steps WHERE stepKey = :stepKey")
    suspend fun unmarkStepCompleted(stepKey: String)

    @Query("SELECT * FROM crop_action_points ORDER BY createdAtMillis DESC")
    fun observeActionPoints(): Flow<List<CropActionPointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionPoint(point: CropActionPointEntity): Long

    @Query("UPDATE crop_action_points SET sectionName = :sectionName, pointText = :pointText WHERE id = :id")
    suspend fun updateActionPointContent(id: Long, sectionName: String, pointText: String)

    @Query("UPDATE crop_action_points SET userDecision = :decision WHERE id = :id")
    suspend fun updateActionPointDecision(id: Long, decision: String)

    @Query("DELETE FROM crop_action_points WHERE id = :id")
    suspend fun deleteActionPoint(id: Long)

    @Query("SELECT * FROM diagnosis_records ORDER BY createdAtMillis DESC")
    fun observeDiagnosisHistory(): Flow<List<DiagnosisRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDiagnosis(record: DiagnosisRecordEntity): Long

    @Query("DELETE FROM diagnosis_records WHERE id = :id")
    suspend fun deleteDiagnosis(id: Long)

    @Query("SELECT * FROM search_history ORDER BY searchedAtMillis DESC")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSearchHistory(entry: SearchHistoryEntity): Long

    @Query("UPDATE search_history SET addedToPlan = 1 WHERE id = :id")
    suspend fun markSearchAddedToPlan(id: Long)

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun deleteSearchHistory(id: Long)
}

@Database(
    entities = [
        FarmerProfileEntity::class,
        CustomCropEntity::class,
        CropPlanEntity::class,
        CompletedStepEntity::class,
        CropActionPointEntity::class,
        DiagnosisRecordEntity::class,
        SearchHistoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class KrishiDatabase : RoomDatabase() {
    abstract fun cropPlanDao(): CropPlanDao

    companion object {
        @Volatile
        private var INSTANCE: KrishiDatabase? = null

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE crop_action_points ADD COLUMN bestOption TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_crops (
                        cropId TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        localName TEXT NOT NULL,
                        seasonName TEXT NOT NULL,
                        durationDays INTEGER NOT NULL,
                        sowingWindow TEXT NOT NULL,
                        recommendedVarieties TEXT NOT NULL,
                        seedRatePerAcre TEXT NOT NULL,
                        spacing TEXT NOT NULL,
                        npkRatioPerAcre TEXT NOT NULL,
                        logoPath TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        createdAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS search_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        cropId TEXT NOT NULL,
                        cropName TEXT NOT NULL,
                        queryText TEXT NOT NULL,
                        resultSummary TEXT NOT NULL,
                        plannedAction TEXT NOT NULL,
                        sourceType TEXT NOT NULL,
                        searchedAtMillis INTEGER NOT NULL,
                        addedToPlan INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): KrishiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KrishiDatabase::class.java,
                    "krishi_plan_2027_2028.db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
