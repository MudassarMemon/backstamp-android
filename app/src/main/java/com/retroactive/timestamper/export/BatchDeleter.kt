package com.retroactive.timestamper.export

import com.retroactive.timestamper.data.BatchIndexRepository
import com.retroactive.timestamper.data.ExportBatchRecord

data class BatchDeleteResult(
    val removedFromStore: Boolean,
    val deletedFiles: Int,
    val alreadyGone: Int,
    val skippedForeign: Int,
)

data class PhotoDeleteResult(
    val removedFromStore: Boolean,
    val batchRemoved: Boolean,
    val remainingPhotos: Int,
    val nextIndex: Int,
    val deletedFiles: Int,
    val alreadyGone: Int,
    val skippedForeign: Int,
)

fun interface OwnedExportDeleter {
    fun deleteOwnedExport(uriString: String): ExportDeleteOutcome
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
        val uris = batch.photos.map { it.uri } + listOfNotNull(batch.pdfUri)
        uris.forEach { uri ->
            val outcome = try {
                files.deleteOwnedExport(uri)
            } catch (_: Exception) {
                ExportDeleteOutcome.ALREADY_GONE
            }
            when (outcome) {
                ExportDeleteOutcome.DELETED -> deleted += 1
                ExportDeleteOutcome.ALREADY_GONE -> gone += 1
                ExportDeleteOutcome.SKIPPED_NOT_OWNED -> skipped += 1
            }
        }
        val removed = index.delete(batch.id) != null
        return BatchDeleteResult(
            removedFromStore = removed,
            deletedFiles = deleted,
            alreadyGone = gone,
            skippedForeign = skipped,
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
        fun tally(uri: String) {
            val outcome = try {
                files.deleteOwnedExport(uri)
            } catch (_: Exception) {
                ExportDeleteOutcome.ALREADY_GONE
            }
            when (outcome) {
                ExportDeleteOutcome.DELETED -> deleted += 1
                ExportDeleteOutcome.ALREADY_GONE -> gone += 1
                ExportDeleteOutcome.SKIPPED_NOT_OWNED -> skipped += 1
            }
        }
        tally(photoUri)
        val remaining = batch.photos.filterIndexed { index, _ -> index != photoIndex }
        if (remaining.isEmpty()) {
            batch.pdfUri?.let(::tally)
            val removed = index.delete(batch.id) != null
            return PhotoDeleteResult(
                removedFromStore = removed,
                batchRemoved = removed,
                remainingPhotos = 0,
                nextIndex = 0,
                deletedFiles = deleted,
                alreadyGone = gone,
                skippedForeign = skipped,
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
        )
    }
}
