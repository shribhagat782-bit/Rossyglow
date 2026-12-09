package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Log
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraEffect
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.beauty.BeautyPresets
import com.example.ui.CameraUiState
import com.example.ui.CameraViewModel
import com.example.ui.components.BeautyBottomStudio
import com.example.ui.components.RingLightOverlay
import com.example.ui.components.SavedConfirmationBanner
import com.example.ui.components.StudioTopBar
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RoseMutedText
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryDeep
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

@Composable
fun CameraScreen(
    uiState: CameraUiState,
    viewModel: CameraViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var askedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            val activity = context as? android.app.Activity
            permanentlyDenied = activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA,
                )
        }
    }

    // Re-check permission when returning from system Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA,
                ) == PackageManager.PERMISSION_GRANTED
                hasCameraPermission = granted
                if (granted) permanentlyDenied = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Automatically request Camera permission on first open so live beauty camera starts immediately
    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !askedOnce) {
            askedOnce = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.errorMessage) {
        val msg = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearError()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = StudioObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (hasCameraPermission) {
                LiveBeautyCameraContent(
                    uiState = uiState,
                    viewModel = viewModel,
                )
            } else {
                CameraPermissionGate(
                    permanentlyDenied = permanentlyDenied,
                    onRequestPermission = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onOpenSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        )
                        context.startActivity(intent)
                    },
                )
            }
        }
    }
}

@SuppressLint("ClickableViewAccessibility")
@Composable
private fun LiveBeautyCameraContent(
    uiState: CameraUiState,
    viewModel: CameraViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var focusRingPoint by remember { mutableStateOf<Offset?>(null) }
    var useShaderEffect by remember { mutableStateOf(true) }

    LaunchedEffect(focusRingPoint) {
        if (focusRingPoint != null) {
            delay(850L)
            focusRingPoint = null
        }
    }

    LaunchedEffect(boundCamera) {
        val camera = boundCamera ?: return@LaunchedEffect
        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val zoomState = camera.cameraInfo.zoomState.value ?: return false
                    val nextRatio = (zoomState.zoomRatio * detector.scaleFactor)
                        .coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
                    camera.cameraControl.setZoomRatio(nextRatio)
                    return true
                }
            },
        )
        previewView.setOnTouchListener { v, event ->
            scaleDetector.onTouchEvent(event)
            if (event.action == MotionEvent.ACTION_UP && event.pointerCount == 1 && !scaleDetector.isInProgress) {
                val factory = previewView.meteringPointFactory
                val point = factory.createPoint(event.x, event.y)
                val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                    .build()
                camera.cameraControl.startFocusAndMetering(action)
                focusRingPoint = Offset(event.x, event.y)
                v.performClick()
            }
            true
        }
    }

    DisposableEffect(lifecycleOwner, uiState.isFrontCamera, useShaderEffect) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)

        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val selector = viewModel.cameraSelector()

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val capture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build()

                val groupBuilder = UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(capture)

                previewView.viewPort?.let { groupBuilder.setViewPort(it) }

                if (useShaderEffect) {
                    val effect = com.example.beauty.RosyCameraEffect(
                        processor = viewModel.surfaceProcessor,
                        errorListener = { error ->
                            Log.e("CameraScreen", "CameraEffect error, falling back", error)
                            useShaderEffect = false
                        },
                    )
                    groupBuilder.addEffect(effect)
                }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    selector,
                    groupBuilder.build(),
                )
                imageCapture = capture
                boundCamera = camera
            } catch (e: Exception) {
                Log.e("CameraScreen", "Failed to bind CameraX use cases", e)
                if (useShaderEffect) {
                    useShaderEffect = false
                }
            }
        }

        cameraProviderFuture.addListener(listener, executor)

        onDispose {
            try {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            } catch (_: Exception) {
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier
                .fillMaxSize()
                .testTag("camera_preview"),
        )

        // Focus tap indicator ring
        focusRingPoint?.let { pt ->
            val ringPx = with(LocalDensity.current) { 64.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pt.x - ringPx / 2f).roundToInt(),
                            (pt.y - ringPx / 2f).roundToInt(),
                        )
                    }
                    .size(64.dp)
                    .border(2.dp, RosePrimaryLight, CircleShape),
            )
        }

        // Soft Pink Ring-Light Overlay
        RingLightOverlay(enabled = uiState.isRingLightOn)

        // Shutter flash pulse
        AnimatedVisibility(
            visible = uiState.showShutterFlash,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SakuraBlush.copy(alpha = 0.55f)),
            )
        }

        // Countdown overlay when 3s timer is running
        uiState.countdownRemaining?.let { seconds ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    color = StudioObsidian.copy(alpha = 0.55f),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, RosePrimaryLight),
                    modifier = Modifier.size(110.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = seconds.toString(),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 54.sp),
                            color = SakuraBlush,
                        )
                    }
                }
            }
        }

        val activePreset = remember(uiState.settings.presetId) {
            BeautyPresets.findById(uiState.settings.presetId)
        }

        StudioTopBar(
            activePreset = activePreset,
            isRingLightOn = uiState.isRingLightOn,
            isComparingRaw = uiState.isComparingRaw,
            onToggleRingLight = viewModel::toggleRingLight,
            onCompareChange = viewModel::setComparingRaw,
            onFlipCamera = viewModel::toggleCameraFacing,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SavedConfirmationBanner(
            message = uiState.savedBannerMessage,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 74.dp),
        )

        BeautyBottomStudio(
            settings = uiState.settings,
            isSlidersExpanded = uiState.isSlidersExpanded,
            isCapturing = uiState.isCapturing,
            timerSeconds = uiState.timerSeconds,
            latestPhoto = uiState.savedPhotos.firstOrNull(),
            photoCount = uiState.savedPhotos.size,
            onSelectPreset = viewModel::selectPreset,
            onToggleSliders = viewModel::toggleSliders,
            onSmoothChange = viewModel::updateSmooth,
            onFairnessChange = viewModel::updateFairness,
            onRosyPinkChange = viewModel::updateRosyPink,
            onSoftGlowChange = viewModel::updateSoftGlow,
            onResetPreset = viewModel::resetActivePreset,
            onCaptureClick = { viewModel.triggerCapture(imageCapture) },
            onToggleTimer = viewModel::toggleTimer,
            onOpenGallery = viewModel::openGallery,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun CameraPermissionGate(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        RosePrimaryDeep.copy(alpha = 0.28f),
                        StudioObsidian,
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                color = StudioSurfaceElevated,
                shape = CircleShape,
                border = BorderStroke(1.5.dp, StudioOutline),
                modifier = Modifier.size(96.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.displaySmall,
                color = IvoryText,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = if (permanentlyDenied) {
                    stringResource(R.string.permission_denied_hint)
                } else {
                    stringResource(R.string.permission_subtitle)
                },
                style = MaterialTheme.typography.bodyLarge,
                color = RoseMutedText,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(32.dp))

            Button(
                onClick = if (permanentlyDenied) onOpenSettings else onRequestPermission,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RosePrimary,
                    contentColor = StudioObsidian,
                ),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("grant_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = if (permanentlyDenied) {
                        stringResource(R.string.permission_settings_button)
                    } else {
                        stringResource(R.string.permission_enable_button)
                    },
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
