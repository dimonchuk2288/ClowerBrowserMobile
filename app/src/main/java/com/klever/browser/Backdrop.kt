package com.klever.browser
import androidx.compose.ui.draw.clipToBounds

import android.graphics.BitmapFactory
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun WallpaperLayer(look: Look, dim: Float, snow: Boolean, animate: Boolean, customPath: String?) {
    val transition = rememberInfiniteTransition(label = "wallpaper")
    val zoom by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (animate) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 26000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "zoom",
    )
    Box(Modifier.fillMaxSize().clipToBounds()) {
        Crossfade(
            targetState = look.wallpaper,
            animationSpec = tween(durationMillis = 900),
            label = "wallpaper-fade",
        ) { key ->
            WallpaperPicture(
                key = key,
                top = look.top,
                bottom = look.bottom,
                customPath = customPath,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                },
            )
        }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim))) { }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.26f), Color.Transparent, Color.Black.copy(alpha = 0.34f))),
            ),
        ) { }
        if (snow && animate) SnowLayer()
    }
}

@Composable
fun WallpaperPicture(key: String, top: Color, bottom: Color, customPath: String?, modifier: Modifier) {
    if (key == "custom") {
        val bitmap = remember(customPath) { customPath?.let { loadWallpaper(it) } }
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
        } else {
            Box(modifier.background(Brush.verticalGradient(listOf(top, bottom)))) { }
        }
        return
    }
    val spec = WALLPAPERS.firstOrNull { it.key == key }
    val photo = spec?.photo
    if (photo != null) {
        Image(painter = painterResource(photo), contentDescription = null, modifier = modifier, contentScale = ContentScale.Crop)
    } else {
        val colors = spec?.colors?.map { Color(it) } ?: listOf(top, bottom)
        Box(modifier.background(Brush.verticalGradient(colors))) { }
    }
}

@Composable
fun GameOverlay(look: Look, animate: Boolean) {
    val transition = rememberInfiniteTransition(label = "game")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (animate) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sweep",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = if (animate) 1f else 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "corner-pulse",
    )
    Box(
        Modifier.fillMaxSize().background(
            Brush.radialGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)), radius = 1400f),
        ),
    ) { }
    Canvas(Modifier.fillMaxSize()) {
        var y = 0f
        while (y < size.height) {
            drawLine(Color.Black.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            y += 4f
        }
        if (animate) {
            val sy = sweep * size.height
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, look.accent.copy(alpha = 0.22f), Color.Transparent),
                    startY = sy - 80f,
                    endY = sy + 80f,
                ),
                topLeft = Offset(0f, sy - 80f),
                size = Size(size.width, 160f),
            )
        }
    }
    GameCorners(look.accent, look.glow * pulse)
}

@Composable
fun SnowLayer() {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = -1L
        while (true) {
            withFrameNanos { now ->
                if (start < 0L) start = now
                t = (now - start) / 1_000_000_000f
            }
        }
    }
    Canvas(Modifier.fillMaxSize()) {
        val rnd = Random(7)
        repeat(70) { i ->
            val bx = rnd.nextFloat()
            val speed = 0.02f + rnd.nextFloat() * 0.04f
            val r = 1.2f + rnd.nextFloat() * 2.2f
            val y = (rnd.nextFloat() + t * speed) % 1f
            val x = bx + sin(t * 0.7f + i) * 0.015f
            drawCircle(Color.White.copy(alpha = 0.7f), r, Offset(x * size.width, y * size.height))
        }
    }
}

fun loadWallpaper(path: String): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    if (longest <= 0) return null
    var sample = 1
    while (longest / sample > 1920) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}
