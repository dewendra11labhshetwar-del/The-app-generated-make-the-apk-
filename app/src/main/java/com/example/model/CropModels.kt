package com.example.model

enum class Season(val label: String, val periodLabel: String) {
    KHARIF("Kharif", "Monsoon Season"),
    RABI("Rabi", "Winter Season")
}

enum class CropSection(val label: String) {
    FULL_CYCLE("General Mind"),
    SOWING("Sowing & Seed"),
    SEED_TREATMENT("Seed Treatment"),
    FERTILIZER("Fertilizer"),
    STAGE_CARE("Day-Wise Care"),
    SPRAYING("Spray Log"),
    HARVESTING("Harvesting & Yield")
}

data class SeedTreatmentGuide(
    val id: String,
    val chemicalTreatment: String,
    val bioTreatment: String,
    val precautions: List<String>,
    val upsideEffect: String = "",
    val downsideRisk: String = ""
)

data class FertilizerStageDose(
    val id: String,
    val timingLabel: String,
    val dayOffset: Int,
    val nutrients: String,
    val micronutrients: String,
    val precaution: String,
    val upsideEffect: String = "",
    val downsideRisk: String = ""
)

data class CropStageTask(
    val id: String,
    val dayStart: Int,
    val dayEnd: Int,
    val stageName: String,
    val summary: String,
    val dailyActions: List<String>,
    val precautions: List<String>,
    val irrigationTip: String,
    val upsideEffect: String = "",
    val downsideRisk: String = ""
)

data class SprayScheduleItem(
    val id: String,
    val dayOffset: Int,
    val dayRangeLabel: String,
    val stageLabel: String,
    val targetPestOrDisease: String,
    val spraySolution: String,
    val sprayType: String,
    val precaution: String,
    val upsideEffect: String = "",
    val downsideRisk: String = ""
)

data class CropGuide(
    val id: String,
    val name: String,
    val localName: String,
    val season: Season,
    val durationDays: Int,
    val recommendedVarieties: String,
    val sowingWindow: String,
    val defaultSowingYear: Int,
    val defaultSowingMonthZeroBased: Int,
    val defaultSowingDay: Int,
    val seedRatePerAcre: String,
    val spacing: String,
    val sowingPrecautions: List<String>,
    val seedTreatment: SeedTreatmentGuide,
    val npkRatioPerAcre: String,
    val fertilizerSchedule: List<FertilizerStageDose>,
    val stages: List<CropStageTask>,
    val spraySchedule: List<SprayScheduleItem>,
    val logoResId: Int? = null,
    val customLogoPath: String? = null,
    val isCustom: Boolean = false
)

data class CropPlanRecord(
    val id: String = "",
    val cropId: String = "",
    val sowingDateMillis: Long = 0L,
    val sown: Boolean = false,
    val areaAcres: Double = 0.0,
    val varietyNote: String = ""
)

data class CropActionPoint(
    val id: String = "",
    val cropId: String = "",
    val sectionName: String = CropSection.FULL_CYCLE.name,
    val pointText: String = "",
    val userDecision: String = "NOTE",
    val createdAtMillis: Long = System.currentTimeMillis()
)
