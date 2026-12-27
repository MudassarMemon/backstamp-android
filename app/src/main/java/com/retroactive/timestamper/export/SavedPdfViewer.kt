package com.retroactive.timestamper.export

import android.content.Intent
import android.net.Uri

data class PdfOpenRequest(
    val id: String,
    val uri: String,
    val displayName: String,
)

object SavedPdfViewer {
    const val MIME_TYPE = "application/pdf"
    const val SAVE_FOLDER = "Documents/Retroactive Photo Timestamper"

    sealed class Outcome {
        data class Saved(val uri: String, val displayName: String) : Outcome()
        data object Cancelled : Outcome()
        data class Failed(val reason: String) : Outcome()
    }

    fun isContentUri(uri: String?): Boolean {
        return !uri.isNullOrBlank() && uri.startsWith("content://")
    }

    fun shouldOpen(outcome: Outcome): Boolean {
        return outcome is Outcome.Saved && isContentUri(outcome.uri)
    }

    fun viewIntent(uri: String): Intent? {
        if (!isContentUri(uri)) return null
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun intentFor(outcome: Outcome): Intent? {
        val saved = outcome as? Outcome.Saved ?: return null
        if (!shouldOpen(saved)) return null
        return viewIntent(saved.uri)
    }

    fun savedWhereMessage(displayName: String): String {
        val name = displayName.trim().ifBlank { "PDF" }
        return "PDF saved to $SAVE_FOLDER/$name."
    }
}

class PdfOpenOnce {
    private val openedIds = mutableSetOf<String>()

    fun take(exportId: String, outcome: SavedPdfViewer.Outcome): Intent? {
        val intent = SavedPdfViewer.intentFor(outcome) ?: return null
        if (!openedIds.add(exportId)) return null
        return intent
    }
}
