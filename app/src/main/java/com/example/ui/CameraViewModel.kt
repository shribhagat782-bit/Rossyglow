package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.beauty.BeautyPreferencesRepository
import com.example.beauty.BeautyPreset
import com.example.beauty.BeautyPresets
import com.example.beauty.BeautySettings
import com.example.beauty.BeautySurfaceProcessor
import com.example.beauty.OffscreenBeautyRenderer
import com.example.storage.PhotoStorageRepository
import com.example.storage.SavedPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ActiveDestination {
    Camera,
    Gallery,
}

data class CameraUiState(
    val settings: BeautySettings = BeautyPresets.SAKURA_PINK.toSettings(),
    val isFrontCamera: Boolean = true,
    val isRingLightOn: Boolean = false,
    val isSlidersExpanded: Boolean = false,
    val isComparingRaw: Boolean = false,
    val timerSeconds: Int = 0, // 0 or 3
    val countdownRemaining: Int? = null,
    val isCapturing: Boolean = false,
    val showShutterFlash: Boolean = false,
    val savedBannerMessage: String? = null,
    val errorMessage: String? = null,
    val savedPhotos: List<SavedPhoto> = emptyList(),
    val destination: ActiveDestination = ActiveDestination.Camera,
    val selectedGalleryIndex: Int? = null,
)

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "CameraViewModel"
    }

    private val prefsRepo = BeautyPreferencesRepository(application)
    private val storageRepo = PhotoStorageRepository(application)

    val surfaceProcessor = BeautySurfaceProcessor()

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var saveJob: Job? = null
    private var bannerJob: Job? = null
    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            val savedSettings = prefsRepo.beautySettingsFlow.first()
            _uiState.update { it.copy(settings = savedSettings) }
            surfaceProcessor.updateSettings(savedSettings)
        }
        refreshGallery()
    }

    fun refreshGallery() {
        viewModelScope.launch {
            val photos = storageRepo.loadSavedPhotos()
            _uiState.update { it.copy(savedPhotos = photos) }
        }
    }

    fun selectPreset(preset: BeautyPreset) {
        val next = preset.toSettings()
        applySettings(next)
    }

    fun updateSmooth(value: Float) {
        applySettings(_uiState.value.settings.copy(smooth = value))
    }

    fun updateFairness(value: Float) {
        applySettings(_uiState.value.settings.copy(fairness = value))
    }

    fun updateRosyPink(value: Float) {
        applySettings(_uiState.value.settings.copy(rosyPink = value))
    }

    fun updateSoftGlow(value: Float) {
        applySettings(_uiState.value.settings.copy(softGlow = value))
    }

    fun resetActivePreset() {
        val preset = BeautyPresets.findById(_uiState.value.settings.presetId)
        applySettings(preset.toSettings())
    }

    private fun applySettings(settings: BeautySettings) {
        val clamped = settings.clamped()
        _uiState.update { it.copy(settings = clamped) }
        surfaceProcessor.updateSettings(clamped)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(180)
            prefsRepo.saveSettings(clamped)
        }
    }

    fun toggleSliders() {
        _uiState.update { it.copy(isSlidersExpanded = !it.isSlidersExpanded) }
    }

    fun toggleCameraFacing() {
        _uiState.update { it.copy(isFrontCamera = !it.isFrontCamera) }
    }

    fun toggleRingLight() {
        _uiState.update { it.copy(isRingLightOn = !it.isRingLightOn) }
    }

    fun toggleTimer() {
        _uiState.update { state ->
            state.copy(timerSeconds = if (state.timerSeconds == 0) 3 else 0)
        }
    }

    fun setComparingRaw(comparing: Boolean) {
        _uiState.update { it.copy(isComparingRaw = comparing) }
        surfaceProcessor.setCompareRaw(comparing)
    }

    fun openGallery() {
        refreshGallery()
        _uiState.update {
            it.copy(
                destination = ActiveDestination.Gallery,
                selectedGalleryIndex = null,
            )
        }
    }

    fun closeGallery() {
        _uiState.update {
            it.copy(
                destination = ActiveDestination.Camera,
                selectedGalleryIndex = null,
            )
        }
    }

    fun selectGalleryPhoto(index: Int?) {
        _uiState.update { it.copy(selectedGalleryIndex = index) }
    }

    fun deletePhoto(photo: SavedPhoto) {
        viewModelScope.launch {
            val deleted = storageRepo.deletePhoto(photo)
            if (deleted) {
                val updated = storageRepo.loadSavedPhotos()
                _uiState.update { state ->
                    val currentIdx = state.selectedGalleryIndex
                    val nextIdx = when {
                        updated.isEmpty() -> null
                        currentIdx == null -> null
                        currentIdx >= updated.size -> updated.lastIndex
                        else -> currentIdx
                    }
                    state.copy(savedPhotos = updated, selectedGalleryIndex = nextIdx)
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun triggerCapture(imageCapture: ImageCapture?) {
        val state = _uiState.value
        if (state.isCapturing || imageCapture == null) return

        if (state.countdownRemaining != null) {
            countdownJob?.cancel()
            _uiState.update { it.copy(countdownRemaining = null) }
            return
        }

        if (state.timerSeconds > 0) {
            countdownJob = viewModelScope.launch {
                for (sec in state.timerSeconds downTo 1) {
                    _uiState.update { it.copy(countdownRemaining = sec) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownRemaining = null) }
                executeCapture(imageCapture)
            }
        } else {
            executeCapture(imageCapture)
        }
    }

    private fun executeCapture(imageCapture: ImageCapture) {
        val currentSettings = _uiState.value.settings
        val mirrorFront = _uiState.value.isFrontCamera
        val mainExecutor = ContextCompat.getMainExecutor(getApplication())

        _uiState.update { it.copy(isCapturing = true, showShutterFlash = true) }

        viewModelScope.launch {
            delay(160)
            _uiState.update { it.copy(showShutterFlash = false) }
        }

        imageCapture.takePicture(
            mainExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    viewModelScope.launch {
                        val savedPhoto = processAndSave(image, currentSettings, mirrorFront)
                        if (savedPhoto != null) {
                            _uiState.update { state ->
                                state.copy(
                                    isCapturing = false,
                                    savedPhotos = listOf(savedPhoto) + state.savedPhotos.filterNot { it.uri == savedPhoto.uri },
                                )
                            }
                            showSavedBanner("Saved to Gallery")
                        } else {
                            _uiState.update {
                                it.copy(
                                    isCapturing = false,
                                    errorMessage = "Could not save photo. Please try again.",
                                )
                            }
                        }
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Log.e(TAG, "Photo capture failed", exception)
                    _uiState.update {
                        it.copy(
                            isCapturing = false,
                            errorMessage = "Capture failed: ${exception.message ?: "Unknown error"}",
                        )
                    }
                }
            },
        )
    }

    private suspend fun processAndSave(
        image: ImageProxy,
        settings: BeautySettings,
        mirrorHorizontally: Boolean,
    ): SavedPhoto? = withContext(Dispatchers.Default) {
        var rawBitmap: Bitmap? = null
        var orientedBitmap: Bitmap? = null
        var beautifiedBitmap: Bitmap? = null
        try {
            rawBitmap = image.toBitmap()
            val rotation = image.imageInfo.rotationDegrees
            image.close()

            orientedBitmap = if (rotation != 0 || mirrorHorizontally) {
                val matrix = Matrix().apply {
                    if (rotation != 0) postRotate(rotation.toFloat())
                    if (mirrorHorizontally) postScale(-1f, 1f)
                }
                Bitmap.createBitmap(
                    rawBitmap,
                    0,
                    0,
                    rawBitmap.width,
                    rawBitmap.height,
                    matrix,
                    true,
                )
            } else {
                rawBitmap
            }

            if (orientedBitmap !== rawBitmap) {
                rawBitmap.recycle()
                rawBitmap = null
            }

            beautifiedBitmap = OffscreenBeautyRenderer.processBitmap(orientedBitmap, settings)
            if (beautifiedBitmap !== orientedBitmap) {
                orientedBitmap.recycle()
                orientedBitmap = null
            }

            storageRepo.saveBitmap(beautifiedBitmap)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to process and save captured photo", e)
            runCatching { image.close() }
            null
        } finally {
            rawBitmap?.let { if (!it.isRecycled) it.recycle() }
            orientedBitmap?.let { if (!it.isRecycled) it.recycle() }
            beautifiedBitmap?.let { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun showSavedBanner(message: String) {
        _uiState.update { it.copy(savedBannerMessage = message) }
        bannerJob?.cancel()
        bannerJob = viewModelScope.launch {
            delay(2000L)
            _uiState.update { it.copy(savedBannerMessage = null) }
        }
    }

    fun cameraSelector(): CameraSelector =
        if (_uiState.value.isFrontCamera) {
            CameraSelector.DEFAULT_FRONT_CAMERA
        } else {
            CameraSelector.DEFAULT_BACK_CAMERA
        }

    override fun onCleared() {
        super.onCleared()
        surfaceProcessor.release()
    }
}
