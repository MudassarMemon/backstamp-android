package com.backstamp.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class ExportPhotoRecord(
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val caption: String,
)

data class ExportBatchRecord(
    val id: String,
    val createdAtEpochMs: Long,
    val photos: List<ExportPhotoRecord>,
    val pdfUri: String? = null,
    val pdfName: String? = null,
) {
    val photoCount: Int get() = photos.size
    val formatSummary: String
        get() = photos.map { it.mimeType.substringAfter("/") }.distinct().joinToString(", ").uppercase()
}

class BatchIndexRepository(context: Context) {
    private val file = File(context.filesDir, "export_batches.json")

    @Synchronized
    fun load(): List<ExportBatchRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val root = JSONArray(file.readText())
            buildList {
                for (i in 0 until root.length()) {
                    runCatching { parseBatch(root.getJSONObject(i)) }.getOrNull()?.let(::add)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun save(batches: List<ExportBatchRecord>) {
        val root = JSONArray()
        batches.forEach { root.put(toJson(it)) }
        atomicWrite(file, root.toString())
    }

    private fun atomicWrite(target: File, text: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(text)
        try {
            Files.move(
                tmp.toPath(),
                target.toPath(),
                StandardCopyOption.REPLACE_EXISTING,
                StandardCopyOption.ATOMIC_MOVE,
            )
        } catch (_: AtomicMoveNotSupportedException) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (_: Exception) {
            if (!tmp.renameTo(target)) {
                target.writeText(text)
                tmp.delete()
            }
        }
    }

    @Synchronized
    fun upsert(batch: ExportBatchRecord) {
        val current = load().toMutableList()
        val index = current.indexOfFirst { it.id == batch.id }
        if (index >= 0) current[index] = batch else current.add(0, batch)
        save(current)
    }

    @Synchronized
    fun delete(batchId: String): ExportBatchRecord? {
        val current = load().toMutableList()
        val index = current.indexOfFirst { it.id == batchId }
        if (index < 0) return null
        val removed = current.removeAt(index)
        save(current)
        return removed
    }

    private fun toJson(batch: ExportBatchRecord): JSONObject {
        val photos = JSONArray()
        batch.photos.forEach { photo ->
            photos.put(
                JSONObject()
                    .put("uri", photo.uri)
                    .put("displayName", photo.displayName)
                    .put("mimeType", photo.mimeType)
                    .put("caption", photo.caption),
            )
        }
        return JSONObject()
            .put("id", batch.id)
            .put("createdAtEpochMs", batch.createdAtEpochMs)
            .put("photos", photos)
            .put("pdfUri", batch.pdfUri)
            .put("pdfName", batch.pdfName)
    }

    private fun parseBatch(obj: JSONObject): ExportBatchRecord {
        val photosJson = obj.getJSONArray("photos")
        val photos = buildList {
            for (i in 0 until photosJson.length()) {
                val photo = photosJson.getJSONObject(i)
                val uri = photo.optString("uri")
                if (uri.isBlank()) continue
                add(
                    ExportPhotoRecord(
                        uri = uri,
                        displayName = photo.optString("displayName").ifBlank { "photo" },
                        mimeType = photo.optString("mimeType").ifBlank { "image/jpeg" },
                        caption = photo.optString("caption"),
                    ),
                )
            }
        }
        return ExportBatchRecord(
            id = obj.getString("id"),
            createdAtEpochMs = obj.getLong("createdAtEpochMs"),
            photos = photos,
            pdfUri = obj.optString("pdfUri").ifBlank { null },
            pdfName = obj.optString("pdfName").ifBlank { null },
        )
    }
}
