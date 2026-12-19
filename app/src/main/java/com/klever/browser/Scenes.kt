package com.klever.browser

import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun SceneBackground(scene: Scene?, top: Color, bottom: Color, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resId = remember(scene) {
        val name = when (scene) {
            Scene.NIGHT -> "bg_night"
            Scene.FOREST -> "bg_forest"
            Scene.LAGOON -> "bg_lagoon"
            Scene.SAKURA -> "bg_sakura"
            Scene.SEA -> "bg_sea"
            else -> null
        }
        if (name == null) 0
        else context.resources.getIdentifier(name, "drawable", context.packageName)
    }
    if (resId != 0) {
        Image(
            painter = painterResource(resId),
            contentDescription = null,
            modifier = modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    } else {
        Canvas(modifier.fillMaxSize()) {
            if (scene == null) drawRect(Brush.verticalGradient(listOf(top, bottom)))
            else drawScene(scene)
        }
    }
}

fun DrawScope.drawScene(scene: Scene) {
    val w = size.width
    val h = size.height
    when (scene) {
        Scene.DUSK -> drawRect(Brush.verticalGradient(listOf(Color(0xFF1B2A5AL), Color(0xFF3B5BA9L), Color(0xFFF59E7AL)), 0f, h))
        Scene.FOREST -> drawRect(Brush.verticalGradient(listOf(Color(0xFF0B1B2BL), Color(0xFF5B8FA8L)), 0f, h))
        Scene.LAGOON -> drawRect(Brush.verticalGradient(listOf(Color(0xFF063B36L), Color(0xFF22C98AL)), 0f, h))
        Scene.SAKURA -> drawRect(Brush.verticalGradient(listOf(Color(0xFF5B2A6BL), Color(0xFFF4B6C8L)), 0f, h))
        Scene.SEA -> drawRect(Brush.verticalGradient(listOf(Color(0xFF3B0A2AL), Color(0xFFF7A23BL)), 0f, h))
        Scene.NIGHT -> drawRect(Brush.verticalGradient(listOf(Color(0xFF050B1FL), Color(0xFF1E4A8AL)), 0f, h))
        Scene.AURORA -> {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF02060DL), Color(0xFF072A2BL), Color(0xFF0E4E45L)), 0f, h))
            stars(90, 5, h * 0.5f)
            aurora(h * 0.3f, h * 0.08f, Color(0x9934D399L), 0.5f)
            aurora(h * 0.4f, h * 0.06f, Color(0x886366F1L), 2.1f)
            trees(h * 0.92f, 16, Color(0xFF01090AL), 13, h * 0.25f)
        }
    }
}

private fun DrawScope.trees(baseY: Float, count: Int, color: Color, seed: Int, maxH: Float) {
    val rnd = Random(seed)
    val path = Path()
    for (i in 0 until count) {
        val cx = size.width * (i + 0.5f) / count + (rnd.nextFloat() - 0.5f) * 20f
        val hgt = maxH * (0.6f + rnd.nextFloat() * 0.4f)
        val half = hgt * 0.28f
        path.moveTo(cx - half, baseY)
        path.lineTo(cx, baseY - hgt)
        path.lineTo(cx + half, baseY)
        path.close()
    }
    drawPath(path, color)
}

private fun DrawScope.stars(count: Int, seed: Int, maxY: Float) {
    val rnd = Random(seed)
    repeat(count) {
        val a = 0.4f + rnd.nextFloat() * 0.6f
        val r = 1.2f + rnd.nextFloat() * 1.6f
        drawCircle(Color.White.copy(alpha = a), r, Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * maxY))
    }
}

private fun DrawScope.aurora(baseY: Float, amp: Float, color: Color, phase: Float) {
    val steps = 48
    val path = Path()
    path.moveTo(0f, baseY)
    for (i in 0..steps) path.lineTo(size.width * i / steps, baseY + sin(i * 0.5f + phase) * amp)
    for (i in steps downTo 0) path.lineTo(size.width * i / steps, baseY + sin(i * 0.5f + phase) * amp + amp * 0.9f)
    path.close()
    drawPath(path, color)
}

@Composable
fun SnowLayer(modifier: Modifier = Modifier) {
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
    Canvas(modifier.fillMaxSize()) {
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

@Composable
fun CustomWallpaper(path: String, modifier: Modifier = Modifier) {
    val bitmap = remember(path) { loadWallpaper(path) }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
