package com.klever.browser

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AppearancePanel(model: BrowserModel, look: Look) {
    val store = model.store
    var sub by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipButton("Обычный", !look.game, Modifier.weight(1f)) { store.put("gameMode", false) }
        ChipButton("Game", look.game, Modifier.weight(1f)) { store.put("gameMode", true) }
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Темы", "Обои", "Детали").forEachIndexed { i, name ->
            ChipButton(name, sub == i, Modifier.weight(1f)) { sub = i }
        }
    }
    when (sub) {
        0 -> ThemesTab(model, look)
        1 -> WallpapersTab(model, look)
        else -> DetailsTab(store)
    }
}

@Composable
fun ThemesTab(model: BrowserModel, look: Look) {
    val store = model.store
    val current = store.str("theme", "lighthouse")
    val themeItems = PRESETS.map { it.id to it.name } + listOf("custom" to "Свои цвета")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        themeItems.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (id, name) ->
                    ThemeTile(id = id, name = name, selected = current == id, modifier = Modifier.weight(1f)) {
                        store.put("theme", id)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (current == "custom") CustomColors(store)
}

@Composable
fun ThemeTile(id: String, name: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val preset = PRESETS.firstOrNull { it.id == id }
    val accent = if (preset != null) Color(preset.accent) else Color(0xFFA855F7L)
    val shape = MaterialTheme.shapes.medium
    Column(modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(72.dp).clip(shape).border(if (selected) 2.dp else 0.dp, accent, shape)) {
            WallpaperPicture(
                key = preset?.wallpaper ?: "",
                top = if (preset != null) Color(preset.top) else Color(0xFF5B21B6L),
                bottom = if (preset != null) Color(preset.bottom) else Color(0xFFC4B5FDL),
                customPath = null,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(width = 18.dp, height = 6.dp).clip(MaterialTheme.shapes.extraSmall).background(accent)) { }
        }
    }
}

@Composable
fun WallpapersTab(model: BrowserModel, look: Look) {
    val store = model.store
    val current = store.str("wallpaper", "auto")
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) model.setCustomWallpaper(uri)
    }
    val customPath = model.customWallpaperPath()
    val options = listOf("auto" to "Авто (по теме)") + WALLPAPERS.map { it.key to it.title } + listOf("custom" to "Своё фото")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        options.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (key, name) ->
                    WallpaperTile(
                        title = name,
                        key = if (key == "auto") look.wallpaper else key,
                        selected = current == key,
                        look = look,
                        customPath = customPath,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (key == "custom") picker.launch("image/*") else store.put("wallpaper", key)
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
    if (current == "custom") {
        Text("Сейчас: своё фото", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WallpaperTile(
    title: String,
    key: String,
    selected: Boolean,
    look: Look,
    customPath: String?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    Column(modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().height(72.dp).clip(shape).border(if (selected) 2.dp else 0.dp, look.accent, shape)) {
            WallpaperPicture(key = key, top = look.top, bottom = look.bottom, customPath = customPath, modifier = Modifier.fillMaxSize())
        }
        Text(title, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun CustomColors(store: Store) {
    val keys = listOf("cTop" to "Верх", "cBottom" to "Низ", "cAccent" to "Акцент")
    val defaults = mapOf("cTop" to 0xFF5B21B6L, "cBottom" to 0xFFC4B5FDL, "cAccent" to 0xFFA855F7L)
    var editing by remember { mutableStateOf("") }
    Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Свой градиент", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            keys.forEach { (key, label) ->
                Column(Modifier.clickable { editing = key }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(Color(store.long(key, defaults[key] ?: 0xFFFFFFFFL)))
                            .border(if (editing == key) 2.dp else 0.dp, Color.White, CircleShape),
                    ) { }
                    Text(label, fontSize = 11.sp)
                }
            }
        }
        if (editing.isNotEmpty()) {
            PALETTE.chunked(8).forEach { chunk ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    chunk.forEach { c ->
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(Color(c)).clickable { store.put(editing, c) },
                        ) { }
                    }
                }
            }
        }
    }
}

@Composable
fun DetailsTab(store: Store) {
    SliderRow("Затемнение фона, %", store.int("dim", 30), 0..90) { store.put("dim", it) }
    SliderRow("Свечение в Game, %", store.int("glow", 60), 0..100) { store.put("glow", it) }
    ToggleRow("Снег (сезонный)", store.bool("snow", true)) { store.put("snow", it) }
    SliderRow("Размер плиток", store.int("tileSize", 70), 40..100) { store.put("tileSize", it) }
    DropdownRow(
        "Форма плиток", store.str("tileShape", "rounded"),
        listOf("rounded" to "Скруглённые", "square" to "Квадратные", "circle" to "Круглые"),
    ) { store.put("tileShape", it) }
    DropdownRow(
        "Шрифт названий", store.str("fontStyle", "system"),
        listOf("system" to "Системный", "serif" to "С засечками", "mono" to "Моноширинный"),
    ) { store.put("fontStyle", it) }
    DropdownRow(
        "Блок поиска", store.str("searchAlign", "center"),
        listOf("center" to "По центру", "top" to "Вверху"),
    ) { store.put("searchAlign", it) }
    ToggleRow("Логотип и название", store.bool("showLogo", true)) { store.put("showLogo", it) }
    ToggleRow("Быстрые ссылки", store.bool("showQuick", true)) { store.put("showQuick", it) }
    ToggleRow("Подписи плиток", store.bool("showLabels", true)) { store.put("showLabels", it) }
    ToggleRow("Компактные панели", store.bool("compactPanels", false)) { store.put("compactPanels", it) }
    ToggleRow("Боковая панель (планшет)", store.bool("sidebar", true)) { store.put("sidebar", it) }
}
