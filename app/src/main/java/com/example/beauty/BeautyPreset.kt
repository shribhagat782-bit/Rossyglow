package com.example.beauty

import androidx.compose.runtime.Immutable

@Immutable
data class BeautySettings(
    val presetId: String = BeautyPresets.SAKURA_PINK.id,
    val smooth: Float = BeautyPresets.SAKURA_PINK.smooth,
    val fairness: Float = BeautyPresets.SAKURA_PINK.fairness,
    val rosyPink: Float = BeautyPresets.SAKURA_PINK.rosyPink,
    val softGlow: Float = BeautyPresets.SAKURA_PINK.softGlow,
) {
    fun clamped(): BeautySettings = copy(
        smooth = smooth.coerceIn(0f, 1f),
        fairness = fairness.coerceIn(0f, 1f),
        rosyPink = rosyPink.coerceIn(0f, 1f),
        softGlow = softGlow.coerceIn(0f, 1f),
    )
}

@Immutable
data class BeautyPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val smooth: Float,
    val fairness: Float,
    val rosyPink: Float,
    val softGlow: Float,
) {
    fun toSettings(): BeautySettings = BeautySettings(
        presetId = id,
        smooth = smooth,
        fairness = fairness,
        rosyPink = rosyPink,
        softGlow = softGlow,
    )
}

object BeautyPresets {
    val SAKURA_PINK = BeautyPreset(
        id = "sakura_pink",
        label = "Sakura Pink",
        subtitle = "Rosy fair glow",
        smooth = 0.74f,
        fairness = 0.66f,
        rosyPink = 0.80f,
        softGlow = 0.46f,
    )

    val PORCELAIN = BeautyPreset(
        id = "porcelain",
        label = "Porcelain",
        subtitle = "Milky bright",
        smooth = 0.80f,
        fairness = 0.84f,
        rosyPink = 0.54f,
        softGlow = 0.50f,
    )

    val PEACH_BLUSH = BeautyPreset(
        id = "peach_blush",
        label = "Peach Rose",
        subtitle = "Warm blush",
        smooth = 0.66f,
        fairness = 0.56f,
        rosyPink = 0.68f,
        softGlow = 0.40f,
    )

    val VELVET_SILK = BeautyPreset(
        id = "velvet_silk",
        label = "Velvet Silk",
        subtitle = "Ultra smooth",
        smooth = 0.90f,
        fairness = 0.62f,
        rosyPink = 0.65f,
        softGlow = 0.58f,
    )

    val NATURAL = BeautyPreset(
        id = "natural",
        label = "Natural",
        subtitle = "Soft touch",
        smooth = 0.42f,
        fairness = 0.35f,
        rosyPink = 0.40f,
        softGlow = 0.24f,
    )

    val ALL: List<BeautyPreset> = listOf(
        SAKURA_PINK,
        PORCELAIN,
        PEACH_BLUSH,
        VELVET_SILK,
        NATURAL,
    )

    fun findById(id: String): BeautyPreset =
        ALL.firstOrNull { it.id == id } ?: SAKURA_PINK
}
