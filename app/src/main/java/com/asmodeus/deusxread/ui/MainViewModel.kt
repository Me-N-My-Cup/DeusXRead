package com.asmodeus.deusxread.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.asmodeus.deusxread.data.DownloadReceiver
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.data.PreferenceManager
import com.asmodeus.deusxread.data.entity.ChapterEntity
import com.asmodeus.deusxread.data.entity.HistoryEntity
import com.asmodeus.deusxread.data.entity.LibraryEntity
import com.asmodeus.deusxread.model.Chapter
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.source.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class MainViewModel(application: Application) : AndroidViewModel(application) {
    val sources = listOf(
        FreeWebNovelSource(),
        RoyalRoadSource(),
        NovelBinSource(),
        ScribbleHubSource(),
        AllNovelSource(),
        WuxiaWorldSource()
    )
    
    // null means "All Sources"
    val selectedSource = MutableStateFlow<Source?>(sources[0])
    private val prefs = PreferenceManager(application)
    private val notificationManager = application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val channelId = "download_channel"

    init {
        createNotificationChannel()
        setupDownloadReceiver()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(channelId, "Downloads", NotificationManager.IMPORTANCE_LOW)
        notificationManager.createNotificationChannel(channel)
    }

    private fun setupDownloadReceiver() {
        DownloadReceiver.onPause = { pauseDownload() }
        DownloadReceiver.onResume = { resumeDownload() }
        DownloadReceiver.onCancel = { cancelDownload() }
    }

    private fun updateNotification(title: String, progress: Int, total: Int, isPaused: Boolean) {
        val intentPause = Intent(getApplication(), DownloadReceiver::class.java).apply { action = DownloadReceiver.ACTION_PAUSE }
        val intentResume = Intent(getApplication(), DownloadReceiver::class.java).apply { action = DownloadReceiver.ACTION_RESUME }
        val intentCancel = Intent(getApplication(), DownloadReceiver::class.java).apply { action = DownloadReceiver.ACTION_CANCEL }

        val pendingPause = PendingIntent.getBroadcast(getApplication(), 0, intentPause, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val pendingResume = PendingIntent.getBroadcast(getApplication(), 1, intentResume, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val pendingCancel = PendingIntent.getBroadcast(getApplication(), 2, intentCancel, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val builder = NotificationCompat.Builder(getApplication(), channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle(title)
            .setContentText(if (isPaused) "Paused: $progress / $total" else "Downloading: $progress / $total")
            .setProgress(total, progress, false)
            .setOngoing(!isPaused && progress < total)
            .setAutoCancel(progress >= total)

        if (progress < total) {
            if (isPaused) {
                builder.addAction(android.R.drawable.ic_media_play, "Resume", pendingResume)
            } else {
                builder.addAction(android.R.drawable.ic_media_pause, "Pause", pendingPause)
            }
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Delete", pendingCancel)
        }

        notificationManager.notify(1001, builder.build())
    }

    private val _searchResults = MutableStateFlow<List<NovelResult>>(emptyList())
    val searchResults: StateFlow<List<NovelResult>> = _searchResults.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _currentChapters = MutableStateFlow<List<Chapter>>(emptyList())
    val currentChapters: StateFlow<List<Chapter>> = _currentChapters.asStateFlow()

    private val _currentAuthor = MutableStateFlow("Loading...")
    val currentAuthor: StateFlow<String> = _currentAuthor.asStateFlow()

    private val _currentDescription = MutableStateFlow("Loading description...")
    val currentDescription: StateFlow<String> = _currentDescription.asStateFlow()

    // Download States
    val downloadProgress = MutableStateFlow(-1f)
    val downloadStatus = MutableStateFlow("")
    private val _isDownloading = MutableStateFlow(false)
    val isDownloading: StateFlow<Boolean> = _isDownloading.asStateFlow()
    
    private var downloadJob: Job? = null
    private var pausedIndex: Int = 0
    private var currentDownloadNovel: NovelResult? = null
    private var currentDownloadChapters: List<Chapter>? = null
    var currentDownloadDao: NovelDao? = null

    // Recent Search
    private val _recentSearches = MutableStateFlow<List<String>>(emptyList())
    val recentSearches = _recentSearches.asStateFlow()

    // Reader Settings (Persistent)
    val fontSize = MutableStateFlow(prefs.getFloat("font_size", 18f))
    val readerTheme = MutableStateFlow(prefs.getString("reader_theme", "black"))
    val fontStyle = MutableStateFlow(prefs.getString("font_style", "sans-serif"))
    val fontWeight = MutableStateFlow(prefs.getString("font_weight", "normal"))
    val isItalic = MutableStateFlow(prefs.getBoolean("is_italic", false))
    val isBionic = MutableStateFlow(prefs.getBoolean("is_bionic", false))
    val textAlign = MutableStateFlow(prefs.getString("text_align", "left"))
    val isShowDownloadedOnly = MutableStateFlow(prefs.getBoolean("is_show_downloaded_only", false))
    val appTheme = MutableStateFlow(prefs.getString("app_theme", "system"))
    val accentColor = MutableStateFlow(prefs.getString("accent_color", "orange"))

    // New Toggles
    val isDownloadsOnly = MutableStateFlow(prefs.getBoolean("downloads_only", false))
    val isIncognito = MutableStateFlow(prefs.getBoolean("incognito", false))

    private var lastNovelUrl = ""

    fun searchNovels(query: String) {
        if (query.isBlank()) return
        
        // Save to recent searches
        val updatedSearches = _recentSearches.value.toMutableList().apply {
            remove(query)
            add(0, query)
            if (size > 10) removeAt(10)
        }
        _recentSearches.value = updatedSearches

        _isLoading.value = true
        viewModelScope.launch(Dispatchers.IO) {
            try { 
                val results = if (selectedSource.value != null) {
                    selectedSource.value!!.search(query)
                } else {
                    // Global search
                    sources.map { src ->
                        async { 
                            try { src.search(query) } catch (e: Exception) { emptyList<NovelResult>() }
                        }
                    }.awaitAll().flatten()
                }
                
                // De-duplicate by URL
                _searchResults.value = results.distinctBy { it.url }
            } catch (e: Exception) { 
                e.printStackTrace() 
            } finally { 
                _isLoading.value = false 
            }
        }
    }

    fun clearRecentSearches() {
        _recentSearches.value = emptyList()
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
    }

    fun clearHistory(dao: NovelDao) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearHistory()
        }
    }

    fun loadNovelDetails(novelUrl: String, dao: NovelDao, forceRefresh: Boolean = false) {
        if (!forceRefresh && novelUrl == lastNovelUrl && _currentChapters.value.isNotEmpty()) return
        lastNovelUrl = novelUrl
        _currentChapters.value = emptyList()
        _currentAuthor.value = "Loading..."
        _currentDescription.value = "Loading description..."

        // Find source by URL
        val sourceToUse = sources.find { novelUrl.startsWith(it.getSourceName().replace(" ", "").lowercase()) || novelUrl.contains(it.getSourceName().replace(" ", "").lowercase()) } ?: selectedSource.value ?: sources[0]

        viewModelScope.launch(Dispatchers.IO) {
            val chapters = sourceToUse.getChapters(novelUrl)
            _currentChapters.value = chapters
            
            // Update total chapters in library if it exists
            if (chapters.isNotEmpty()) {
                val libraryEntry = dao.getLibraryOnce().find { it.url == novelUrl }
                if (libraryEntry != null && libraryEntry.totalChapters != chapters.size) {
                    dao.addToLibrary(libraryEntry.copy(totalChapters = chapters.size))
                }
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val doc = org.jsoup.Jsoup.connect(novelUrl).userAgent("Mozilla/5.0").get()
                var author = doc.select("a[href^=/author/], [title*=Author], .author").first()?.text() ?: "Unknown Author"
                author = author.replace("Author:", "").trim()
                
                // Better description selection
                val descElement = doc.select(".summary .txt, .summary, .txt, .m-desc, .wi_fic_desc, .description").maxByOrNull { it.text().length }
                val description = descElement?.text() ?: "No description available."
                
                _currentAuthor.value = author
                _currentDescription.value = description
            } catch (e: Exception) {
                _currentAuthor.value = "Unknown"
                _currentDescription.value = "Details unavailable."
            }
        }
    }

    fun getNextChapter(currentUrl: String): Chapter? {
        val list = _currentChapters.value
        val index = list.indexOfFirst { it.url == currentUrl }
        return if (index != -1 && index + 1 < list.size) list[index + 1] else null
    }

    fun getPrevChapter(currentUrl: String): Chapter? {
        val list = _currentChapters.value
        val index = list.indexOfFirst { it.url == currentUrl }
        return if (index != -1 && index - 1 >= 0) list[index - 1] else null
    }

    fun getChapterContent(chapterUrl: String, dao: NovelDao, onResult: (String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            var content = dao.getDownloadedContent(chapterUrl)
            if (content == null && isDownloadsOnly.value) {
                launch(Dispatchers.Main) { onResult("Downloads-only mode is ON. Content not available offline.") }
                return@launch
            }
            if (content == null) {
                val sourceToUse = sources.find { chapterUrl.contains(it.getSourceName().replace(" ", "").lowercase()) } ?: selectedSource.value ?: sources[0]
                content = sourceToUse.getChapterContent(chapterUrl)
            }
            launch(Dispatchers.Main) { onResult(content ?: "") }
        }
    }

    // --- Download Management ---

    fun startDownload(novel: NovelResult, chapters: List<Chapter>, dao: NovelDao) {
        if (_isDownloading.value) return
        
        currentDownloadNovel = novel
        currentDownloadChapters = chapters
        currentDownloadDao = dao
        pausedIndex = 0
        
        resumeDownload()
    }

    fun pauseDownload() {
        downloadJob?.cancel()
        _isDownloading.value = false
        downloadStatus.value = "Paused: ${downloadStatus.value}"
        currentDownloadNovel?.let { updateNotification(it.title, (downloadProgress.value * (currentDownloadChapters?.size ?: 0)).toInt(), currentDownloadChapters?.size ?: 0, true) }
    }

    fun cancelDownload(dao: NovelDao? = null) {
        val novelUrl = currentDownloadNovel?.url
        downloadJob?.cancel()
        _isDownloading.value = false
        downloadProgress.value = -1f
        downloadStatus.value = ""
        pausedIndex = 0
        notificationManager.cancel(1001)
        
        if (dao != null && novelUrl != null) {
            viewModelScope.launch(Dispatchers.IO) {
                dao.deleteDownloadedChapters(novelUrl)
            }
        }
    }

    fun deleteDownloadedNovel(novelUrl: String, dao: NovelDao) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteDownloadedChapters(novelUrl)
            // If we are currently downloading this one, stop it
            if (currentDownloadNovel?.url == novelUrl) {
                cancelDownload()
            }
        }
    }

    fun resumeDownload() {
        val novel = currentDownloadNovel ?: return
        val chapters = currentDownloadChapters ?: return
        val dao = currentDownloadDao ?: return

        _isDownloading.value = true
        downloadJob = viewModelScope.launch(Dispatchers.IO) {
            val total = chapters.size
            val sourceToUse = sources.find { novel.url.contains(it.getSourceName().replace(" ", "").lowercase()) } ?: selectedSource.value ?: sources[0]
            
            for (i in pausedIndex until total) {
                if (!isActive) {
                    pausedIndex = i
                    break
                }
                val chap = chapters[i]
                if (dao.getDownloadedContent(chap.url) == null) {
                    val content = sourceToUse.getChapterContent(chap.url)
                    if (content != null && !content.startsWith("Error")) {
                        dao.saveDownloadedChapter(ChapterEntity(novelUrl = novel.url, novelTitle = novel.title, coverUrl = novel.coverUrl, chapterUrl = chap.url, title = chap.title, content = content))
                    }
                    delay(600)
                }
                downloadProgress.value = (i + 1).toFloat() / total
                downloadStatus.value = "${i + 1} / $total"
                updateNotification(novel.title, i + 1, total, false)
            }
            if (downloadProgress.value >= 1f) {
                _isDownloading.value = false
                downloadStatus.value = "Completed"
                updateNotification(novel.title, total, total, false)
            }
        }
    }

    // --- Settings with Persistence ---

    fun updateFontSize(newSize: Float) { 
        fontSize.value = newSize.coerceIn(12f, 40f) 
        prefs.saveFloat("font_size", fontSize.value)
    }
    fun updateTheme(theme: String) { 
        readerTheme.value = theme 
        prefs.saveString("reader_theme", theme)
    }
    fun updateFontStyle(style: String) { 
        fontStyle.value = style 
        prefs.saveString("font_style", style)
    }
    fun updateFontWeight(weight: String) { 
        fontWeight.value = weight 
        prefs.saveString("font_weight", weight)
    }
    fun toggleItalic() { 
        isItalic.value = !isItalic.value 
        prefs.saveBoolean("is_italic", isItalic.value)
    }
    fun toggleBionic() { 
        isBionic.value = !isBionic.value 
        prefs.saveBoolean("is_bionic", isBionic.value)
    }
    fun updateTextAlign(align: String) { 
        textAlign.value = align 
        prefs.saveString("text_align", align)
    }

    fun updateAppTheme(theme: String) {
        appTheme.value = theme
        prefs.saveString("app_theme", theme)
    }

    fun updateAccentColor(color: String) {
        accentColor.value = color
        prefs.saveString("accent_color", color)
    }

    fun toggleShowDownloadedOnly() {
        isShowDownloadedOnly.value = !isShowDownloadedOnly.value
        prefs.saveBoolean("is_show_downloaded_only", isShowDownloadedOnly.value)
    }

    fun toggleDownloadsOnly() {
        isDownloadsOnly.value = !isDownloadsOnly.value
        prefs.saveBoolean("downloads_only", isDownloadsOnly.value)
    }

    fun toggleIncognito() {
        isIncognito.value = !isIncognito.value
        prefs.saveBoolean("incognito", isIncognito.value)
    }

    fun removeFromLibrary(dao: NovelDao, url: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.removeFromLibrary(url)
        }
    }

    fun saveHistory(dao: NovelDao, history: HistoryEntity) {
        if (isIncognito.value) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.saveHistory(history)
        }
    }
    
    // --- Export as EPUB ---
    
    fun exportToEpub(novelUrl: String, dao: NovelDao, onComplete: (File?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val libraryEntry = dao.getLibraryOnce().find { it.url == novelUrl } ?: return@launch
                val chapters = dao.getDownloadedChaptersForNovel(novelUrl)
                
                if (chapters.size < libraryEntry.totalChapters) {
                    launch(Dispatchers.Main) { onComplete(null) } // Incomplete
                    return@launch
                }
                
                val downloadsDir = File(getApplication<Application>().getExternalFilesDir(null), "DeuXRead/EPUBs")
                if (!downloadsDir.exists()) downloadsDir.mkdirs()
                
                val cleanTitle = libraryEntry.title.replace(Regex("[^a-zA-Z0-9]"), "_")
                val epubFile = File(downloadsDir, "$cleanTitle.epub")
                
                ZipOutputStream(FileOutputStream(epubFile)).use { zos ->
                    // 1. Mimetype
                    zos.putNextEntry(ZipEntry("mimetype"))
                    zos.write("application/epub+zip".toByteArray())
                    zos.closeEntry()
                    
                    // 2. container.xml
                    zos.putNextEntry(ZipEntry("META-INF/container.xml"))
                    zos.write("<?xml version=\"1.0\"?><container version=\"1.0\" xmlns=\"urn:oasis:names:tc:opendocument:xmlns:container\"><rootfiles><rootfile full-path=\"OEBPS/content.opf\" media-type=\"application/oebps-package+xml\"/></rootfiles></container>".toByteArray())
                    zos.closeEntry()
                    
                    // 3. Chapters
                    chapters.forEachIndexed { index, chapter ->
                        zos.putNextEntry(ZipEntry("OEBPS/chapter${index + 1}.xhtml"))
                        val html = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><!DOCTYPE html><html xmlns=\"http://www.w3.org/1999/xhtml\"><head><title>${chapter.title}</title></head><body><h1>${chapter.title}</h1>${chapter.content}</body></html>"
                        zos.write(html.toByteArray())
                        zos.closeEntry()
                    }
                    
                    // 4. content.opf
                    zos.putNextEntry(ZipEntry("OEBPS/content.opf"))
                    val opf = StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?><package xmlns=\"http://www.idpf.org/2007/opf\" unique-identifier=\"BookID\" version=\"2.0\"><metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\" xmlns:opf=\"http://www.idpf.org/2007/opf\"><dc:title>${libraryEntry.title}</dc:title><dc:identifier id=\"BookID\">${libraryEntry.url}</dc:identifier></metadata><manifest>")
                    chapters.forEachIndexed { index, _ -> opf.append("<item id=\"chapter${index + 1}\" href=\"chapter${index + 1}.xhtml\" media-type=\"application/xhtml+xml\"/>") }
                    opf.append("</manifest><spine toc=\"ncx\">")
                    chapters.forEachIndexed { index, _ -> opf.append("<itemref idref=\"chapter${index + 1}\"/>") }
                    opf.append("</spine></package>")
                    zos.write(opf.toString().toByteArray())
                    zos.closeEntry()
                }
                
                launch(Dispatchers.Main) { onComplete(epubFile) }
            } catch (e: Exception) {
                e.printStackTrace()
                launch(Dispatchers.Main) { onComplete(null) }
            }
        }
    }
}
