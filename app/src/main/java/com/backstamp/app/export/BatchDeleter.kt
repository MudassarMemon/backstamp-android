package com.backstamp.app.export

import com.backstamp.app.data.BatchIndexRepository
import com.backstamp.app.data.ExportBatchRecord
import com.backstamp.app.data.ExportPhotoRecord

data class BatchDeleteResult(
    val removedFromStore: Boolean,
    val deletedFiles: Int,
    val alreadyGone: Int,
    val skippedForeign: Int,
    val skippedUnwritable: Int = 0,
)

data class PhotoDeleteResult(
    val removedFromStore: Boolean,
    val batchRemoved: Boolean,
    val remainingPhotos: Int,
    val nextIndex: Int,
    val deletedFiles: Int,
    val alreadyGone: Int,
    val skippedForeign: Int,
    val skippedUnwritable: Int = 0,
)

fun interface OwnedExportDeleter {
    fun deleteOwnedExport(uriString: String): ExportDeleteOutcome
}

object ExportDeleteCopy {
    const val UNWRITABLE_BATCH =
        "Some stamped copies could not be deleted because this app cannot modify files saved by the previous install. Original photos were not changed."
    const val UNWRITABLE_PHOTO =
        "This stamped photo could not be deleted because this app cannot modify files saved by the previous install."
}

class BatchDeleter(
    private val index: BatchIndexRepository,
    private val files: OwnedExportDeleter,
) {
    fun delete(batchId: String): BatchDeleteResult {
        val batch = index.load().firstOrNull { it.id == batchId }
            ?: return BatchDeleteResult(false, 0, 0, 0)
        return delete(batch)
    }

    fun delete(batch: ExportBatchRecord): BatchDeleteResult {
        var deleted = 0
        var gone = 0
        var skipped = 0
        var unwritable = 0
        val keptPhotos = mutableListOf<ExportPhotoRecord>()
        batch.photos.forEach { photo ->
            when (safeDelete(photo.uri)) {
                ExportDeleteOutcome.DELETED -> deleted += 1
                ExportDeleteOutcome.ALREADY_GONE -> gone += 1
                ExportDeleteOutcome.SKIPPED_NOT_OWNED -> skipped += 1
                ExportDeleteOutcome.SKIPPED_UNWRITABLE -> {
                    unwritable += 1
                    keptPhotos += photo
                }
            }
        }
        var keptPdfUri = batch.pdfUri
        var keptPdfName = batch.pdfName
        batch.pdfUri?.let { pdfUri ->
            when (safeDelete(pdfUri)) {
                ExportDeleteOutcome.DELETED -> {
                    deleted += 1
                    keptPdfUri = null
                    keptPdfName = null
                }
                ExportDeleteOutcome.ALREADY_GONE -> {
                    gone += 1
                    keptPdfUri = null
                    keptPdfName = null
                }
                ExportDeleteOutcome.SKIPPED_NOT_OWNED -> {
                    skipped += 1
                    keptPdfUri = null
                    keptPdfName = null
                }
                ExportDeleteOutcome.SKIPPED_UNWRITABLE -> unwritable += 1
            }
        }
        val keepBatch = keptPhotos.isNotEmpty() || keptPdfUri != null
        val removedFromStore = if (keepBatch) {
            index.upsert(batch.copy(photos = keptPhotos, pdfUri = keptPdfUri, pdfName = keptPdfName))
            false
        } else {
            index.delete(batch.id) != null
        }
        return BatchDeleteResult(
            removedFromStore = removedFromStore,
            deletedFiles = deleted,
            alreadyGone = gone,
            skippedForeign = skipped,
            skippedUnwritable = unwritable,
        )
    }

    fun deletePhoto(batchId: String, photoUri: String): PhotoDeleteResult {
        val batch = index.load().firstOrNull { it.id == batchId }
            ?: return PhotoDeleteResult(false, false, 0, 0, 0, 0, 0)
        val photoIndex = batch.photos.indexOfFirst { it.uri == photoUri }
        if (photoIndex < 0) {
            return PhotoDeleteResult(false, false, batch.photoCount, 0, 0, 0, 0)
        }
        var deleted = 0
        var gone = 0
        var skipped = 0
        var unwritable = 0
        fun tally(uri: String): ExportDeleteOutcome {
            val outcome = safeDelete(uri)
            when (outcome) {
                ExportDeleteOutcome.DELETED -> deleted += 1
                ExportDeleteOutcome.ALREADY_GONE -> gone += 1
                ExportDeleteOutcome.SKIPPED_NOT_OWNED -> skipped += 1
                ExportDeleteOutcome.SKIPPED_UNWRITABLE -> unwritable += 1
            }
            return outcome
        }
        val photoOutcome = tally(photoUri)
        if (photoOutcome == ExportDeleteOutcome.SKIPPED_UNWRITABLE) {
            return PhotoDeleteResult(
                removedFromStore = false,
                batchRemoved = false,
                remainingPhotos = batch.photoCount,
                nextIndex = photoIndex,
                deletedFiles = deleted,
                alreadyGone = gone,
                skippedForeign = skipped,
                skippedUnwritable = unwritable,
            )
        }
        val remaining = batch.photos.filterIndexed { index, _ -> index != photoIndex }
        if (remaining.isEmpty()) {
            var keptPdfUri = batch.pdfUri
            var keptPdfName = batch.pdfName
            batch.pdfUri?.let { pdfUri ->
                when (tally(pdfUri)) {
                    ExportDeleteOutcome.SKIPPED_UNWRITABLE -> Unit
                    else -> {
                        keptPdfUri = null
                        keptPdfName = null
                    }
                }
            }
            if (keptPdfUri != null) {
                index.upsert(batch.copy(photos = emptyList(), pdfUri = keptPdfUri, pdfName = keptPdfName))
                return PhotoDeleteResult(
                    removedFromStore = false,
                    batchRemoved = false,
                    remainingPhotos = 0,
                    nextIndex = 0,
                    deletedFiles = deleted,
                    alreadyGone = gone,
                    skippedForeign = skipped,
                    skippedUnwritable = unwritable,
                )
            }
            val removed = index.delete(batch.id) != null
            return PhotoDeleteResult(
                removedFromStore = removed,
                batchRemoved = removed,
                remainingPhotos = 0,
                nextIndex = 0,
                deletedFiles = deleted,
                alreadyGone = gone,
                skippedForeign = skipped,
                skippedUnwritable = unwritable,
            )
        }
        index.upsert(batch.copy(photos = remaining))
        return PhotoDeleteResult(
            removedFromStore = true,
            batchRemoved = false,
            remainingPhotos = remaining.size,
            nextIndex = photoIndex.coerceAtMost(remaining.lastIndex),
            deletedFiles = deleted,
            alreadyGone = gone,
            skippedForeign = skipped,
            skippedUnwritable = unwritable,
        )
    }

    private fun safeDelete(uri: String): ExportDeleteOutcome {
        return try {
            files.deleteOwnedExport(uri)
        } catch (_: SecurityException) {
            ExportDeleteOutcome.SKIPPED_UNWRITABLE
        } catch (_: Exception) {
            ExportDeleteOutcome.ALREADY_GONE
        }
    }
}
