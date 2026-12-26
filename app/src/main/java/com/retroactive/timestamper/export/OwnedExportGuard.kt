package com.retroactive.timestamper.export

enum class ExportDeleteOutcome {
    DELETED,
    ALREADY_GONE,
    SKIPPED_NOT_OWNED,
}

object OwnedExportGuard {
    fun isOwnedPath(relativePath: String?, dataPath: String?): Boolean {
        if (relativePath.isNullOrBlank() && dataPath.isNullOrBlank()) return false
        return isOwnedRelative(relativePath) || isOwnedData(dataPath)
    }

    fun isOwnedRelative(relativePath: String?): Boolean {
        val normalized = normalize(relativePath) ?: return false
        return matchesExportRoot(normalized, MediaStoreExporter.IMAGE_RELATIVE_PATH) ||
            matchesExportRoot(normalized, MediaStoreExporter.PDF_RELATIVE_PATH)
    }

    fun isOwnedData(dataPath: String?): Boolean {
        val normalized = normalize(dataPath) ?: return false
        return normalized.contains("/${MediaStoreExporter.IMAGE_RELATIVE_PATH}/") ||
            normalized.endsWith("/${MediaStoreExporter.IMAGE_RELATIVE_PATH}") ||
            normalized.contains("/${MediaStoreExporter.PDF_RELATIVE_PATH}/") ||
            normalized.endsWith("/${MediaStoreExporter.PDF_RELATIVE_PATH}")
    }

    private fun matchesExportRoot(path: String, root: String): Boolean {
        return path.equals(root, ignoreCase = true) || path.startsWith("$root/", ignoreCase = true)
    }

    private fun normalize(path: String?): String? {
        val trimmed = path?.trim()?.trim('/') ?: return null
        return trimmed.ifBlank { null }
    }
}
