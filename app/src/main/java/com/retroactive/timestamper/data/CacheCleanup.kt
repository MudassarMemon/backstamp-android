package com.retroactive.timestamper.data

import java.io.File

object CacheCleanup {
    fun deleteOrphanedCaptures(cacheDir: File): Int {
        val files = cacheDir.listFiles() ?: return 0
        var deleted = 0
        files.forEach { file ->
            if (file.isFile && file.name.startsWith("capture_") && file.name.endsWith(".jpg", ignoreCase = true)) {
                if (file.delete()) deleted += 1
            }
        }
        return deleted
    }
}
