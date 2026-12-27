package com.retroactive.timestamper.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.retroactive.timestamper.capture.CaptureFix
import com.retroactive.timestamper.capture.CapturedPhotoWriter
import com.retroactive.timestamper.data.BatchIndexRepository
import com.retroactive.timestamper.data.ExportBatchRecord
import com.retroactive.timestamper.data.ExportPhotoRecord
import com.retroactive.timestamper.data.GalleryAccess
import com.retroactive.timestamper.data.GalleryMediaRepository
import com.retroactive.timestamper.data.GalleryPhoto
import com.retroactive.timestamper.data.ImportedPhoto
import com.retroactive.timestamper.domain.BatchGalleryItem
import com.retroactive.timestamper.domain.GalleryBatchMerge
import com.retroactive.timestamper.domain.ImportDedupe
import com.retroactive.timestamper.domain.GalleryPickItem
import com.retroactive.timestamper.data.PhotoImportRepository
import com.retroactive.timestamper.data.StampSettingsRepository
import com.retroactive.timestamper.domain.ApplyToBatch
import com.retroactive.timestamper.domain.BatchPhotoDetails
import com.retroactive.timestamper.domain.MetadataOverride
import com.retroactive.timestamper.domain.MissingField
import com.retroactive.timestamper.domain.MissingMetadataPolicy
import com.retroactive.timestamper.domain.PhotoBatchOps
import com.retroactive.timestamper.domain.PhotoMetadata
import com.retroactive.timestamper.domain.StampContent
import com.retroactive.timestamper.domain.StampDecision
import com.retroactive.timestamper.domain.StampSettings
import com.retroactive.timestamper.domain.MissingInfoConfirm
import com.retroactive.timestamper.domain.StampCandidate
import com.retroactive.timestamper.export.BatchDeleter
import com.retroactive.timestamper.export.MediaStoreExporter
import com.retroactive.timestamper.export.PdfOpenRequest
import com.retroactive.timestamper.export.PdfPhoto
import com.retroactive.timestamper.export.PdfSheetExporter
import com.retroactive.timestamper.export.SavedPdfViewer
import com.retroactive.timestamper.imaging.PhotoStampingEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

data class SelectedPhoto(
    val imported: ImportedPhoto,
    val override: MetadataOverride = MetadataOverride(),
    val checked: Boolean = true,
) {
    val id: String get() = imported.id
    val metadata: PhotoMetadata get() = imported.metadata
}

data class StampProgress(
    val running: Boolean = false,
    val current: Int = 0,
    val total: Int = 0,
    val message: String = "",
)

data class UiMessage(
    val text: String,
    val isError: Boolean = false,
)

data class AppUiState(
    val photos: List<SelectedPhoto> = emptyList(),
    val settings: StampSettings = StampSettings(),
    val batches: List<ExportBatchRecord> = emptyList(),
    val progress: StampProgress = StampProgress(),
    val message: UiMessage? = null,
    val reviewIndex: Int = 0,
) {
    val checkedPhotos: List<SelectedPhoto> get() = photos.filter { it.checked }
    val checkedCount: Int get() = checkedPhotos.size
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = StampSettingsRepository(application)
    private val batchRepo = BatchIndexRepository(application)
    private val importer = PhotoImportRepository(application)
    private val galleryRepo = GalleryMediaRepository(application)
    private val engine = PhotoStampingEngine()
    private val mediaStore = MediaStoreExporter(application)
    private val batchDeleter = BatchDeleter(batchRepo, mediaStore::deleteOwnedExport)
    private val pdfExporter = PdfSheetExporter()

    private val photos = MutableStateFlow<List<SelectedPhoto>>(emptyList())
    private val batches = MutableStateFlow(batchRepo.load())
    private val progress = MutableStateFlow(StampProgress())
    private val message = MutableStateFlow<UiMessage?>(null)
    private val reviewIndex = MutableStateFlow(0)
    private val settingsState = MutableStateFlow(StampSettings())
    private val galleryPhotos = MutableStateFlow<List<GalleryPhoto>>(emptyList())
    private val galleryAccess = MutableStateFlow(GalleryAccess.NONE)
    private val mediaLocationGranted = MutableStateFlow(false)
    private val pdfOpenRequest = MutableStateFlow<PdfOpenRequest?>(null)

    val galleryPhotoState: StateFlow<List<GalleryPhoto>> = galleryPhotos.asStateFlow()
    val galleryAccessState: StateFlow<GalleryAccess> = galleryAccess.asStateFlow()
    val mediaLocationState: StateFlow<Boolean> = mediaLocationGranted.asStateFlow()
    val pdfOpenRequestState: StateFlow<PdfOpenRequest?> = pdfOpenRequest.asStateFlow()

    val uiState: StateFlow<AppUiState> = combine(
        photos,
        settingsState,
        batches,
        progress,
        combine(message, reviewIndex) { msg, index -> msg to index },
    ) { photoList, settings, batchList, stampProgress, extra ->
        AppUiState(
            photos = photoList,
            settings = settings,
            batches = batchList,
            progress = stampProgress,
            message = extra.first,
            reviewIndex = extra.second,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { settingsState.value = it }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    fun consumePdfOpenRequest(id: String) {
        if (pdfOpenRequest.value?.id == id) {
            pdfOpenRequest.value = null
        }
    }

    fun reportPdfViewerMissing(displayName: String) {
        message.value = UiMessage(SavedPdfViewer.savedWhereMessage(displayName))
    }

    fun updateSettings(transform: (StampSettings) -> StampSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun refreshGallery() {
        viewModelScope.launch {
            galleryAccess.value = galleryRepo.access()
            mediaLocationGranted.value = galleryRepo.hasMediaLocationAccess()
            galleryPhotos.value = withContext(Dispatchers.IO) { galleryRepo.loadPhotos() }
        }
    }

    fun galleryIdsInBatch(gallery: List<GalleryPhoto>): Set<Long> {
        val batch = photos.value.map { photo ->
            BatchGalleryItem(GalleryBatchMerge.mediaKey(photo.imported.sourceUri.toString()))
        }
        val picks = gallery.map { GalleryPickItem(it.id, GalleryBatchMerge.mediaKey(it.uri.toString())) }
        return GalleryBatchMerge.preselectedIds(batch, picks).toSet()
    }

    fun syncGallerySelection(selected: List<GalleryPhoto>, gallery: List<GalleryPhoto>) {
        val batchItems = photos.value.map { photo ->
            BatchGalleryItem(GalleryBatchMerge.mediaKey(photo.imported.sourceUri.toString()))
        }
        val picks = gallery.map { GalleryPickItem(it.id, GalleryBatchMerge.mediaKey(it.uri.toString())) }
        val plan = GalleryBatchMerge.merge(batchItems, picks, selected.map { it.id })
        val keptKeys = plan.keptKeys.toSet()
        photos.value = photos.value.filter { photo ->
            GalleryBatchMerge.mediaKey(photo.imported.sourceUri.toString()) in keptKeys
        }
        val toImport = plan.appendedIds.mapNotNull { id -> gallery.firstOrNull { it.id == id } }
        if (toImport.isNotEmpty()) {
            importUris(toImport.map { it.uri })
        }
    }

    fun importGalleryPhotos(selected: List<GalleryPhoto>) {
        importUris(selected.map { it.uri })
    }

    fun importUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val unseen = ImportDedupe.unseen(
            photos.value.map { it.imported.sourceUri.toString() },
            uris.map { it.toString() },
        ).map { Uri.parse(it) }
        if (unseen.isEmpty()) return
        viewModelScope.launch {
            progress.value = StampProgress(true, 0, unseen.size, "Reading photos…")
            val imported = mutableListOf<SelectedPhoto>()
            unseen.forEachIndexed { index, uri ->
                progress.value = StampProgress(true, index + 1, unseen.size, "Reading photo ${index + 1} of ${unseen.size}…")
                try {
                    val photo = withContext(Dispatchers.IO) { importer.importUri(uri) }
                    imported += SelectedPhoto(photo, checked = true)
                } catch (error: Exception) {
                    message.value = UiMessage("Could not read a selected photo: ${error.message}", true)
                }
            }
            photos.value = photos.value + imported
            progress.value = StampProgress()
        }
    }

    fun addCapturedPhoto(file: File, fix: CaptureFix) {
        viewModelScope.launch {
            try {
                val metadata = withContext(Dispatchers.IO) { CapturedPhotoWriter.attachTelemetry(file, fix) }
                val imported = withContext(Dispatchers.IO) {
                    importer.importCapturedFile(file, file.name, metadata)
                }
                photos.value = photos.value + SelectedPhoto(imported, checked = true)
            } catch (error: Exception) {
                message.value = UiMessage("Could not keep the captured photo: ${error.message}", true)
            }
        }
    }

    fun toggleChecked(id: String) {
        photos.value = photos.value.map { photo ->
            if (photo.id == id) photo.copy(checked = !photo.checked) else photo
        }
    }

    fun movePhoto(fromIndex: Int, toIndex: Int) {
        photos.value = PhotoBatchOps.move(photos.value, fromIndex, toIndex)
    }

    fun removePhoto(id: String) {
        photos.value = photos.value.filterNot { it.id == id }
    }

    fun clearPhotos() {
        photos.value = emptyList()
        reviewIndex.value = 0
    }

    fun setReviewIndex(index: Int) {
        reviewIndex.value = index.coerceAtLeast(0)
    }

    fun updateOverride(id: String, override: MetadataOverride) {
        photos.value = photos.value.map { if (it.id == id) it.copy(override = override) else it }
    }

    fun applyActivePhotoToBatch(activeId: String) {
        val current = photos.value
        if (current.none { it.id == activeId }) return
        val applied = ApplyToBatch.apply(
            current.map { BatchPhotoDetails(it.id, it.metadata, it.override) },
            activeId,
        ).associateBy { it.id }
        photos.value = current.map { photo ->
            photo.copy(override = applied[photo.id]?.override ?: photo.override)
        }
        message.value = UiMessage(ApplyToBatch.confirmation(current.size))
    }

    fun missingFields(photo: SelectedPhoto, settings: StampSettings = settingsState.value): List<MissingField> {
        val resolved = StampContent.resolve(photo.metadata, photo.override)
        return StampContent.missingFields(settings, resolved)
    }

    fun planFor(photo: SelectedPhoto, settings: StampSettings = settingsState.value) =
        MissingMetadataPolicy.plan(photo.id, photo.metadata, settings, photo.override, photo.checked)

    fun missingInfoPrompt(settings: StampSettings = settingsState.value) =
        MissingInfoConfirm.evaluate(
            photos.value.map { StampCandidate(it.metadata, it.override, it.checked) },
            settings,
        )

    fun stampBatch(onComplete: (String?) -> Unit) {
        val currentPhotos = photos.value.filter { it.checked }
        val settings = settingsState.value
        if (currentPhotos.isEmpty()) {
            message.value = UiMessage("Check at least one photo before stamping.", true)
            onComplete(null)
            return
        }
        viewModelScope.launch {
            val stampable = currentPhotos.filter { planFor(it, settings).decision == StampDecision.STAMP }
            if (stampable.isEmpty()) {
                message.value = UiMessage("Every photo was unchecked. Nothing to stamp.", true)
                progress.value = StampProgress()
                onComplete(null)
                return@launch
            }
            val batchId = UUID.randomUUID().toString()
            val workDir = File(getApplication<Application>().cacheDir, "stamp/$batchId").apply { mkdirs() }
            val saved = mutableListOf<ExportPhotoRecord>()
            try {
                stampable.forEachIndexed { index, photo ->
                    progress.value = StampProgress(
                        running = true,
                        current = index + 1,
                        total = stampable.size,
                        message = "Stamping ${index + 1} of ${stampable.size}…",
                    )
                    val plan = planFor(photo, settings)
                    val outputFormat = photo.imported.format.outputFormat()
                    val output = File(workDir, "stamped_${index + 1}.${outputFormat.extension}")
                    val result = withContext(Dispatchers.Default) {
                        engine.stamp(
                            inputFile = photo.imported.cacheFile,
                            outputFile = output,
                            settings = settings,
                            resolved = plan.resolved,
                            omitMissing = true,
                            format = photo.imported.format,
                            sourceMetadata = photo.metadata,
                            photoTitle = StampContent.titleFor(settings, photo.override),
                        )
                    }
                    val displayName = stampedName(photo.imported.displayName, result.format.extension)
                    val media = withContext(Dispatchers.IO) {
                        mediaStore.saveImage(result.outputFile, displayName, result.format)
                    }
                    saved += ExportPhotoRecord(
                        uri = media.uri.toString(),
                        displayName = media.displayName,
                        mimeType = media.mimeType,
                        caption = result.lines.joinToString(" · "),
                    )
                }
                val record = ExportBatchRecord(
                    id = batchId,
                    createdAtEpochMs = System.currentTimeMillis(),
                    photos = saved,
                )
                withContext(Dispatchers.IO) { batchRepo.upsert(record) }
                batches.value = batchRepo.load()
                photos.value = emptyList()
                progress.value = StampProgress()
                message.value = UiMessage("Saved ${saved.size} stamped photo(s) to Pictures/Retroactive Photo Timestamper.")
                onComplete(batchId)
            } catch (error: Exception) {
                progress.value = StampProgress()
                message.value = UiMessage("Stamping failed: ${error.message}", true)
                onComplete(null)
            } finally {
                workDir.deleteRecursively()
            }
        }
    }

    fun exportPdf(batchId: String) {
        val batch = batches.value.firstOrNull { it.id == batchId } ?: return
        viewModelScope.launch {
            progress.value = StampProgress(true, 0, batch.photoCount, "Building PDF…")
            try {
                val context = getApplication<Application>()
                val workDir = File(context.cacheDir, "pdf/${batch.id}").apply { mkdirs() }
                val pdfPhotos = withContext(Dispatchers.IO) {
                    batch.photos.mapIndexed { index, photo ->
                        val copy = File(workDir, "page_$index")
                        context.contentResolver.openInputStream(Uri.parse(photo.uri))?.use { input ->
                            copy.outputStream().use { output -> input.copyTo(output) }
                        }
                        PdfPhoto(copy, photo.caption.ifBlank { photo.displayName })
                    }
                }
                val pdfFile = File(workDir, "batch.pdf")
                withContext(Dispatchers.Default) {
                    pdfExporter.export(pdfPhotos, pdfFile, "Retroactive Photo Timestamper")
                }
                val name = "timestamper_${batch.id.take(8)}.pdf"
                val saved = withContext(Dispatchers.IO) { mediaStore.savePdf(pdfFile, name) }
                val updated = batch.copy(pdfUri = saved.uri.toString(), pdfName = saved.displayName)
                withContext(Dispatchers.IO) { batchRepo.upsert(updated) }
                batches.value = batchRepo.load()
                progress.value = StampProgress()
                message.value = UiMessage("PDF saved to Documents/Retroactive Photo Timestamper.")
                workDir.deleteRecursively()
                val savedUri = saved.uri.toString()
                if (SavedPdfViewer.shouldOpen(SavedPdfViewer.Outcome.Saved(savedUri, saved.displayName))) {
                    pdfOpenRequest.value = PdfOpenRequest(
                        id = UUID.randomUUID().toString(),
                        uri = savedUri,
                        displayName = saved.displayName,
                    )
                }
            } catch (error: Exception) {
                progress.value = StampProgress()
                pdfOpenRequest.value = null
                message.value = UiMessage("PDF export failed: ${error.message}", true)
            }
        }
    }

    fun shareBatch(batchId: String) {
        val batch = batches.value.firstOrNull { it.id == batchId } ?: return
        val uris = ArrayList(batch.photos.map { Uri.parse(it.uri) })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/*"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(
            Intent.createChooser(intent, "Share stamped photos").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun sharePhoto(uri: String, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(
            Intent.createChooser(intent, "Share stamped photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun deleteBatch(batchId: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { batchDeleter.delete(batchId) }
            batches.value = batchRepo.load()
            if (result.removedFromStore) {
                message.value = UiMessage("Deleted this batch and its stamped copies. Original photos were not changed.")
                onComplete(true)
            } else {
                message.value = UiMessage("That batch is no longer available.", true)
                onComplete(false)
            }
        }
    }

    fun deleteBatches(batchIds: Collection<String>, onComplete: (Int) -> Unit = {}) {
        val ids = batchIds.distinct()
        if (ids.isEmpty()) {
            onComplete(0)
            return
        }
        viewModelScope.launch {
            var deleted = 0
            ids.forEach { id ->
                val result = withContext(Dispatchers.IO) { batchDeleter.delete(id) }
                if (result.removedFromStore) deleted += 1
            }
            batches.value = batchRepo.load()
            message.value = if (deleted > 0) {
                val noun = if (deleted == 1) "batch" else "batches"
                UiMessage("Deleted $deleted $noun and their stamped copies. Original photos were not changed.")
            } else {
                UiMessage("Those batches are no longer available.", true)
            }
            onComplete(deleted)
        }
    }

    fun deleteBatchPhoto(batchId: String, photoUri: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { batchDeleter.deletePhoto(batchId, photoUri) }
            batches.value = batchRepo.load()
            if (result.removedFromStore) {
                message.value = UiMessage("Deleted this stamped photo. The original photo was not changed.")
                onComplete(result.batchRemoved)
            } else {
                message.value = UiMessage("That photo is no longer available.", true)
                onComplete(false)
            }
        }
    }

    fun sharePdf(batchId: String) {
        val batch = batches.value.firstOrNull { it.id == batchId } ?: return
        val uri = batch.pdfUri ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        getApplication<Application>().startActivity(
            Intent.createChooser(intent, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    fun openPhotoInGallery(uri: String, mimeType: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), mimeType.ifBlank { "image/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            getApplication<Application>().startActivity(intent)
        } catch (_: Exception) {
            message.value = UiMessage("No gallery app could open this photo.", true)
        }
    }

    fun formatBatchTime(epochMs: Long): String {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.US)
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
    }

    private fun stampedName(original: String, extension: String): String {
        val base = original.substringBeforeLast('.').ifBlank { "photo" }
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)
            .format(Instant.now().atZone(ZoneId.systemDefault()))
        return "${base}_stamped_$stamp.$extension"
    }
}
