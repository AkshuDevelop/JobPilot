package com.jobpilot.app.automation

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.FileProvider
import com.jobpilot.app.automation.EmailRecipientValidator
import java.io.File

/**
 * Zero-OAuth fallback that opens a pre-filled draft (with optional PDF attachment via FileProvider)
 * directly in Gmail (if installed) or the system email chooser.
 *
 * Never opens a mailto/intent to a blocked job-board or generic role mailbox.
 */
object EmailIntentHelper {
    private const val GMAIL_PACKAGE = "com.google.android.gm"

    fun openInEmailApp(
        context: Context,
        to: String,
        subject: String,
        body: String,
        pdfFile: File? = null
    ): Result<Unit> {
        val cleanTo = to.trim()
        val recipients = cleanTo.split(',', ';')
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toTypedArray()
        val blockedRecipient = recipients.firstOrNull { EmailRecipientValidator.isBlocked(it) }
        if (blockedRecipient != null) {
            return Result.failure(
                IllegalArgumentException("Blocked recipient: '$blockedRecipient' is a job-board or generic role mailbox and cannot receive outreach.")
            )
        }
        return runCatching {
            val intent = if (pdfFile != null && pdfFile.exists() && pdfFile.isFile) {
                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    pdfFile
                )
                Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    if (recipients.isNotEmpty()) putExtra(Intent.EXTRA_EMAIL, recipients)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    clipData = android.content.ClipData.newRawUri(pdfFile.name, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            } else {
                Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    if (recipients.isNotEmpty()) putExtra(Intent.EXTRA_EMAIL, recipients)
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
            }

            if (isPackageInstalled(context, GMAIL_PACKAGE)) {
                intent.setPackage(GMAIL_PACKAGE)
            }

            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            } else {
                // Fall back to unconstrained chooser if Gmail isn't available or couldn't handle mime type
                intent.setPackage(null)
                val chooser = Intent.createChooser(intent, "Send email with").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    if (pdfFile != null) addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
            }
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return runCatching {
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            true
        }.getOrDefault(false)
    }
}
