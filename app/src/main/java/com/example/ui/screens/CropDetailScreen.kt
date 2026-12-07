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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CropCatalog
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.example.model.PlantDiagnosisUiState
import com.example.model.PlantPartScope
import com.example.ui.components.CropLogoAvatar
import com.example.viewmodel.GeminiAdvisorUiState
import com.example.viewmodel.NoteSaveUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropDetailScreen(
    crop: CropGuide,
    plan: CropPlanRecord,
    notes: List<CropActionPoint>,
    noteSaveState: NoteSaveUiState,
    geminiUiState: GeminiAdvisorUiState,
    plantUiState: PlantDiagnosisUiState = PlantDiagnosisUiState(),
    onBack: () -> Unit,
    onSaveSowing: (sowingMillis: Long, sown: Boolean, areaAcres: Double, varietyNote: String) -> Unit,
    onSaveNote: (section: CropSection, text: String, status: String, onSuccess: () -> Unit) -> Unit,
    onEditNote: (pointId: String, section: CropSection, text: String) -> Unit,
    onUpdateNoteStatus: (pointId: String, status: String) -> Unit,
    onDeleteNote: (pointId: String) -> Unit,
    onAskGeminiSheet: (section: CropSection, text: String) -> Unit,
    onAskGeminiInTab: (section: CropSection, text: String) -> Unit,
    onSendGeminiFollowUp: (question: String, section: CropSection) -> Unit,
    onClearGeminiConversation: () -> Unit,
    onSelectPlantPhoto: (String?) -> Unit = {},
    onAnalyzePlantPhoto: (crop: CropGuide?, part: PlantPartScope, fieldNote: String) -> Unit = { _, _, _ -> },
    onSendPlantFollowUp: (String) -> Unit = {},
    onClearPlantDiagnosis: () -> Unit = {},
    onExportCropPdf: () -> Unit,
    onClearSaveState: () -> Unit,
    onDeleteCustomCrop: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Tab 0 = All Notes, Tabs 1..N = CropSection.entries
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var requestedAdvisorSubTab by remember { mutableStateOf<Int?>(null) }
    var composerSection by remember { mutableStateOf(CropSection.FULL_CYCLE) }
    var searchText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var varietyDraft by remember(plan.varietyNote) { mutableStateOf(plan.varietyNote) }

    val sectionTabs = listOf<CropSection?>(null) + CropSection.entries

    val activeSectionFilter = sectionTabs.getOrNull(selectedTabIndex)
    val displayedNotes = remember(notes, activeSectionFilter, searchText) {
        val q = searchText.trim().lowercase()
        notes.filter { note ->
            val matchesSection = activeSectionFilter == null || note.sectionName == activeSectionFilter.name
            val matchesQuery = q.isBlank() || note.pointText.lowercase().contains(q)
            matchesSection && matchesQuery
        }
    }

    if (showDeleteConfirm && onDeleteCustomCrop != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Remove ${crop.name}?") },
            text = { Text("This removes this custom crop from your list.") },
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
        val initialMillis = if (plan.sowingDateMillis > 0L) plan.sowingDateMillis else System.currentTimeMillis()
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { chosenMillis ->
                            onSaveSowing(chosenMillis, plan.sown, plan.areaAcres, varietyDraft)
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
                                text = "${crop.name} Notebook",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = buildList {
                                    add(crop.season.label)
                                    if (crop.localName.isNotBlank()) add(crop.localName)
                                }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            requestedAdvisorSubTab = 1
                            selectedTabIndex = sectionTabs.size
                        },
                        modifier = Modifier.testTag("crop_scan_plant_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Biotech,
                            contentDescription = "Scan ${crop.name} leaf deficiency",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onExportCropPdf,
                        modifier = Modifier.testTag("crop_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Make and share ${crop.name} PDF",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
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
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.background,
                edgePadding = 16.dp
            ) {
                sectionTabs.forEachIndexed { index, section ->
                    val count = if (section == null) {
                        notes.size
                    } else {
                        notes.count { it.sectionName == section.name }
                    }
                    val label = if (section == null) "All Notes ($count)" else "${section.label} ($count)"
                    Tab(
                        selected = selectedTabIndex == index,
                        onClick = {
                            selectedTabIndex = index
                            if (section != null) {
                                composerSection = section
                            }
                        },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        modifier = Modifier.testTag("crop_tab_$index")
                    )
                }
                val geminiTabIndex = sectionTabs.size
                Tab(
                    selected = selectedTabIndex == geminiTabIndex,
                    onClick = { selectedTabIndex = geminiTabIndex },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Gemini Guide",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    },
                    modifier = Modifier.testTag("crop_tab_gemini")
                )
            }

            if (selectedTabIndex == sectionTabs.size) {
                GeminiAdvisorWorkspace(
                    crops = listOf(crop),
                    plansByCropId = mapOf(crop.id to plan),
                    savedNotes = notes,
                    geminiUiState = geminiUiState,
                    plantUiState = plantUiState,
                    lockedCrop = crop,
                    initialSection = composerSection,
                    initialAdvisorTab = requestedAdvisorSubTab,
                    onConsumeInitialAdvisorTab = { requestedAdvisorSubTab = null },
                    onAskGemini = { _, sec, txt, _ -> onAskGeminiInTab(sec, txt) },
                    onSendFollowUp = { q, _, sec, _ -> onSendGeminiFollowUp(q, sec) },
                    onClearConversation = onClearGeminiConversation,
                    onSelectPlantPhoto = onSelectPlantPhoto,
                    onAnalyzePlantPhoto = onAnalyzePlantPhoto,
                    onSendPlantFollowUp = onSendPlantFollowUp,
                    onClearPlantDiagnosis = onClearPlantDiagnosis,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        PlotRecordCard(
                            crop = crop,
                            plan = plan,
                            varietyDraft = varietyDraft,
                            onVarietyChange = { varietyDraft = it },
                            onSaveVariety = {
                                onSaveSowing(plan.sowingDateMillis, plan.sown, plan.areaAcres, varietyDraft)
                            },
                            onPickDate = { showDatePicker = true },
                            onToggleSown = { newSown ->
                                val dateToSave = if (newSown && plan.sowingDateMillis == 0L) {
                                    System.currentTimeMillis()
                                } else {
                                    plan.sowingDateMillis
                                }
                                onSaveSowing(dateToSave, newSown, plan.areaAcres, varietyDraft)
                            },
                            onUpdateAcres = { acres ->
                                onSaveSowing(plan.sowingDateMillis, plan.sown, acres, varietyDraft)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }

                    item {
                        MindNoteComposerCard(
                            crop = crop,
                            selectedSection = composerSection,
                            onSelectSection = { composerSection = it },
                            noteSaveState = noteSaveState,
                            onSaveNote = onSaveNote,
                            onAskGeminiDraft = onAskGeminiSheet,
                            onClearSaveState = onClearSaveState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }

                if (notes.isNotEmpty()) {
                    item {
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            placeholder = { Text("Search your saved ${crop.name} notes...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }
                }

                if (displayedNotes.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (activeSectionFilter == null) {
                                        "No saved notes in ${crop.name} yet"
                                    } else {
                                        "No saved notes in ${activeSectionFilter.label} yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Write your own points above and tap Save Note. Only what you save will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    item {
                        val headerText = if (activeSectionFilter == null) {
                            "Saved ${crop.name} Notes (${displayedNotes.size})"
                        } else {
                            "${activeSectionFilter.label} Notes (${displayedNotes.size})"
                        }
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }
                    itemsIndexed(displayedNotes, key = { _, item -> item.id }) { index, note ->
                        val noteSection = CropSection.entries.firstOrNull { it.name == note.sectionName }
                            ?: CropSection.FULL_CYCLE
                        NotebookPointCard(
                            pointNumber = displayedNotes.size - index,
                            item = note,
                            onAskGemini = { onAskGeminiSheet(noteSection, note.pointText) },
                            onUpdateStatus = { status -> onUpdateNoteStatus(note.id, status) },
                            onEdit = { sec, txt -> onEditNote(note.id, sec, txt) },
                            onDelete = { onDeleteNote(note.id) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 640.dp)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun PlotRecordCard(
    crop: CropGuide,
    plan: CropPlanRecord,
    varietyDraft: String,
    onVarietyChange: (String) -> Unit,
    onSaveVariety: () -> Unit,
    onPickDate: () -> Unit,
    onToggleSown: (Boolean) -> Unit,
    onUpdateAcres: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val acreChoices = listOf(1.0, 2.0, 5.0, 10.0)
    val hasDate = plan.sowingDateMillis > 0L
    val daysElapsed = if (hasDate) CropCatalog.daysSinceSowing(plan.sowingDateMillis) else -1

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (plan.sown) "MY PLOT · SOWN" else "MY PLOT RECORD",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when {
                            hasDate && plan.sown && daysElapsed >= 0 ->
                                "${CropCatalog.formatDate(plan.sowingDateMillis)} (Day $daysElapsed)"
                            hasDate ->
                                CropCatalog.formatDate(plan.sowingDateMillis)
                            else ->
                                "Sowing date not set"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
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

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "My Plot Acres",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                acreChoices.forEach { acres ->
                    FilterChip(
                        selected = plan.areaAcres == acres,
                        onClick = {
                            val next = if (plan.areaAcres == acres) 0.0 else acres
                            onUpdateAcres(next)
                        },
                        label = { Text("${acres.toInt()} ac") }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = varietyDraft,
                    onValueChange = onVarietyChange,
                    label = { Text("My Variety / Plot Name") },
                    placeholder = { Text("e.g. East Field · Own Seed") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                if (varietyDraft.trim() != plan.varietyNote.trim()) {
                    TextButton(onClick = onSaveVariety) {
                        Text("Save")
                    }
                }
            }
        }
    }
}
