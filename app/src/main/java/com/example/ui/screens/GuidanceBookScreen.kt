package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActiveFarmerSession
import com.example.data.CropCatalog
import com.example.model.CropSearchRecord
import com.example.model.Season
import com.example.ui.components.CropLogoAvatar
import com.example.viewmodel.CropSearchUiState
import com.example.viewmodel.PlannerUiState

@Composable
fun GuidanceBookScreen(
    session: ActiveFarmerSession,
    uiState: PlannerUiState,
    savedDiagnosisCount: Int,
    cropSearchState: CropSearchUiState,
    onOpenCrop: (String) -> Unit,
    onSearchCropInfo: (cropId: String, query: String) -> Unit,
    onPromoteSearchToPlan: (CropSearchRecord) -> Unit,
    onDeleteSearch: (String) -> Unit,
    onClearSearchState: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeMode by remember { mutableIntStateOf(0) } // 0 = Guide Book, 1 = Saved Search Log
    var searchQuery by remember { mutableStateOf("") }
    var seasonFilter by remember { mutableStateOf<Season?>(null) }
    var aiTargetCropId by remember(uiState.crops) {
        mutableStateOf(uiState.crops.firstOrNull()?.id ?: "soybean")
    }

    val filteredCrops = remember(uiState.crops, uiState.actionPoints, searchQuery, seasonFilter) {
        val q = searchQuery.trim().lowercase()
        uiState.crops.filter { crop ->
            val matchesSeason = seasonFilter == null || crop.season == seasonFilter
            if (!matchesSeason) return@filter false
            if (q.isBlank()) return@filter true

            val cropPoints = uiState.actionPoints.filter { it.cropId == crop.id }
            crop.name.lowercase().contains(q) ||
                crop.localName.lowercase().contains(q) ||
                crop.recommendedVarieties.lowercase().contains(q) ||
                crop.seedTreatment.chemicalTreatment.lowercase().contains(q) ||
                crop.fertilizerSchedule.any { it.nutrients.lowercase().contains(q) } ||
                crop.spraySchedule.any { it.targetPestOrDisease.lowercase().contains(q) || it.spraySolution.lowercase().contains(q) } ||
                cropPoints.any { it.pointText.lowercase().contains(q) || it.upsideHelps.lowercase().contains(q) || it.bestOption.lowercase().contains(q) }
        }
    }

    val filteredSearches = remember(uiState.searchHistory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) {
            uiState.searchHistory
        } else {
            uiState.searchHistory.filter {
                it.cropName.lowercase().contains(q) ||
                    it.queryText.lowercase().contains(q) ||
                    it.resultSummary.lowercase().contains(q) ||
                    it.plannedAction.lowercase().contains(q)
            }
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
                                    text = "${session.farmLabel} · 2027–2028 Guidance Book",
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
                            label = "Sown Crops",
                            value = "${uiState.plansByCropId.values.count { it.sown }}/${uiState.crops.size}",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatChip(
                            label = "Mind Plans",
                            value = "${uiState.actionPoints.size}",
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatChip(
                            label = "Saved Searches",
                            value = "${uiState.searchHistory.size + savedDiagnosisCount}",
                            modifier = Modifier.weight(1f)
                        )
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeMode == 0,
                        onClick = { activeMode = 0 },
                        label = { Text("Crop Guide (${uiState.crops.size})") },
                        modifier = Modifier.testTag("guide_mode_crops")
                    )
                    FilterChip(
                        selected = activeMode == 1,
                        onClick = { activeMode = 1 },
                        leadingIcon = {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text("Search History (${uiState.searchHistory.size})") },
                        modifier = Modifier.testTag("guide_mode_searches")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (cropSearchState !is CropSearchUiState.Idle) onClearSearchState()
                    },
                    placeholder = { Text("Search crops, sprays, or ask an agronomy question...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("guidance_search_input")
                )

                if (searchQuery.trim().length >= 3) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = "Ask & Save This Search With Date & Time",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                uiState.crops.forEach { crop ->
                                    FilterChip(
                                        selected = aiTargetCropId == crop.id,
                                        onClick = { aiTargetCropId = crop.id },
                                        leadingIcon = { CropLogoAvatar(crop = crop, size = 18.dp) },
                                        label = { Text(crop.name) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    onSearchCropInfo(aiTargetCropId, searchQuery)
                                    activeMode = 1
                                },
                                enabled = cropSearchState !is CropSearchUiState.Searching,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (cropSearchState is CropSearchUiState.Searching) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Searching & Saving...")
                                } else {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    val selectedName = CropCatalog.byId(aiTargetCropId, uiState.crops).name
                                    Text("Search '$searchQuery' for $selectedName")
                                }
                            }
                        }
                    }
                }

                if (activeMode == 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = seasonFilter == null,
                            onClick = { seasonFilter = null },
                            label = { Text("All Crops (${uiState.crops.size})") }
                        )
                        FilterChip(
                            selected = seasonFilter == Season.KHARIF,
                            onClick = { seasonFilter = Season.KHARIF },
                            label = { Text("Kharif 2027") }
                        )
                        FilterChip(
                            selected = seasonFilter == Season.RABI,
                            onClick = { seasonFilter = Season.RABI },
                            label = { Text("Rabi 2027–28") }
                        )
                    }
                }
            }
        }

        if (cropSearchState is CropSearchUiState.Error) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Text(
                        text = cropSearchState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (activeMode == 0) {
            items(filteredCrops, key = { it.id }) { crop ->
                val plan = uiState.plansByCropId[crop.id]
                val cropPoints = uiState.actionPoints.filter { it.cropId == crop.id }
                val cropSearches = uiState.searchHistory.count { it.cropId == crop.id }
                val sowingMillis = plan?.sowingDateMillis ?: CropCatalog.defaultSowingMillis(crop)

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenCrop(crop.id) }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                CropLogoAvatar(crop = crop, size = 46.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${crop.name} (${crop.season.label})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Sowing: ${CropCatalog.formatDate(sowingMillis)} · ${plan?.areaAcres?.toInt() ?: 2} acres",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "Open ${crop.name} guidance",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "NPK: ${crop.npkRatioPerAcre}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${crop.stages.size} stages · ${crop.spraySchedule.size} sprays · ${cropPoints.size} mind pts · $cropSearches searches",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        if (cropPoints.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val latest = cropPoints.first()
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Best Option (${latest.verdict}): ${latest.bestOption}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (filteredSearches.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No saved searches yet",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Type a question above or inside any crop's Search Log tab. Every search saves with date, time, result, and action plan.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredSearches, key = { it.id }) { record ->
                    SearchTrackingCard(
                        record = record,
                        showCropBadge = true,
                        onPromoteToPlan = { onPromoteSearchToPlan(record) },
                        onDelete = { onDeleteSearch(record.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    )
                }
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
