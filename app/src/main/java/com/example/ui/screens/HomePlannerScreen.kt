package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActiveFarmerSession
import com.example.data.CropCatalog
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.Season
import com.example.ui.components.AddCustomCropDialog
import com.example.ui.components.CropLogoAvatar
import com.example.ui.theme.KharifLeaf
import com.example.ui.theme.KharifTintContainer
import com.example.ui.theme.OnKharifTintContainer
import com.example.ui.theme.OnRabiTintContainer
import com.example.ui.theme.RabiTerracotta
import com.example.ui.theme.RabiTintContainer
import com.example.viewmodel.PlannerUiState

@Composable
fun HomePlannerScreen(
    session: ActiveFarmerSession,
    uiState: PlannerUiState,
    onSelectSeason: (Season) -> Unit,
    onOpenCrop: (String) -> Unit,
    onOpenScanner: () -> Unit,
    onPersistPickedLogo: suspend (android.content.Context, String) -> Result<String>,
    onAddCustomCrop: (
        name: String,
        localName: String,
        season: Season,
        durationDays: Int,
        sowingWindow: String,
        recommendedVarieties: String,
        seedRatePerAcre: String,
        spacing: String,
        npkRatioPerAcre: String,
        logoPath: String,
        notes: String
    ) -> Unit,
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showAddCropDialog by remember { mutableStateOf(false) }

    val seasonCrops = uiState.crops.filter { it.season == uiState.selectedSeason }
    val totalCropsCount = uiState.crops.size
    val sownCount = uiState.plansByCropId.values.count { it.sown }
    val totalPoints = uiState.actionPoints.size

    if (showAddCropDialog) {
        AddCustomCropDialog(
            initialSeason = uiState.selectedSeason,
            onDismiss = { showAddCropDialog = false },
            onPersistPickedLogo = { uriStr -> onPersistPickedLogo(context, uriStr) },
            onSaveCrop = { name, localName, season, days, window, varieties, seedRate, spacing, npk, logoPath, notes ->
                onAddCustomCrop(
                    name, localName, season, days, window, varieties, seedRate, spacing, npk, logoPath, notes
                )
                showAddCropDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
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
                            text = "${session.displayName.uppercase()} · 2027–28",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.season_plan_year),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$sownCount/$totalCropsCount Sown · $totalPoints Plans",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SeasonSegmentedToggle(
                    selectedSeason = uiState.selectedSeason,
                    onSelectSeason = onSelectSeason
                )
            }
        }

        item {
            AnimatedContent(
                targetState = uiState.selectedSeason,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "season_banner",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) { season ->
                SeasonHeroBanner(season = season)
            }
        }

        if (!uiState.syncErrorMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.syncErrorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissError) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.selectedSeason == Season.KHARIF) {
                            "Kharif 2027 Crops (${seasonCrops.size})"
                        } else {
                            "Rabi 2027–28 Crops (${seasonCrops.size})"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tap a crop to open Sowing → Harvest plan",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = { showAddCropDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("add_crop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Crop")
                }
            }
        }

        items(seasonCrops, key = { it.id }) { crop ->
            val plan = uiState.plansByCropId[crop.id]
            val pointCount = uiState.actionPoints.count { it.cropId == crop.id }
            CropSegmentCard(
                crop = crop,
                plan = plan,
                completedStepKeys = uiState.completedStepKeys,
                customPointCount = pointCount,
                onClick = { onOpenCrop(crop.id) },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        item {
            PlantScanQuickBanner(
                onClick = onOpenScanner,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SeasonSegmentedToggle(
    selectedSeason: Season,
    onSelectSeason: (Season) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SeasonTogglePill(
                title = stringResource(R.string.kharif_title),
                subtitle = "Soybean · Cotton · Turmeric",
                icon = Icons.Filled.WaterDrop,
                selected = selectedSeason == Season.KHARIF,
                accentColor = KharifLeaf,
                onClick = { onSelectSeason(Season.KHARIF) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("season_kharif_tab")
            )
            SeasonTogglePill(
                title = stringResource(R.string.rabi_title),
                subtitle = "Gram · Wheat · Jowar",
                icon = Icons.Filled.WbSunny,
                selected = selectedSeason == Season.RABI,
                accentColor = RabiTerracotta,
                onClick = { onSelectSeason(Season.RABI) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("season_rabi_tab")
            )
        }
    }
}

@Composable
private fun SeasonTogglePill(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor.copy(alpha = 0.14f) else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SeasonHeroBanner(season: Season) {
    val isKharif = season == Season.KHARIF
    val bannerRes = if (isKharif) R.drawable.img_kharif_banner else R.drawable.img_rabi_banner
    val cdRes = if (isKharif) R.string.cd_kharif_banner else R.string.cd_rabi_banner

    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(164.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = bannerRes),
                contentDescription = stringResource(cdRes),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Surface(
                    color = if (isKharif) KharifTintContainer else RabiTintContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = season.periodLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isKharif) OnKharifTintContainer else OnRabiTintContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isKharif) {
                        "Monsoon Kharif Guidance 2027"
                    } else {
                        "Winter Rabi Guidance 2027–28"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = if (isKharif) {
                        "Add yield points, check upside & harm risks, and track sprays for Soybean, Cotton & Turmeric"
                    } else {
                        "Moisture sowing, CRI irrigation, custom yield points & pest schedule for Gram, Wheat & Jowar"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CropSegmentCard(
    crop: CropGuide,
    plan: CropPlanRecord?,
    completedStepKeys: Set<String>,
    customPointCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalSteps = 1 + crop.fertilizerSchedule.size + crop.stages.size + crop.spraySchedule.size
    val doneSteps = completedStepKeys.count { it.startsWith("${crop.id}_") }
    val progress = if (totalSteps > 0) doneSteps.toFloat() / totalSteps else 0f

    val sowingMillis = plan?.sowingDateMillis ?: CropCatalog.defaultSowingMillis(crop)
    val isSown = plan?.sown == true
    val daysElapsed = CropCatalog.daysSinceSowing(sowingMillis)
    val nextSpray = crop.spraySchedule.firstOrNull {
        !completedStepKeys.contains("${crop.id}_${it.id}")
    }

    val isKharif = crop.season == Season.KHARIF
    val accentBg = if (isKharif) KharifTintContainer else RabiTintContainer
    val accentFg = if (isKharif) OnKharifTintContainer else OnRabiTintContainer

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("crop_card_${crop.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CropLogoAvatar(
                        crop = crop,
                        size = 54.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = crop.name,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (crop.isCustom) {
                                Surface(
                                    color = accentBg,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Custom",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accentFg,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${crop.localName} · ${crop.durationDays} days · $customPointCount plan pts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = if (isSown) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = if (isSown && daysElapsed >= 0) {
                            "Sown · Day $daysElapsed"
                        } else if (isSown) {
                            "Sown · ${CropCatalog.formatDate(sowingMillis)}"
                        } else {
                            "Plan · ${CropCatalog.formatDate(sowingMillis)}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSown) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Window: ${crop.sowingWindow}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$doneSteps / $totalSteps steps",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (isKharif) KharifLeaf else RabiTerracotta,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            if (nextSpray != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Next Spray (${nextSpray.dayRangeLabel} · ${CropCatalog.formatOffsetDate(sowingMillis, nextSpray.dayOffset)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = nextSpray.targetPestOrDisease,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Open ${crop.name} plan",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlantScanQuickBanner(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_plant_scan_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Check Leaf Deficiency",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = "Upload a plant photo & use voice search to check nutrient deficiencies",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Open plant deficiency scan",
                tint = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
