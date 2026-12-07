package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.model.CropActionPoint
import com.example.model.CropGuide
import com.example.model.CropPlanRecord
import com.example.model.CropSection
import com.example.model.Season
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfExportScope(val label: String, val subtitle: String) {
    ALL_NOTES("Complete Farm Plan", "All saved notes & tasks across Kharif and Rabi crops"),
    TASKS_ONLY("My Planned & Done Tasks", "All action points marked Planned or Done"),
    KHARIF_ONLY("Kharif Season Plan", "All saved notes & plot plans for Kharif crops"),
    RABI_ONLY("Rabi Season Plan", "All saved notes & plot plans for Rabi crops")
}

data class GeneratedPdfResult(
    val file: File,
    val uri: Uri,
    val fileName: String,
    val pageCount: Int,
    val cropCount: Int,
    val noteCount: Int,
    val title: String
)

object PdfPlanExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val TOP_START_Y = 42f
    private const val BOTTOM_LIMIT_Y = 795f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)

    private val COLOR_PRIMARY = Color.rgb(31, 94, 59)
    private val COLOR_PRIMARY_LIGHT = Color.rgb(233, 244, 236)
    private val COLOR_KHARIF = Color.rgb(33, 108, 63)
    private val COLOR_RABI = Color.rgb(154, 72, 30)
    private val COLOR_RABI_LIGHT = Color.rgb(252, 239, 231)
    private val COLOR_SURFACE = Color.rgb(248, 250, 247)
    private val COLOR_BORDER = Color.rgb(212, 221, 214)
    private val COLOR_TEXT = Color.rgb(24, 34, 27)
    private val COLOR_MUTED = Color.rgb(92, 107, 96)
    private val COLOR_DONE = Color.rgb(24, 118, 66)
    private val COLOR_PLANNED = Color.rgb(168, 92, 18)

    suspend fun generateSingleCropPdf(
        context: Context,
        session: ActiveFarmerSession,
        crop: CropGuide,
        plan: CropPlanRecord?,
        notes: List<CropActionPoint>
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val timestampSlug = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val safeCropSlug = crop.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "crop" }
            val fileName = "KrishiPlan_${safeCropSlug}_$timestampSlug.pdf"

            val document = PdfDocument()
            val writer = PdfPageWriter(document, "${crop.name} Crop Plan")

            writer.drawDocumentHeader(
                title = "${crop.name} (${crop.season.label}) — Crop Notebook Plan",
                farmerName = session.displayName,
                farmLabel = session.farmLabel,
                scopeLabel = "Single Crop Plan · ${notes.size} Saved Notes"
            )

            writer.drawCropSection(crop = crop, plan = plan, notes = notes)
            writer.finishCurrentPage()

            val outFile = writePdfFile(context, document, fileName)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            GeneratedPdfResult(
                file = outFile,
                uri = uri,
                fileName = fileName,
                pageCount = writer.pageNumber,
                cropCount = 1,
                noteCount = notes.size,
                title = "${crop.name} Crop Plan PDF"
            )
        }
    }

    suspend fun generateCompleteFarmPdf(
        context: Context,
        session: ActiveFarmerSession,
        crops: List<CropGuide>,
        plansByCropId: Map<String, CropPlanRecord>,
        allNotes: List<CropActionPoint>,
        scope: PdfExportScope
    ): Result<GeneratedPdfResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cropsById = crops.associateBy { it.id }

            val filteredNotes = when (scope) {
                PdfExportScope.ALL_NOTES -> allNotes
                PdfExportScope.TASKS_ONLY -> allNotes.filter {
                    it.userDecision == "PLANNED" || it.userDecision == "DONE"
                }
                PdfExportScope.KHARIF_ONLY -> allNotes.filter {
                    cropsById[it.cropId]?.season == Season.KHARIF
                }
                PdfExportScope.RABI_ONLY -> allNotes.filter {
                    cropsById[it.cropId]?.season == Season.RABI
                }
            }

            val candidateCrops = when (scope) {
                PdfExportScope.KHARIF_ONLY -> crops.filter { it.season == Season.KHARIF }
                PdfExportScope.RABI_ONLY -> crops.filter { it.season == Season.RABI }
                else -> crops
            }

            val notesByCrop = filteredNotes.groupBy { it.cropId }

            // Include crops that have notes or saved plot data; if none exist, show full crop roster summary
            val activeCrops = candidateCrops.filter { crop ->
                val hasNotes = !notesByCrop[crop.id].isNullOrEmpty()
                val plan = plansByCropId[crop.id]
                val hasPlotData = plan != null && (plan.sown || plan.sowingDateMillis > 0L || plan.areaAcres > 0.0 || plan.varietyNote.isNotBlank())
                if (scope == PdfExportScope.TASKS_ONLY) hasNotes else (hasNotes || hasPlotData || crop.isCustom)
            }.ifEmpty {
                if (scope == PdfExportScope.TASKS_ONLY) emptyList() else candidateCrops
            }

            val timestampSlug = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val scopeSlug = when (scope) {
                PdfExportScope.ALL_NOTES -> "Complete_Farm_Plan"
                PdfExportScope.TASKS_ONLY -> "Tasks_Schedule"
                PdfExportScope.KHARIF_ONLY -> "Kharif_Plan"
                PdfExportScope.RABI_ONLY -> "Rabi_Plan"
            }
            val fileName = "KrishiPlan_${scopeSlug}_$timestampSlug.pdf"

            val document = PdfDocument()
            val writer = PdfPageWriter(document, scope.label)

            writer.drawDocumentHeader(
                title = "KrishiPlan — ${scope.label}",
                farmerName = session.displayName,
                farmLabel = session.farmLabel,
                scopeLabel = scope.subtitle
            )

            val plannedCount = filteredNotes.count { it.userDecision == "PLANNED" }
            val doneCount = filteredNotes.count { it.userDecision == "DONE" }

            writer.drawOverviewSummary(
                totalCrops = activeCrops.size,
                totalNotes = filteredNotes.size,
                plannedTasks = plannedCount,
                doneTasks = doneCount
            )

            if (activeCrops.isEmpty()) {
                writer.drawEmptyNotice(
                    "No planned or done tasks found for this filter yet. Mark notes as Planned or Done in any crop notebook and export again."
                )
            } else {
                val kharifCrops = activeCrops.filter { it.season == Season.KHARIF }
                val rabiCrops = activeCrops.filter { it.season == Season.RABI }

                if (kharifCrops.isNotEmpty()) {
                    writer.drawSeasonBanner(Season.KHARIF, kharifCrops.size)
                    kharifCrops.forEach { crop ->
                        writer.drawCropSection(
                            crop = crop,
                            plan = plansByCropId[crop.id],
                            notes = notesByCrop[crop.id].orEmpty()
                        )
                    }
                }

                if (rabiCrops.isNotEmpty()) {
                    writer.drawSeasonBanner(Season.RABI, rabiCrops.size)
                    rabiCrops.forEach { crop ->
                        writer.drawCropSection(
                            crop = crop,
                            plan = plansByCropId[crop.id],
                            notes = notesByCrop[crop.id].orEmpty()
                        )
                    }
                }
            }

            writer.finishCurrentPage()

            val outFile = writePdfFile(context, document, fileName)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            GeneratedPdfResult(
                file = outFile,
                uri = uri,
                fileName = fileName,
                pageCount = writer.pageNumber,
                cropCount = activeCrops.size,
                noteCount = filteredNotes.size,
                title = "KrishiPlan ${scope.label} PDF"
            )
        }
    }

    fun sharePdfToExternal(context: Context, pdf: GeneratedPdfResult) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, pdf.uri)
            putExtra(Intent.EXTRA_SUBJECT, pdf.title)
            putExtra(
                Intent.EXTRA_TEXT,
                "${pdf.title} (${pdf.pageCount} pages, ${pdf.noteCount} saved notes) exported from KrishiPlan."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share or Export PDF")
        context.startActivity(chooser)
    }

    fun openPdfExternally(context: Context, pdf: GeneratedPdfResult): Boolean {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(pdf.uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(viewIntent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    suspend fun copyPdfToUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = context.contentResolver.openOutputStream(destinationUri)
                ?: error("Could not open destination file for saving.")
            out.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
            }
            Unit
        }
    }

    private fun writePdfFile(context: Context, document: PdfDocument, fileName: String): File {
        val exportDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
        // Clean up older temporary PDFs to avoid unbounded cache growth
        exportDir.listFiles()?.forEach { existing ->
            if (existing.name != fileName && existing.lastModified() < System.currentTimeMillis() - 3_600_000L) {
                existing.delete()
            }
        }
        val outFile = File(exportDir, fileName)
        try {
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
        } finally {
            document.close()
        }
        return outFile
    }

    private class PdfPageWriter(
        private val document: PdfDocument,
        private val runningHeaderTitle: String
    ) {
        var pageNumber = 0
            private set

        private var currentPage: PdfDocument.Page? = null
        private var canvas: android.graphics.Canvas? = null
        private var cursorY = TOP_START_Y

        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            color = COLOR_BORDER
        }

        private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 240, 229)
            textSize = 10f
        }
        private val sectionBannerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val cropTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val sectionLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PRIMARY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 10f
        }
        private val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.8f
        }
        private val badgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PRIMARY
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas
            cursorY = TOP_START_Y

            if (pageNumber > 1) {
                val c = page.canvas
                c.drawText("$runningHeaderTitle (Continued)", MARGIN_X, 26f, footerPaint)
                strokePaint.color = COLOR_BORDER
                c.drawLine(MARGIN_X, 32f, PAGE_WIDTH - MARGIN_X, 32f, strokePaint)
                cursorY = 44f
            }
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            val c = page.canvas
            strokePaint.color = COLOR_BORDER
            c.drawLine(MARGIN_X, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN_X, PAGE_HEIGHT - 34f, strokePaint)
            c.drawText(
                "KrishiPlan Personal Crop Notebook · Generated ${formatNow()}",
                MARGIN_X,
                PAGE_HEIGHT - 18f,
                footerPaint
            )
            val pageText = "Page $pageNumber"
            val textW = footerPaint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN_X - textW, PAGE_HEIGHT - 18f, footerPaint)
            document.finishPage(page)
            currentPage = null
            canvas = null
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (cursorY + heightNeeded > BOTTOM_LIMIT_Y) {
                startNewPage()
            }
        }

        private fun buildLayout(text: String, paint: TextPaint, width: Float): StaticLayout {
            return StaticLayout.Builder
                .obtain(text, 0, text.length, paint, width.toInt().coerceAtLeast(60))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(2f, 1.05f)
                .build()
        }

        fun drawDocumentHeader(
            title: String,
            farmerName: String,
            farmLabel: String,
            scopeLabel: String
        ) {
            val boxHeight = 76f
            ensureSpace(boxHeight + 10f)
            val c = canvas ?: return

            fillPaint.color = COLOR_PRIMARY
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + boxHeight)
            c.drawRoundRect(rect, 10f, 10f, fillPaint)

            val titleLayout = buildLayout(title, titlePaint, CONTENT_WIDTH - 28f)
            c.save()
            c.translate(MARGIN_X + 14f, cursorY + 12f)
            titleLayout.draw(c)
            c.restore()

            val subText = "Farmer: $farmerName  |  Farm: $farmLabel\n$scopeLabel  |  Exported: ${formatNow()}"
            val subLayout = buildLayout(subText, subtitlePaint, CONTENT_WIDTH - 28f)
            c.save()
            c.translate(MARGIN_X + 14f, cursorY + 16f + titleLayout.height)
            subLayout.draw(c)
            c.restore()

            cursorY += boxHeight + 14f
        }

        fun drawOverviewSummary(
            totalCrops: Int,
            totalNotes: Int,
            plannedTasks: Int,
            doneTasks: Int
        ) {
            val boxHeight = 52f
            ensureSpace(boxHeight + 12f)
            val c = canvas ?: return

            fillPaint.color = COLOR_PRIMARY_LIGHT
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c.drawRoundRect(rect, 8f, 8f, strokePaint)

            val colWidth = CONTENT_WIDTH / 4f
            val metrics = listOf(
                "Crops" to totalCrops.toString(),
                "Saved Notes" to totalNotes.toString(),
                "Planned Tasks" to plannedTasks.toString(),
                "Completed" to doneTasks.toString()
            )
            metrics.forEachIndexed { idx, (label, value) ->
                val x = MARGIN_X + idx * colWidth + 12f
                c.drawText(value, x, cursorY + 24f, cropTitlePaint)
                c.drawText(label, x, cursorY + 40f, metaPaint)
            }
            cursorY += boxHeight + 14f
        }

        fun drawSeasonBanner(season: Season, cropCount: Int) {
            val height = 28f
            ensureSpace(height + 12f)
            val c = canvas ?: return

            fillPaint.color = if (season == Season.KHARIF) COLOR_KHARIF else COLOR_RABI
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + height)
            c.drawRoundRect(rect, 6f, 6f, fillPaint)

            val label = "${season.label.uppercase(Locale.US)} SEASON (${season.periodLabel}) · $cropCount ${if (cropCount == 1) "Crop" else "Crops"}"
            c.drawText(label, MARGIN_X + 12f, cursorY + 18f, sectionBannerPaint)
            cursorY += height + 10f
        }

        fun drawEmptyNotice(message: String) {
            val layout = buildLayout(message, bodyPaint, CONTENT_WIDTH - 24f)
            val boxHeight = layout.height + 24f
            ensureSpace(boxHeight + 8f)
            val c = canvas ?: return

            fillPaint.color = COLOR_SURFACE
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + boxHeight)
            c.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c.drawRoundRect(rect, 8f, 8f, strokePaint)

            c.save()
            c.translate(MARGIN_X + 12f, cursorY + 12f)
            layout.draw(c)
            c.restore()
            cursorY += boxHeight + 12f
        }

        fun drawCropSection(
            crop: CropGuide,
            plan: CropPlanRecord?,
            notes: List<CropActionPoint>
        ) {
            val headerTitle = buildString {
                append(crop.name)
                if (crop.localName.isNotBlank()) append(" (${crop.localName})")
                append(" · ${crop.season.label}")
                if (crop.isCustom) append(" · Custom")
            }

            val plotDetails = buildList {
                val hasDate = (plan?.sowingDateMillis ?: 0L) > 0L
                if (plan?.sown == true) {
                    add(if (hasDate) "Sown on ${CropCatalog.formatDate(plan.sowingDateMillis)}" else "Sown")
                } else if (hasDate) {
                    add("Planned Sowing: ${CropCatalog.formatDate(plan!!.sowingDateMillis)}")
                } else {
                    add("Sowing Date: Not Set")
                }
                if ((plan?.areaAcres ?: 0.0) > 0.0) {
                    val acres = plan!!.areaAcres
                    add("Area: ${if (acres % 1.0 == 0.0) acres.toInt() else acres} acres")
                }
                if (!plan?.varietyNote.isNullOrBlank()) {
                    add("Variety / Plot: ${plan!!.varietyNote}")
                }
                add("Notes: ${notes.size}")
            }.joinToString("  |  ")

            val titleLayout = buildLayout(headerTitle, cropTitlePaint, CONTENT_WIDTH - 24f)
            val plotLayout = buildLayout(plotDetails, metaPaint, CONTENT_WIDTH - 24f)
            val headerBoxHeight = titleLayout.height + plotLayout.height + 20f

            // Ensure room for header + at least the start of the first note
            ensureSpace(headerBoxHeight + 48f)
            val c = canvas ?: return

            fillPaint.color = if (crop.season == Season.KHARIF) COLOR_PRIMARY_LIGHT else COLOR_RABI_LIGHT
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + headerBoxHeight)
            c.drawRoundRect(rect, 8f, 8f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c.drawRoundRect(rect, 8f, 8f, strokePaint)

            c.save()
            c.translate(MARGIN_X + 12f, cursorY + 8f)
            titleLayout.draw(c)
            c.restore()

            c.save()
            c.translate(MARGIN_X + 12f, cursorY + 12f + titleLayout.height)
            plotLayout.draw(c)
            c.restore()

            cursorY += headerBoxHeight + 8f

            if (notes.isEmpty()) {
                val emptyLayout = buildLayout(
                    "No saved mind notes in this crop yet.",
                    metaPaint,
                    CONTENT_WIDTH - 16f
                )
                ensureSpace(emptyLayout.height + 14f)
                val pageCanvas = canvas ?: return
                pageCanvas.save()
                pageCanvas.translate(MARGIN_X + 8f, cursorY + 2f)
                emptyLayout.draw(pageCanvas)
                pageCanvas.restore()
                cursorY += emptyLayout.height + 14f
                return
            }

            // Group notes in natural CropSection order
            val notesBySection = notes.groupBy { note ->
                CropSection.entries.firstOrNull { it.name == note.sectionName } ?: CropSection.FULL_CYCLE
            }
            CropSection.entries.forEach { section ->
                val secNotes = notesBySection[section].orEmpty()
                if (secNotes.isNotEmpty()) {
                    ensureSpace(34f)
                    val secCanvas = canvas ?: return@forEach
                    secCanvas.drawText(
                        "${section.label.uppercase(Locale.US)} (${secNotes.size})",
                        MARGIN_X + 6f,
                        cursorY + 11f,
                        sectionLabelPaint
                    )
                    cursorY += 16f

                    secNotes.forEachIndexed { idx, note ->
                        drawNoteCard(index = idx + 1, note = note)
                    }
                }
            }
            cursorY += 6f
        }

        private fun drawNoteCard(index: Int, note: CropActionPoint) {
            val statusLabel = when (note.userDecision) {
                "DONE" -> "DONE"
                "PLANNED" -> "PLANNED"
                else -> "NOTE"
            }
            val metaLine = "#$index  [$statusLabel]  ·  ${CropCatalog.formatDateTime(note.createdAtMillis)}"
            val noteLayout = buildLayout(note.pointText, bodyPaint, CONTENT_WIDTH - 28f)
            val cardHeight = 24f + noteLayout.height + 12f

            ensureSpace(cardHeight + 6f)
            val c = canvas ?: return

            fillPaint.color = COLOR_SURFACE
            val rect = RectF(MARGIN_X + 6f, cursorY, PAGE_WIDTH - MARGIN_X, cursorY + cardHeight)
            c.drawRoundRect(rect, 6f, 6f, fillPaint)
            strokePaint.color = COLOR_BORDER
            c.drawRoundRect(rect, 6f, 6f, strokePaint)

            badgePaint.color = when (note.userDecision) {
                "DONE" -> COLOR_DONE
                "PLANNED" -> COLOR_PLANNED
                else -> COLOR_PRIMARY
            }
            c.drawText(metaLine, MARGIN_X + 16f, cursorY + 15f, badgePaint)

            c.save()
            c.translate(MARGIN_X + 16f, cursorY + 23f)
            noteLayout.draw(c)
            c.restore()

            cursorY += cardHeight + 6f
        }

        private fun formatNow(): String =
            SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
    }
}
