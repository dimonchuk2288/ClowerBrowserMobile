package com.klever.browser
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay

enum class Panel { MENU, APPEARANCE, SETTINGS, BOOKMARKS, HISTORY, DOWNLOADS, WIDGET }

@Composable
fun KleverApp(model: BrowserModel, fullscreen: Boolean, onToggleFullscreen: () -> Unit) {
    val look = lookOf(model.store)
    KleverTheme(look) {
        val tablet = LocalConfiguration.current.screenWidthDp >= 600
        val stack = remember { mutableStateListOf<Panel>() }
        val current: Panel? = stack.lastOrNull()
        var shown by remember { mutableStateOf(Panel.MENU) }
        SideEffect {
            if (current != null) shown = current
        }
        var overview by remember { mutableStateOf(false) }
        val tab = model.activeTab()
        val sidebar = model.store.bool("sidebar", true)
        val animate = model.store.bool("animations", true)
        val openRoot: (Panel) -> Unit = { p ->
            stack.clear()
            stack.add(p)
        }
        val push: (Panel) -> Unit = { p -> stack.add(p) }
        val back: () -> Unit = {
            if (stack.isNotEmpty()) stack.removeAt(stack.size - 1)
        }
        val close: () -> Unit = { stack.clear() }
        BackHandler(enabled = stack.isNotEmpty() || overview || tab?.url?.isNotBlank() == true) {
            when {
                stack.isNotEmpty() -> back()
                overview -> {
                    overview = false
                }
                tab != null && !model.goBack(tab) -> model.goHome(tab)
                else -> Unit
            }
        }
        LaunchedEffect(Unit) {
            while (true) {
                delay(20_000)
                model.sleepIdleTabs()
            }
        }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            Column(Modifier.fillMaxSize()) {
                if (!fullscreen) {
                    TopChrome(
                        model = model,
                        look = look,
                        tablet = tablet,
                        onToggleSidebar = { model.store.put("sidebar", !sidebar) },
                        onMenu = { openRoot(Panel.MENU) },
                        onFullscreen = onToggleFullscreen,
                    )
                }
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    if (tablet && sidebar && !fullscreen) {
                        SideRail(
                            look = look,
                            current = current,
                            onPanel = { p -> if (current == p) close() else openRoot(p) },
                            onHome = { if (tab != null) model.goHome(tab) },
                            onGame = { model.store.put("gameMode", !look.game) },
                        )
                    }
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        if (tab != null) {
                            ContentArea(
                                model = model,
                                look = look,
                                tab = tab,
                                animate = animate,
                                onSettings = { openRoot(Panel.SETTINGS) },
                                onWidget = { openRoot(Panel.WIDGET) },
                            )
                        }
                    }
                    if (tablet) {
                        AnimatedVisibility(
                            visible = current != null,
                            enter = expandHorizontally() + fadeIn(),
                            exit = shrinkHorizontally() + fadeOut(),
                        ) {
                            PanelHost(
                                model = model,
                                look = look,
                                panel = shown,
                                canBack = stack.size > 1,
                                onBack = back,
                                onClose = close,
                                onPush = push,
                                onToggleFullscreen = onToggleFullscreen,
                                modifier = Modifier.width(380.dp).fillMaxHeight(),
                            )
                        }
                    }
                }
                if (!tablet && !fullscreen) {
                    BottomBar(model, tab, onMenu = { openRoot(Panel.MENU) }, onTabs = { overview = true })
                }
            }
            if (!tablet) {
                AnimatedVisibility(
                    visible = current != null,
                    modifier = Modifier.fillMaxSize(),
                    enter = slideInVertically { it / 5 } + fadeIn(),
                    exit = slideOutVertically { it / 5 } + fadeOut(),
                ) {
                    PanelHost(
                        model = model,
                        look = look,
                        panel = shown,
                        canBack = stack.size > 1,
                        onBack = back,
                        onClose = close,
                        onPush = push,
                        onToggleFullscreen = onToggleFullscreen,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            if (fullscreen) {
                FullscreenExitButton(look, onToggleFullscreen, Modifier.align(Alignment.TopEnd).padding(10.dp))
            }
            if (!tablet && overview) {
                TabsOverview(model) { overview = false }
            }
        }
    }
}

@Composable
fun TopChrome(
    model: BrowserModel,
    look: Look,
    tablet: Boolean,
    onToggleSidebar: () -> Unit,
    onMenu: () -> Unit,
    onFullscreen: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).background(MaterialTheme.colorScheme.surface),
    ) {
        if (tablet) TabStrip(model, look)
        AddressRow(model, look, tablet, onToggleSidebar, onMenu, onFullscreen)
    }
}

@Composable
fun TabStrip(model: BrowserModel, look: Look) {
    var plusOrigin by remember { mutableStateOf<Offset?>(null) }
    var plusTurns by remember { mutableIntStateOf(0) }
    val spin by animateFloatAsState(
        targetValue = plusTurns * 90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "plus-spin",
    )
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        LazyRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(model.tabs, key = { it.id }) { t ->
                AnimatedTabChip(
                    tab = t,
                    selected = t.id == model.activeId,
                    look = look,
                    onClick = { model.selectTab(t.id) },
                    onClose = { model.closeTab(t.id) },
                )
            }
        }
        IconButton(
            onClick = {
                plusTurns++
                model.newTab("", origin = plusOrigin)
            },
            modifier = Modifier.onGloballyPositioned { c ->
                plusOrigin = c.localToRoot(Offset(c.size.width / 2f, c.size.height / 2f))
            },
        ) {
            Icon(Icons.Filled.Add, "Новая вкладка", modifier = Modifier.graphicsLayer { rotationZ = spin })
        }
    }
}

@Composable
fun TabChip(tab: TabState, selected: Boolean, look: Look, onClick: () -> Unit, onClose: () -> Unit) {
    Row(
        Modifier.height(36.dp).widthIn(min = 120.dp, max = 220.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) look.accent.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (tab.loading) look.accent else Color(0xFF64748B))) { }
        Spacer(Modifier.width(8.dp))
        Text(
            tab.title.ifBlank { "Новая вкладка" },
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp,
        )
        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
            Icon(Icons.Filled.Close, "Закрыть", modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun AddressRow(
    model: BrowserModel,
    look: Look,
    tablet: Boolean,
    onToggleSidebar: () -> Unit,
    onMenu: () -> Unit,
    onFullscreen: () -> Unit,
) {
    val tab = model.activeTab() ?: return
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (tablet) {
            IconButton(onClick = { model.goBack(tab) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            IconButton(onClick = { model.goForward(tab) }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Вперёд") }
            IconButton(onClick = { model.reload(tab) }) { Icon(Icons.Filled.Refresh, "Обновить") }
        }
        AddressField(model, tab, look, Modifier.weight(1f))
        IconButton(onClick = { model.toggleBookmark(tab.url, tab.title) }, enabled = tab.url.isNotBlank()) {
            Icon(
                if (model.isBookmarked(tab.url)) Icons.Filled.Star else Icons.Filled.StarBorder,
                "В закладки",
                tint = look.accent,
            )
        }
        if (tablet) IconButton(onClick = onToggleSidebar) { Icon(Icons.Filled.Layers, "Боковая панель") }
        IconButton(onClick = onFullscreen) { Icon(Icons.Filled.Fullscreen, "На весь экран", tint = look.accent) }
        IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, "Меню") }
    }
}

@Composable
fun AddressField(model: BrowserModel, tab: TabState, look: Look, modifier: Modifier = Modifier) {
    var text by remember { mutableStateOf("") }
    var focused by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val shown = if (focused) text else tab.url
    Surface(modifier.height(40.dp), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (tab.url.startsWith("https://")) Icons.Filled.Lock else Icons.Filled.Search,
                null,
                Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (shown.isEmpty()) {
                    Text("Поиск или адрес сайта", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                BasicTextField(
                    value = shown,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 14.sp),
                    cursorBrush = SolidColor(look.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        model.navigate(tab, text)
                        focus.clearFocus()
                    }),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { st ->
                        if (st.isFocused && !focused) text = tab.url
                        focused = st.isFocused
                    },
                )
            }
        }
    }
}

@Composable
fun BottomBar(model: BrowserModel, tab: TabState?, onMenu: () -> Unit, onTabs: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        Row(
            Modifier.fillMaxWidth().height(56.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { if (tab != null) model.goBack(tab) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
            IconButton(onClick = { if (tab != null) model.goForward(tab) }) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "Вперёд") }
            IconButton(onClick = { if (tab != null) model.goHome(tab) }) { Icon(Icons.Filled.Home, "Главная") }
            IconButton(onClick = onTabs) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Layers, "Вкладки")
                    Text(model.tabs.size.toString(), fontSize = 12.sp)
                }
            }
            IconButton(onClick = onMenu) { Icon(Icons.Filled.Menu, "Меню") }
        }
    }
}

@Composable
fun SideRail(look: Look, current: Panel?, onPanel: (Panel) -> Unit, onHome: () -> Unit, onGame: () -> Unit) {
    Column(
        Modifier.width(56.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surface).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        CloverMark(Modifier.size(28.dp))
        RailButton(Icons.Filled.Home, "Главная", false, onHome)
        RailButton(Icons.Filled.Bookmark, "Закладки", current == Panel.BOOKMARKS) { onPanel(Panel.BOOKMARKS) }
        RailButton(Icons.Filled.History, "История", current == Panel.HISTORY) { onPanel(Panel.HISTORY) }
        RailButton(Icons.Filled.Download, "Загрузки", current == Panel.DOWNLOADS) { onPanel(Panel.DOWNLOADS) }
        RailButton(Icons.Filled.SportsEsports, "Игровой режим", look.game, onGame)
        RailButton(Icons.Filled.Palette, "Оформление", current == Panel.APPEARANCE) { onPanel(Panel.APPEARANCE) }
        Spacer(Modifier.weight(1f))
        RailButton(Icons.Filled.Settings, "Настройки", current == Panel.SETTINGS) { onPanel(Panel.SETTINGS) }
    }
}

@Composable
fun RailButton(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp).clip(MaterialTheme.shapes.small)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else Color.Transparent),
    ) {
        Icon(icon, label, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FullscreenExitButton(look: Look, onClick: () -> Unit, modifier: Modifier) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(42.dp).background(Color(0xCC0B1020), MaterialTheme.shapes.small),
    ) {
        Icon(Icons.Filled.FullscreenExit, "Выйти из полноэкранного режима", tint = look.accent)
    }
}

@Composable
fun ContentArea(
    model: BrowserModel,
    look: Look,
    tab: TabState,
    animate: Boolean,
    onSettings: () -> Unit,
    onWidget: () -> Unit,
) {
    var contentRoot by remember { mutableStateOf(Offset.Zero) }
    var contentCenter by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.fillMaxSize().clipToBounds().onGloballyPositioned { c ->
            contentRoot = c.localToRoot(Offset.Zero)
            contentCenter = Offset(c.size.width / 2f, c.size.height / 2f)
        },
    ) {
        if (tab.url.isBlank()) {
            key(tab.id) {
                RevealBox(tab = tab, contentRoot = contentRoot, fallbackCenter = contentCenter) {
                    StartPage(
                        model = model,
                        look = look,
                        onNavigate = { model.navigate(tab, it) },
                        onSettings = onSettings,
                        onWidget = onWidget,
                    )
                }
            }
        } else {
            key(tab.id) {
                AndroidView(factory = { ctx -> model.webViewFor(tab, ctx) }, modifier = Modifier.fillMaxSize())
            }
        }
        val progress by animateFloatAsState(
            targetValue = (tab.progress / 100f).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = if (animate) 260 else 0),
            label = "progress",
        )
        if (tab.loading) {
            Box(Modifier.align(Alignment.TopStart).fillMaxWidth(progress).height(2.dp).background(look.accent)) { }
        }
    }
}

@Composable
fun TabsOverview(model: BrowserModel, onClose: () -> Unit) {
    var plusOrigin by remember { mutableStateOf<Offset?>(null) }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Вкладки: ${model.tabs.size}",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    model.newTab("", origin = plusOrigin)
                    onClose()
                },
                modifier = Modifier.onGloballyPositioned { c ->
                    plusOrigin = c.localToRoot(Offset(c.size.width / 2f, c.size.height / 2f))
                },
            ) { Icon(Icons.Filled.Add, "Новая вкладка") }
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Закрыть") }
        }
        Spacer(Modifier.height(8.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(model.tabs, key = { it.id }) { t ->
                FreshEnter(t) {
                    Surface(
                        modifier = Modifier.height(120.dp).clickable {
                            model.selectTab(t.id)
                            onClose()
                        },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Column(Modifier.fillMaxSize().padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                IconButton(onClick = { model.closeTab(t.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Filled.Close, "Закрыть вкладку", modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                t.url.ifBlank { "Стартовая страница" },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
