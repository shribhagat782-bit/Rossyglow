package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.ActiveDestination
import com.example.ui.CameraViewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.theme.RosyGlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            RosyGlowTheme {
                val cameraViewModel: CameraViewModel = viewModel()
                val uiState by cameraViewModel.uiState.collectAsStateWithLifecycle()

                when (uiState.destination) {
                    ActiveDestination.Camera -> {
                        CameraScreen(
                            uiState = uiState,
                            viewModel = cameraViewModel,
                        )
                    }
                    ActiveDestination.Gallery -> {
                        GalleryScreen(
                            photos = uiState.savedPhotos,
                            selectedIndex = uiState.selectedGalleryIndex,
                            onSelectPhoto = cameraViewModel::selectGalleryPhoto,
                            onDeletePhoto = cameraViewModel::deletePhoto,
                            onBackToCamera = cameraViewModel::closeGallery,
                        )
                    }
                }
            }
        }
    }
}
