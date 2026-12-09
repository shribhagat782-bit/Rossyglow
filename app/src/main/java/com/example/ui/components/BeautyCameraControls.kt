package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.beauty.BeautyPreset
import com.example.beauty.BeautyPresets
import com.example.beauty.BeautySettings
import com.example.storage.SavedPhoto
import com.example.ui.theme.IvoryText
import com.example.ui.theme.RingLightPink
import com.example.ui.theme.RoseGoldAccent
import com.example.ui.theme.RoseMutedText
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.RosePrimaryDeep
import com.example.ui.theme.RosePrimaryLight
import com.example.ui.theme.SakuraBlush
import com.example.ui.theme.StudioGlass
import com.example.ui.theme.StudioGlassLight
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.SuccessMint
import kotlin.math.roundToInt

@Composable
fun RingLightOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = enabled,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val borderThickness = size.minDimension * 0.085f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        RingLightPink.copy(alpha = 0.25f),
                        RingLightPink.copy(alpha = 0.72f),
                    ),
                    radius = size.maxDimension * 0.62f,
                ),
            )
            drawRect(
                color = RingLightPink.copy(alpha = 0.45f),
                style = Stroke(width = borderThickness),
            )
        }
    }
}

@Composable
fun StudioTopBar(
    activePreset: BeautyPreset,
    isRingLightOn: Boolean,
    isComparingRaw: Boolean,
    onToggleRingLight: () -> Unit,
    onCompareChange: (Boolean) -> Unit,
    onFlipCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            color = StudioGlass,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, StudioOutline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = RosePrimaryLight,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = IvoryText,
                )
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(RosePrimary),
                )
                Text(
                    text = if (isComparingRaw) {
                        stringResource(R.string.comparing_original)
                    } else {
                        activePreset.label
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isComparingRaw) RoseGoldAccent else RosePrimaryLight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StudioGlassIconButton(
                onClick = onToggleRingLight,
                active = isRingLightOn,
                contentDescription = stringResource(R.string.cd_ring_light),
                modifier = Modifier.testTag("ring_light_button"),
            ) {
                Icon(
                    imageVector = if (isRingLightOn) Icons.Rounded.LightMode else Icons.Outlined.LightMode,
                    contentDescription = stringResource(R.string.cd_ring_light),
                    tint = if (isRingLightOn) RingLightPink else IvoryText,
                    modifier = Modifier.size(20.dp),
                )
            }

            // Press and hold to preview original raw camera feed
            Surface(
                color = if (isComparingRaw) RosePrimaryDeep.copy(alpha = 0.85f) else StudioGlass,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (isComparingRaw) RosePrimary else StudioOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("compare_button")
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                onCompareChange(true)
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    onCompareChange(false)
                                }
                            },
                        )
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Compare,
                        contentDescription = stringResource(R.string.cd_compare),
                        tint = IvoryText,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            StudioGlassIconButton(
                onClick = onFlipCamera,
                active = false,
                contentDescription = stringResource(R.string.cd_flip_camera),
                modifier = Modifier.testTag("flip_camera_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.FlipCameraAndroid,
                    contentDescription = stringResource(R.string.cd_flip_camera),
                    tint = IvoryText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun StudioGlassIconButton(
    onClick: () -> Unit,
    active: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (active) RosePrimaryDeep.copy(alpha = 0.85f) else StudioGlass,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (active) RosePrimary else StudioOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}

@Composable
fun SavedConfirmationBanner(
    message: String?,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier,
    ) {
        Surface(
            color = StudioGlass,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, SuccessMint.copy(alpha = 0.55f)),
            tonalElevation = 4.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = SuccessMint,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = IvoryText,
                )
            }
        }
    }
}

@Composable
fun BeautyBottomStudio(
    settings: BeautySettings,
    isSlidersExpanded: Boolean,
    isCapturing: Boolean,
    timerSeconds: Int,
    latestPhoto: SavedPhoto?,
    photoCount: Int,
    onSelectPreset: (BeautyPreset) -> Unit,
    onToggleSliders: () -> Unit,
    onSmoothChange: (Float) -> Unit,
    onFairnessChange: (Float) -> Unit,
    onRosyPinkChange: (Float) -> Unit,
    onSoftGlowChange: (Float) -> Unit,
    onResetPreset: () -> Unit,
    onCaptureClick: () -> Unit,
    onToggleTimer: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        StudioObsidian.copy(alpha = 0.65f),
                        StudioObsidian.copy(alpha = 0.92f),
                    ),
                ),
            )
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = isSlidersExpanded,
                enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                    expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                exit = fadeOut() + shrinkVertically(),
            ) {
                BeautySlidersPanel(
                    settings = settings,
                    onSmoothChange = onSmoothChange,
                    onFairnessChange = onFairnessChange,
                    onRosyPinkChange = onRosyPinkChange,
                    onSoftGlowChange = onSoftGlowChange,
                    onResetPreset = onResetPreset,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            PresetRibbon(
                activePresetId = settings.presetId,
                isSlidersExpanded = isSlidersExpanded,
                onSelectPreset = onSelectPreset,
                onToggleSliders = onToggleSliders,
                modifier = Modifier.padding(top = 6.dp, bottom = 14.dp),
            )

            CaptureDock(
                isCapturing = isCapturing,
                timerSeconds = timerSeconds,
                latestPhoto = latestPhoto,
                photoCount = photoCount,
                onCaptureClick = onCaptureClick,
                onToggleTimer = onToggleTimer,
                onOpenGallery = onOpenGallery,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
    }
}

@Composable
private fun BeautySlidersPanel(
    settings: BeautySettings,
    onSmoothChange: (Float) -> Unit,
    onFairnessChange: (Float) -> Unit,
    onRosyPinkChange: (Float) -> Unit,
    onSoftGlowChange: (Float) -> Unit,
    onResetPreset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = StudioGlass,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, StudioOutline),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Beauty Touch-Up",
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                )
                TextButton(
                    onClick = onResetPreset,
                    modifier = Modifier.testTag("reset_preset_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.RestartAlt,
                        contentDescription = null,
                        tint = RosePrimaryLight,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelMedium,
                        color = RosePrimaryLight,
                    )
                }
            }

            BeautySliderRow(
                label = "Smooth Skin",
                value = settings.smooth,
                onValueChange = onSmoothChange,
                tag = "slider_smooth",
            )
            BeautySliderRow(
                label = "Fairness",
                value = settings.fairness,
                onValueChange = onFairnessChange,
                tag = "slider_fairness",
            )
            BeautySliderRow(
                label = "Rosy Pink",
                value = settings.rosyPink,
                onValueChange = onRosyPinkChange,
                tag = "slider_rosy_pink",
            )
            BeautySliderRow(
                label = "Soft Glow",
                value = settings.softGlow,
                onValueChange = onSoftGlowChange,
                tag = "slider_soft_glow",
            )
        }
    }
}

@Composable
private fun BeautySliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = RoseMutedText,
            modifier = Modifier.width(86.dp),
            maxLines = 1,
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = SakuraBlush,
                activeTrackColor = RosePrimary,
                inactiveTrackColor = StudioGlassLight,
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag),
        )
        Text(
            text = "${(value * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = IvoryText,
            modifier = Modifier.width(38.dp),
        )
    }
}

@Composable
private fun PresetRibbon(
    activePresetId: String,
    isSlidersExpanded: Boolean,
    onSelectPreset: (BeautyPreset) -> Unit,
    onToggleSliders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onToggleSliders,
            color = if (isSlidersExpanded) RosePrimary else StudioGlass,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, if (isSlidersExpanded) RosePrimaryLight else StudioOutline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("tune_sliders_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = if (isSlidersExpanded) Icons.Rounded.Tune else Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.cd_tune),
                    tint = if (isSlidersExpanded) StudioObsidian else RosePrimaryLight,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Tune",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSlidersExpanded) StudioObsidian else IvoryText,
                )
            }
        }

        BeautyPresets.ALL.forEach { preset ->
            val selected = preset.id == activePresetId
            Surface(
                onClick = { onSelectPreset(preset) },
                color = if (selected) SakuraBlush else StudioGlass,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selected) RosePrimary else StudioOutline,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("preset_chip_${preset.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = RosePrimaryDeep,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) StudioObsidian else IvoryText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptureDock(
    isCapturing: Boolean,
    timerSeconds: Int,
    latestPhoto: SavedPhoto?,
    photoCount: Int,
    onCaptureClick: () -> Unit,
    onToggleTimer: () -> Unit,
    onOpenGallery: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shutterInteraction = remember { MutableInteractionSource() }
    val isPressed by shutterInteraction.collectIsPressedAsState()
    val shutterScale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "shutter_scale",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Gallery thumbnail button
        Box(
            modifier = Modifier
                .size(56.dp)
                .testTag("gallery_button")
                .clip(RoundedCornerShape(16.dp))
                .background(StudioGlass)
                .border(1.5.dp, RosePrimaryLight.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenGallery),
            contentAlignment = Alignment.Center,
        ) {
            if (latestPhoto != null) {
                AsyncImage(
                    model = latestPhoto.uri,
                    contentDescription = stringResource(R.string.cd_gallery),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (photoCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioObsidian.copy(alpha = 0.75f))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    ) {
                        Text(
                            text = photoCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryText,
                        )
                    }
                }
            } else {
                Icon(
                    imageVector = Icons.Outlined.PhotoLibrary,
                    contentDescription = stringResource(R.string.cd_gallery),
                    tint = RosePrimaryLight,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Signature Rose-Gold Shutter Button
        Box(
            modifier = Modifier
                .size(82.dp)
                .testTag("shutter_button")
                .clip(CircleShape)
                .clickable(
                    interactionSource = shutterInteraction,
                    indication = null,
                    enabled = !isCapturing,
                    onClick = onCaptureClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .border(
                        width = 3.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(SakuraBlush, RosePrimary, RoseGoldAccent),
                        ),
                        shape = CircleShape,
                    ),
            )
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .scale(shutterScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(IvoryText, SakuraBlush, RosePrimaryLight),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (isCapturing) {
                    CircularProgressIndicator(
                        color = RosePrimaryDeep,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        // 3s Countdown Timer Toggle
        Surface(
            onClick = onToggleTimer,
            color = if (timerSeconds > 0) RosePrimaryDeep.copy(alpha = 0.85f) else StudioGlass,
            shape = CircleShape,
            border = BorderStroke(1.dp, if (timerSeconds > 0) RosePrimary else StudioOutline),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(56.dp)
                .testTag("timer_button"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (timerSeconds > 0) Icons.Rounded.Timer else Icons.Outlined.Timer,
                    contentDescription = stringResource(R.string.cd_timer),
                    tint = if (timerSeconds > 0) SakuraBlush else IvoryText,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (timerSeconds > 0) "${timerSeconds}s" else "Off",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (timerSeconds > 0) SakuraBlush else RoseMutedText,
                )
            }
        }
    }
}
