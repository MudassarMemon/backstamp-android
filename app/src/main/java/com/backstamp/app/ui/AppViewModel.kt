package com.backstamp.app.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.backstamp.app.BackstampApplication
import com.backstamp.app.capture.CaptureFix
import com.backstamp.app.capture.CapturedPhotoWriter
import com.backstamp.app.data.BatchIndexRepository
import com.backstamp.app.data.ExportBatchRecord
import com.backstamp.app.data.ExportPhotoRecord
import com.backstamp.app.data.GalleryAccess
import com.backstamp.app.data.GalleryMediaRepository
import com.backstamp.app.data.GalleryPhoto
import com.backstamp.app.data.ImportedPhoto
import com.backstamp.app.data.PhotoImportRepository
import com.backstamp.app.data.StampSettingsRepository
import com.backstamp.app.data.ThemePreferenceRepository
import com.backstamp.app.domain.ApplyToBatch
import com.backstamp.app.domain.BatchGalleryItem
import com.backstamp.app.domain.BatchPhotoDetails
import com.backstamp.app.domain.GalleryBatchMerge
import com.backstamp.app.domain.GalleryPickItem
import com.backstamp.app.domain.ImportDedupe
import com.backstamp.app.domain.MetadataOverride
import com.backstamp.app.domain.MissingField
import com.backstamp.app.domain.MissingInfoConfirm
import com.backstamp.app.domain.MissingMetadataPolicy
import com.backstamp.app.domain.PhotoBatchOps
import com.backstamp.app.domain.PhotoMetadata
import com.backstamp.app.domain.StampCandidate
import com.backstamp.app.domain.StampContent
import com.backstamp.app.domain.StampDecision
import com.backstamp.app.domain.StampSettings
import com.backstamp.app.domain.ThemeMode
import com.backstamp.app.domain.ThemePreference
import com.backstamp.app.export.BatchDeleter
import com.backstamp.app.export.ExportDeleteCopy
import com.backstamp.app.export.MediaStoreExporter
import com.backstamp.app.export.PdfPhoto
import com.backstamp.app.export.PdfSheetExporter
import com.backstamp.app.export.SavedPdfViewer
import com.backstamp.app.imaging.PhotoStampingEngine
import com.backstamp.app.ui.photos.ThumbnailCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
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
    val geocoderReady: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
) {
    val checkedPhotos: List<SelectedPhoto> get() = photos.filter { it.checked }
    val checkedCount: Int get() = checkedPhotos.size
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsRepo = StampSettingsRepository(application)
    private val themeRepo = ThemePreferenceRepository(application)
    private val batchRepo = BatchIndexRepository(application)
    private val importer = PhotoImportRepository(application)
    private val galleryRepo = GalleryMediaRepository(application)
    private val engine = PhotoStampingEngine()
    private val mediaStore = MediaStoreExporter(application)
    private val batchDeleter = BatchDeleter(batchRepo, mediaStore::deleteOwnedExport)
    private val pdfExporter = PdfSheetExporter()
    private val backstampApp = application as BackstampApplication

    private val photos = MutableStateFlow<List<SelectedPhoto>>(emptyList())
    private val batches = MutableStateFlow<List<ExportBatchRecord>>(emptyList())
    private val progress = MutableStateFlow(StampProgress())
    private val message = MutableStateFlow<UiMessage?>(null)
    private val reviewIndex = MutableStateFlow(0)
    private val settingsState = MutableStateFlow(StampSettings())
    private val themeMode = MutableStateFlow(ThemeMode.LIGHT)
    private val galleryPhotos = MutableStateFlow<List<GalleryPhoto>>(emptyList())
    private val galleryAccess = MutableStateFlow(GalleryAccess.NONE)
    private val mediaLocationGranted = MutableStateFlow(false)
    private val intents = MutableSharedFlow<UiIntentEvent>(extraBufferCapacity = 8)

    val galleryPhotoState: StateFlow<List<GalleryPhoto>> = galleryPhotos.asStateFlow()
    val galleryAccessState: StateFlow<GalleryAccess> = galleryAccess.asStateFlow()
    val mediaLocationState: StateFlow<Boolean> = mediaLocationGranted.asStateFlow()
    val intentEvents: SharedFlow<UiIntentEvent> = intents.asSharedFlow()
    val geocoderReady: StateFlow<Boolean> = backstampApp.geocoderReady

    val uiState: StateFlow<AppUiState> = combine(
        photos,
        settingsState,
        batches,
        progress,
        combine(message, reviewIndex, backstampApp.geocoderReady, themeMode) { msg, index, geocoder, theme ->
            Quad(msg, index, geocoder, theme)
        },
    ) { photoList, settings, batchList, stampProgress, extra ->
        AppUiState(
            photos = photoList,
            settings = settings,
            batches = batchList,
            progress = stampProgress,
            message = extra.message,
            reviewIndex = extra.reviewIndex,
            geocoderReady = extra.geocoderReady,
            themeMode = extra.themeMode,
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { settingsState.value = it }
        }
        viewModelScope.launch {
            themeRepo.mode.collect { themeMode.value = it }
        }
        viewModelScope.launch {
            batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    fun reportPdfViewerMissing(displayName: String) {
        message.value = UiMessage(SavedPdfViewer.savedWhereMessage(displayName))
    }

    fun reportBrowserMissing() {
        message.value = UiMessage("No browser is available to open the privacy policy.", true)
    }

    fun reportIntentMissing(event: UiIntentEvent) {
        if (event.pdfDisplayName != null) {
            reportPdfViewerMissing(event.pdfDisplayName)
        } else {
            message.value = UiMessage(event.missingMessage, true)
        }
    }

    fun updateSettings(transform: (StampSettings) -> StampSettings) {
        viewModelScope.launch { settingsRepo.update(transform) }
    }

    fun toggleTheme(currentlyDark: Boolean) {
        viewModelScope.launch {
            themeRepo.setMode(ThemePreference.toggle(currentlyDark))
        }
    }

    fun galleryAccessNow(): GalleryAccess = galleryRepo.access()

    fun hasMediaLocationNow(): Boolean = galleryRepo.hasMediaLocationAccess()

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
        val kept = mutableListOf<SelectedPhoto>()
        val removed = mutableListOf<SelectedPhoto>()
        photos.value.forEach { photo ->
            if (GalleryBatchMerge.mediaKey(photo.imported.sourceUri.toString()) in keptKeys) {
                kept += photo
            } else {
                removed += photo
            }
        }
        photos.value = kept
        discardCached(removed)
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
        val removed = photos.value.filter { it.id == id }
        photos.value = photos.value.filterNot { it.id == id }
        discardCached(removed)
    }

    fun clearPhotos() {
        val removed = photos.value
        photos.value = emptyList()
        reviewIndex.value = 0
        discardCached(removed)
        ThumbnailCache.clear()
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
        if (progress.value.running) {
            onComplete(null)
            return
        }
        val currentPhotos = photos.value.filter { it.checked }
        val settings = settingsState.value
        if (currentPhotos.isEmpty()) {
            message.value = UiMessage("Check at least one photo before stamping.", true)
            onComplete(null)
            return
        }
        progress.value = StampProgress(true, 0, currentPhotos.size, "Stamping…")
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
                batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
                val finished = photos.value
                photos.value = emptyList()
                discardCached(finished)
                ThumbnailCache.clear()
                progress.value = StampProgress()
                message.value = UiMessage("Saved ${saved.size} stamped photo(s) to Pictures/Backstamp.")
                onComplete(batchId)
            } catch (error: Exception) {
                progress.value = StampProgress()
                message.value = UiMessage("Stamping failed: ${error.message}", true)
                onComplete(null)
            } finally {
                withContext(Dispatchers.IO) { workDir.deleteRecursively() }
            }
        }
    }

    fun exportPdf(batchId: String) {
        if (progress.value.running) return
        val batch = batches.value.firstOrNull { it.id == batchId } ?: return
        progress.value = StampProgress(true, 0, batch.photoCount, "Building PDF…")
        viewModelScope.launch {
            val context = getApplication<Application>()
            val workDir = File(context.cacheDir, "pdf/${batch.id}").apply { mkdirs() }
            try {
                val pdfPhotos = withContext(Dispatchers.IO) {
                    batch.photos.mapIndexed { index, photo ->
                        val copy = File(workDir, "page_$index")
                        val uri = try {
                            Uri.parse(photo.uri)
                        } catch (_: Exception) {
                            error("Could not read a stamped photo. It may have been saved by the previous app install.")
                        }
                        val opened = try {
                            context.contentResolver.openInputStream(uri)
                        } catch (_: SecurityException) {
                            null
                        } catch (_: Exception) {
                            null
                        }
                        opened?.use { input ->
                            copy.outputStream().use { output -> input.copyTo(output) }
                        } ?: error("Could not read a stamped photo. It may have been saved by the previous app install.")
                        PdfPhoto(copy, photo.caption.ifBlank { photo.displayName })
                    }
                }
                val pdfFile = File(workDir, "batch.pdf")
                withContext(Dispatchers.Default) {
                    pdfExporter.export(pdfPhotos, pdfFile, MediaStoreExporter.APP_BRAND)
                }
                val name = "backstamp_${batch.id.take(8)}.pdf"
                val saved = withContext(Dispatchers.IO) { mediaStore.savePdf(pdfFile, name) }
                val updated = batch.copy(pdfUri = saved.uri.toString(), pdfName = saved.displayName)
                withContext(Dispatchers.IO) { batchRepo.upsert(updated) }
                batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
                progress.value = StampProgress()
                message.value = UiMessage("PDF saved to Documents/Backstamp.")
                val savedUri = saved.uri.toString()
                if (SavedPdfViewer.shouldOpen(SavedPdfViewer.Outcome.Saved(savedUri, saved.displayName))) {
                    val intent = SavedPdfViewer.viewIntent(savedUri)
                    if (intent != null) {
                        intents.emit(
                            UiIntentEvent(
                                id = UUID.randomUUID().toString(),
                                intent = intent,
                                missingMessage = SavedPdfViewer.savedWhereMessage(saved.displayName),
                                pdfDisplayName = saved.displayName,
                            ),
                        )
                    }
                }
            } catch (error: Exception) {
                progress.value = StampProgress()
                message.value = UiMessage("PDF export failed: ${error.message}", true)
            } finally {
                withContext(Dispatchers.IO) { workDir.deleteRecursively() }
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
        }
        emitIntent(intent, "Share stamped photos", "No app could share these photos.")
    }

    fun sharePhoto(uri: String, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType.ifBlank { "image/*" }
            putExtra(Intent.EXTRA_STREAM, Uri.parse(uri))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        emitIntent(intent, "Share stamped photo", "No app could share this photo.")
    }

    fun deleteBatch(batchId: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { batchDeleter.delete(batchId) }
            batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
            if (result.skippedUnwritable > 0) {
                message.value = UiMessage(ExportDeleteCopy.UNWRITABLE_BATCH, true)
                onComplete(false)
            } else if (result.removedFromStore) {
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
            var unwritable = 0
            ids.forEach { id ->
                val result = withContext(Dispatchers.IO) { batchDeleter.delete(id) }
                if (result.removedFromStore) deleted += 1
                if (result.skippedUnwritable > 0) unwritable += 1
            }
            batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
            message.value = when {
                unwritable > 0 -> UiMessage(ExportDeleteCopy.UNWRITABLE_BATCH, true)
                deleted > 0 -> {
                    val noun = if (deleted == 1) "batch" else "batches"
                    UiMessage("Deleted $deleted $noun and their stamped copies. Original photos were not changed.")
                }
                else -> UiMessage("Those batches are no longer available.", true)
            }
            onComplete(deleted)
        }
    }

    fun deleteBatchPhoto(batchId: String, photoUri: String, onComplete: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { batchDeleter.deletePhoto(batchId, photoUri) }
            batches.value = withContext(Dispatchers.IO) { batchRepo.load() }
            if (result.skippedUnwritable > 0 && !result.removedFromStore) {
                message.value = UiMessage(ExportDeleteCopy.UNWRITABLE_PHOTO, true)
                onComplete(false)
            } else if (result.removedFromStore) {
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
        }
        emitIntent(intent, "Share PDF", "No app could share this PDF.")
    }

    fun openPhotoInGallery(uri: String, mimeType: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse(uri), mimeType.ifBlank { "image/*" })
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        emitIntent(intent, null, "No gallery app could open this photo.")
    }

    fun formatBatchTime(epochMs: Long): String {
        val formatter = DateTimeFormatter.ofPattern("MMM d, yyyy • h:mm a", Locale.US)
        return Instant.ofEpochMilli(epochMs).atZone(ZoneId.systemDefault()).format(formatter)
    }

    private fun emitIntent(intent: Intent, chooserTitle: String?, missingMessage: String) {
        viewModelScope.launch {
            intents.emit(
                UiIntentEvent(
                    id = UUID.randomUUID().toString(),
                    intent = intent,
                    chooserTitle = chooserTitle,
                    missingMessage = missingMessage,
                ),
            )
        }
    }

    private fun discardCached(removed: List<SelectedPhoto>) {
        removed.forEach { photo ->
            importer.deleteCached(photo.imported)
            ThumbnailCache.remove(photo.imported.sourceUri.toString())
        }
    }

    private fun stampedName(original: String, extension: String): String {
        val base = original.substringBeforeLast('.').ifBlank { "photo" }
        val stamp = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss", Locale.US)
            .format(Instant.now().atZone(ZoneId.systemDefault()))
        return "${base}_stamped_$stamp.$extension"
    }

    private data class Quad(
        val message: UiMessage?,
        val reviewIndex: Int,
        val geocoderReady: Boolean,
        val themeMode: ThemeMode,
    )
}
