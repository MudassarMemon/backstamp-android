package com.backstamp.app.export

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.backstamp.app.domain.ImageFormat
import java.io.File
import java.io.FileInputStream

data class SavedMedia(
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
)

class MediaStoreExporter(private val context: Context) {
    fun saveImage(file: File, displayName: String, format: ImageFormat): SavedMedia {
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.Images.Media.RELATIVE_PATH, IMAGE_RELATIVE_PATH)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    FOLDER_NAME,
                )
                dir.mkdirs()
                put(MediaStore.Images.Media.DATA, File(dir, displayName).absolutePath)
            }
        }
        val uri = resolver.insert(collection, values)
            ?: error("Unable to create gallery item for $displayName")
        resolver.openOutputStream(uri)?.use { output ->
            FileInputStream(file).use { input -> input.copyTo(output) }
        } ?: error("Unable to write gallery item for $displayName")
        if (Build.VERSION.SDK_INT >= 29) {
            val done = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        return SavedMedia(uri, displayName, format.mimeType)
    }

    fun savePdf(file: File, displayName: String): SavedMedia {
        val resolver = context.contentResolver
        val collection = if (Build.VERSION.SDK_INT >= 29) {
            MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            if (Build.VERSION.SDK_INT >= 29) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, PDF_RELATIVE_PATH)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    FOLDER_NAME,
                )
                dir.mkdirs()
                put(MediaStore.MediaColumns.DATA, File(dir, displayName).absolutePath)
            }
        }
        val uri = resolver.insert(collection, values)
            ?: error("Unable to create PDF document for $displayName")
        resolver.openOutputStream(uri)?.use { output ->
            FileInputStream(file).use { input -> input.copyTo(output) }
        } ?: error("Unable to write PDF document for $displayName")
        if (Build.VERSION.SDK_INT >= 29) {
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        }
        return SavedMedia(uri, displayName, "application/pdf")
    }

    fun deleteOwnedExport(uriString: String): ExportDeleteOutcome {
        if (uriString.isBlank()) return ExportDeleteOutcome.ALREADY_GONE
        val uri = try {
            Uri.parse(uriString)
        } catch (_: Exception) {
            return ExportDeleteOutcome.ALREADY_GONE
        }
        if (uri.scheme != "content") return ExportDeleteOutcome.ALREADY_GONE
        return try {
            when (queryOwnership(uri)) {
                Ownership.FOREIGN -> ExportDeleteOutcome.SKIPPED_NOT_OWNED
                Ownership.MISSING -> ExportDeleteOutcome.ALREADY_GONE
                Ownership.OWNED -> deleteUri(uri)
                Ownership.UNKNOWN -> ExportDeleteOutcome.SKIPPED_NOT_OWNED
                Ownership.UNREADABLE -> ExportDeleteOutcome.SKIPPED_UNWRITABLE
            }
        } catch (_: SecurityException) {
            ExportDeleteOutcome.SKIPPED_UNWRITABLE
        } catch (_: Exception) {
            ExportDeleteOutcome.ALREADY_GONE
        }
    }

    private fun deleteUri(uri: Uri): ExportDeleteOutcome {
        return try {
            val deleted = context.contentResolver.delete(uri, null, null)
            if (deleted > 0) ExportDeleteOutcome.DELETED else ExportDeleteOutcome.ALREADY_GONE
        } catch (_: SecurityException) {
            ExportDeleteOutcome.SKIPPED_UNWRITABLE
        } catch (_: Exception) {
            ExportDeleteOutcome.ALREADY_GONE
        }
    }

    private fun queryOwnership(uri: Uri): Ownership {
        val projection = mutableListOf(MediaStore.MediaColumns.DISPLAY_NAME)
        if (Build.VERSION.SDK_INT >= 29) {
            projection += MediaStore.MediaColumns.RELATIVE_PATH
        }
        projection += MediaStore.MediaColumns.DATA
        val columns = projection.toTypedArray()
        val direct = readOwnership(uri, columns, null, null)
        if (direct != Ownership.UNKNOWN) return direct
        val id = uri.lastPathSegment ?: return Ownership.UNKNOWN
        for (collection in candidateCollections()) {
            val found = readOwnership(
                collection,
                columns,
                "${MediaStore.MediaColumns._ID}=?",
                arrayOf(id),
            )
            if (found != Ownership.UNKNOWN && found != Ownership.MISSING) return found
            if (found == Ownership.MISSING) {
                // Keep looking in other collections before deciding the row is gone.
            }
        }
        return Ownership.UNKNOWN
    }

    private fun candidateCollections(): List<Uri> {
        return if (Build.VERSION.SDK_INT >= 29) {
            listOf(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Files.getContentUri("external"),
            )
        } else {
            listOf(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Files.getContentUri("external"),
            )
        }
    }

    private fun readOwnership(
        uri: Uri,
        projection: Array<String>,
        selection: String?,
        args: Array<String>?,
    ): Ownership {
        return try {
            context.contentResolver.query(uri, projection, selection, args, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return Ownership.MISSING
                val relative = if (Build.VERSION.SDK_INT >= 29) {
                    cursor.columnIndexOrNull(MediaStore.MediaColumns.RELATIVE_PATH)?.let { cursor.getString(it) }
                } else {
                    null
                }
                val data = cursor.columnIndexOrNull(MediaStore.MediaColumns.DATA)?.let { cursor.getString(it) }
                when {
                    relative.isNullOrBlank() && data.isNullOrBlank() -> Ownership.UNKNOWN
                    OwnedExportGuard.isOwnedPath(relative, data) -> Ownership.OWNED
                    else -> Ownership.FOREIGN
                }
            } ?: Ownership.UNKNOWN
        } catch (_: SecurityException) {
            Ownership.UNREADABLE
        } catch (_: Exception) {
            Ownership.UNKNOWN
        }
    }

    private fun android.database.Cursor.columnIndexOrNull(name: String): Int? {
        val index = getColumnIndex(name)
        return if (index >= 0) index else null
    }

    private enum class Ownership { OWNED, FOREIGN, MISSING, UNKNOWN, UNREADABLE }

    companion object {
        const val FOLDER_NAME = "Backstamp"
        const val IMAGE_RELATIVE_PATH = "Pictures/Backstamp"
        const val PDF_RELATIVE_PATH = "Documents/Backstamp"
        const val LEGACY_FOLDER_NAME = "Retroactive Photo Timestamper"
        const val LEGACY_IMAGE_RELATIVE_PATH = "Pictures/Retroactive Photo Timestamper"
        const val LEGACY_PDF_RELATIVE_PATH = "Documents/Retroactive Photo Timestamper"
        const val APP_BRAND = "Backstamp"
    }
}
