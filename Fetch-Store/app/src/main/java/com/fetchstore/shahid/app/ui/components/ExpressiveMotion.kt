package com.fetchstore.shahid.app.ui.components

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun Modifier.springClick(
    enabled: Boolean = true,
    animate: Boolean = true,
    hapticsEnabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (pressed && animate) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "springClickScale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = {
                if (hapticsEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

fun segmentedCardShape(index: Int, total: Int): Shape {
    if (total <= 1) return RoundedCornerShape(24.dp)
    return when (index) {
        0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

/**
 * Silky-smooth Material 3 Capsule Gradient Download Progress Bar with animated live sheen.
 */
@Composable
fun ExpressiveWavyProgress(
    progress: Float,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(10.dp),
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    animate: Boolean = true
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "smoothProgress"
    )
    val transition = rememberInfiniteTransition(label = "barSheen")
    val sheenX by transition.animateFloat(
        initialValue = -200f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheenX"
    )

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (animatedProgress > 0.005f) {
            val fillBrush = if (animate) {
                Brush.linearGradient(
                    colors = listOf(
                        color,
                        color.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.45f),
                        color
                    ),
                    start = Offset(sheenX, 0f),
                    end = Offset(sheenX + 260f, 40f)
                )
            } else {
                Brush.horizontalGradient(listOf(color, color))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fillBrush)
            )
        } else if (animate) {
            // Indeterminate smooth sweeping capsule while connecting
            val indBrush = Brush.linearGradient(
                colors = listOf(trackColor, color, trackColor),
                start = Offset(sheenX, 0f),
                end = Offset(sheenX + 260f, 40f)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(indBrush)
            )
        }
    }
}

/**
 * Cool diagonal metallic shimmer block for lazy skeleton loading across all screens.
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 18.dp
) {
    val transition = rememberInfiniteTransition(label = "lazyShimmer")
    val shift by transition.animateFloat(
        initialValue = -400f,
        targetValue = 1100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerSweep"
    )
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val brush = Brush.linearGradient(
        colors = listOf(
            base.copy(alpha = 0.45f),
            base.copy(alpha = 0.85f),
            highlight,
            base.copy(alpha = 0.85f),
            base.copy(alpha = 0.45f)
        ),
        start = Offset(shift, 0f),
        end = Offset(shift + 360f, 220f)
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

/**
 * Realistic Play Store-style Lazy Row Skeleton Card (Icon + 2 Text Lines + Install Pill).
 */
@Composable
fun ShimmerAppRowSkeleton() {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShimmerBox(modifier = Modifier.size(54.dp), cornerRadius = 16.dp)
            Spacer(Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.55f).height(15.dp), cornerRadius = 8.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.82f).height(11.dp), cornerRadius = 6.dp)
                ShimmerBox(modifier = Modifier.fillMaxWidth(0.38f).height(10.dp), cornerRadius = 6.dp)
            }
            Spacer(Modifier.width(12.dp))
            ShimmerBox(modifier = Modifier.width(74.dp).height(34.dp), cornerRadius = 50.dp)
        }
    }
}

@Composable
fun rememberIconAccentColor(
    iconUrl: String,
    fallback: Color = MaterialTheme.colorScheme.primaryContainer
): Color {
    val context = LocalContext.current
    var extracted by remember(iconUrl) { mutableStateOf(fallback) }

    LaunchedEffect(iconUrl) {
        if (iconUrl.isBlank()) return@LaunchedEffect
        val color = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(iconUrl)
                    .allowHardware(false)
                    .size(96)
                    .build()
                val res = loader.execute(req)
                val bmp = (res as? SuccessResult)?.drawable?.let { (it as? BitmapDrawable)?.bitmap }
                bmp?.let {
                    val palette = Palette.from(it).generate()
                    val argb = palette.getVibrantColor(
                        palette.getMutedColor(palette.getDominantColor(0))
                    )
                    if (argb != 0) Color(argb) else null
                }
            }.getOrNull()
        }
        if (color != null) extracted = color
    }
    return extracted
}

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "Size TBD"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return "Connecting..."
    val kb = bytesPerSec / 1024.0
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format("%.1f MB/s", mb)
    } else {
        String.format("%.0f KB/s", kb)
    }
}
