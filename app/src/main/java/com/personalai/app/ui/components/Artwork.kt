package com.personalai.app.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.personalai.app.ui.theme.LocalThemeSpec
import com.personalai.app.ui.theme.avatarColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dependency-free artwork loader for the bundled WebP illustrations in
 * `assets/artwork/` (and absolute file paths for generated images).
 * Decodes off the main thread and caches painters per path.
 */
private val artworkCache = java.util.concurrent.ConcurrentHashMap<String, BitmapPainter>()

suspend fun loadArtworkPainter(context: Context, path: String): BitmapPainter? =
    withContext(Dispatchers.IO) {
        artworkCache[path]?.let { return@withContext it }
        val bitmap = runCatching {
            if (path.startsWith("/")) {
                // Downsample large photos so a 12 MP attachment cannot OOM
                // the app while it is only shown as a thumbnail.
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(path, bounds)
                var sample = 1
                while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) {
                    sample *= 2
                }
                BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
            } else {
                context.assets.open("artwork/$path").use { BitmapFactory.decodeStream(it) }
            }
        }.getOrNull() ?: return@withContext null
        val painter = BitmapPainter(bitmap.asImageBitmap())
        artworkCache[path] = painter
        painter
    }

@Composable
fun ArtworkImage(
    asset: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable () -> Unit = { },
) {
    val context = LocalContext.current
    var painter by remember(asset) { mutableStateOf<Painter?>(null) }
    LaunchedEffect(asset) {
        if (asset != null) painter = loadArtworkPainter(context, asset)
    }
    Box(modifier) {
        if (painter != null) {
            Image(
                painter = painter!!,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale,
            )
        } else {
            fallback()
        }
    }
}

/** Circular persona avatar: bundled portrait if present, else a coloured
 *  initial disc. Used everywhere a persona appears. */
@Composable
fun PersonaAvatar(
    name: String,
    avatarAsset: String?,
    colorIndex: Int = 0,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
    borderWidth: Dp = 0.dp,
) {
    val spec = LocalThemeSpec.current
    val color = avatarColor(colorIndex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(borderWidth, spec.gold.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarAsset != null) {
            ArtworkImage(
                asset = avatarAsset,
                contentDescription = "$name avatar",
                modifier = Modifier.fillMaxSize(),
                fallback = { InitialAvatarContent(name, color) },
            )
        } else {
            InitialAvatarContent(name, color)
        }
    }
}

@Composable
private fun InitialAvatarContent(name: String, color: Color) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(color.copy(alpha = 0.9f), color.copy(alpha = 0.55f)))
            ),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Text(
            text = name.take(1).uppercase().ifEmpty { "?" },
            color = Color.White,
            fontWeight = FontWeight.Bold,
        )
    }
}
