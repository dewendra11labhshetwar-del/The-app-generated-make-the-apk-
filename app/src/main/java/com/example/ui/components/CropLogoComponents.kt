package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CropCatalog
import com.example.model.CropGuide
import com.example.model.Season
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CropLogoAvatar(
    crop: CropGuide,
    size: Dp = 52.dp,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.size(size)
    ) {
        val customPath = crop.customLogoPath
        if (!customPath.isNullOrBlank()) {
            val fileModel = remember(customPath) { File(customPath) }
            AsyncImage(
                model = fileModel,
                contentDescription = "${crop.name} picture logo",
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = crop.logoResId ?: R.drawable.img_crop_soybean),
                error = painterResource(id = crop.logoResId ?: R.drawable.img_crop_soybean),
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            Image(
                painter = painterResource(id = crop.logoResId ?: R.drawable.img_crop_soybean),
                contentDescription = "${crop.name} picture logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        }
    }
}

@Composable
fun AddCustomCropDialog(
    initialSeason: Season,
    onDismiss: () -> Unit,
    onPersistPickedLogo: suspend (String) -> Result<String>,
    onSaveCrop: (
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
    ) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var localName by remember { mutableStateOf("") }
    var season by remember { mutableStateOf(initialSeason) }
    var durationText by remember { mutableStateOf("110") }
    var sowingWindow by remember { mutableStateOf("") }
    var varieties by remember { mutableStateOf("") }
    var npkRatio by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var selectedLogoPath by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isCopyingPhoto by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            if (uri != null) {
                isCopyingPhoto = true
                errorMsg = null
                coroutineScope.launch {
                    val result = onPersistPickedLogo(uri.toString())
                    isCopyingPhoto = false
                    result.fold(
                        onSuccess = { savedPath ->
                            selectedLogoPath = savedPath
                        },
                        onFailure = { err ->
                            errorMsg = err.localizedMessage ?: "Could not load selected picture."
                        }
                    )
                }
            }
        }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Crop with Picture Logo",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "1. Crop Picture Logo (Required)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val presetRes = CropCatalog.resolvePresetLogoRes(selectedLogoPath)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(
                                width = 1.5.dp,
                                color = if (selectedLogoPath.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            presetRes != null -> {
                                Image(
                                    painter = painterResource(id = presetRes),
                                    contentDescription = "Selected crop logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            selectedLogoPath.isNotBlank() -> {
                                AsyncImage(
                                    model = File(selectedLogoPath),
                                    contentDescription = "Selected crop logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Pick crop picture",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isCopyingPhoto,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_crop_logo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isCopyingPhoto) "Saving Photo..." else "Pick Picture")
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Or tap a preset crop picture below:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CropCatalog.presetLogoOptions.forEach { (key, resId) ->
                        val isSelected = selectedLogoPath == key
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedLogoPath = key
                                    errorMsg = null
                                }
                                .testTag("preset_logo_$key")
                        ) {
                            Image(
                                painter = painterResource(id = resId),
                                contentDescription = "Preset crop picture",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "2. Crop Details (2027–2028)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = season == Season.KHARIF,
                        onClick = { season = Season.KHARIF },
                        label = { Text("Kharif 2027") },
                        modifier = Modifier.testTag("add_crop_kharif")
                    )
                    FilterChip(
                        selected = season == Season.RABI,
                        onClick = { season = Season.RABI },
                        label = { Text("Rabi 2027–28") },
                        modifier = Modifier.testTag("add_crop_rabi")
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Crop Name *") },
                    placeholder = { Text("e.g. Maize, Onion, Groundnut, Tur") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_crop_name_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = localName,
                        onValueChange = { localName = it },
                        label = { Text("Local Name") },
                        placeholder = { Text("e.g. Makka") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { raw ->
                            durationText = raw.filter { it.isDigit() }.take(3)
                        },
                        label = { Text("Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(88.dp)
                    )
                }

                OutlinedTextField(
                    value = sowingWindow,
                    onValueChange = { sowingWindow = it },
                    label = { Text("Sowing Window (Optional)") },
                    placeholder = { Text("e.g. 20 Jun – 10 Jul 2027") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = varieties,
                    onValueChange = { varieties = it },
                    label = { Text("Variety / Hybrid (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = npkRatio,
                    onValueChange = { npkRatio = it },
                    label = { Text("NPK / Acre (Optional)") },
                    placeholder = { Text("e.g. 40:20:20 kg NPK/acre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Initial Mind Note (Sowing → Harvest)") },
                    placeholder = { Text("e.g. Raise beds, drip spacing, harvest dry...") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (selectedLogoPath.isBlank()) {
                        errorMsg = "Please pick a crop picture for the crop logo first."
                        return@Button
                    }
                    if (cleanName.length < 2) {
                        errorMsg = "Please enter the crop name."
                        return@Button
                    }
                    val days = durationText.toIntOrNull() ?: 110
                    onSaveCrop(
                        cleanName,
                        localName,
                        season,
                        days,
                        sowingWindow,
                        varieties,
                        "",
                        "",
                        npkRatio,
                        selectedLogoPath,
                        notes
                    )
                },
                enabled = !isCopyingPhoto,
                modifier = Modifier.testTag("confirm_add_crop_button")
            ) {
                Text("Add Crop")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
