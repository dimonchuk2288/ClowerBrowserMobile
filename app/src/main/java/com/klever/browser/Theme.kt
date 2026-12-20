package com.klever.browser

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class WallpaperSpec(val key: String, val title: String, val photo: Int?, val colors: List<Long>)

val WALLPAPERS: List<WallpaperSpec> = listOf(
    WallpaperSpec("night", "Полночь", R.drawable.wp_night, listOf(0xFF050B1FL, 0xFF1E4A8AL)),
    WallpaperSpec("lighthouse", "Маяк", R.drawable.wp_lighthouse, listOf(0xFF1B2A4AL, 0xFFF08A5DL)),
    WallpaperSpec("sakura", "Сакура", R.drawable.wp_sakura, listOf(0xFFF8C8DCL, 0xFFB99AC0L)),
    WallpaperSpec("lagoon", "Лагуна", R.drawable.wp_lagoon, listOf(0xFFB6E3E8L, 0xFF1AA7A7L)),
    WallpaperSpec("forest", "Чаща", R.drawable.wp_forest, listOf(0xFF0E2A1AL, 0xFF6FA66FL)),
    WallpaperSpec("dusk", "Сумерки", null, listOf(0xFF1B2A5AL, 0xFF3B5BA9L, 0xFFF59E7AL)),
    WallpaperSpec("aurora", "Сияние", null, listOf(0xFF02060DL, 0xFF072A2BL, 0xFF0E4E45L)),
)

class ThemePreset(
    val id: String,
    val name: String,
    val wallpaper: String,
    val accent: Long,
    val top: Long,
    val bottom: Long,
)

val PRESETS: List<ThemePreset> = listOf(
    ThemePreset("night", "Полночь", "night", 0xFF60A5FAL, 0xFF050B1FL, 0xFF1E4A8AL),
    ThemePreset("lighthouse", "Маяк", "lighthouse", 0xFFF97316L, 0xFF3B0A2AL, 0xFFF7A23BL),
    ThemePreset("sakura", "Сакура", "sakura", 0xFFF9A8D4L, 0xFF5B2A6BL, 0xFFF4B6C8L),
    ThemePreset("lagoon", "Лагуна", "lagoon", 0xFF2DD4BFL, 0xFF063B36L, 0xFF22C98AL),
    ThemePreset("forest", "Чаща", "forest", 0xFF84CC16L, 0xFF0B1B2BL, 0xFF5B8FA8L),
    ThemePreset("dusk", "Сумерки", "dusk", 0xFFFB923CL, 0xFF1E2A5EL, 0xFFF59E7AL),
    ThemePreset("aurora", "Сияние", "aurora", 0xFF34D399L, 0xFF02060DL, 0xFF0E4E45L),
)

val PALETTE: List<Long> = listOf(
    0xFFEF4444L, 0xFFF97316L, 0xFFF59E0BL, 0xFF84CC16L, 0xFF22C55EL, 0xFF14B8A6L, 0xFF06B6D4L, 0xFF3B82F6L,
    0xFF6366F1L, 0xFFA855F7L, 0xFFEC4899L, 0xFFF43F5EL, 0xFF0F172AL, 0xFF1E2A5EL, 0xFF3B0A2AL, 0xFFFFFFFFL,
)

class Look(
    val accent: Color,
    val top: Color,
    val bottom: Color,
    val wallpaper: String,
    val game: Boolean,
    val glow: Float,
)

fun lookOf(store: Store): Look {
    val preset = PRESETS.firstOrNull { it.id == store.str("theme", "lighthouse") }
    val accent: Color
    val top: Color
    val bottom: Color
    if (preset != null) {
        accent = Color(preset.accent)
        top = Color(preset.top)
        bottom = Color(preset.bottom)
    } else {
        accent = Color(store.long("cAccent", 0xFFA855F7L))
        top = Color(store.long("cTop", 0xFF5B21B6L))
        bottom = Color(store.long("cBottom", 0xFFC4B5FDL))
    }
    val choice = store.str("wallpaper", "auto")
    val wallpaper = if (choice == "auto") (preset?.wallpaper ?: "") else choice
    return Look(accent, top, bottom, wallpaper, store.bool("gameMode", false), store.int("glow", 60) / 100f)
}

@Composable
fun KleverTheme(look: Look, content: @Composable () -> Unit) {
    val sharp = look.game
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(if (sharp) 0.dp else 8.dp),
        small = RoundedCornerShape(if (sharp) 0.dp else 12.dp),
        medium = RoundedCornerShape(if (sharp) 0.dp else 16.dp),
        large = RoundedCornerShape(if (sharp) 0.dp else 22.dp),
        extraLarge = RoundedCornerShape(if (sharp) 0.dp else 28.dp),
    )
    val scheme = if (sharp) {
        darkColorScheme(
            primary = look.accent,
            onPrimary = Color(0xFF02040A),
            secondary = look.accent,
            background = Color(0xFF03050A),
            onBackground = Color(0xFFE4F3FF),
            surface = Color(0xFF070B14),
            onSurface = Color(0xFFE4F3FF),
            surfaceVariant = Color(0xFF0C1322),
            onSurfaceVariant = Color(0xFF8FA6C4),
            outline = look.accent.copy(alpha = 0.6f),
        )
    } else {
        darkColorScheme(
            primary = look.accent,
            onPrimary = Color(0xFF0B0F1A),
            secondary = look.accent,
            background = Color(0xFF0B0F1A),
            onBackground = Color(0xFFE6E9F2),
            surface = Color(0xFF111827),
            onSurface = Color(0xFFE6E9F2),
            surfaceVariant = Color(0xFF1C2435),
            onSurfaceVariant = Color(0xFF9AA3B8),
            outline = Color(0xFF3A4358),
        )
    }
    MaterialTheme(colorScheme = scheme, shapes = shapes, content = content)
}
