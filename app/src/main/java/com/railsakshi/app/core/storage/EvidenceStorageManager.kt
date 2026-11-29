package com.railsakshi.app.core.storage

import android.content.Context
import android.net.Uri
import android.os.StatFs
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages app-private evidence files (original audio, captured photos, generated PDFs).
 * Original audio and image files are stored exclusively inside Context.filesDir so they
 * remain isolated from public gallery indexing and are never silently overwritten.
 */
@Singleton
class EvidenceStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val rootDir: File
        get() = File(context.filesDir, "railsakshi").apply { mkdirs() }

    private val audioDir: File
        get() = File(rootDir, "audio").apply { mkdirs() }

    private val imagesDir: File
        get() = File(rootDir, "images").apply { mkdirs() }

    private val reportsDir: File
        get() = File(rootDir, "reports").apply { mkdirs() }

    private val exportsDir: File
        get() = File(rootDir, "exports").apply { mkdirs() }

    fun hasSufficientStorage(minBytesRequired: Long = 10L * 1024L * 1024L): Boolean {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes >= minBytesRequired
        } catch (_: Exception) {
            false
        }
    }

    fun availableStorageMb(): Long {
        return try {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes / (1024L * 1024L)
        } catch (_: Exception) {
            0L
        }
    }

    fun createAudioFile(incidentId: String, prefix: String): File {
        if (!hasSufficientStorage(2L * 1024L * 1024L)) {
            throw IOException("Insufficient internal storage for audio recording.")
        }
        val incidentFolder = File(audioDir, sanitizeSegment(incidentId)).apply { mkdirs() }
        val fileName = "${sanitizeSegment(prefix)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.m4a"
        return File(incidentFolder, fileName)
    }

    fun createImageFile(incidentId: String, prefix: String): File {
        if (!hasSufficientStorage(2L * 1024L * 1024L)) {
            throw IOException("Insufficient internal storage for image capture.")
        }
        val incidentFolder = File(imagesDir, sanitizeSegment(incidentId)).apply { mkdirs() }
        val fileName = "${sanitizeSegment(prefix)}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
        return File(incidentFolder, fileName)
    }

    fun copyUriToAppPrivateImage(uri: Uri, incidentId: String, prefix: String): File {
        val target = createImageFile(incidentId, prefix)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                input.copyTo(output)
            }
        } ?: throw IOException("Unable to read selected image stream.")
        return target
    }

    fun createReportPdfFile(incidentId: String): File {
        if (!hasSufficientStorage(1L * 1024L * 1024L)) {
            throw IOException("Insufficient internal storage for PDF report.")
        }
        val fileName = "RailSakshi_Report_${sanitizeSegment(incidentId).take(12)}_${System.currentTimeMillis()}.pdf"
        return File(reportsDir, fileName)
    }

    fun createExportSummaryFile(incidentId: String): File {
        val fileName = "RailSakshi_Complaint_Bundle_${sanitizeSegment(incidentId).take(12)}.txt"
        return File(exportsDir, fileName)
    }

    fun deleteFileSafely(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        if (!file.exists()) return false
        return try {
            val canonicalRoot = rootDir.canonicalPath
            val canonicalFile = file.canonicalPath
            if (canonicalFile.startsWith(canonicalRoot)) {
                file.delete()
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun fileSize(path: String?): Long {
        if (path.isNullOrBlank()) return 0L
        val file = File(path)
        return if (file.exists()) file.length() else 0L
    }

    fun fileExists(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.length() > 0L
    }

    private fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9_-]"), "_")
}
