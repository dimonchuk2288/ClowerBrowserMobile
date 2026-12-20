package com.klever.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

const val REVEAL_RADIUS_MAX = 4200f

// Circle that grows from the "+" button, used to reveal the page of a new tab.
class CircleRevealShape(private val center: Offset, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        path.addOval(Rect(center.x - radius, center.y - radius, center.x + radius, center.y + radius))
        return Outline.Generic(path)
    }
}

@Composable
fun RevealBox(tab: TabState, contentRoot: Offset, fallbackCenter: Offset, content: @Composable () -> Unit) {
    val origin = remember(tab.id) { tab.revealFromRoot }
    val animate = remember(tab.id) { origin != null || tab.fresh }
    val progress = remember(tab.id) { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(tab.id) {
        if (animate) {
            progress.animateTo(1f, animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing))
        }
        tab.revealFromRoot = null
        tab.fresh = false
    }
    val center = if (origin != null) origin - contentRoot else fallbackCenter
    Box(
        Modifier.fillMaxSize().graphicsLayer {
            val p = progress.value
            clip = animate && p < 1f
            shape = CircleRevealShape(center, p * REVEAL_RADIUS_MAX)
        },
    ) {
        content()
    }
}

@Composable
fun AnimatedTabChip(tab: TabState, selected: Boolean, look: Look, onClick: () -> Unit, onClose: () -> Unit) {
    val state = remember(tab.id) { MutableTransitionState(!tab.fresh).apply { targetState = true } }
    LaunchedEffect(tab.id) { tab.fresh = false }
    AnimatedVisibility(
        visibleState = state,
        enter = expandHorizontally(expandFrom = Alignment.Start) + fadeIn(),
        exit = shrinkHorizontally() + fadeOut(),
    ) {
        TabChip(tab, selected, look, onClick, onClose)
    }
}

@Composable
fun FreshEnter(tab: TabState, content: @Composable () -> Unit) {
    val state = remember(tab.id) { MutableTransitionState(!tab.fresh).apply { targetState = true } }
    LaunchedEffect(tab.id) { tab.fresh = false }
    AnimatedVisibility(
        visibleState = state,
        enter = scaleIn(initialScale = 0.6f) + fadeIn(),
        exit = fadeOut(),
    ) {
        content()
    }
}
