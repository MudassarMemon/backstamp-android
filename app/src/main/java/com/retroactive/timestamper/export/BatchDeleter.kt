package com.retroactive.timestamper.export

import com.retroactive.timestamper.data.BatchIndexRepository
import com.retroactive.timestamper.data.ExportBatchRecord

data class BatchDeleteResult(
    val removedFromStore: Boolean,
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
}
