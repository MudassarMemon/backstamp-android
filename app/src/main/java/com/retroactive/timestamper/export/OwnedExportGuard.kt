package com.retroactive.timestamper.export

enum class ExportDeleteOutcome {
    DELETED,
    ALREADY_GONE,
    SKIPPED_NOT_OWNED,
}

object OwnedExportGuard {
    fun isOwnedPath(relativePath: String?, dataPath: String?): Boolean {
        val haystack = listOfNotNull(relativePath, dataPath).joinToString("/")
        return haystack.contains(MediaStoreExporter.FOLDER_NAME)
    }
}
