package com.railsakshi.app.core.report

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.railsakshi.app.core.storage.EvidenceStorageManager
import com.railsakshi.app.domain.model.Analysis
import com.railsakshi.app.domain.model.EvidenceType
import com.railsakshi.app.domain.model.IncidentBundle
import com.railsakshi.app.domain.model.PriceVerificationStatus
import com.railsakshi.app.domain.model.Report
import com.railsakshi.app.domain.model.TranscriptType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class IncidentReportGenerator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storageManager: EvidenceStorageManager
) {
    private val dateFormatter = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.ENGLISH)

    fun buildComplaintSummary(bundle: IncidentBundle): String {
        val j = bundle.journey
        val inc = bundle.incident
        val analysis = bundle.analysis
        val product = inc.productName ?: "Catering Item"
        val qty = inc.quantity
        val demanded = inc.amountDemanded?.let { "₹${formatMoney(it)}" } ?: "Not recorded"
        val paid = inc.amountPaid?.let { "₹${formatMoney(it)}" } ?: "Not paid"
        val mrp = inc.printedMrp?.let { "₹${formatMoney(it)}" } ?: "Not recorded"
        val purchaseText = if (inc.purchaseCompleted) "Purchased" else "Refused / Not purchased"

        return buildString {
            appendLine("INCIDENT ID: ${inc.id}")
            appendLine("JOURNEY: ${j.journeyType.name} ${j.identifier} | Train ${j.trainNumber.ifBlank { "Manual" }} ${j.trainName}")
            appendLine("ROUTE & DATE: ${j.source.ifBlank { "-" }} to ${j.destination.ifBlank { "-" }} on ${j.journeyDate.ifBlank { "-" }}")
            appendLine("JOURNEY VERIFICATION: ${if (j.isVerified) "Authorised source" else "Passenger-entered (unverified)"}")
            appendLine("ITEM: $product (Qty: $qty) | Brand: ${inc.brand ?: "-"} | Size: ${inc.packageSize ?: "-"}")
            appendLine("PRICING: Printed MRP: $mrp | Amount Demanded: $demanded | Amount Paid: $paid | Status: $purchaseText")
            if (analysis != null) {
                appendLine("PRICE VERIFICATION: ${analysis.verificationStatus.name} (${analysis.priceSource ?: "Price could not be independently verified."})")
                appendLine("EVIDENCE OBSERVATION: ${analysis.findingsSummary}")
                if (analysis.contradictions.isNotEmpty()) {
                    appendLine("CONTRADICTIONS NOTED: ${analysis.contradictions.joinToString("; ") { it.description }}")
                }
            }
            val vendorTranscript = bundle.transcripts.firstOrNull { it.transcriptType == TranscriptType.VENDOR_CONVERSATION }
            val passengerTranscript = bundle.transcripts.firstOrNull { it.transcriptType == TranscriptType.PASSENGER_STATEMENT }
            if (vendorTranscript != null && vendorTranscript.effectiveText.isNotBlank()) {
                appendLine("VENDOR RECORDING TRANSCRIPT: ${vendorTranscript.effectiveText}")
            }
            if (passengerTranscript != null && passengerTranscript.effectiveText.isNotBlank()) {
                appendLine("PASSENGER STATEMENT: ${passengerTranscript.effectiveText}")
            }
            appendLine("NOTE: Evidence documented by passenger using RailSakshi. Findings represent structured observations for official review.")
        }.trim()
    }

    fun buildHelpline139Script(bundle: IncidentBundle): String {
        val j = bundle.journey
        val inc = bundle.incident
        val product = inc.productName ?: "catering item"
        val demanded = inc.amountDemanded?.let { "₹${formatMoney(it)}" } ?: "excess amount"
        val refPrice = inc.printedMrp?.let { "printed MRP ₹${formatMoney(it)}" }
            ?: bundle.analysis?.applicableUnitPrice?.let { "standard tariff ₹${formatMoney(it)}" }
            ?: "applicable tariff"

        return buildString {
            appendLine("139 HELPLINE SPOKEN SCRIPT")
            appendLine("1. State your ticket details:")
            appendLine("\"I am reporting a possible catering overcharging incident on ${j.journeyType.name} number ${j.identifier}, Train ${j.trainNumber.ifBlank { "[state train number]" }} (${j.source.ifBlank { "origin" }} to ${j.destination.ifBlank { "destination" }}).\"")
            appendLine()
            appendLine("2. State the item and amount:")
            appendLine("\"A vendor demanded $demanded for ${inc.quantity} x $product, whereas the $refPrice applies. Purchase status: ${if (inc.purchaseCompleted) "paid ₹${formatMoney(inc.amountPaid ?: inc.amountDemanded ?: 0.0)}" else "refused to purchase"}.\"")
            appendLine()
            appendLine("3. Mention supporting evidence:")
            appendLine("\"I have preserved audio recordings of the interaction and my statement, plus product photographs under Incident ID ${inc.id.take(8)}.\"")
            appendLine()
            appendLine("4. Request complaint registration:")
            appendLine("\"Please register this catering overcharging grievance and share the complaint reference number.\"")
        }.trim()
    }

    fun generateDraftReport(bundle: IncidentBundle, existingReport: Report?): Report {
        return Report(
            id = existingReport?.id ?: UUID.randomUUID().toString(),
            incidentId = bundle.incident.id,
            localFilePath = existingReport?.localFilePath,
            remoteFilePath = existingReport?.remoteFilePath,
            complaintSummary = buildComplaintSummary(bundle),
            helplineScript = buildHelpline139Script(bundle),
            passengerApproved = existingReport?.passengerApproved ?: false,
            createdAt = existingReport?.createdAt ?: System.currentTimeMillis()
        )
    }

    fun exportPdfReport(bundle: IncidentBundle, report: Report): Result<File> {
        return runCatching {
            val file = storageManager.createReportPdfFile(bundle.incident.id)
            val renderedWithAndroidPdf = runCatching {
                writeWithAndroidPdfDocument(file, bundle, report)
            }
            if (renderedWithAndroidPdf.isFailure || !file.exists() || file.length() < 64L) {
                writeFallbackPlainPdf(file, bundle, report)
            }
            file
        }
    }

    private fun writeWithAndroidPdfDocument(file: File, bundle: IncidentBundle, report: Report) {
        val document = PdfDocument()
        try {

            val pageWidth = 595 // A4 ~72dpi
            val pageHeight = 842
            val margin = 40f
            val maxWidth = pageWidth - (margin * 2)

            val titlePaint = Paint().apply {
                color = Color.rgb(26, 54, 93)
                textSize = 18f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                color = Color.rgb(26, 54, 93)
                textSize = 13f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.rgb(15, 23, 42)
                textSize = 10.5f
                isAntiAlias = true
            }
            val mutedPaint = Paint().apply {
                color = Color.rgb(71, 85, 105)
                textSize = 9.5f
                isAntiAlias = true
            }
            val linePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                strokeWidth = 1f
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = document.startPage(pageInfo)
            var canvas: Canvas = page.canvas
            var y = 48f

            fun ensureSpace(needed: Float) {
                if (y + needed > pageHeight - 50f) {
                    document.finishPage(page)
                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = 48f
                }
            }

            fun drawWrappedText(text: String, paint: Paint, lineHeight: Float = 15f) {
                val words = text.split(Regex("\\s+"))
                val lineBuilder = StringBuilder()
                for (word in words) {
                    val candidate = if (lineBuilder.isEmpty()) word else "$lineBuilder $word"
                    if (paint.measureText(candidate) > maxWidth) {
                        ensureSpace(lineHeight)
                        canvas.drawText(lineBuilder.toString(), margin, y, paint)
                        y += lineHeight
                        lineBuilder.clear().append(word)
                    } else {
                        if (lineBuilder.isNotEmpty()) lineBuilder.append(' ')
                        lineBuilder.append(word)
                    }
                }
                if (lineBuilder.isNotEmpty()) {
                    ensureSpace(lineHeight)
                    canvas.drawText(lineBuilder.toString(), margin, y, paint)
                    y += lineHeight
                }
            }

            fun drawSectionHeader(title: String) {
                ensureSpace(28f)
                y += 8f
                canvas.drawText(title, margin, y, headingPaint)
                y += 6f
                canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
                y += 14f
            }

            // Header
            canvas.drawText("RAILSAKSHI PASSENGER EVIDENCE REPORT", margin, y, titlePaint)
            y += 16f
            canvas.drawText(
                "Generated: ${dateFormatter.format(Date(bundle.incident.createdAt))} | Incident ID: ${bundle.incident.id}",
                margin,
                y,
                mutedPaint
            )
            y += 14f
            canvas.drawText(
                "Passenger Approval: ${if (report.passengerApproved) "APPROVED BY PASSENGER" else "PENDING APPROVAL"}",
                margin,
                y,
                mutedPaint
            )
            y += 12f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 14f

            // Journey Section
            drawSectionHeader("1. JOURNEY DETAILS")
            val j = bundle.journey
            drawWrappedText("Ticket Type: ${j.journeyType.name} | Identifier: ${j.identifier}", bodyPaint)
            drawWrappedText("Train: ${j.trainNumber.ifBlank { "Not specified" }} ${j.trainName}", bodyPaint)
            drawWrappedText("Route: ${j.source.ifBlank { "-" }} -> ${j.destination.ifBlank { "-" }} | Date: ${j.journeyDate.ifBlank { "-" }}", bodyPaint)
            drawWrappedText("Verification Status: ${if (j.isVerified) "Authorised API Verified" else "Passenger-Provided (Unverified)"}", bodyPaint)

            // Incident & Pricing Section
            drawSectionHeader("2. TRANSACTION & PRICING SUMMARY")
            val inc = bundle.incident
            drawWrappedText("Product: ${inc.productName ?: "Not specified"} | Brand: ${inc.brand ?: "-"} | Size: ${inc.packageSize ?: "-"}", bodyPaint)
            drawWrappedText("Quantity: ${inc.quantity} | Purchase Status: ${if (inc.purchaseCompleted) "Purchased" else "Refused / Not Purchased"}", bodyPaint)
            drawWrappedText("Printed MRP: ${inc.printedMrp?.let { "₹${formatMoney(it)}" } ?: "Not recorded"}", bodyPaint)
            drawWrappedText("Amount Demanded: ${inc.amountDemanded?.let { "₹${formatMoney(it)}" } ?: "Not recorded"}", bodyPaint)
            drawWrappedText("Amount Paid: ${inc.amountPaid?.let { "₹${formatMoney(it)}" } ?: "Not recorded"}", bodyPaint)

            // Evidence References Section
            drawSectionHeader("3. PRESERVED ORIGINAL EVIDENCE")
            if (bundle.evidences.isEmpty()) {
                drawWrappedText("No media files attached.", bodyPaint)
            } else {
                bundle.evidences.forEachIndexed { idx, ev ->
                    val label = when (ev.evidenceType) {
                        EvidenceType.VENDOR_AUDIO -> "Vendor Conversation Audio"
                        EvidenceType.PASSENGER_AUDIO -> "Independent Passenger Statement Audio"
                        EvidenceType.PRODUCT_IMAGE -> "Product Photograph"
                        EvidenceType.RECEIPT_IMAGE -> "Receipt Photograph"
                        EvidenceType.TICKET_IMAGE -> "Ticket Photograph"
                    }
                    drawWrappedText(
                        "${idx + 1}. $label | File: ${File(ev.localFilePath).name} (${ev.fileSize} bytes) | Recorded: ${dateFormatter.format(Date(ev.createdAt))}",
                        bodyPaint
                    )
                    if (!ev.ocrRawText.isNullOrBlank()) {
                        drawWrappedText("   OCR Extracted Text (Requires Review): ${ev.ocrRawText.replace('\n', ' ').take(240)}", mutedPaint)
                    }
                }
            }

            // Transcripts Section
            drawSectionHeader("4. TRANSCRIPTS (ORIGINAL & CORRECTED)")
            if (bundle.transcripts.isEmpty()) {
                drawWrappedText("No transcripts recorded.", bodyPaint)
            } else {
                bundle.transcripts.forEach { tr ->
                    val label = if (tr.transcriptType == TranscriptType.VENDOR_CONVERSATION) {
                        "Vendor Recording Transcript (${tr.language})"
                    } else {
                        "Passenger Statement Transcript (${tr.language})"
                    }
                    drawWrappedText(label, headingPaint)
                    drawWrappedText("Original Transcript: ${tr.originalText.ifBlank { "[Empty / Not Transcribed]" }}", bodyPaint)
                    if (!tr.correctedText.isNullOrBlank()) {
                        drawWrappedText("Passenger-Corrected Text: ${tr.correctedText}", bodyPaint)
                    }
                    if (!tr.uncertaintyNote.isNullOrBlank()) {
                        drawWrappedText("Recognition Note: ${tr.uncertaintyNote}", mutedPaint)
                    }
                    y += 6f
                }
            }

            // Analysis Section
            drawSectionHeader("5. EVIDENCE ANALYSIS & PRICE VERIFICATION")
            val analysis: Analysis? = bundle.analysis
            if (analysis == null) {
                drawWrappedText("Evidence analysis has not been run yet.", bodyPaint)
            } else {
                val verificationLabel = when (analysis.verificationStatus) {
                    PriceVerificationStatus.VERIFIED_MRP -> "Verified Printed MRP"
                    PriceVerificationStatus.VERIFIED_RAILWAY_TARIFF -> "Matched Static Railway Tariff"
                    PriceVerificationStatus.UNVERIFIED -> "Price could not be independently verified."
                }
                drawWrappedText("Outcome Classification: ${analysis.outcome.name}", bodyPaint)
                drawWrappedText("Price Verification: $verificationLabel", bodyPaint)
                if (analysis.priceSource != null) {
                    drawWrappedText("Source: ${analysis.priceSource} | Effective: ${analysis.priceEffectiveDate ?: "-"}", mutedPaint)
                }
                drawWrappedText("Findings (${if (analysis.isAiEnriched) "AI-Assisted Observation" else "Deterministic Observation"}): ${analysis.findingsSummary}", bodyPaint)

                if (analysis.contradictions.isNotEmpty()) {
                    y += 4f
                    drawWrappedText("Detected Contradictions:", headingPaint)
                    analysis.contradictions.forEach { c ->
                        drawWrappedText("- ${c.description} [${c.sourceA}: ${c.valueA} vs ${c.sourceB}: ${c.valueB}]", bodyPaint)
                    }
                }
                if (analysis.missingInformation.isNotEmpty()) {
                    y += 4f
                    drawWrappedText("Missing Information:", headingPaint)
                    analysis.missingInformation.forEach { m ->
                        drawWrappedText("- $m", bodyPaint)
                    }
                }
            }

            // Disclaimer footer
            drawSectionHeader("6. PLATFORM NOTICE")
            drawWrappedText(
                "RailSakshi is an evidence-assistance platform for railway passengers. It is not affiliated with Indian Railways or IRCTC, and does not adjudicate guilt. All findings distinguish recorded evidence, passenger statements, OCR output, and reference tariffs for review by official grievance authorities.",
                mutedPaint
            )

            document.finishPage(page)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
        } finally {
            runCatching { document.close() }
        }
    }

    private fun writeFallbackPlainPdf(file: File, bundle: IncidentBundle, report: Report) {
        val lines = buildList {
            add("RAILSAKSHI PASSENGER EVIDENCE REPORT")
            add("Incident ID: ${bundle.incident.id}")
            add("Approval: ${if (report.passengerApproved) "APPROVED" else "PENDING"}")
            addAll(report.complaintSummary.lines())
        }.take(45)

        val streamContent = buildString {
            appendLine("BT")
            appendLine("/F1 10 Tf")
            appendLine("40 790 Td")
            appendLine("14 TL")
            for (line in lines) {
                val safe = line
                    .replace("\\", "\\\\")
                    .replace("(", "\\(")
                    .replace(")", "\\)")
                    .replace(Regex("[^\\x20-\\x7E]"), " ")
                appendLine("($safe) Tj T*")
            }
            appendLine("ET")
        }

        val objects = listOf(
            "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
            "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
            "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R >> >> >>\nendobj\n",
            "4 0 obj\n<< /Length ${streamContent.length} >>\nstream\n$streamContent\nendstream\nendobj\n",
            "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n"
        )

        val pdf = StringBuilder("%PDF-1.4\n")
        val offsets = mutableListOf(0)
        for (obj in objects) {
            offsets += pdf.length
            pdf.append(obj)
        }
        val xrefStart = pdf.length
        pdf.append("xref\n0 ${objects.size + 1}\n0000000000 65535 f \n")
        for (i in 1..objects.size) {
            pdf.append(String.format(Locale.ENGLISH, "%010d 00000 n \n", offsets[i]))
        }
        pdf.append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")
        file.writeText(pdf.toString(), Charsets.US_ASCII)
    }

    fun getShareUri(file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    private fun formatMoney(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.ENGLISH, "%.2f", value)
}
