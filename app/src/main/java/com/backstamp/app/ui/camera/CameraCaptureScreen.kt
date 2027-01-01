package com.backstamp.app.ui.camera

import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cameraswitch
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.backstamp.app.capture.CaptureFix
import com.backstamp.app.capture.CaptureRotation
import com.backstamp.app.capture.CaptureTelemetry
import com.backstamp.app.domain.CameraHud
import com.backstamp.app.domain.DateFormatPreset
import com.backstamp.app.ui.theme.Cobalt
import kotlinx.coroutines.delay
import java.io.File
import java.time.LocalDateTime
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraCaptureScreen(
    dateFormat: DateFormatPreset,
    geocoderReady: Boolean,
    onCaptured: (File, CaptureFix) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val telemetry = remember { CaptureTelemetry(context) }
    val fix by telemetry.fix.collectAsState()
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_AUTO) }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(CaptureRotation.target(view.display?.rotation))
            .setFlashMode(ImageCapture.FLASH_MODE_AUTO)
            .build()
    }
    SideEffect {
        imageCapture.targetRotation = CaptureRotation.target(view.display?.rotation)
        imageCapture.flashMode = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            flashMode
        } else {
            ImageCapture.FLASH_MODE_OFF
        }
        telemetry.setDisplayRotation(CaptureRotation.target(view.display?.rotation))
        telemetry.setFrontCamera(lensFacing == CameraSelector.LENS_FACING_FRONT)
    }
    val executor = remember { Executors.newSingleThreadExecutor() }
    var capturing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    val previewHolder = remember { PreviewHolder() }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000)
        }
    }
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(900)
            focusPoint = null
        }
    }
    val hud = remember(now, dateFormat, fix, geocoderReady) {
        CameraHud.lines(
            now = now,
            dateFormat = dateFormat,
            latitude = fix.latitude,
            longitude = fix.longitude,
            compassDegrees = fix.compassDegrees,
        )
    }

    DisposableEffect(Unit) {
        telemetry.start()
        onDispose {
            telemetry.stop()
            executor.shutdown()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PreviewView(ctx).also { created ->
                    previewView = created
                    previewHolder.view = created
                }
            },
        )

        LaunchedEffect(lensFacing, previewView) {
            val viewRef = previewView ?: return@LaunchedEffect
            val providerFuture = ProcessCameraProvider.getInstance(context)
            providerFuture.addListener({
                try {
                    val provider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = viewRef.surfaceProvider
                    }
                    val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
                    provider.unbindAll()
                    val bound = provider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageCapture,
                    )
                    camera = bound
                    zoomRatio = bound.cameraInfo.zoomState.value?.zoomRatio ?: 1f
                } catch (ex: Exception) {
                    error = "Camera unavailable: ${ex.message}"
                }
            }, ContextCompat.getMainExecutor(context))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    detectTransformGestures { _, _, zoom, _ ->
                        val current = camera ?: return@detectTransformGestures
                        val zoomState = current.cameraInfo.zoomState.value ?: return@detectTransformGestures
                        val next = (zoomRatio * zoom).coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                        current.cameraControl.setZoomRatio(next)
                        zoomRatio = next
                    }
                }
                .pointerInput(camera, previewView) {
                    detectTapGestures { offset ->
                        val current = camera ?: return@detectTapGestures
                        val viewRef = previewHolder.view ?: return@detectTapGestures
                        val factory = viewRef.meteringPointFactory
                        val point = factory.createPoint(offset.x, offset.y)
                        val action = FocusMeteringAction.Builder(point)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build()
                        current.cameraControl.startFocusAndMetering(action)
                        focusPoint = offset
                    }
                },
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent),
                    ),
                )
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close camera", tint = Color.White)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                        IconButton(
                            onClick = {
                                flashMode = when (flashMode) {
                                    ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                                    ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                                    else -> ImageCapture.FLASH_MODE_AUTO
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.45f)),
                        ) {
                            val icon = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn
                                ImageCapture.FLASH_MODE_OFF -> Icons.Outlined.FlashOff
                                else -> Icons.Outlined.FlashAuto
                            }
                            val label = when (flashMode) {
                                ImageCapture.FLASH_MODE_ON -> "Flash on"
                                ImageCapture.FLASH_MODE_OFF -> "Flash off"
                                else -> "Flash auto"
                            }
                            Icon(icon, contentDescription = label, tint = Color.White)
                        }
                    }
                    IconButton(
                        onClick = {
                            lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                CameraSelector.LENS_FACING_FRONT
                            } else {
                                CameraSelector.LENS_FACING_BACK
                            }
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                    ) {
                        Icon(
                            Icons.Outlined.Cameraswitch,
                            contentDescription = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                                "Switch to front camera"
                            } else {
                                "Switch to back camera"
                            },
                            tint = Color.White,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(hud.dateTime, color = Color.White, fontSize = 14.sp)
                Text(hud.place, color = Color.White, fontSize = 13.sp)
                Text(hud.coordinates, color = Color.White, fontSize = 13.sp)
                Text(hud.compass, color = Color.White, fontSize = 13.sp)
                error?.let { Text(it, color = Color(0xFFFCA5A5), fontSize = 12.sp) }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f)),
                    ),
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp, top = 36.dp),
        ) {
            Text(
                text = "${"%.1f".format(zoomRatio)}x",
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            CameraShutterButton(
                enabled = !capturing,
                onClick = {
                    if (capturing) return@CameraShutterButton
                    capturing = true
                    val snapshot = telemetry.snapshot()
                    val file = File(context.cacheDir, "capture_${System.currentTimeMillis()}.jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(file).build()
                    imageCapture.takePicture(
                        options,
                        executor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                ContextCompat.getMainExecutor(context).execute {
                                    capturing = false
                                    onCaptured(file, snapshot)
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                ContextCompat.getMainExecutor(context).execute {
                                    capturing = false
                                    error = exception.message
                                }
                                if (com.backstamp.app.BuildConfig.DEBUG) {
                                    Log.e("Backstamp", "Capture failed", exception)
                                }
                            }
                        },
                    )
                },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        focusPoint?.let { point ->
            val density = LocalDensity.current
            val ring = with(density) { 36.dp.toPx() }
            var appeared by remember(point) { mutableStateOf(false) }
            LaunchedEffect(point) { appeared = true }
            val scale by animateFloatAsState(if (appeared) 1f else 1.28f, label = "focusRing")
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (point.x - ring).roundToInt(),
                            (point.y - ring).roundToInt(),
                        )
                    }
                    .size(72.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .border(2.dp, Color.White, CircleShape),
            )
        }
    }
}

private class PreviewHolder {
    var view: PreviewView? = null
}

@Composable
private fun CameraShutterButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.94f else 1f, label = "shutterPress")
    Box(
        modifier = modifier
            .size(84.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(3.dp, Color.White, CircleShape),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(CircleShape)
                .background(if (enabled) Cobalt else Cobalt.copy(alpha = 0.55f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = "Take photo",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
