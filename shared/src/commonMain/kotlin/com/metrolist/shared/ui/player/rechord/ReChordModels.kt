/*
 * Copyright (C) 2026 ReChord / BitChord / Mochy Music / Auris Contributors
 * Modificado por DarwinSin en 2026 para Elegant
 * Modified by DarwinSin — see NOTICE and CHANGELOG.md
 * Licencia: GPL-3.0
 */

package com.metrolist.shared.ui.player.rechord

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Available Now Playing visual skins ported from ReChord's aesthetic.
 */
enum class MetroChordPlayerSkin(
    val displayName: String,
    val shortLabel: String,
) {
    /** Classic Elegant Expressive Now Playing */
    DEFAULT("Clásico", "Default"),

    /** Gold/Obsidian spinning vinyl record with center artwork label & metallic tonearm */
    VINYL("Vinilo Clásico", "Vinyl"),

    /** Edge-to-edge picture-disc vinyl with subtle translucent grooves & metallic tonearm */
    PICTURE_DISC("Disco de Arte", "Picture Disc"),

    /** Curved-arc full-bleed cover art, curved seekbar & glowing word-by-word lyrics */
    POSTER("Póster Letras", "Poster"),
    ;

    fun next(): MetroChordPlayerSkin =
        when (this) {
            DEFAULT -> VINYL
            VINYL -> PICTURE_DISC
            PICTURE_DISC -> POSTER
            POSTER -> DEFAULT
        }

    fun nextReChord(): MetroChordPlayerSkin =
        when (this) {
            VINYL -> PICTURE_DISC
            PICTURE_DISC -> POSTER
            POSTER -> VINYL
            DEFAULT -> VINYL
        }
}

/**
 * Vinyl disc surface finish options.
 */
enum class VinylDiscFinish(
    val displayName: String,
    val baseColor: Color,
    val grooveTint: Color,
    val highlightColor: Color,
) {
    GOLD(
        displayName = "Oro Metálico",
        baseColor = Color(0xFFB59A48),
        grooveTint = Color(0xFF4A3D17),
        highlightColor = Color(0xFFFFF0A8),
    ),
    OBSIDIAN(
        displayName = "Vinilo Negro",
        baseColor = Color(0xFF17171A),
        grooveTint = Color(0xFF0A0A0C),
        highlightColor = Color(0xFF8C8C96),
    ),
    CRIMSON(
        displayName = "Carmesí",
        baseColor = Color(0xFF6B212A),
        grooveTint = Color(0xFF2D0D11),
        highlightColor = Color(0xFFFFB3BC),
    ),
    VIOLET(
        displayName = "Violeta Neon",
        baseColor = Color(0xFF3E2960),
        grooveTint = Color(0xFF1A102B),
        highlightColor = Color(0xFFD9B8FF),
    ),
    AMBER(
        displayName = "Ámbar Translúcido",
        baseColor = Color(0xFF8B5E2A),
        grooveTint = Color(0xFF3B260F),
        highlightColor = Color(0xFFFFDCA8),
    ),
    MATTE_BLACK(
        displayName = "Negro Mate",
        baseColor = Color(0xFF101114),
        grooveTint = Color(0xFF060708),
        highlightColor = Color(0xFF3C3F47),
    ),
    DYNAMIC_COVER(
        displayName = "Color de Carátula",
        baseColor = Color(0xFF28241C),
        grooveTint = Color(0xFF0D0C09),
        highlightColor = Color(0xFFE8C882),
    ),
    ;

    fun resolveColors(seedColor: Color): Triple<Color, Color, Color> =
        if (this == DYNAMIC_COVER && seedColor != Color.Unspecified && seedColor.alpha >= 0.1f) {
            Triple(
                lerp(Color(0xFF16161A), seedColor, 0.58f),
                lerp(Color(0xFF08080A), seedColor, 0.28f),
                lerp(seedColor, Color(0xFFFFF2D6), 0.48f),
            )
        } else {
            Triple(baseColor, grooveTint, highlightColor)
        }
}

/**
 * Dynamic palette derived from album artwork to tint the entire ReChord chrome.
 */
@Immutable
data class ReChordPalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surfaceButton: Color,
    val accent: Color,
    val accentSoft: Color,
    val onBackground: Color,
    val onBackgroundMuted: Color,
    val posterTintOverlay: Color,
) {
    companion object {
        fun fromSeed(seedColor: Color): ReChordPalette {
            val obsidianBase = Color(0xFF090A0D)
            val champagneGold = Color(0xFFE8C882)
            val safeSeed =
                if (seedColor == Color.Unspecified || seedColor.alpha < 0.1f) {
                    champagneGold
                } else {
                    seedColor
                }
            // Rich per-song cover tint anchored firmly to Elegant's Obsidian & Gold identity
            val deepBg = lerp(obsidianBase, safeSeed, 0.44f)
            val bottomBg = lerp(obsidianBase, safeSeed, 0.18f)
            val buttonFill = lerp(Color(0xFF1A1B20), safeSeed, 0.28f).copy(alpha = 0.86f)
            val accent = lerp(safeSeed, champagneGold, 0.52f)
            val accentSoft = lerp(safeSeed, Color(0xFFF3E2B8), 0.38f)
            return ReChordPalette(
                backgroundTop = deepBg,
                backgroundBottom = bottomBg,
                surfaceButton = buttonFill,
                accent = accent,
                accentSoft = accentSoft,
                onBackground = Color(0xFFF7F2E8),
                onBackgroundMuted = Color(0xFFF7F2E8).copy(alpha = 0.64f),
                posterTintOverlay = lerp(Color(0xFF121216), safeSeed, 0.42f),
            )
        }
    }
}

/**
 * Live audio stream & pipeline diagnostics displayed beneath the track title and
 * inside the Audio Pipeline modal.
 */
@Immutable
data class AudioPipelineInfo(
    val source: String = "YouTube Music (InnerTubeX)",
    val format: String = "OPUS",
    val bitDepth: Int = 24,
    val sampleRateHz: Int = 48_000,
    val bitrateKbps: Int = 256,
    val channelsLabel: String = "Estéreo",
    val decoderName: String = "c2.android.opus.decoder",
    val decoderFormat: String = "Float32",
    val resamplerStatus: String = "Handled by Android · 48 kHz",
    val outputDeviceLabel: String = "This phone",
    val outputBadge: String = "High-Precision Audio",
    val fidelityScore: Int = 92,
    val qualityTitle: String = "High Quality",
    val qualitySubtitle: String = "Lossless-grade pipeline · Handled by Android",
    val losslessBadgeText: String = "Audio de alta fidelidad",
    val isLossless: Boolean = false,
    val isLiveRadio: Boolean = false,
) {
    val pcmDataRateKbps: Int
        get() = ((sampleRateHz.toLong() * bitDepth * 2) / 1000L).toInt()

    val sampleRateLabel: String
        get() {
            val khz = sampleRateHz / 1000.0
            return if (khz % 1.0 == 0.0) "${khz.toInt()} kHz" else "$khz kHz"
        }

    val compactMetadataLine: String
        get() =
            if (isLiveRadio) {
                "RADIO EN VIVO · $format · $bitrateKbps kbps · $channelsLabel"
            } else {
                "$format · $bitDepth bits · $sampleRateLabel · $bitrateKbps kbps · $channelsLabel"
            }
}
