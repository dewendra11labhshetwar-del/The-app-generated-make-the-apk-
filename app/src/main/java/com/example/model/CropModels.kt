package com.example.model

enum class Season(val label: String, val periodLabel: String) {
    KHARIF("Kharif 2027", "Monsoon · Jun – Oct 2027"),
    RABI("Rabi 2027–28", "Winter · Sep 2027 – Mar 2028")
}

enum class CropSection(val label: String) {
    FULL_CYCLE("Sowing → Harvest"),
    SOWING("Sowing & Varieties"),
    SEED_TREATMENT("Seed Treatment"),
    FERTILIZER("Fertilizer"),
    STAGE_CARE("Day-Wise Stages"),
    SPRAYING("Spray Schedule"),
    HARVESTING("Harvesting & Storage")
}

data class SeedTreatmentGuide(
    val id: String,
    val chemicalTreatment: String,
    val bioTreatment: String,
    val precautions: List<String>,
    val upsideEffect: String = "Protects seedlings from collar rot, root rot, and boosts nitrogen-fixing root nodulation.",
    val downsideRisk: String = "Applying bio-inoculants over wet chemical slurry or drying in direct sunlight kills beneficial microbes."
)

data class FertilizerStageDose(
    val id: String,
    val timingLabel: String,
    val dayOffset: Int,
    val nutrients: String,
    val micronutrients: String,
    val precaution: String,
    val upsideEffect: String = "Supplies balanced NPK at the critical root/canopy demand window to boost yield.",
    val downsideRisk: String = "Overdosing nitrogen or applying on dry soil causes leaf scorching, excess rank growth, and pest attraction."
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
    val upsideEffect: String = "Timely stage care maximizes flower/pod retention and healthy root development.",
    val downsideRisk: String = "Delaying moisture or weeding at this stage causes irreversible yield loss and disease stress."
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
    val upsideEffect: String = "Stops pest/fungal spread below Economic Threshold Level (ETL) while protecting foliage.",
    val downsideRisk: String = "Unnecessary noon spraying or repeated chemical groups can burn flowers, kill bees, and trigger pest resistance."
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

data class PlantDiagnosisResult(
    val cropName: String,
    val symptomQuery: String,
    val photoUri: String?,
    val deficiencyTitle: String,
    val nutrientOrCause: String,
    val severity: String,
    val description: String,
    val remedySteps: List<String>,
    val precautions: List<String>,
    val isSampleResponse: Boolean = false
)

data class ActionImpactAnalysis(
    val actionPoint: String,
    val section: CropSection,
    val cropName: String,
    val bestOption: String,
    val plantEffect: String,
    val upsideHelps: String,
    val downsideRisks: String,
    val possibleCauses: String,
    val verdict: String,
    val alternativeSuggestion: String,
    val isSampleResponse: Boolean = false
)

data class CropSearchAnswer(
    val cropId: String,
    val cropName: String,
    val queryText: String,
    val resultSummary: String,
    val bestOptionPlan: String,
    val precautions: List<String>,
    val searchedAtMillis: Long = System.currentTimeMillis()
)

data class CropPlanRecord(
    val id: String = "",
    val cropId: String = "",
    val sowingDateMillis: Long = 0L,
    val sown: Boolean = false,
    val areaAcres: Double = 2.0,
    val varietyNote: String = ""
)

data class CropActionPoint(
    val id: String = "",
    val cropId: String = "",
    val sectionName: String = "",
    val pointText: String = "",
    val bestOption: String = "",
    val plantEffect: String = "",
    val upsideHelps: String = "",
    val downsideRisks: String = "",
    val possibleCauses: String = "",
    val verdict: String = "",
    val alternativeSuggestion: String = "",
    val userDecision: String = "PLANNED",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class DiagnosisRecord(
    val id: String = "",
    val cropName: String = "",
    val symptomQuery: String = "",
    val photoUri: String? = null,
    val deficiencyTitle: String = "",
    val nutrientOrCause: String = "",
    val severity: String = "",
    val description: String = "",
    val remedySteps: String = "",
    val precautions: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class CropSearchRecord(
    val id: String = "",
    val cropId: String = "",
    val cropName: String = "",
    val queryText: String = "",
    val resultSummary: String = "",
    val plannedAction: String = "",
    val sourceType: String = "SEARCH",
    val searchedAtMillis: Long = System.currentTimeMillis(),
    val addedToPlan: Boolean = false
)
