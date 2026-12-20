package com.klever.browser
import androidx.compose.ui.geometry.Offset

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder

class TabState(val id: Long, url: String, title: String) {
    var url by mutableStateOf(url)
    var title by mutableStateOf(title)
    var loading by mutableStateOf(false)
    var progress by mutableIntStateOf(0)
    var sleeping by mutableStateOf(false)
    var lastActive: Long = System.currentTimeMillis()
    var revealFromRoot by mutableStateOf<Offset?>(null)
    var fresh by mutableStateOf(false)
}

object UrlTools {
    fun resolve(input: String, engine: String): String {
        val s = input.trim()
        if (s.isEmpty()) return ""
        if (s.startsWith("http://") || s.startsWith("https://") || s.startsWith("about:") || s.startsWith("file://")) return s
        if (!s.contains(' ') && s.contains('.')) return "https://$s"
        return searchUrl(engine, s)
    }

    fun normalize(input: String): String {
        val s = input.trim()
        return if (s.startsWith("http://") || s.startsWith("https://")) s else "https://$s"
    }

    fun searchUrl(engine: String, query: String): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return when (engine) {
            "yandex" -> "https://yandex.ru/search/?text=$q"
            "ddg" -> "https://duckduckgo.com/?q=$q"
            else -> "https://www.google.com/search?q=$q"
        }
    }
}

class BrowserModel(private val context: Context) {
    val store = Store(context)
    val tabs = mutableStateListOf<TabState>()
    var activeId by mutableLongStateOf(-1L)
    val bookmarks = mutableStateListOf<Bookmark>()
    val history = mutableStateListOf<HistoryEntry>()
    val downloads = mutableStateListOf<DownloadEntry>()
    val quickLinks = mutableStateListOf<QuickLink>()

    private val webViews = HashMap<Long, WebView>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private var nextId = 1L

    init {
        readArray("bookmarks") { bookmarks.add(Bookmark(it.optString("title"), it.optString("url"))) }
        readArray("history") { history.add(HistoryEntry(it.optString("title"), it.optString("url"), it.optLong("time"))) }
        readArray("downloads") { downloads.add(DownloadEntry(it.optLong("id"), it.optString("name"), it.optString("mime"))) }
        readArray("quick") { quickLinks.add(QuickLink(it.optString("name"), it.optString("url"), it.optLong("color", 0xFF334155L))) }
        if (store.raw("quick") == null) quickLinks.addAll(DEFAULT_LINKS)
        if (store.bool("restoreTabs", true)) restoreTabs()
        if (tabs.isEmpty()) newTab("")
    }

    fun activeTab(): TabState? = tabs.firstOrNull { it.id == activeId }

    fun newTab(url: String, origin: Offset? = null): TabState {
        val tab = TabState(nextId++, url, if (url.isBlank()) "Новая вкладка" else url)
        tab.revealFromRoot = origin
        tab.fresh = true
        tabs.add(tab)
        activeId = tab.id
        persistTabs()
        return tab
    }

    fun selectTab(id: Long) {
        val tab = tabs.firstOrNull { it.id == id } ?: return
        activeId = id
        tab.lastActive = System.currentTimeMillis()
        tab.sleeping = false
        persistTabs()
    }

    fun closeTab(id: Long) {
        val index = tabs.indexOfFirst { it.id == id }
        if (index < 0) return
        destroyWebView(id)
        tabs.removeAt(index)
        if (tabs.isEmpty()) {
            newTab("")
            return
        }
        if (activeId == id) selectTab(tabs[minOf(index, tabs.size - 1)].id)
        persistTabs()
    }

    fun navigate(tab: TabState, input: String) {
        val target = UrlTools.resolve(input, store.str("engine", "google"))
        if (target.isBlank()) return
        tab.url = target
        if (tab.title == "Новая вкладка" || tab.title.isBlank()) tab.title = target
        webViews[tab.id]?.loadUrl(target)
        persistTabs()
    }

    fun openInActive(url: String) {
        val tab = activeTab() ?: return
        navigate(tab, url)
    }

    fun goHome(tab: TabState) {
        tab.url = ""
        tab.title = "Новая вкладка"
        tab.loading = false
        persistTabs()
    }

    fun goBack(tab: TabState): Boolean {
        val wv = webViews[tab.id] ?: return false
        if (!wv.canGoBack()) return false
        wv.goBack()
        return true
    }

    fun goForward(tab: TabState) {
        val wv = webViews[tab.id] ?: return
        if (wv.canGoForward()) wv.goForward()
    }

    fun reload(tab: TabState) {
        webViews[tab.id]?.reload()
    }

    fun webViewFor(tab: TabState, ctx: Context): WebView {
        webViews[tab.id]?.let { return it }
        val wv = WebView(ctx)
        configure(wv, tab)
        webViews[tab.id] = wv
        tab.sleeping = false
        tab.lastActive = System.currentTimeMillis()
        if (tab.url.isNotBlank()) wv.loadUrl(tab.url)
        return wv
    }

    private fun configure(wv: WebView, tab: TabState) {
        wv.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
        }
        CookieManager.getInstance().setAcceptCookie(true)
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val target = request?.url?.toString() ?: return false
                if (target.startsWith("http://") || target.startsWith("https://") || target.startsWith("about:")) return false
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (e: Exception) {
                }
                return true
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                tab.loading = true
                tab.progress = 5
                if (!url.isNullOrBlank()) tab.url = url
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                tab.loading = false
                tab.progress = 100
                val finished = url ?: return
                tab.url = finished
                tab.title = view?.title?.takeIf { it.isNotBlank() } ?: finished
                if (store.bool("rememberHistory", true)) addHistory(tab.title, finished)
                persistTabs()
            }
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                tab.progress = newProgress
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                if (!title.isNullOrBlank()) tab.title = title
            }
        }
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            startDownload(url, userAgent, contentDisposition, mimeType)
        }
    }

    private fun destroyWebView(id: Long) {
        val wv = webViews.remove(id) ?: return
        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
        wv.stopLoading()
        mainHandler.post { wv.destroy() }
    }

    fun destroyAll() {
        webViews.values.toList().forEach {
            it.stopLoading()
            it.destroy()
        }
        webViews.clear()
    }

    fun sleepIdleTabs() {
        val minutes = store.int("sleepMinutes", 5)
        if (minutes <= 0) return
        val limit = minutes * 60_000L
        val now = System.currentTimeMillis()
        tabs.forEach { t ->
            if (t.id != activeId && !t.sleeping && webViews.containsKey(t.id) && now - t.lastActive > limit) {
                destroyWebView(t.id)
                t.sleeping = true
            }
        }
    }

    fun clearSiteData() {
        WebStorage.getInstance().deleteAllData()
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        webViews.values.forEach { it.clearCache(true) }
    }

    private fun persistTabs() {
        val arr = JSONArray()
        tabs.forEach { arr.put(JSONObject().put("url", it.url).put("title", it.title)) }
        val index = tabs.indexOfFirst { it.id == activeId }.coerceAtLeast(0)
        store.saveRaw("tabs", JSONObject().put("tabs", arr).put("active", index).toString())
    }

    private fun restoreTabs() {
        val raw = store.raw("tabs") ?: return
        try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("tabs") ?: return
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                tabs.add(TabState(nextId++, o.optString("url"), o.optString("title", "Новая вкладка")))
            }
            if (tabs.isNotEmpty()) activeId = tabs[obj.optInt("active", 0).coerceIn(0, tabs.size - 1)].id
        } catch (e: Exception) {
            tabs.clear()
        }
    }

    private fun addHistory(title: String, url: String) {
        if (history.firstOrNull()?.url == url) return
        history.add(0, HistoryEntry(title, url, System.currentTimeMillis()))
        while (history.size > 500) history.removeAt(history.size - 1)
        saveArray("history", history.map { JSONObject().put("title", it.title).put("url", it.url).put("time", it.time) })
    }

    fun clearHistory() {
        history.clear()
        saveArray("history", emptyList())
    }

    fun isBookmarked(url: String): Boolean = bookmarks.any { it.url == url }

    fun toggleBookmark(url: String, title: String) {
        if (url.isBlank()) return
        if (isBookmarked(url)) bookmarks.removeAll { it.url == url }
        else bookmarks.add(0, Bookmark(title.ifBlank { url }, url))
        persistBookmarks()
    }

    fun removeBookmark(url: String) {
        bookmarks.removeAll { it.url == url }
        persistBookmarks()
    }

    private fun persistBookmarks() {
        saveArray("bookmarks", bookmarks.map { JSONObject().put("title", it.title).put("url", it.url) })
    }

    fun addQuickLink(name: String, url: String) {
        val color = PALETTE[quickLinks.size % PALETTE.size]
        quickLinks.add(QuickLink(name.ifBlank { url }, UrlTools.normalize(url), color))
        persistQuick()
    }

    fun updateQuickLink(index: Int, name: String, url: String) {
        if (index !in quickLinks.indices) return
        val old = quickLinks[index]
        quickLinks[index] = QuickLink(name.ifBlank { url }, UrlTools.normalize(url), old.color)
        persistQuick()
    }

    fun removeQuickLink(index: Int) {
        if (index !in quickLinks.indices) return
        quickLinks.removeAt(index)
        persistQuick()
    }

    private fun persistQuick() {
        saveArray("quick", quickLinks.map { JSONObject().put("name", it.name).put("url", it.url).put("color", it.color) })
    }

    fun startDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        val name = URLUtil.guessFileName(url, contentDisposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(url))
        if (mimeType != null) request.setMimeType(mimeType)
        if (userAgent != null) request.addRequestHeader("User-Agent", userAgent)
        request.setTitle(name)
        request.setDescription(url)
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        val id = downloadManager.enqueue(request)
        downloads.add(0, DownloadEntry(id, name, mimeType ?: ""))
        saveArray("downloads", downloads.map { JSONObject().put("id", it.id).put("name", it.name).put("mime", it.mime) })
    }

    fun downloadInfo(id: Long): DownloadInfo? {
        val cursor = downloadManager.query(DownloadManager.Query().setFilterById(id)) ?: return null
        var result: DownloadInfo? = null
        cursor.use {
            if (it.moveToFirst()) {
                result = DownloadInfo(
                    it.getInt(it.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)),
                    it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                    it.getLong(it.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                )
            }
        }
        return result
    }

    fun openDownload(entry: DownloadEntry) {
        val uri = downloadManager.getUriForDownloadedFile(entry.id) ?: return
        val mime = downloadManager.getMimeTypeForDownloadedFile(entry.id) ?: entry.mime
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
        }
    }

    fun customWallpaperPath(): String? {
        val name = store.str("wallpaperFile", "")
        if (name.isEmpty()) return null
        val f = File(context.filesDir, name)
        return if (f.exists()) f.absolutePath else null
    }

    fun setCustomWallpaper(uri: Uri) {
        try {
            val name = "wallpaper_" + System.currentTimeMillis() + ".jpg"
            context.contentResolver.openInputStream(uri)?.use { input ->
                File(context.filesDir, name).outputStream().use { input.copyTo(it) }
            }
            val old = store.str("wallpaperFile", "")
            if (old.isNotEmpty()) File(context.filesDir, old).delete()
            store.put("wallpaperFile", name)
            store.put("wallpaper", "custom")
        } catch (e: Exception) {
        }
    }

    private fun readArray(key: String, block: (JSONObject) -> Unit) {
        val raw = store.raw(key) ?: return
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) block(arr.getJSONObject(i))
        } catch (e: Exception) {
        }
    }

    private fun saveArray(key: String, items: List<JSONObject>) {
        store.saveRaw(key, JSONArray(items).toString())
    }
}
