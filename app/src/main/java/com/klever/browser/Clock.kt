package com.klever.browser

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class ClockFormat(val id: String, val title: String) {
    TABLO("tablo", "Табло"),
    GLASS("glass", "Стекло"),
    ORBIT("orbit", "Орбита"),
    OUTLINE("outline", "Контур"),
    NEON("neon", "Неон"),
    MINIMAL("minimal", "Минимал");

    companion object {
        fun byId(id: String): ClockFormat = values().firstOrNull { it.id == id } ?: TABLO
    }
}

class ClockOptions(
    val format: ClockFormat,
    val showDate: Boolean,
    val seconds: Boolean,
    val twelve: Boolean,
    val scale: Float,
    val bg: Float,
    val color: Color,
    val game: Boolean,
    val animate: Boolean,
    val compact: Boolean = false,
)

fun clockOptionsOf(store: Store, look: Look, format: ClockFormat): ClockOptions = ClockOptions(
    format = format,
    showDate = store.bool("clockDate", true),
    seconds = store.bool("clockSeconds", false),
    twelve = store.bool("clock12h", false),
    scale = store.int("clockScale", 100) / 100f,
    bg = store.int("clockBg", 52) / 100f,
    color = if (store.str("clockColor", "white") == "white") Color.White else look.accent,
    game = look.game,
    animate = store.bool("animations", true),
)

@Composable
fun ClockWidget(store: Store, look: Look, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val options = clockOptionsOf(store, look, ClockFormat.byId(store.str("clockStyle", "tablo")))
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .pressScale(source)
            .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
            .clip(MaterialTheme.shapes.medium).background(Color(0x66000000)).padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        ClockFace(options)
    }
}

@Composable
fun rememberNowMillis(smooth: Boolean): State<Long> =
    produceState(initialValue = System.currentTimeMillis(), key1 = smooth) {
        while (true) {
            value = System.currentTimeMillis()
            delay(if (smooth) 16L else 1000L)
        }
    }

@Composable
fun ClockFace(options: ClockOptions, modifier: Modifier = Modifier) {
    val millis by rememberNowMillis(options.format == ClockFormat.ORBIT)
    val zoned = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val pattern = (if (options.twelve) "h:mm" else "HH:mm") + (if (options.seconds) ":ss" else "")
    val time = zoned.format(DateTimeFormatter.ofPattern(pattern))
    val ru = Locale.forLanguageTag("ru")
    val dayName = zoned.format(DateTimeFormatter.ofPattern("EEEE", ru)).replaceFirstChar { it.uppercase() }
    val dateText = zoned.format(DateTimeFormatter.ofPattern("d MMMM", ru))
    Row(
        modifier.graphicsLayer {
            scaleX = options.scale
            scaleY = options.scale
            transformOrigin = TransformOrigin(0f, 0.5f)
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (options.format == ClockFormat.ORBIT) {
            AnalogFace(millis, options)
        } else {
            DigitsView(time, options)
        }
        if (options.showDate) {
            Column(Modifier.padding(start = 10.dp)) {
                Text(dayName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, style = TextStyle(shadow = Shadow(color = Color(0xB3000000), offset = Offset(0f, 2f), blurRadius = 8f)))
                Text(dateText, color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp, style = TextStyle(shadow = Shadow(color = Color(0xB3000000), offset = Offset(0f, 2f), blurRadius = 8f)))
            }
        }
    }
}

@Composable
private fun DigitsView(time: String, options: ClockOptions) {
    val accent = options.color
    val base = TextStyle(
        color = Color.White,
        fontSize = if (options.compact) 14.sp else 30.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = if (options.game) FontFamily.Monospace else FontFamily.Default,
        shadow = Shadow(color = Color(0xB3000000), offset = Offset(0f, 2f), blurRadius = 10f),
    )
    when (options.format) {
        ClockFormat.TABLO -> Row(verticalAlignment = Alignment.CenterVertically) {
            val shape = MaterialTheme.shapes.small
            time.split(":").forEachIndexed { i, part ->
                if (i > 0) {
                    Text(":", color = accent, fontSize = if (options.compact) 12.sp else 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                }
                val cell = Modifier
                    .clip(shape)
                    .background(Color(0xFF0B1020).copy(alpha = max(options.bg, 0.15f)))
                    .border(if (options.game) 1.dp else 0.dp, accent.copy(alpha = 0.85f), shape)
                    .padding(horizontal = if (options.compact) 5.dp else 10.dp, vertical = if (options.compact) 3.dp else 6.dp)
                Box(if (options.game) cell.neonGlow(accent, 14.dp, 0.4f, options.animate) else cell) {
                    Text(part, style = base)
                }
            }
        }
        ClockFormat.GLASS -> {
            val shape = MaterialTheme.shapes.medium
            Box(
                Modifier
                    .clip(shape)
                    .background(Color.White.copy(alpha = options.bg * 0.35f))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), shape)
                    .padding(horizontal = if (options.compact) 8.dp else 16.dp, vertical = if (options.compact) 4.dp else 8.dp),
            ) {
                Text(time, style = base)
            }
        }
        ClockFormat.OUTLINE -> {
            val shape = MaterialTheme.shapes.small
            Box(Modifier.border(1.dp, accent, shape).padding(horizontal = if (options.compact) 6.dp else 12.dp, vertical = if (options.compact) 2.dp else 4.dp)) {
                Text(time, style = base)
            }
        }
        ClockFormat.NEON -> Text(
            time,
            style = base.copy(
                color = accent,
                shadow = Shadow(color = accent.copy(alpha = 0.9f), offset = Offset.Zero, blurRadius = 28f),
            ),
        )
        ClockFormat.MINIMAL -> Text(time, style = base.copy(fontSize = if (options.compact) 14.sp else 40.sp, fontWeight = FontWeight.Light))
        ClockFormat.ORBIT -> Unit
    }
}

@Composable
private fun AnalogFace(millis: Long, options: ClockOptions) {
    val accent = options.color
    Canvas(Modifier.size(if (options.compact) 44.dp else 96.dp)) {
        drawAnalog(millis, accent)
    }
}

private fun DrawScope.drawAnalog(millis: Long, accent: Color) {
    val c = center
    val r = size.minDimension / 2f
    drawCircle(Color(0xFF0B1020).copy(alpha = 0.55f), r, c)
    drawCircle(accent.copy(alpha = 0.85f), r, c, style = Stroke(width = r * 0.04f))
    for (i in 0 until 12) {
        val a = Math.toRadians(i * 30.0 - 90.0)
        val from = Offset(c.x + cos(a).toFloat() * r * 0.78f, c.y + sin(a).toFloat() * r * 0.78f)
        val to = Offset(c.x + cos(a).toFloat() * r * 0.9f, c.y + sin(a).toFloat() * r * 0.9f)
        drawLine(Color.White.copy(alpha = 0.8f), from, to, strokeWidth = r * 0.03f, cap = StrokeCap.Round)
    }
    val local = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val hours = (local.hour % 12) + local.minute / 60f
    val minutes = local.minute + local.second / 60f
    val secs = local.second + (local.nano / 1_000_000) / 1000f
    handAt(c, hours / 12f * 360f, r * 0.5f, r * 0.06f, Color.White)
    handAt(c, minutes / 60f * 360f, r * 0.72f, r * 0.04f, Color.White)
    handAt(c, secs / 60f * 360f, r * 0.82f, r * 0.015f, accent)
}

private fun DrawScope.handAt(c: Offset, degrees: Float, length: Float, width: Float, color: Color) {
    val a = Math.toRadians(degrees - 90.0)
    val end = Offset(c.x + cos(a).toFloat() * length, c.y + sin(a).toFloat() * length)
    drawLine(color, c, end, strokeWidth = width, cap = StrokeCap.Round)
}
