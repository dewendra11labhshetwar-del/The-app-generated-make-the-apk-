package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CropCatalog
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropSection
import com.example.model.Season
import com.example.viewmodel.PlannerUiState

@Composable
fun MyTasksScreen(
    uiState: PlannerUiState,
    onSelectSeasonFilter: (Season?) -> Unit,
    onOpenCrop: (String) -> Unit,
    onAskGemini: (CropGuide, CropActionPoint) -> Unit,
    onExportTasksPdf: () -> Unit,
    onUpdateNoteStatus: (pointId: String, status: String) -> Unit,
    onEditNote: (pointId: String, section: CropSection, text: String) -> Unit,
    onDeleteNote: (pointId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("ALL") } // ALL, PLANNED, DONE
    val cropsById = remember(uiState.crops) { uiState.crops.associateBy { it.id } }

    val taskNotes = remember(uiState.notes, cropsById, uiState.selectedTaskFilter, statusFilter) {
        uiState.notes.filter { note ->
            val isTask = note.userDecision == "PLANNED" || note.userDecision == "DONE"
            if (!isTask) return@filter false
            val crop = cropsById[note.cropId] ?: CropCatalog.byId(note.cropId, uiState.crops)
            val matchesSeason = uiState.selectedTaskFilter == null || crop.season == uiState.selectedTaskFilter
            val matchesStatus = statusFilter == "ALL" || note.userDecision == statusFilter
            matchesSeason && matchesStatus
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FARMER ACTION LIST",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "My Field Tasks",
                            style = MaterialTheme.typography.headlineMedium
                        )
                    }
                    OutlinedButton(
                        onClick = onExportTasksPdf,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("tasks_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = "Export tasks schedule PDF",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tasks PDF")
                    }
                }
                Text(
                    text = "Only the mind points you marked as Planned or Done appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = statusFilter == "ALL",
                        onClick = { statusFilter = "ALL" },
                        label = { Text("All (${taskNotes.size})") }
                    )
                    FilterChip(
                        selected = statusFilter == "PLANNED",
                        onClick = { statusFilter = "PLANNED" },
                        label = { Text("Planned") }
                    )
                    FilterChip(
                        selected = statusFilter == "DONE",
                        onClick = { statusFilter = "DONE" },
                        label = { Text("Done") }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.selectedTaskFilter == null,
                        onClick = { onSelectSeasonFilter(null) },
                        label = { Text("All Seasons") },
                        modifier = Modifier.testTag("task_filter_all")
                    )
                    FilterChip(
                        selected = uiState.selectedTaskFilter == Season.KHARIF,
                        onClick = { onSelectSeasonFilter(Season.KHARIF) },
                        label = { Text("Kharif") },
                        modifier = Modifier.testTag("task_filter_kharif")
                    )
                    FilterChip(
                        selected = uiState.selectedTaskFilter == Season.RABI,
                        onClick = { onSelectSeasonFilter(Season.RABI) },
                        label = { Text("Rabi") },
                        modifier = Modifier.testTag("task_filter_rabi")
                    )
                }
            }
        }

        if (taskNotes.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No saved tasks yet",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "When writing a mind note inside any crop, choose 'Add to My Tasks' or tap Planned on any saved note.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(taskNotes, key = { it.id }) { note ->
                val crop = cropsById[note.cropId] ?: CropCatalog.byId(note.cropId, uiState.crops)
                NotebookPointCard(
                    item = note,
                    cropForBadge = crop,
                    onOpenCrop = { onOpenCrop(crop.id) },
                    onAskGemini = { onAskGemini(crop, note) },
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
