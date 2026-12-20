package com.klever.browser
import kotlinx.coroutines.delay
import androidx.compose.runtime.LaunchedEffect

import android.app.DownloadManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun panelTitle(panel: Panel): String = when (panel) {
    Panel.MENU -> "Меню"
    Panel.APPEARANCE -> "Оформление"
    Panel.SETTINGS -> "Настройки"
    Panel.BOOKMARKS -> "Закладки"
    Panel.HISTORY -> "История"
    Panel.DOWNLOADS -> "Загрузки"
    Panel.WIDGET -> "Виджет часов"
}

@Composable
fun PanelHost(
    model: BrowserModel,
    look: Look,
    panel: Panel,
    canBack: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onPush: (Panel) -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier,
) {
    val pad = if (model.store.bool("compactPanels", false)) 10.dp else 16.dp
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = pad, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (canBack) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                }
                Text(panelTitle(panel), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Закрыть") }
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = pad, vertical = 6.dp),
            ) {
                when (panel) {
                    Panel.MENU -> MenuPanel(model, look, onPush, onClose, onToggleFullscreen)
                    Panel.APPEARANCE -> AppearancePanel(model, look)
                    Panel.SETTINGS -> SettingsPanel(model, onPush)
                    Panel.BOOKMARKS -> BookmarksPanel(model, onClose)
                    Panel.HISTORY -> HistoryPanel(model, onClose)
                    Panel.DOWNLOADS -> DownloadsPanel(model)
                    Panel.WIDGET -> WidgetPanel(model, look)
                }
            }
        }
    }
}

@Composable
fun MenuPanel(
    model: BrowserModel,
    look: Look,
    onPush: (Panel) -> Unit,
    onClose: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    val store = model.store
    val themeName = PRESETS.firstOrNull { it.id == store.str("theme", "lighthouse") }?.name ?: "Свои цвета"
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().clickable { onPush(Panel.APPEARANCE) },
            shape = MaterialTheme.shapes.large,
            color = look.accent.copy(alpha = 0.18f),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Оформление", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(themeName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TileAction(Icons.Filled.Bookmark, "Закладки", Modifier.weight(1f)) { onPush(Panel.BOOKMARKS) }
            TileAction(Icons.Filled.History, "История", Modifier.weight(1f)) { onPush(Panel.HISTORY) }
            TileAction(Icons.Filled.Download, "Загрузки", Modifier.weight(1f)) { onPush(Panel.DOWNLOADS) }
        }
        MenuRow(Icons.Filled.Add, "Новая вкладка", "") {
            model.newTab("")
            onClose()
        }
        MenuRow(Icons.Filled.Fullscreen, "На весь экран", "") {
            onToggleFullscreen()
            onClose()
        }
        MenuRow(Icons.Filled.SportsEsports, "Режим Game", if (look.game) "Включён" else "Выключен") {
            store.put("gameMode", !look.game)
        }
        MenuRow(Icons.Filled.Settings, "Настройки", "") { onPush(Panel.SETTINGS) }
    }
}

@Composable
fun SettingsPanel(model: BrowserModel, onPush: (Panel) -> Unit) {
    val store = model.store
    var editing by remember { mutableIntStateOf(-1) }
    var adding by remember { mutableStateOf(false) }
    SectionTitle("Кастомизация")
    ActionRow("Оформление, обои и Game") { onPush(Panel.APPEARANCE) }
    SectionTitle("Поиск")
    DropdownRow(
        "Поисковик", store.str("engine", "google"),
        listOf("google" to "Google", "yandex" to "Яндекс", "ddg" to "DuckDuckGo"),
    ) { store.put("engine", it) }
    ToggleRow("Открывать прошлые вкладки", store.bool("restoreTabs", true)) { store.put("restoreTabs", it) }
    SectionTitle("Производительность")
    DropdownRow(
        "Сон вкладок", store.int("sleepMinutes", 5).toString(),
        listOf("0" to "Никогда", "1" to "Через 1 мин", "5" to "Через 5 мин", "15" to "Через 15 мин", "30" to "Через 30 мин"),
    ) { store.put("sleepMinutes", it.toInt()) }
    ToggleRow("Анимации", store.bool("animations", true)) { store.put("animations", it) }
    SectionTitle("Данные на этом ПК")
    ToggleRow("Запоминать историю", store.bool("rememberHistory", true)) { store.put("rememberHistory", it) }
    OutlinedButton(onClick = { model.clearSiteData() }, modifier = Modifier.fillMaxWidth()) {
        Text("Очистить данные сайтов")
    }
    SectionTitle("Быстрые ссылки")
    model.quickLinks.forEachIndexed { i, link ->
        ListRow(link.name, link.url, onClick = { editing = i }) {
            Icon(Icons.Filled.Edit, "Изменить", Modifier.size(18.dp))
        }
    }
    OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Добавить ссылку") }
    if (editing >= 0 && editing < model.quickLinks.size) {
        val link = model.quickLinks[editing]
        LinkEditor(
            title = "Изменить ссылку",
            name = link.name,
            url = link.url,
            onSave = { n, u ->
                model.updateQuickLink(editing, n, u)
                editing = -1
            },
            onDelete = {
                model.removeQuickLink(editing)
                editing = -1
            },
            onDismiss = { editing = -1 },
        )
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
    Text(
        "Клевер 1.0 • Android",
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 20.dp),
    )
}

@Composable
fun BookmarksPanel(model: BrowserModel, onClose: () -> Unit) {
    if (model.bookmarks.isEmpty()) EmptyHint("Закладок пока нет. Нажмите звёздочку в адресной строке.")
    model.bookmarks.forEach { b ->
        ListRow(b.title, b.url, onClick = {
            model.openInActive(b.url)
            onClose()
        }) {
            IconButton(onClick = { model.removeBookmark(b.url) }) { Icon(Icons.Filled.Delete, "Удалить") }
        }
    }
}

@Composable
fun HistoryPanel(model: BrowserModel, onClose: () -> Unit) {
    val fmt = SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("ru"))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Записей: ${model.history.size}", modifier = Modifier.weight(1f), fontSize = 13.sp)
        TextButton(onClick = { model.clearHistory() }) { Text("Очистить") }
    }
    if (model.history.isEmpty()) EmptyHint("История пуста.")
    model.history.take(200).forEach { h ->
        ListRow(h.title, h.url + " • " + fmt.format(Date(h.time)), onClick = {
            model.openInActive(h.url)
            onClose()
        })
    }
}

@Composable
fun DownloadsPanel(model: BrowserModel) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Файлов: ${model.downloads.size}", modifier = Modifier.weight(1f), fontSize = 13.sp)
        TextButton(onClick = { tick++ }) { Text("Обновить") }
    }
    if (model.downloads.isEmpty()) EmptyHint("Загрузок пока нет.")
    model.downloads.forEach { d ->
        val info = remember(tick, d.id) { model.downloadInfo(d.id) }
        val status = when {
            info == null -> "Нет данных"
            info.status == DownloadManager.STATUS_SUCCESSFUL -> "Готово"
            info.status == DownloadManager.STATUS_FAILED -> "Ошибка"
            info.status == DownloadManager.STATUS_PAUSED -> "Пауза"
            info.status == DownloadManager.STATUS_PENDING -> "В очереди"
            info.status == DownloadManager.STATUS_RUNNING ->
                "Загрузка " + (if (info.total > 0) info.done * 100 / info.total else 0L) + "%"
            else -> "Нет данных"
        }
        ListRow(d.name, status, onClick = {
            if (info != null && info.status == DownloadManager.STATUS_SUCCESSFUL) model.openDownload(d)
        }) {
            Icon(Icons.Filled.OpenInNew, "Открыть", Modifier.size(18.dp))
        }
    }
}
