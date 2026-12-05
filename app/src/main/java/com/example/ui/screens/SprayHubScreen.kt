package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CropCatalog
import com.example.model.CropGuide
import com.example.model.Season
import com.example.model.SprayScheduleItem
import com.example.viewmodel.PlannerUiState

private data class ScheduledSprayEntry(
    val crop: CropGuide,
    val spray: SprayScheduleItem,
    val sowingMillis: Long,
    val targetMillis: Long
)

@Composable
fun SprayHubScreen(
    uiState: PlannerUiState,
    onSelectFilter: (Season?) -> Unit,
    onToggleSpray: (cropId: String, sprayId: String) -> Unit,
    onOpenCrop: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = remember(uiState.crops, uiState.plansByCropId, uiState.selectedSpraySeasonFilter) {
        uiState.crops
            .filter { uiState.selectedSpraySeasonFilter == null || it.season == uiState.selectedSpraySeasonFilter }
            .flatMap { crop ->
                val sowingMillis = uiState.plansByCropId[crop.id]?.sowingDateMillis
                    ?: CropCatalog.defaultSowingMillis(crop)
                crop.spraySchedule.map { spray ->
                    val targetMillis = sowingMillis + spray.dayOffset * 24L * 60L * 60L * 1000L
                    ScheduledSprayEntry(crop, spray, sowingMillis, targetMillis)
                }
            }
            .sortedBy { it.targetMillis }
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
                Text(
                    text = "2027–2028 SPRAYING CALENDAR",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "All-Crop Spray Schedule",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Dates adjust automatically whenever you update a crop's sowing date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.selectedSpraySeasonFilter == null,
                        onClick = { onSelectFilter(null) },
                        label = { Text("All (${entries.size})") },
                        modifier = Modifier.testTag("spray_filter_all")
                    )
                    FilterChip(
                        selected = uiState.selectedSpraySeasonFilter == Season.KHARIF,
                        onClick = { onSelectFilter(Season.KHARIF) },
                        label = { Text("Kharif 2027") },
                        modifier = Modifier.testTag("spray_filter_kharif")
                    )
                    FilterChip(
                        selected = uiState.selectedSpraySeasonFilter == Season.RABI,
                        onClick = { onSelectFilter(Season.RABI) },
                        label = { Text("Rabi 2027–28") },
                        modifier = Modifier.testTag("spray_filter_rabi")
                    )
                }
            }
        }

        items(entries, key = { "${it.crop.id}_${it.spray.id}" }) { entry ->
            val isDone = uiState.completedStepKeys.contains("${entry.crop.id}_${entry.spray.id}")
            SprayCard(
                spray = entry.spray,
                sowingMillis = entry.sowingMillis,
                isDone = isDone,
                cropBadge = entry.crop.name,
                onToggle = { onToggleSpray(entry.crop.id, entry.spray.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .clickable { onOpenCrop(entry.crop.id) }
            )
        }
    }
}
