package com.retroactive.timestamper

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.retroactive.timestamper.data.GalleryAccess
import com.retroactive.timestamper.data.GalleryMediaRepository
import com.retroactive.timestamper.export.SavedPdfViewer
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.camera.CameraCaptureScreen
import com.retroactive.timestamper.ui.components.AppHeader
import com.retroactive.timestamper.ui.exports.BatchViewerScreen
import com.retroactive.timestamper.ui.exports.ExportsScreen
import com.retroactive.timestamper.ui.gallery.GalleryPickerScreen
import com.retroactive.timestamper.ui.photos.PhotosScreen
import com.retroactive.timestamper.ui.review.ReviewScreen
import com.retroactive.timestamper.ui.settings.SettingsScreen
import com.retroactive.timestamper.ui.theme.Canvas
import com.retroactive.timestamper.ui.theme.Cobalt
import com.retroactive.timestamper.ui.theme.Slate600
import com.retroactive.timestamper.ui.theme.TimestamperTheme

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Canvas.toArgb(), Canvas.toArgb()),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.WHITE, android.graphics.Color.WHITE),
        )
        setContent {
            TimestamperTheme {
                val navController = rememberNavController()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val galleryPhotos by viewModel.galleryPhotoState.collectAsStateWithLifecycle()
                val galleryAccess by viewModel.galleryAccessState.collectAsStateWithLifecycle()
                val mediaLocationGranted by viewModel.mediaLocationState.collectAsStateWithLifecycle()
                val pdfOpenRequest by viewModel.pdfOpenRequestState.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }
                val backStack by navController.currentBackStackEntryAsState()
                val route = backStack?.destination?.route ?: "photos"
                val showChrome = route in setOf("photos", "settings", "exports")
                val batchRoute = route?.startsWith("batch/") == true
                val cameraRoute = route == "camera"
                var showPermissionRationale by remember { mutableStateOf(false) }

                SideEffect {
                    if (cameraRoute) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(Canvas.toArgb(), Canvas.toArgb()),
                            navigationBarStyle = SystemBarStyle.light(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.WHITE,
                            ),
                        )
                    }
                }

                val documentPicker = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenMultipleDocuments(),
                ) { uris ->
                    uris.forEach { uri ->
                        try {
                            contentResolver.takePersistableUriPermission(
                                uri,
                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        } catch (_: Exception) {
                        }
                    }
                    if (uris.isNotEmpty()) viewModel.importUris(uris)
                }

                val galleryPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.refreshGallery()
                    val access = GalleryMediaRepository(this).access()
                    if (access != GalleryAccess.NONE) {
                        navController.navigate("gallery") { launchSingleTop = true }
                    } else {
                        documentPicker.launch(arrayOf("image/*"))
                    }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) { grants ->
                    val cameraOk = grants[Manifest.permission.CAMERA] == true ||
                        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                    if (cameraOk) navController.navigate("camera")
                }

                LaunchedEffect(state.message) {
                    state.message?.let {
                        snackbar.showSnackbar(it.text)
                        viewModel.consumeMessage()
                    }
                }

                LaunchedEffect(pdfOpenRequest?.id) {
                    val request = pdfOpenRequest ?: return@LaunchedEffect
                    viewModel.consumePdfOpenRequest(request.id)
                    val intent = SavedPdfViewer.viewIntent(request.uri) ?: return@LaunchedEffect
                    try {
                        startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        viewModel.reportPdfViewerMissing(request.displayName)
                    }
                }

                if (showPermissionRationale) {
                    AlertDialog(
                        onDismissRequest = { showPermissionRationale = false },
                        containerColor = Color.White,
                        title = { Text("Photo and location access") },
                        text = {
                            Text(
                                "Retroactive Photo Timestamper needs photo access to list your gallery, " +
                                    "and media location access so GPS coordinates stored in each photo can be read offline. " +
                                    "Original photos are never changed. If you decline, you can still browse files, but GPS may be hidden.",
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    showPermissionRationale = false
                                    galleryPermissionLauncher.launch(GalleryMediaRepository.requiredPermissions())
                                },
                            ) { Text("Continue") }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showPermissionRationale = false
                                    documentPicker.launch(arrayOf("image/*"))
                                },
                            ) { Text("Browse files") }
                        },
                    )
                }

                Scaffold(
                    containerColor = if (cameraRoute) Color.Black else Canvas,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        if (showChrome || route == "review" || route == "gallery" || batchRoute) {
                            AppHeader(
                                onBack = if (route == "review" || route == "gallery" || batchRoute) {
                                    { navController.popBackStack() }
                                } else {
                                    null
                                },
                            )
                        }
                    },
                    bottomBar = {
                        if (showChrome) {
                            NavigationBar(containerColor = Color.White) {
                                NavigationBarItem(
                                    selected = route == "photos",
                                    onClick = { navController.navigate("photos") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.Photo, contentDescription = "Photos") },
                                    label = { Text("Photos") },
                                    colors = navColors(),
                                )
                                NavigationBarItem(
                                    selected = route == "settings",
                                    onClick = { navController.navigate("settings") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.Tune, contentDescription = "Stamp Settings") },
                                    label = { Text("Stamp Settings") },
                                    colors = navColors(),
                                )
                                NavigationBarItem(
                                    selected = route == "exports",
                                    onClick = { navController.navigate("exports") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.FileUpload, contentDescription = "Exports") },
                                    label = { Text("Exports") },
                                    colors = navColors(),
                                )
                            }
                        }
                    },
                ) { padding ->
                    NavHost(
                        navController = navController,
                        startDestination = "photos",
                        modifier = Modifier.padding(padding),
                    ) {
                        composable("photos") {
                            PhotosScreen(
                                photos = state.photos,
                                viewModel = viewModel,
                                onSelectPhotos = {
                                    val access = GalleryMediaRepository(this@MainActivity).access()
                                    val locationOk = GalleryMediaRepository(this@MainActivity).hasMediaLocationAccess()
                                    if (access == GalleryAccess.NONE || !locationOk) {
                                        showPermissionRationale = true
                                    } else {
                                        viewModel.refreshGallery()
                                        navController.navigate("gallery")
                                    }
                                },
                                onTakePhoto = {
                                    val needed = mutableListOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    )
                                    cameraPermissionLauncher.launch(needed.toTypedArray())
                                },
                                onNext = {
                                    viewModel.setReviewIndex(0)
                                    navController.navigate("review")
                                },
                            )
                        }
                        composable("gallery") {
                            LaunchedEffect(Unit) { viewModel.refreshGallery() }
                            GalleryPickerScreen(
                                photos = galleryPhotos,
                                access = galleryAccess,
                                hasMediaLocation = mediaLocationGranted,
                                alreadySelectedIds = viewModel.galleryIdsInBatch(galleryPhotos),
                                onConfirm = { selected ->
                                    viewModel.syncGallerySelection(selected, galleryPhotos)
                                    navController.popBackStack()
                                },
                                onRequestMorePhotos = {
                                    galleryPermissionLauncher.launch(GalleryMediaRepository.requiredPermissions())
                                },
                                onOpenDocuments = { documentPicker.launch(arrayOf("image/*")) },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                settings = state.settings,
                                onChange = viewModel::updateSettings,
                            )
                        }
                        composable("exports") {
                            ExportsScreen(
                                batches = state.batches,
                                formatTime = viewModel::formatBatchTime,
                                onViewBatch = { batchId -> navController.navigate("batch/$batchId") },
                                onShare = viewModel::shareBatch,
                                onSharePdf = viewModel::sharePdf,
                                onDelete = { batchId -> viewModel.deleteBatch(batchId) },
                                onDeleteSelected = { ids, onFinished ->
                                    viewModel.deleteBatches(ids, onFinished)
                                },
                            )
                        }
                        composable("review") {
                            ReviewScreen(
                                photos = state.photos,
                                settings = state.settings,
                                reviewIndex = state.reviewIndex,
                                progress = state.progress,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onStamped = {
                                    navController.navigate("exports") {
                                        popUpTo("photos")
                                    }
                                },
                            )
                        }
                        composable("batch/{batchId}") { entry ->
                            val batchId = entry.arguments?.getString("batchId")
                            val batch = state.batches.firstOrNull { it.id == batchId }
                            BatchViewerScreen(
                                batch = batch,
                                onShareAll = { if (batchId != null) viewModel.shareBatch(batchId) },
                                onSharePhoto = viewModel::sharePhoto,
                                onExportPdf = { if (batchId != null) viewModel.exportPdf(batchId) },
                                onOpenInGallery = viewModel::openPhotoInGallery,
                                onDeletePhoto = { uri ->
                                    if (batchId != null) {
                                        viewModel.deleteBatchPhoto(batchId, uri) { batchRemoved ->
                                            if (batchRemoved) navController.popBackStack()
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() },
                            )
                        }
                        composable("camera") {
                            CameraCaptureScreen(
                                dateFormat = state.settings.dateFormat,
                                onCaptured = { file, fix ->
                                    viewModel.addCapturedPhoto(file, fix)
                                    navController.popBackStack()
                                },
                                onClose = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun navColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = Cobalt,
    selectedTextColor = Cobalt,
    indicatorColor = Color(0xFFDBEAFE),
    unselectedIconColor = Slate600,
    unselectedTextColor = Slate600,
)
