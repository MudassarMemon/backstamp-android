package com.retroactive.timestamper

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.retroactive.timestamper.ui.AppViewModel
import com.retroactive.timestamper.ui.camera.CameraCaptureScreen
import com.retroactive.timestamper.ui.components.AppHeader
import com.retroactive.timestamper.ui.exports.ExportsScreen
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
        setContent {
            TimestamperTheme {
                val navController = rememberNavController()
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }
                val backStack by navController.currentBackStackEntryAsState()
                val route = backStack?.destination?.route ?: "photos"
                val showChrome = route in setOf("photos", "settings", "exports")

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) { }

                val picker = rememberLauncherForActivityResult(
                    ActivityResultContracts.PickMultipleVisualMedia(50),
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        requestMediaLocation(permissionLauncher)
                        viewModel.importUris(uris)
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

                Scaffold(
                    containerColor = Canvas,
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        if (showChrome || route == "review") {
                            AppHeader(
                                onBack = if (route == "review") {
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
                                    requestMediaLocation(permissionLauncher)
                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                onTakePhoto = {
                                    val needed = mutableListOf(
                                        Manifest.permission.CAMERA,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    )
                                    cameraPermissionLauncher.launch(needed.toTypedArray())
                                },
                                onNext = { navController.navigate("review") },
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
                                onOpenGallery = viewModel::openInGallery,
                                onShare = viewModel::shareBatch,
                                onExportPdf = viewModel::exportPdf,
                                onSharePdf = viewModel::sharePdf,
                            )
                        }
                        composable("review") {
                            ReviewScreen(
                                photos = state.photos,
                                settings = state.settings,
                                reviewIndex = state.reviewIndex,
                                showMissingOnly = state.showMissingOnly,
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
                        composable("camera") {
                            CameraCaptureScreen(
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

    private fun requestMediaLocation(
        launcher: androidx.activity.result.ActivityResultLauncher<Array<String>>,
    ) {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_MEDIA_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.ACCESS_MEDIA_LOCATION
        }
        if (Build.VERSION.SDK_INT <= 32 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (Build.VERSION.SDK_INT <= 28 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            permissions += Manifest.permission.WRITE_EXTERNAL_STORAGE
        }
        if (permissions.isNotEmpty()) launcher.launch(permissions.toTypedArray())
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
