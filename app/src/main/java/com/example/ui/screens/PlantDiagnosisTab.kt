package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhotoCamera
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PlantPhotoHelper
import com.example.model.CropGuide
import com.example.model.PlantDiagnosisUiState
import com.example.model.PlantPartScope
import com.example.ui.components.CropLogoAvatar
import com.example.ui.components.PlantDiagnosisReportView
import com.example.ui.components.PlantFollowUpTurnCard

@Composable
fun PlantDiagnosisWorkspace(
    crops: List<CropGuide>,
    lockedCrop: CropGuide?,
    plantUiState: PlantDiagnosisUiState,
    onSelectPhoto: (String?) -> Unit,
    onAnalyzePhoto: (crop: CropGuide?, part: PlantPartScope, fieldNote: String) -> Unit,
    onSendFollowUp: (String) -> Unit,
    onClearDiagnosis: () -> Unit,
    onSearchResearchOnline: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCropId by remember(lockedCrop?.id) {
        mutableStateOf(lockedCrop?.id)
    }
    var selectedPart by remember { mutableStateOf(PlantPartScope.OLDER_LEAVES) }
    var fieldNoteDraft by remember { mutableStateOf("") }
    var followUpDraft by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val selectedCrop = remember(lockedCrop, selectedCropId, crops) {
        lockedCrop ?: selectedCropId?.let { id -> crops.firstOrNull { it.id == id } }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                onSelectPhoto(uri.toString())
            }
        }
    )

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            if (success) {
                pendingCameraUri?.let { capturedUri ->
                    onSelectPhoto(capturedUri.toString())
                }
            }
        }
    )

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
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Biotech,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lockedCrop != null) {
                                "Krishi AI Plant Lab · ${lockedCrop.name}"
                            } else {
                                "Krishi AI · Plant Deficiency Lab"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Upload or capture a close-up plant leaf photo. Krishi AI identifies nutrient deficiencies or plant stress, evaluates farming research (ICAR, FAO & Extension), and gives scientific spray & soil dosages to copy into your notebook.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    // Photo preview box
                    if (!plantUiState.selectedPhotoUri.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncImage(
                                model = plantUiState.selectedPhotoUri,
                                contentDescription = "Uploaded plant leaf photo for deficiency check",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 22.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Upload a clear daylight photo of affected leaves",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Show yellowing, spots, curling, or stem discoloration closely",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plant_upload_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.plant_scan_upload))
                        }
                        OutlinedButton(
                            onClick = {
                                val captureUri = PlantPhotoHelper.createCameraCaptureUri(context)
                                pendingCameraUri = captureUri
                                cameraLauncher.launch(captureUri)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plant_take_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.plant_scan_camera))
                        }
                    }

                    if (lockedCrop == null && crops.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Crop (Optional — helps precision)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedCropId == null,
                                onClick = { selectedCropId = null },
                                label = { Text("Auto-Detect") }
                            )
                            crops.forEach { crop ->
                                FilterChip(
                                    selected = selectedCropId == crop.id,
                                    onClick = { selectedCropId = crop.id },
                                    leadingIcon = { CropLogoAvatar(crop = crop, size = 18.dp) },
                                    label = { Text(crop.name) }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Affected Plant Part",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlantPartScope.entries.forEach { part ->
                            FilterChip(
                                selected = selectedPart == part,
                                onClick = { selectedPart = part },
                                label = { Text(part.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = fieldNoteDraft,
                        onValueChange = { fieldNoteDraft = it },
                        label = { Text("Field symptoms or soil note (optional)") },
                        placeholder = { Text("e.g. Interveinal yellowing after rain, black clay soil, pH 7.8") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("plant_field_note_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                onAnalyzePhoto(selectedCrop, selectedPart, fieldNoteDraft)
                            },
                            enabled = !plantUiState.selectedPhotoUri.isNullOrBlank() &&
                                !plantUiState.isPreparingPhoto &&
                                !plantUiState.isAnalyzing,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("plant_analyze_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.plant_scan_analyze))
                        }

                        if (!plantUiState.selectedPhotoUri.isNullOrBlank() || plantUiState.result != null) {
                            OutlinedButton(
                                onClick = onClearDiagnosis,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear plant scan",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (plantUiState.isPreparingPhoto || plantUiState.isAnalyzing) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = plantUiState.statusNote ?: "Krishi AI is analyzing plant deficiency & research...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        if (!plantUiState.errorMessage.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = plantUiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val fallbackQuery = buildString {
                            selectedCrop?.name?.let { append("$it ") }
                            append("${selectedPart.label} nutrient deficiency ")
                            if (fieldNoteDraft.isNotBlank()) append(fieldNoteDraft)
                        }.trim()
                        Button(onClick = { onSearchResearchOnline(fallbackQuery) }) {
                            Icon(
                                imageVector = Icons.Filled.Language,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Search Research Online")
                        }
                    }
                }
            }
        }

        val diagnosis = plantUiState.result
        if (diagnosis != null) {
            item {
                PlantDiagnosisReportView(
                    result = diagnosis,
                    cropName = plantUiState.lastCropName ?: selectedCrop?.name,
                    onSearchResearchQuery = onSearchResearchOnline,
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }

            items(plantUiState.followUpTurns, key = { it.id }) { turn ->
                PlantFollowUpTurnCard(
                    turn = turn,
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }

            if (plantUiState.isFollowUpLoading) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Krishi AI is checking agronomy research for your follow-up...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = followUpDraft,
                        onValueChange = { followUpDraft = it },
                        placeholder = { Text("Ask follow-up about spray mixing, soil pH, or stage...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plant_followup_input")
                    )
                    Button(
                        onClick = {
                            val q = followUpDraft.trim()
                            if (q.isNotEmpty()) {
                                onSendFollowUp(q)
                                followUpDraft = ""
                            }
                        },
                        enabled = !plantUiState.isAnalyzing &&
                            !plantUiState.isFollowUpLoading &&
                            followUpDraft.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("plant_followup_send")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send follow-up question",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
