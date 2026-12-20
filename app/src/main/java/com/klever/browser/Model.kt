package com.klever.browser

import android.content.Context
import androidx.compose.runtime.mutableStateMapOf

class Store(context: Context) {
    private val sp = context.getSharedPreferences("klever", Context.MODE_PRIVATE)
    private val cache = mutableStateMapOf<String, Any>()

    fun str(key: String, def: String): String = (cache[key] as? String) ?: sp.getString(key, def) ?: def
    fun bool(key: String, def: Boolean): Boolean = (cache[key] as? Boolean) ?: sp.getBoolean(key, def)
    fun int(key: String, def: Int): Int = (cache[key] as? Int) ?: sp.getInt(key, def)
    fun long(key: String, def: Long): Long = (cache[key] as? Long) ?: sp.getLong(key, def)

    fun put(key: String, value: Any) {
        cache[key] = value
        val e = sp.edit()
        when (value) {
            is Boolean -> e.putBoolean(key, value)
            is Int -> e.putInt(key, value)
            is Long -> e.putLong(key, value)
            else -> e.putString(key, value.toString())
        }
        e.apply()
    }

    fun raw(key: String): String? = sp.getString(key, null)

    fun saveRaw(key: String, value: String) {
        sp.edit().putString(key, value).apply()
    }
}

data class Bookmark(val title: String, val url: String)
data class HistoryEntry(val title: String, val url: String, val time: Long)
data class QuickLink(val name: String, val url: String, val color: Long)
data class DownloadEntry(val id: Long, val name: String, val mime: String)

class DownloadInfo(val status: Int, val done: Long, val total: Long)

val DEFAULT_LINKS: List<QuickLink> = listOf(
    QuickLink("YouTube", "https://www.youtube.com", 0xFFDC2626L),
    QuickLink("VK", "https://vk.com", 0xFF2563EBL),
    QuickLink("Telegram", "https://web.telegram.org", 0xFF0EA5E9L),
    QuickLink("GitHub", "https://github.com", 0xFF334155L),
    QuickLink("Яндекс", "https://ya.ru", 0xFFEF4444L),
)
