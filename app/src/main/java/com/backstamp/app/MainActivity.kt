package com.backstamp.app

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
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.backstamp.app.data.GalleryAccess
import com.backstamp.app.data.GalleryMediaRepository
import com.backstamp.app.domain.ThemePreference
import com.backstamp.app.ui.AppLinks
import com.backstamp.app.ui.AppNavigation
import com.backstamp.app.ui.AppViewModel
import com.backstamp.app.ui.about.AboutScreen
import com.backstamp.app.ui.camera.CameraCaptureScreen
import com.backstamp.app.ui.components.AppHeader
import com.backstamp.app.ui.components.ThemeToggleButton
import com.backstamp.app.ui.exports.BatchViewerScreen
import com.backstamp.app.ui.exports.ExportsScreen
import com.backstamp.app.ui.gallery.GalleryPickerScreen
import com.backstamp.app.ui.photos.PhotosScreen
import com.backstamp.app.ui.review.ReviewScreen
import com.backstamp.app.ui.settings.SettingsScreen
import com.backstamp.app.ui.theme.BackstampTheme
import com.backstamp.app.ui.theme.studioColors
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = ThemePreference.isDark(state.themeMode, systemDark)
            BackstampTheme(themeMode = state.themeMode) {
                val colors = studioColors()
                val navController = rememberNavController()
                val galleryPhotos by viewModel.galleryPhotoState.collectAsStateWithLifecycle()
                val galleryAccess by viewModel.galleryAccessState.collectAsStateWithLifecycle()
                val mediaLocationGranted by viewModel.mediaLocationState.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }
                val backStack by navController.currentBackStackEntryAsState()
                val route = backStack?.destination?.route ?: "photos"
                val showChrome = AppNavigation.showsBottomBar(route)
                val batchRoute = route?.startsWith("batch/") == true
                val aboutRoute = route == "about"
                val cameraRoute = route == "camera"
                var showPermissionRationale by remember { mutableStateOf(false) }

                SideEffect {
                    if (cameraRoute) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        )
                    } else if (darkTheme) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(colors.canvas.toArgb()),
                            navigationBarStyle = SystemBarStyle.dark(colors.navBar.toArgb()),
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(colors.canvas.toArgb(), colors.canvas.toArgb()),
                            navigationBarStyle = SystemBarStyle.light(colors.navBar.toArgb(), colors.navBar.toArgb()),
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
                    if (viewModel.galleryAccessNow() != GalleryAccess.NONE) {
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

                LaunchedEffect(Unit) {
                    viewModel.intentEvents.collectLatest { event ->
                        val launch = if (event.chooserTitle != null) {
                            Intent.createChooser(event.intent, event.chooserTitle)
                        } else {
                            event.intent
                        }
                        try {
                            startActivity(launch)
                        } catch (_: ActivityNotFoundException) {
                            viewModel.reportIntentMissing(event)
                        }
                    }
                }

                if (showPermissionRationale) {
                    AlertDialog(
                        onDismissRequest = { showPermissionRationale = false },
                        containerColor = colors.card,
                        title = { Text("Photo and location access") },
                        text = {
                            Text(
                                "Backstamp needs photo access to list your gallery, " +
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
                    containerColor = if (cameraRoute) Color.Black else colors.canvas,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        if (showChrome || route == "review" || route == "gallery" || batchRoute) {
                            AppHeader(
                                onBack = if (route == "review" || route == "gallery" || batchRoute || aboutRoute) {
                                    { navController.popBackStack() }
                                } else {
                                    null
                                },
                                trailing = if (route == "photos") {
                                    {
                                        ThemeToggleButton(
                                            darkTheme = darkTheme,
                                            onToggle = { viewModel.toggleTheme(darkTheme) },
                                        )
                                    }
                                } else {
                                    null
                                },
                            )
                        }
                    },
                    bottomBar = {
                        if (showChrome) {
                            NavigationBar(containerColor = colors.navBar) {
                                val navigateTab: (String) -> Unit = { destination ->
                                    val restore = AppNavigation.restoreTabState(route, destination)
                                    navController.navigate(destination) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = restore
                                        }
                                        launchSingleTop = true
                                        restoreState = restore
                                    }
                                }
                                NavigationBarItem(
                                    selected = AppNavigation.selectedTab(route) == "photos",
                                    onClick = { navigateTab("photos") },
                                    icon = { Icon(Icons.Outlined.Photo, contentDescription = "Photos") },
                                    label = { Text("Photos") },
                                    colors = navColors(),
                                )
                                NavigationBarItem(
                                    selected = AppNavigation.selectedTab(route) == "settings",
                                    onClick = { navigateTab("settings") },
                                    icon = { Icon(Icons.Outlined.Tune, contentDescription = "Stamp Settings") },
                                    label = { Text("Stamp Settings") },
                                    colors = navColors(),
                                )
                                NavigationBarItem(
                                    selected = AppNavigation.selectedTab(route) == "exports",
                                    onClick = { navigateTab("exports") },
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
                                progress = state.progress,
                                viewModel = viewModel,
                                onSelectPhotos = {
                                    val access = viewModel.galleryAccessNow()
                                    val locationOk = viewModel.hasMediaLocationNow()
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
                                onOpenAbout = { navController.navigate("about") },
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
                                geocoderReady = state.geocoderReady,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onStamped = {
                                    navController.navigate("exports") {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            inclusive = false
                                            saveState = false
                                        }
                                        launchSingleTop = true
                                    }
                                },
                            )
                        }
                        composable("batch/{batchId}") { entry ->
                            val batchId = entry.arguments?.getString("batchId")
                            val batch = state.batches.firstOrNull { it.id == batchId }
                            BatchViewerScreen(
                                batch = batch,
                                pdfExporting = state.progress.running &&
                                    state.progress.message.contains("PDF", ignoreCase = true),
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
                        composable("about") {
                            AboutScreen(
                                onOpenPrivacy = {
                                    val intent = android.content.Intent(
                                        android.content.Intent.ACTION_VIEW,
                                        android.net.Uri.parse(AppLinks.PRIVACY_POLICY_URL),
                                    )
                                    try {
                                        startActivity(intent)
                                    } catch (_: android.content.ActivityNotFoundException) {
                                        viewModel.reportBrowserMissing()
                                    }
                                },
                            )
                        }
                        composable("camera") {
                            CameraCaptureScreen(
                                dateFormat = state.settings.dateFormat,
                                geocoderReady = state.geocoderReady,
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
private fun navColors() = studioColors().let { colors ->
    NavigationBarItemDefaults.colors(
        selectedIconColor = colors.cobalt,
        selectedTextColor = colors.cobalt,
        indicatorColor = colors.cobaltSoft,
        unselectedIconColor = colors.muted,
        unselectedTextColor = colors.muted,
    )
}
