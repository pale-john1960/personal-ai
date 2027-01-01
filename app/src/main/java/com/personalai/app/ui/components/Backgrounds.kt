package com.personalai.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers

/**
 * How much of the theme artwork shows behind the app's screens. Text sits on
 * opaque surfaces in every mode; the mode only decides what is visible
 * around them. Persisted by id in DataStore ([AppSettings.backgroundMode]).
 *
 * - [ARTWORK] — full artwork with an adaptive scrim (the classic look).
 * - [SOFT] — the artwork is a faint tint under a strong scrim: the theme
 *   still shows, but even busy illustrations never fight the text.
 * - [NONE] — no artwork at all; the flat theme colour. The most legible.
 */
enum class BackgroundMode(
    val id: String,
    val icon: ImageVector,
    /** Opacity of the screen-wide artwork (0 = not drawn). */
    val artworkAlpha: Float,
    /** Scrim over the screen-wide artwork: top / middle / bottom. */
    val scrimTop: Float,
    val scrimMid: Float,
    /** Opacity of a companion's own chat backdrop. */
    val chatArtworkAlpha: Float,
    /** Flat scrim over the chat backdrop. */
    val chatScrim: Float,
) {
    ARTWORK("artwork", Icons.Rounded.Image, 0.85f, 0.90f, 0.74f, 0.38f, 0.42f),
    SOFT("soft", Icons.Rounded.Layers, 0.35f, 0.94f, 0.86f, 0.20f, 0.70f),
    NONE("none", Icons.Rounded.BrokenImage, 0f, 1f, 1f, 0f, 1f),
    ;

    val drawsArtwork: Boolean get() = artworkAlpha > 0f

    companion object {
        fun byId(id: String?): BackgroundMode = entries.firstOrNull { it.id == id } ?: ARTWORK
    }
}

/** The scrim gradient drawn over the screen-wide artwork. */
@Composable
internal fun Modifier.backgroundScrim(mode: BackgroundMode, base: Color): Modifier =
    background(
        Brush.verticalGradient(
            listOf(
                base.copy(alpha = mode.scrimTop),
                base.copy(alpha = mode.scrimMid),
                base.copy(alpha = mode.scrimTop),
            )
        )
    )

/** Faint theme artwork behind content (chat screen ambience). In [BackgroundMode.NONE]
 *  nothing is drawn, so the chat sits on the flat theme colour. */
@Composable
fun FaintArtworkBackground(
    asset: String?,
    modifier: Modifier = Modifier,
    mode: BackgroundMode = BackgroundMode.ARTWORK,
) {
    if (asset == null || !mode.drawsArtwork) return
    Box(modifier.fillMaxSize()) {
        ArtworkImage(
            asset = asset,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .alpha(mode.chatArtworkAlpha),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.material3.MaterialTheme.colorScheme.background
                        .copy(alpha = mode.chatScrim)
                )
        )
    }
}
