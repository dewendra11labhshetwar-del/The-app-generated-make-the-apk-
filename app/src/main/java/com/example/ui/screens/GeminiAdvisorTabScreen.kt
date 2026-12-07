package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.example.ui.components.CropLogoAvatar
import com.example.ui.components.GeminiTurnCard
import com.example.viewmodel.GeminiAdvisorUiState

@Composable
fun GeminiAdvisorWorkspace(
    crops: List<CropGuide>,
    plansByCropId: Map<String, CropPlanRecord>,
    savedNotes: List<CropActionPoint>,
    geminiUiState: GeminiAdvisorUiState,
    lockedCrop: CropGuide? = null,
    initialSection: CropSection = CropSection.FULL_CYCLE,
    onAskGemini: (crop: CropGuide, section: CropSection, pointText: String, plan: CropPlanRecord?) -> Unit,
    onSendFollowUp: (question: String, crop: CropGuide?, section: CropSection, plan: CropPlanRecord?) -> Unit,
    onClearConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCropId by remember(lockedCrop?.id, crops) {
        mutableStateOf(lockedCrop?.id ?: geminiUiState.activeCrop?.id ?: crops.firstOrNull()?.id.orEmpty())
    }
    var selectedSection by remember(initialSection) {
        mutableStateOf(initialSection)
    }
    var promptDraft by remember { mutableStateOf("") }
    var followUpDraft by remember { mutableStateOf("") }

    val selectedCrop = remember(lockedCrop, selectedCropId, crops) {
        lockedCrop ?: crops.firstOrNull { it.id == selectedCropId } ?: crops.firstOrNull()
    }
    val selectedPlan = selectedCrop?.let { plansByCropId[it.id] }
    val cropSavedNotes = remember(savedNotes, selectedCrop?.id) {
        if (selectedCrop == null) emptyList() else savedNotes.filter { it.cropId == selectedCrop.id }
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
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (lockedCrop != null) {
                                "Gemini Guide · ${lockedCrop.name}"
                            } else {
                                "Gemini Crop Impact Guide"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ask Gemini what effect any sowing, fertilizer, spray, or harvesting action will have on your crop, its cause, and whether it is beneficial. Replies are read-only and never auto-saved — copy what you like into your notebook.",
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
                    if (lockedCrop == null && crops.isNotEmpty()) {
                        Text(
                            text = "1. Select Crop",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            crops.forEach { crop ->
                                FilterChip(
                                    selected = selectedCrop?.id == crop.id,
                                    onClick = { selectedCropId = crop.id },
                                    leadingIcon = { CropLogoAvatar(crop = crop, size = 18.dp) },
                                    label = { Text(crop.name) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Text(
                        text = if (lockedCrop == null) "2. Select Cross-Section" else "Cross-Section",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CropSection.entries.forEach { sec ->
                            FilterChip(
                                selected = selectedSection == sec,
                                onClick = { selectedSection = sec },
                                label = { Text(sec.label) }
                            )
                        }
                    }

                    if (cropSavedNotes.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Quick-check one of your saved ${selectedCrop?.name ?: "crop"} notes:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            cropSavedNotes.take(10).forEach { note ->
                                val noteSection = CropSection.entries.firstOrNull { it.name == note.sectionName }
                                    ?: CropSection.FULL_CYCLE
                                SuggestionChip(
                                    onClick = {
                                        selectedSection = noteSection
                                        promptDraft = note.pointText
                                        if (selectedCrop != null) {
                                            onAskGemini(selectedCrop, noteSection, note.pointText, selectedPlan)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = note.pointText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 180.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = promptDraft,
                        onValueChange = { promptDraft = it },
                        label = {
                            Text("Ask about ${selectedCrop?.name ?: "crop"} (${selectedSection.label})")
                        },
                        placeholder = {
                            Text("e.g. What happens if I apply urea after heavy rain, or delay harvesting by 7 days?")
                        },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gemini_workspace_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (selectedCrop != null) {
                                    onAskGemini(selectedCrop, selectedSection, promptDraft, selectedPlan)
                                }
                            },
                            enabled = selectedCrop != null && promptDraft.isNotBlank() && !geminiUiState.isLoading,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gemini_workspace_ask_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Get Gemini Opinion")
                        }
                        if (geminiUiState.turns.isNotEmpty()) {
                            OutlinedButton(onClick = onClearConversation) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = "Clear Gemini replies",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }
            }
        }

        items(geminiUiState.turns, key = { it.id }) { turn ->
            GeminiTurnCard(
                turn = turn,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
            )
        }

        if (geminiUiState.isLoading) {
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
                            text = "Gemini is evaluating impact, cause, and benefits...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        if (!geminiUiState.errorMessage.isNullOrBlank()) {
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
                            text = geminiUiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        if (selectedCrop != null && promptDraft.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = {
                                    onAskGemini(selectedCrop, selectedSection, promptDraft, selectedPlan)
                                }
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }

        if (geminiUiState.turns.any { !it.isUser && !it.isStreaming }) {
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
                        placeholder = { Text("Ask a follow-up question to Gemini...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gemini_workspace_followup_input")
                    )
                    Button(
                        onClick = {
                            val q = followUpDraft.trim()
                            if (q.isNotEmpty()) {
                                onSendFollowUp(q, selectedCrop, selectedSection, selectedPlan)
                                followUpDraft = ""
                            }
                        },
                        enabled = !geminiUiState.isLoading && followUpDraft.isNotBlank(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("gemini_workspace_followup_send")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send follow-up",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
