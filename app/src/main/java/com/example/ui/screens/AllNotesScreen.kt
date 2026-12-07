package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.ActiveFarmerSession
import com.example.data.CropCatalog
import com.example.data.PdfExportScope
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropSection
import com.example.model.Season
import com.example.viewmodel.PlannerUiState

@Composable
fun AllNotesScreen(
    session: ActiveFarmerSession,
    uiState: PlannerUiState,
    onOpenCrop: (String) -> Unit,
    onAskGemini: (CropGuide, CropActionPoint) -> Unit,
    onExportCompletePdf: (PdfExportScope) -> Unit,
    onUpdateNoteStatus: (pointId: String, status: String) -> Unit,
    onEditNote: (pointId: String, section: CropSection, text: String) -> Unit,
    onDeleteNote: (pointId: String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var seasonFilter by remember { mutableStateOf<Season?>(null) }
    var sectionFilter by remember { mutableStateOf<CropSection?>(null) }

    val cropsById = remember(uiState.crops) { uiState.crops.associateBy { it.id } }

    val filteredNotes = remember(uiState.notes, cropsById, searchQuery, seasonFilter, sectionFilter) {
        val q = searchQuery.trim().lowercase()
        val selectedSection = sectionFilter
        val selectedSeason = seasonFilter
        uiState.notes.filter { note ->
            val crop = cropsById[note.cropId] ?: CropCatalog.byId(note.cropId, uiState.crops)
            val matchesSeason = selectedSeason == null || crop.season == selectedSeason
            val matchesSection = selectedSection == null || note.sectionName == selectedSection.name
            val matchesQuery = q.isBlank() ||
                note.pointText.lowercase().contains(q) ||
                crop.name.lowercase().contains(q) ||
                crop.localName.lowercase().contains(q)
            matchesSeason && matchesSection && matchesQuery
        }
    }

    val plannedCount = uiState.notes.count { it.userDecision == "PLANNED" }
    val doneCount = uiState.notes.count { it.userDecision == "DONE" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = session.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${session.farmLabel} · Farmer Notebook",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onLogout,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("logout_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lock PIN", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatChip(
                            label = "Crops",
                            value = "${uiState.crops.size}",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatChip(
                            label = "Saved Notes",
                            value = "${uiState.notes.size}",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatChip(
                            label = "Tasks",
                            value = "${plannedCount + doneCount}",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val initialScope = when (seasonFilter) {
                                Season.KHARIF -> PdfExportScope.KHARIF_ONLY
                                Season.RABI -> PdfExportScope.RABI_ONLY
                                null -> PdfExportScope.ALL_NOTES
                            }
                            onExportCompletePdf(initialScope)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("all_notes_export_pdf_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Make & Share Complete Plan PDF")
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search your saved notes across all crops...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guidance_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = seasonFilter == null,
                        onClick = { seasonFilter = null },
                        label = { Text("All Seasons") }
                    )
                    FilterChip(
                        selected = seasonFilter == Season.KHARIF,
                        onClick = { seasonFilter = Season.KHARIF },
                        label = { Text("Kharif") }
                    )
                    FilterChip(
                        selected = seasonFilter == Season.RABI,
                        onClick = { seasonFilter = Season.RABI },
                        label = { Text("Rabi") }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = sectionFilter == null,
                        onClick = { sectionFilter = null },
                        label = { Text("All Sections") }
                    )
                    CropSection.entries.forEach { sec ->
                        FilterChip(
                            selected = sectionFilter == sec,
                            onClick = { sectionFilter = sec },
                            label = { Text(sec.label) }
                        )
                    }
                }
            }
        }

        if (filteredNotes.isEmpty()) {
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
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (uiState.notes.isEmpty()) "Your notebook is empty" else "No matching notes",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (uiState.notes.isEmpty()) {
                                "Open any crop from the Crops tab and write your mind points inside any section."
                            } else {
                                "Try clearing your search or section filter."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item {
                Text(
                    text = "All Saved Mind Notes (${filteredNotes.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                )
            }
            items(filteredNotes, key = { it.id }) { note ->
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

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
