package com.klever.browser

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun WidgetPanel(model: BrowserModel, look: Look) {
    val store = model.store
    val format = ClockFormat.byId(store.str("clockStyle", "tablo"))
    val live = clockOptionsOf(store, look, format)
    val shape = MaterialTheme.shapes.medium
    val colorChoice = store.str("clockColor", "white")
    Box(
        Modifier.fillMaxWidth().height(150.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (store.bool("clockShow", true)) {
            ClockFace(live)
        } else {
            Text("Виджет скрыт", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    SectionTitle("Формат")
    ClockFormat.values().toList().chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { f ->
                val selected = f == format
                val thumb = ClockOptions(
                    format = f,
                    showDate = false,
                    seconds = false,
                    twelve = false,
                    scale = 1f,
                    bg = live.bg,
                    color = live.color,
                    game = look.game,
                    animate = live.animate,
                    compact = true,
                )
                Column(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(if (selected) 2.dp else 0.dp, look.accent, shape)
                        .clickable { store.put("clockStyle", f.id) }
                        .padding(vertical = 10.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(Modifier.height(60.dp), contentAlignment = Alignment.Center) {
                        ClockFace(thumb)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(f.title, fontSize = 12.sp)
                }
            }
        }
    }
    SectionTitle("Показ и текст")
    ToggleRow("Показывать виджет", store.bool("clockShow", true)) { store.put("clockShow", it) }
    ToggleRow("Дата и день недели", store.bool("clockDate", true)) { store.put("clockDate", it) }
    ToggleRow("Секунды", store.bool("clockSeconds", false)) { store.put("clockSeconds", it) }
    ToggleRow("12-часовой формат", store.bool("clock12h", false)) { store.put("clock12h", it) }
    SectionTitle("Цвет и размер")
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipButton("Белый", colorChoice == "white", Modifier.weight(1f)) { store.put("clockColor", "white") }
        ChipButton("Акцент", colorChoice == "accent", Modifier.weight(1f)) { store.put("clockColor", "accent") }
    }
    SliderRow("Масштаб, %", store.int("clockScale", 100), 50..150) { store.put("clockScale", it) }
    SliderRow("Фон, %", store.int("clockBg", 52), 0..100) { store.put("clockBg", it) }
}
