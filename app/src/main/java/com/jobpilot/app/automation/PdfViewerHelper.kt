package com.jobpilot.app.automation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileNotFoundException

/**
 * Opens tailored resume PDFs directly inside the device's system PDF viewer via FileProvider.
 */
object PdfViewerHelper {
    fun openPdfInViewer(context: Context, file: File): Result<Unit> {
        if (!file.exists() || !file.isFile) {
            return Result.failure(FileNotFoundException("Tailored PDF file not found: ${file.name}"))
        }
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(Unit)
        } catch (e: ActivityNotFoundException) {
            Result.failure(IllegalStateException("No PDF viewer app found on this device", e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not open PDF: ${e.message ?: "unknown error"}", e))
        }
    }
}
