package com.klever.browser
import androidx.compose.ui.geometry.Offset

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StartPage(
    model: BrowserModel,
    look: Look,
    onNavigate: (String) -> Unit,
    onSettings: () -> Unit,
    onWidget: () -> Unit,
) {
    val store = model.store
    val animate = store.bool("animations", true)
    val game = look.game
    val style = store.str("fontStyle", "system")
    val fontFamily = when {
        game -> FontFamily.Monospace
        style == "serif" -> FontFamily.Serif
        style == "mono" -> FontFamily.Monospace
        else -> FontFamily.Default
    }
    val shape: Shape = if (game) RoundedCornerShape(0.dp) else when (store.str("tileShape", "rounded")) {
        "square" -> RoundedCornerShape(0.dp)
        "circle" -> RoundedCornerShape(percent = 50)
        else -> RoundedCornerShape(18.dp)
    }
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val enter by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = if (animate) 700 else 0),
        label = "enter",
    )
    var adding by remember { mutableStateOf(false) }
    val searchTop = store.str("searchAlign", "center") == "top"
    Box(Modifier.fillMaxSize()) {
        WallpaperLayer(
            look = look,
            dim = store.int("dim", 30) / 100f,
            snow = store.bool("snow", true) && !game,
            animate = animate,
            customPath = model.customWallpaperPath(),
        )
        if (game) GameOverlay(look, animate)
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 40.dp)
                .graphicsLayer {
                    alpha = enter
                    translationY = (1f - enter) * 36f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (searchTop) Arrangement.Top else Arrangement.Center,
        ) {
            if (store.bool("showLogo", true)) {
                LogoRow(look, fontFamily, animate)
                Spacer(Modifier.height(18.dp))
            }
            SearchField(store, look, fontFamily, animate, onSearch = onNavigate)
            if (store.bool("showQuick", true)) {
                Spacer(Modifier.height(24.dp))
                QuickRow(model, look, shape, fontFamily, animate, shown, onNavigate) { adding = true }
            }
        }
        if (store.bool("clockShow", true)) {
            ClockWidget(store, look, onClick = onWidget, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
        }
        SettingsButton(look, animate, onSettings, Modifier.align(Alignment.BottomEnd).padding(16.dp))
    }
    if (adding) {
        LinkEditor(
            title = "Новая ссылка",
            name = "",
            url = "",
            onSave = { n, u ->
                model.addQuickLink(n, u)
                adding = false
            },
            onDelete = null,
            onDismiss = { adding = false },
        )
    }
}

@Composable
private fun LogoRow(look: Look, fontFamily: FontFamily, animate: Boolean) {
    val markSize = if (look.game) 46.dp else 40.dp
    Row(verticalAlignment = Alignment.CenterVertically) {
        val mark = Modifier.size(markSize)
        CloverMark(if (look.game) mark.neonGlow(look.accent, 18.dp, 0.5f * look.glow, animate) else mark)
        Spacer(Modifier.width(10.dp))
        Text(
            text = if (look.game) "КЛЕВЕР" else "Клевер",
            style = TextStyle(
                color = Color.White,
                fontSize = if (look.game) 38.sp else 36.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamily,
                letterSpacing = if (look.game) 4.sp else 0.sp,
                shadow = if (look.game) Shadow(color = look.accent, blurRadius = 28f) else Shadow(color = Color(0xCC000000), offset = Offset(0f, 2f), blurRadius = 18f),
            ),
        )
    }
}

@Composable
private fun SearchField(store: Store, look: Look, fontFamily: FontFamily, animate: Boolean, onSearch: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    val shape: Shape = if (look.game) RoundedCornerShape(0.dp) else RoundedCornerShape(percent = 50)
    val glowMod = if (look.game) Modifier.neonGlow(look.accent, 16.dp, 0.35f * look.glow, animate) else Modifier
    fun submit() {
        if (text.isNotBlank()) onSearch(text)
    }
    Surface(
        modifier = Modifier.fillMaxWidth(0.84f).widthIn(max = 640.dp).height(54.dp).then(glowMod),
        shape = shape,
        color = Color(0xFF0F1420).copy(alpha = 0.82f),
        border = BorderStroke(1.dp, look.accent.copy(alpha = 0.55f)),
    ) {
        Row(Modifier.fillMaxSize().padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            EngineBadge(store.str("engine", "google"))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (text.isEmpty()) {
                    Text("Поиск в интернете или адрес сайта", fontSize = 15.sp, color = Color(0xFF8A93A6), fontFamily = fontFamily)
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontFamily = fontFamily),
                    cursorBrush = SolidColor(look.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            IconButton(onClick = { submit() }) { Icon(Icons.Filled.Search, "Искать", tint = look.accent) }
        }
    }
}

@Composable
private fun EngineBadge(engine: String) {
    val (letter, color) = when (engine) {
        "yandex" -> "Я" to Color(0xFFFC3F1DL)
        "ddg" -> "D" to Color(0xFFDE5833L)
        else -> "G" to Color(0xFF4285F4L)
    }
    Box(Modifier.size(26.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
        Text(letter, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickRow(
    model: BrowserModel,
    look: Look,
    shape: Shape,
    fontFamily: FontFamily,
    animate: Boolean,
    appeared: Boolean,
    onNavigate: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val tile = (40 + model.store.int("tileSize", 70) * 0.4f).dp
    val labels = model.store.bool("showLabels", true)
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
    ) {
        model.quickLinks.forEachIndexed { index, link ->
            QuickTile(index, link, look, tile, shape, labels, fontFamily, animate, appeared) {
                onNavigate(link.url)
            }
        }
        QuickTile(model.quickLinks.size, null, look, tile, shape, labels, fontFamily, animate, appeared, onAdd)
    }
}

@Composable
private fun QuickTile(
    index: Int,
    link: QuickLink?,
    look: Look,
    tile: Dp,
    shape: Shape,
    labels: Boolean,
    fontFamily: FontFamily,
    animate: Boolean,
    appeared: Boolean,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val reveal by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (animate) 480 else 0,
            delayMillis = if (animate) index * 70 else 0,
        ),
        label = "reveal",
    )
    val glowMod = if (look.game && link != null) Modifier.neonGlow(look.accent, 12.dp, 0.3f * look.glow, animate) else Modifier
    val fill = if (link != null) Color(link.color).copy(alpha = 0.92f) else Color(0xCC1B2438)
    Column(
        Modifier
            .width(tile + 14.dp)
            .graphicsLayer {
                alpha = reveal
                val s = 0.85f + 0.15f * reveal
                scaleX = s
                scaleY = s
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(tile)
                .then(glowMod)
                .pressScale(source)
                .clip(shape)
                .background(fill)
                .border(if (look.game || link == null) 1.dp else 0.dp, if (link == null) Color.White.copy(alpha = 0.35f) else look.accent.copy(alpha = 0.8f), shape)
                .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (link != null) {
                Text(
                    link.name.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    fontFamily = fontFamily,
                )
            } else {
                Icon(Icons.Filled.Add, "Добавить", tint = Color.White)
            }
        }
        if (labels) {
            Spacer(Modifier.height(6.dp))
            Text(
                link?.name ?: "Добавить",
                style = TextStyle(shadow = Shadow(color = Color(0xCC000000), offset = Offset(0f, 1f), blurRadius = 8f)),
                fontSize = 12.sp,
                color = Color.White.copy(alpha = 0.9f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontFamily = fontFamily,
            )
        }
    }
}

@Composable
private fun SettingsButton(look: Look, animate: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val source = remember { MutableInteractionSource() }
    val shape: Shape = if (look.game) RoundedCornerShape(0.dp) else RoundedCornerShape(percent = 50)
    val glowMod = if (look.game) Modifier.neonGlow(look.accent, 16.dp, 0.4f * look.glow, animate) else Modifier
    Box(modifier.then(glowMod)) {
        Row(
            Modifier
                .pressScale(source)
                .clip(shape)
                .background(Color(0xFF0F1420).copy(alpha = 0.8f))
                .border(1.dp, look.accent.copy(alpha = 0.6f), shape)
                .clickable(interactionSource = source, indication = LocalIndication.current, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Tune, null, Modifier.size(18.dp), tint = look.accent)
            Spacer(Modifier.width(6.dp))
            Text("Настроить", fontSize = 13.sp, color = Color.White)
        }
    }
}
