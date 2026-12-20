package com.klever.browser

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Modifier.neonGlow(color: Color, radius: Dp, strength: Float, animate: Boolean): Modifier {
    val transition = rememberInfiniteTransition(label = "neon")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = if (animate) 1f else 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "neon-pulse",
    )
    return this.drawBehind {
        val r = radius.toPx()
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = strength * pulse), Color.Transparent),
                center = center,
                radius = maxOf(size.width, size.height) / 2f + r,
            ),
            topLeft = Offset(-r, -r),
            size = Size(size.width + 2f * r, size.height + 2f * r),
        )
    }
}

@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(targetValue = if (pressed) 0.92f else 1f, label = "press")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun CloverMark(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.klever_mark),
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
fun GameCorners(color: Color, alpha: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().padding(14.dp)) {
        drawCorners(color, alpha)
    }
}

private fun DrawScope.drawCorners(color: Color, alpha: Float) {
    val w = size.width
    val h = size.height
    val len = 44f
    val segments = listOf(
        Offset(0f, 0f) to Offset(len, 0f),
        Offset(0f, 0f) to Offset(0f, len),
        Offset(w, 0f) to Offset(w - len, 0f),
        Offset(w, 0f) to Offset(w, len),
        Offset(0f, h) to Offset(len, h),
        Offset(0f, h) to Offset(0f, h - len),
        Offset(w, h) to Offset(w - len, h),
        Offset(w, h) to Offset(w, h - len),
    )
    for ((a, b) in segments) {
        drawLine(color.copy(alpha = alpha * 0.25f), a, b, strokeWidth = 12f, cap = StrokeCap.Square)
        drawLine(color.copy(alpha = alpha), a, b, strokeWidth = 3f, cap = StrokeCap.Square)
    }
}
