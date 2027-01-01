package com.backstamp.app.export

enum class ExportDeleteOutcome {
    DELETED,
    ALREADY_GONE,
    SKIPPED_NOT_OWNED,
    SKIPPED_UNWRITABLE,
}

object OwnedExportGuard {
    private val ownedRoots = listOf(
        MediaStoreExporter.IMAGE_RELATIVE_PATH,
        MediaStoreExporter.PDF_RELATIVE_PATH,
        MediaStoreExporter.LEGACY_IMAGE_RELATIVE_PATH,
        MediaStoreExporter.LEGACY_PDF_RELATIVE_PATH,
    )

    fun isOwnedPath(relativePath: String?, dataPath: String?): Boolean {
        if (relativePath.isNullOrBlank() && dataPath.isNullOrBlank()) return false
        return isOwnedRelative(relativePath) || isOwnedData(dataPath)
    }

    fun isOwnedRelative(relativePath: String?): Boolean {
        val normalized = normalize(relativePath) ?: return false
        return ownedRoots.any { root -> matchesExportRoot(normalized, root) }
    }

    fun isOwnedData(dataPath: String?): Boolean {
        val normalized = normalize(dataPath) ?: return false
        return ownedRoots.any { root ->
            normalized.contains("/$root/") || normalized.endsWith("/$root")
        }
    }

    private fun matchesExportRoot(path: String, root: String): Boolean {
        return path.equals(root, ignoreCase = true) || path.startsWith("$root/", ignoreCase = true)
    }

    private fun normalize(path: String?): String? {
        val trimmed = path?.trim()?.trim('/') ?: return null
        return trimmed.ifBlank { null }
    }
}
