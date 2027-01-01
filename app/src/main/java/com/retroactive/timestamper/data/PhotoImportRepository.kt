package com.retroactive.timestamper.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.retroactive.timestamper.domain.ExifMetadataParser
import com.retroactive.timestamper.domain.ImageFormat
import com.retroactive.timestamper.domain.PhotoMetadata
import java.io.File
import java.util.UUID

data class ImportedPhoto(
    val id: String,
    val sourceUri: Uri,
    val cacheFile: File,
    val displayName: String,
    val format: ImageFormat,
    val metadata: PhotoMetadata,
    val usedOriginalBytes: Boolean,
)

class PhotoImportRepository(
    private val context: Context,
    private val parser: ExifMetadataParser = ExifMetadataParser(),
) {
    fun importUri(uri: Uri): ImportedPhoto {
        val displayName = queryDisplayName(uri) ?: "photo_${System.currentTimeMillis()}.jpg"
        val mime = context.contentResolver.getType(uri)
        val format = ImageFormat.fromMimeOrName(mime, displayName)
        val id = UUID.randomUUID().toString()
        val cacheFile = File(cacheDir(), "$id.${format.extension}")
        val mediaUri = MediaUriResolver.resolveToMediaStoreUri(context, uri)
        val originalUri = MediaUriResolver.requireOriginalIfSupported(mediaUri)
        val usedOriginal = copyUri(originalUri, cacheFile) ||
            copyUri(mediaUri, cacheFile) ||
            copyUri(uri, cacheFile)
        if (!usedOriginal && !cacheFile.exists()) {
            error("Unable to read $displayName")
        }
        val metadata = parser.parse(cacheFile, format.mimeType).copy(mimeType = format.mimeType)
        return ImportedPhoto(
            id = id,
            sourceUri = mediaUri,
            cacheFile = cacheFile,
            displayName = displayName,
            format = format,
            metadata = metadata,
            usedOriginalBytes = originalUri != mediaUri || MediaUriResolver.isMediaStoreImageUri(mediaUri),
        )
    }

    fun importCapturedFile(
        file: File,
        displayName: String,
        metadata: PhotoMetadata,
    ): ImportedPhoto {
        val id = UUID.randomUUID().toString()
        val format = ImageFormat.JPEG
        val cacheFile = File(cacheDir(), "$id.jpg")
        moveIntoCache(file, cacheFile)
        val parsed = parser.parse(cacheFile, format.mimeType)
        return ImportedPhoto(
            id = id,
            sourceUri = Uri.fromFile(cacheFile),
            cacheFile = cacheFile,
            displayName = displayName,
            format = format,
            metadata = metadata.copy(
                mimeType = format.mimeType,
                orientation = parsed.orientation,
                dateTimeOriginal = metadata.dateTimeOriginal ?: parsed.dateTimeOriginal,
                offset = metadata.offset ?: parsed.offset,
                latitude = metadata.latitude ?: parsed.latitude,
                longitude = metadata.longitude ?: parsed.longitude,
                compassDegrees = metadata.compassDegrees ?: parsed.compassDegrees,
                compassRef = metadata.compassRef ?: parsed.compassRef,
            ),
            usedOriginalBytes = true,
        )
    }

    fun requireOriginalUri(uri: Uri): Uri {
        return MediaUriResolver.readableOriginalUri(context, uri)
    }

    fun deleteCached(photo: ImportedPhoto) {
        photo.cacheFile.delete()
    }

    fun clearImportCache() {
        cacheDir().listFiles()?.forEach { file ->
            if (file.isFile) file.delete()
        }
    }

    private fun moveIntoCache(source: File, dest: File) {
        if (source.absolutePath == dest.absolutePath) return
        if (source.renameTo(dest) && dest.exists() && dest.length() > 0L) return
        source.copyTo(dest, overwrite = true)
        if (dest.exists() && dest.length() > 0L) {
            source.delete()
        } else {
            error("Unable to keep the captured photo")
        }
    }

    private fun copyUri(uri: Uri, dest: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } != null && dest.exists() && dest.length() > 0
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun cacheDir(): File {
        return File(context.cacheDir, "imports").apply { mkdirs() }
    }
}
