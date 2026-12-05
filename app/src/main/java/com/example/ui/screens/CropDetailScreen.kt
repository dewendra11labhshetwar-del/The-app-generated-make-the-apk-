package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CropCatalog
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSearchRecord
import com.example.model.CropSection
import com.example.model.CropStageTask
import com.example.model.FertilizerStageDose
import com.example.model.SprayScheduleItem
import com.example.ui.components.CropLogoAvatar
import com.example.viewmodel.ActionImpactUiState
import com.example.viewmodel.CropSearchUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropDetailScreen(
    crop: CropGuide,
    plan: CropPlanRecord,
    completedStepKeys: Set<String>,
    actionPoints: List<CropActionPoint>,
    searchRecords: List<CropSearchRecord>,
    actionImpactState: ActionImpactUiState,
    cropSearchState: CropSearchUiState,
    onBack: () -> Unit,
    onSaveSowing: (sowingMillis: Long, sown: Boolean, areaAcres: Double, varietyNote: String) -> Unit,
    onToggleStep: (stepId: String, stepType: String) -> Unit,
    onAddActionPoint: (CropSection, String) -> Unit,
    onUpdateActionDecision: (String, String) -> Unit,
    onDeleteActionPoint: (String) -> Unit,
    onClearImpactPreview: () -> Unit,
    onSearchCrop: (String) -> Unit,
    onPromoteSearchToPlan: (CropSearchRecord) -> Unit,
    onDeleteSearch: (String) -> Unit,
    onClearSearchState: () -> Unit,
    onDeleteCustomCrop: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var preselectedSection by remember { mutableStateOf(CropSection.FULL_CYCLE) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val tabTitles = listOf(
        stringResource(R.string.tab_overview),
        stringResource(R.string.tab_fertilizer),
        stringResource(R.string.tab_stages),
        stringResource(R.string.tab_spraying),
        "Mind Plan (${actionPoints.size})",
        "Search Log (${searchRecords.size})"
    )

    val jumpToActionPoints: (CropSection) -> Unit = { section ->
        preselectedSection = section
        selectedTab = 4
    }

    if (showDeleteConfirm && onDeleteCustomCrop != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove ${crop.name}?") },
            text = { Text("This will remove this custom crop from your seasonal list.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCustomCrop()
                    }
                ) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = plan.sowingDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosenMillis ->
                            onSaveSowing(chosenMillis, true, plan.areaAcres, plan.varietyNote)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Save Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("crop_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CropLogoAvatar(crop = crop, size = 38.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = crop.name,
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "${crop.season.label} · ${crop.localName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (crop.isCustom && onDeleteCustomCrop != null) {
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Remove custom crop"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            SowingTrackerBar(
                crop = crop,
                plan = plan,
                onPickDate = { showDatePicker = true },
                onToggleSown = { newSown ->
                    onSaveSowing(plan.sowingDateMillis, newSown, plan.areaAcres, plan.varietyNote)
                },
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            )

            Spacer(modifier = Modifier.height(6.dp))

            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 16.dp
            ) {
                tabTitles.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("crop_tab_$index")
                    )
                }
            }

            when (selectedTab) {
                0 -> SowingAndSeedTab(
                    crop = crop,
                    plan = plan,
                    isSeedTreatmentDone = completedStepKeys.contains("${crop.id}_${crop.seedTreatment.id}"),
                    onToggleSeedTreatment = {
                        onToggleStep(crop.seedTreatment.id, "SEED_TREATMENT")
                    },
                    onUpdateArea = { newAcres ->
                        onSaveSowing(plan.sowingDateMillis, plan.sown, newAcres, plan.varietyNote)
                    },
                    onAddYieldPoint = jumpToActionPoints
                )
                1 -> FertilizerTab(
                    crop = crop,
                    sowingMillis = plan.sowingDateMillis,
                    completedStepKeys = completedStepKeys,
                    onToggleFertilizer = { id -> onToggleStep(id, "FERTILIZER") },
                    onAddYieldPoint = { jumpToActionPoints(CropSection.FERTILIZER) }
                )
                2 -> DayWiseStageTab(
                    crop = crop,
                    sowingMillis = plan.sowingDateMillis,
                    completedStepKeys = completedStepKeys,
                    onToggleStage = { id -> onToggleStep(id, "STAGE") },
                    onAddYieldPoint = { jumpToActionPoints(CropSection.STAGE_CARE) }
                )
                3 -> SprayScheduleTab(
                    crop = crop,
                    sowingMillis = plan.sowingDateMillis,
                    completedStepKeys = completedStepKeys,
                    onToggleSpray = { id -> onToggleStep(id, "SPRAY") },
                    onAddYieldPoint = { jumpToActionPoints(CropSection.SPRAYING) }
                )
                4 -> CropActionPointsTab(
                    crop = crop,
                    initialSection = preselectedSection,
                    points = actionPoints,
                    impactState = actionImpactState,
                    onAnalyzeAndSave = onAddActionPoint,
                    onUpdateDecision = onUpdateActionDecision,
                    onDeletePoint = onDeleteActionPoint,
                    onClearImpactPreview = onClearImpactPreview
                )
                5 -> CropSearchLogTab(
                    crop = crop,
                    searchRecords = searchRecords,
                    searchState = cropSearchState,
                    onSearchCrop = onSearchCrop,
                    onPromoteToPlan = onPromoteSearchToPlan,
                    onDeleteSearch = onDeleteSearch,
                    onClearSearchState = onClearSearchState
                )
            }
        }
    }
}

@Composable
private fun SowingTrackerBar(
    crop: CropGuide,
    plan: CropPlanRecord,
    onPickDate: () -> Unit,
    onToggleSown: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val daysElapsed = CropCatalog.daysSinceSowing(plan.sowingDateMillis)
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (plan.sown) "SOWING COMPLETED" else "PLANNED SOWING DATE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = CropCatalog.formatDate(plan.sowingDateMillis) +
                        if (plan.sown && daysElapsed >= 0) " (Day $daysElapsed / ${crop.durationDays})" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Stage & spray dates recalculate automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = onPickDate,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("change_sowing_date_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Set Date", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = plan.sown,
                    onCheckedChange = onToggleSown,
                    modifier = Modifier.testTag("sown_status_switch")
                )
            }
        }
    }
}

@Composable
private fun SectionActionQuickBar(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Filled.AddTask,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}

@Composable
private fun SowingAndSeedTab(
    crop: CropGuide,
    plan: CropPlanRecord,
    isSeedTreatmentDone: Boolean,
    onToggleSeedTreatment: () -> Unit,
    onUpdateArea: (Double) -> Unit,
    onAddYieldPoint: (CropSection) -> Unit
) {
    val acreChoices = listOf(1.0, 2.0, 5.0, 10.0)
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Button(
                onClick = { onAddYieldPoint(CropSection.FULL_CYCLE) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .testTag("open_mind_plan_quick_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.AddTask,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Farmer's Mind Plan (Sowing → Harvest)")
            }
        }
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sowing Guide & Plot Size",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    InfoRow("Optimal 2027–28 Window", crop.sowingWindow)
                    InfoRow("Seed Rate", crop.seedRatePerAcre)
                    InfoRow("Row × Plant Spacing", crop.spacing)
                    InfoRow("Recommended Varieties", crop.recommendedVarieties)

                    Spacer(modifier = Modifier.height(10.dp))
                    TradeoffCompareBox(
                        upsideText = "Timely sowing inside ${crop.sowingWindow} with recommended spacing gives maximum germination and disease escape.",
                        downsideText = "Delayed or overly deep sowing reduces plant population and increases seedling rot or pest pressure."
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Planned Plot Area (Acres)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        acreChoices.forEach { acres ->
                            FilterChip(
                                selected = plan.areaAcres == acres,
                                onClick = { onUpdateArea(acres) },
                                label = { Text("${acres.toInt()} ac") }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    SectionActionQuickBar(
                        label = "Add Sowing Yield Point & Check Impact",
                        onClick = { onAddYieldPoint(CropSection.SOWING) }
                    )
                }
            }
        }

        item {
            PrecautionCard(
                title = "Sowing Precautions",
                precautions = crop.sowingPrecautions,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Seed Treatment (Set Treatment)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "1. Chemical Protection",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = crop.seedTreatment.chemicalTreatment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "2. Bio-Fertilizer Inoculation",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = crop.seedTreatment.bioTreatment,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    TradeoffCompareBox(
                        upsideText = crop.seedTreatment.upsideEffect,
                        downsideText = crop.seedTreatment.downsideRisk
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Treatment Precautions",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    crop.seedTreatment.precautions.forEach { tip ->
                        Text(
                            text = "• $tip",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    StepToggleButton(
                        completed = isSeedTreatmentDone,
                        labelDone = "Seed Treatment Completed",
                        labelPending = "Mark Seed Treatment Done",
                        onClick = onToggleSeedTreatment,
                        modifier = Modifier.testTag("toggle_seed_treatment")
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    SectionActionQuickBar(
                        label = "Add Seed Treatment Point & Check Impact",
                        onClick = { onAddYieldPoint(CropSection.SEED_TREATMENT) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FertilizerTab(
    crop: CropGuide,
    sowingMillis: Long,
    completedStepKeys: Set<String>,
    onToggleFertilizer: (String) -> Unit,
    onAddYieldPoint: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Spa,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "TOTAL RECOMMENDED DOSE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = crop.npkRatioPerAcre,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        item {
            SectionActionQuickBar(
                label = "Add Fertilizer Plan Point & Check Impact",
                onClick = onAddYieldPoint,
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }

        items(crop.fertilizerSchedule, key = { it.id }) { dose ->
            val isDone = completedStepKeys.contains("${crop.id}_${dose.id}")
            FertilizerDoseCard(
                dose = dose,
                sowingMillis = sowingMillis,
                isDone = isDone,
                onToggle = { onToggleFertilizer(dose.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }
    }
}

@Composable
private fun FertilizerDoseCard(
    dose: FertilizerStageDose,
    sowingMillis: Long,
    isDone: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetDate = CropCatalog.formatOffsetDate(sowingMillis, dose.dayOffset)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dose.timingLabel,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Day ${dose.dayOffset} · $targetDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "NPK Dose: ${dose.nutrients}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Micronutrients: ${dose.micronutrients}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            TradeoffCompareBox(
                upsideText = dose.upsideEffect,
                downsideText = dose.downsideRisk
            )

            Spacer(modifier = Modifier.height(10.dp))
            PrecautionInlineBox(text = dose.precaution)

            Spacer(modifier = Modifier.height(12.dp))
            StepToggleButton(
                completed = isDone,
                labelDone = "Fertilizer Applied",
                labelPending = "Mark Dose Applied",
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_${dose.id}")
            )
        }
    }
}

@Composable
private fun DayWiseStageTab(
    crop: CropGuide,
    sowingMillis: Long,
    completedStepKeys: Set<String>,
    onToggleStage: (String) -> Unit,
    onAddYieldPoint: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionActionQuickBar(
                label = "Add Stage Action Point & Check Impact",
                onClick = onAddYieldPoint,
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }
        items(crop.stages, key = { it.id }) { stage ->
            val isDone = completedStepKeys.contains("${crop.id}_${stage.id}")
            CropStageCard(
                stage = stage,
                sowingMillis = sowingMillis,
                isDone = isDone,
                onToggle = { onToggleStage(stage.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }
    }
}

@Composable
private fun CropStageCard(
    stage: CropStageTask,
    sowingMillis: Long,
    isDone: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateRange = CropCatalog.formatOffsetDateRange(sowingMillis, stage.dayStart, stage.dayEnd)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Day ${stage.dayStart}–${stage.dayEnd} · $dateRange",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (isDone) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Stage completed",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stage.stageName,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = stage.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Day-Wise Actions",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            stage.dailyActions.forEach { action ->
                Text(
                    text = "• $action",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.WaterDrop,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stage.irrigationTip,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            TradeoffCompareBox(
                upsideText = stage.upsideEffect,
                downsideText = stage.downsideRisk
            )

            Spacer(modifier = Modifier.height(10.dp))
            PrecautionInlineBox(text = stage.precautions.joinToString(" "))

            Spacer(modifier = Modifier.height(12.dp))
            StepToggleButton(
                completed = isDone,
                labelDone = "Stage Completed",
                labelPending = "Mark Stage Complete",
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_${stage.id}")
            )
        }
    }
}

@Composable
private fun SprayScheduleTab(
    crop: CropGuide,
    sowingMillis: Long,
    completedStepKeys: Set<String>,
    onToggleSpray: (String) -> Unit,
    onAddYieldPoint: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionActionQuickBar(
                label = "Add Spray Plan Point & Check Impact",
                onClick = onAddYieldPoint,
                modifier = Modifier.widthIn(max = 640.dp)
            )
        }
        items(crop.spraySchedule, key = { it.id }) { spray ->
            val isDone = completedStepKeys.contains("${crop.id}_${spray.id}")
            SprayCard(
                spray = spray,
                sowingMillis = sowingMillis,
                isDone = isDone,
                onToggle = { onToggleSpray(spray.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }
    }
}

@Composable
fun SprayCard(
    spray: SprayScheduleItem,
    sowingMillis: Long,
    isDone: Boolean,
    onToggle: () -> Unit,
    cropBadge: String? = null,
    modifier: Modifier = Modifier
) {
    val scheduledDate = CropCatalog.formatOffsetDate(sowingMillis, spray.dayOffset)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            1.dp,
            if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (cropBadge != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = cropBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "${spray.dayRangeLabel} · $scheduledDate",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = spray.sprayType,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = spray.targetPestOrDisease,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Stage: ${spray.stageLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Spray Mix: ${spray.spraySolution}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(10.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            TradeoffCompareBox(
                upsideText = spray.upsideEffect,
                downsideText = spray.downsideRisk
            )

            Spacer(modifier = Modifier.height(8.dp))
            PrecautionInlineBox(text = spray.precaution)

            Spacer(modifier = Modifier.height(12.dp))
            StepToggleButton(
                completed = isDone,
                labelDone = "Sprayed",
                labelPending = "Mark Spray Completed",
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_${spray.id}")
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.padding(vertical = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun PrecautionCard(
    title: String,
    precautions: List<String>,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            precautions.forEach { item ->
                Text(
                    text = "• $item",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun PrecautionInlineBox(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Precaution: $text",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun StepToggleButton(
    completed: Boolean,
    labelDone: String,
    labelPending: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (completed) {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(labelDone)
        }
    } else {
        Button(
            onClick = onClick,
            modifier = modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Filled.RadioButtonUnchecked,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(labelPending)
        }
    }
}
