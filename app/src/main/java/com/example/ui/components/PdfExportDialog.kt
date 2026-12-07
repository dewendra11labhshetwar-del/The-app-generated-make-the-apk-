package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ActiveFarmerSession
import com.example.data.GeneratedPdfResult
import com.example.data.PdfExportScope
import com.example.data.PdfPlanExporter
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import kotlinx.coroutines.launch

sealed interface PdfExportTarget {
    data class SingleCrop(val crop: CropGuide) : PdfExportTarget
    data class FarmOverview(val initialScope: PdfExportScope) : PdfExportTarget
}

@Composable
fun PdfExportDialog(
    target: PdfExportTarget,
    session: ActiveFarmerSession,
    crops: List<CropGuide>,
    plansByCropId: Map<String, CropPlanRecord>,
    allNotes: List<CropActionPoint>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var selectedScope by remember(target) {
        mutableStateOf(
            when (target) {
                is PdfExportTarget.FarmOverview -> target.initialScope
                is PdfExportTarget.SingleCrop -> PdfExportScope.ALL_NOTES
            }
        )
    }

    var isGenerating by remember { mutableStateOf(true) }
    var generatedPdf by remember { mutableStateOf<GeneratedPdfResult?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri: Uri? ->
        val pdf = generatedPdf ?: return@rememberLauncherForActivityResult
        if (destUri != null) {
            coroutineScope.launch {
                PdfPlanExporter.copyPdfToUri(context, pdf.file, destUri).fold(
                    onSuccess = {
                        statusMessage = "PDF saved to your device storage."
                        errorMessage = null
                    },
                    onFailure = { err ->
                        errorMessage = err.localizedMessage ?: "Failed to save PDF."
                    }
                )
            }
        }
    }

    LaunchedEffect(target, selectedScope, allNotes.size) {
        isGenerating = true
        errorMessage = null
        statusMessage = null
        val result = when (target) {
            is PdfExportTarget.SingleCrop -> {
                val cropNotes = allNotes.filter { it.cropId == target.crop.id }
                PdfPlanExporter.generateSingleCropPdf(
                    context = context,
                    session = session,
                    crop = target.crop,
                    plan = plansByCropId[target.crop.id],
                    notes = cropNotes
                )
            }
            is PdfExportTarget.FarmOverview -> {
                PdfPlanExporter.generateCompleteFarmPdf(
                    context = context,
                    session = session,
                    crops = crops,
                    plansByCropId = plansByCropId,
                    allNotes = allNotes,
                    scope = selectedScope
                )
            }
        }
        isGenerating = false
        result.fold(
            onSuccess = { pdf ->
                generatedPdf = pdf
            },
            onFailure = { err ->
                errorMessage = err.localizedMessage ?: "Unable to generate PDF."
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when (target) {
                        is PdfExportTarget.SingleCrop -> "${target.crop.name} PDF"
                        is PdfExportTarget.FarmOverview -> "Export Crop Plan PDF"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (target is PdfExportTarget.FarmOverview) {
                    Text(
                        text = "Choose PDF Overview",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PdfExportScope.entries.forEach { scope ->
                            FilterChip(
                                selected = selectedScope == scope,
                                onClick = { selectedScope = scope },
                                label = { Text(scope.label) },
                                modifier = Modifier.testTag("pdf_scope_${scope.name}")
                            )
                        }
                    }
                }

                if (isGenerating) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Preparing your PDF plan...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else if (generatedPdf != null) {
                    val pdf = generatedPdf!!
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "PDF READY FOR EXPORT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pdf.fileName,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${pdf.pageCount} ${if (pdf.pageCount == 1) "page" else "pages"} · ${pdf.cropCount} ${if (pdf.cropCount == 1) "crop" else "crops"} · ${pdf.noteCount} saved ${if (pdf.noteCount == 1) "note" else "notes"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Button(
                        onClick = { PdfPlanExporter.sharePdfToExternal(context, pdf) },
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("share_pdf_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share to External Device / App")
                    }

                    OutlinedButton(
                        onClick = { saveDocumentLauncher.launch(pdf.fileName) },
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_pdf_device_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save PDF to Phone / Downloads")
                    }

                    TextButton(
                        onClick = {
                            val opened = PdfPlanExporter.openPdfExternally(context, pdf)
                            if (!opened) {
                                statusMessage = "No PDF reader app installed on this device. Use Share or Save PDF above."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_pdf_viewer_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview in PDF Viewer")
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
