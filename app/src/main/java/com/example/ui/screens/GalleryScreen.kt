package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.storage.SavedPhoto
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RoseMutedText
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun GalleryScreen(
    photos: List<SavedPhoto>,
    selectedIndex: Int?,
    onSelectPhoto: (Int?) -> Unit,
    onDeletePhoto: (SavedPhoto) -> Unit,
    onBackToCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        if (selectedIndex != null) {
            onSelectPhoto(null)
        } else {
            onBackToCamera()
        }
    }

    if (selectedIndex != null && photos.isNotEmpty()) {
        FullscreenPhotoViewer(
            photos = photos,
            initialIndex = selectedIndex.coerceIn(0, photos.lastIndex),
            onClose = { onSelectPhoto(null) },
            onDeletePhoto = onDeletePhoto,
            modifier = modifier,
        )
    } else {
        GalleryGridContent(
            photos = photos,
            onPhotoClick = { index -> onSelectPhoto(index) },
            onBackToCamera = onBackToCamera,
            modifier = modifier,
        )
    }
}

@Composable
private fun GalleryGridContent(
    photos: List<SavedPhoto>,
    onPhotoClick: (Int) -> Unit,
    onBackToCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = StudioObsidian,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = onBackToCamera,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("gallery_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = IvoryText,
                    )
                }
                Text(
                    text = stringResource(R.string.gallery_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = IvoryText,
                )
            }
        },
    ) { innerPadding ->
        if (photos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        color = StudioSurfaceElevated,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier.size(80.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                                tint = RosePrimaryLight,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.gallery_empty_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = IvoryText,
                    )
                    Text(
                        text = stringResource(R.string.gallery_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoseMutedText,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = onBackToCamera,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RosePrimary,
                            contentColor = StudioObsidian,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.testTag("empty_gallery_camera_button"),
                    ) {
                        Text("Take a Photo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                itemsIndexed(photos, key = { _, item -> item.uri.toString() }) { index, photo ->
                    AsyncImage(
                        model = photo.uri,
                        contentDescription = photo.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioSurface)
                            .border(1.dp, StudioOutline, RoundedCornerShape(14.dp))
                            .clickable { onPhotoClick(index) }
                            .testTag("gallery_photo_$index"),
                    )
                }
            }
        }
    }
}

@Composable
private fun FullscreenPhotoViewer(
    photos: List<SavedPhoto>,
    initialIndex: Int,
    onClose: () -> Unit,
    onDeletePhoto: (SavedPhoto) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { photos.size }
    var photoToDelete by remember { mutableStateOf<SavedPhoto?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioObsidian),
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            val photo = photos[page]
            AsyncImage(
                model = photo.uri,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top close bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onClose,
                color = StudioGlass,
                shape = CircleShape,
                border = BorderStroke(1.dp, StudioOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("viewer_back_button"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = IvoryText,
                    )
                }
            }

            Surface(
                color = StudioGlass,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, StudioOutline),
            ) {
                Text(
                    text = "${pagerState.currentPage + 1} / ${photos.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }

        // Bottom share & delete bar
        val activePhoto = photos.getOrNull(pagerState.currentPage)
        if (activePhoto != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = StudioGlass,
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/jpeg"
                                    putExtra(Intent.EXTRA_STREAM, activePhoto.uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Share RosyGlow Photo"),
                                )
                            },
                            modifier = Modifier.testTag("share_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.action_share),
                                tint = RosePrimaryLight,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_share),
                                style = MaterialTheme.typography.labelLarge,
                                color = IvoryText,
                            )
                        }

                        TextButton(
                            onClick = { photoToDelete = activePhoto },
                            modifier = Modifier.testTag("delete_photo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = RosePrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.action_delete),
                                style = MaterialTheme.typography.labelLarge,
                                color = RosePrimary,
                            )
                        }
                    }
                }
            }
        }
    }

    photoToDelete?.let { pendingDelete ->
        AlertDialog(
            onDismissRequest = { photoToDelete = null },
            containerColor = StudioSurfaceElevated,
            title = {
                Text(
                    text = stringResource(R.string.delete_photo_title),
                    color = IvoryText,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_photo_message),
                    color = RoseMutedText,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePhoto(pendingDelete)
                        photoToDelete = null
                    },
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_delete),
                        color = RosePrimary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { photoToDelete = null }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        color = IvoryText,
                    )
                }
            },
        )
    }
}
