package com.asmodeus.deusxread.ui.screens

import android.webkit.WebView
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.data.entity.HistoryEntity
import com.asmodeus.deusxread.model.Chapter
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.components.ReaderSettingsSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(novel: NovelResult, chapter: Chapter, viewModel: MainViewModel, dao: NovelDao, onBackToChapters: () -> Unit, onChapterChange: (Chapter) -> Unit) {
    val chapters by viewModel.currentChapters.collectAsState()
    val currentIndex = remember(chapters, chapter) { chapters.indexOfFirst { it.url == chapter.url }.coerceAtLeast(0) }
    
    var overlay by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    androidx.activity.compose.BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.width(300.dp)
            ) {
                Text("Chapters", modifier = Modifier.padding(20.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))
                val listState = rememberLazyListState()
                LaunchedEffect(currentIndex) { if (currentIndex >= 0) listState.scrollToItem(currentIndex) }
                
                LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                    itemsIndexed(chapters) { index, chap ->
                        val isSelected = index == currentIndex
                        NavigationDrawerItem(
                            label = { 
                                Text(
                                    chap.title, 
                                    maxLines = 1, 
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                ) 
                            },
                            selected = isSelected,
                            onClick = { 
                                scope.launch { drawerState.close() }
                                onChapterChange(chap) 
                            },
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedContainerColor = Color.Transparent
                            ),
                            shape = RoundedCornerShape(0.dp)
                        )
                    }
                }
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            // --- Reader Content ---
            if (chapters.isNotEmpty()) {
                ChapterContent(novel, chapters[currentIndex], currentIndex, viewModel, dao) { overlay = !overlay }
            }

            // --- Animated Top Bar (Floating) ---
            AnimatedVisibility(
                visible = overlay,
                enter = slideInVertically(initialOffsetY = { -it }),
                exit = slideOutVertically(targetOffsetY = { -it }),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                val currentTitle = chapters.getOrNull(currentIndex)?.title ?: ""
                
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().statusBarsPadding()
                ) {
                    Box(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        IconButton(onClick = onBackToChapters, modifier = Modifier.align(Alignment.CenterStart)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                        Text(
                            text = currentTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = 48.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // --- Animated Bottom Navigation (Floating) ---
            AnimatedVisibility(
                visible = overlay,
                enter = slideInVertically(initialOffsetY = { it }),
                exit = slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = WindowInsets(0),
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) },
                        label = { },
                        selected = false,
                        alwaysShowLabel = false,
                        onClick = { if (currentIndex > 0) onChapterChange(chapters[currentIndex - 1]) }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.Default.Menu, null) },
                        label = { },
                        selected = false,
                        alwaysShowLabel = false,
                        onClick = { scope.launch { drawerState.open() } }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, null) },
                        label = { },
                        selected = false,
                        alwaysShowLabel = false,
                        onClick = { showSettings = true }
                    )
                    NavigationBarItem(
                        icon = { Icon(Icons.AutoMirrored.Filled.ArrowForward, null) },
                        label = { },
                        selected = false,
                        alwaysShowLabel = false,
                        onClick = { if (currentIndex < chapters.size - 1) onChapterChange(chapters[currentIndex + 1]) }
                    )
                }
            }

            if (showSettings) {
                ModalBottomSheet(
                    onDismissRequest = { showSettings = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    dragHandle = { BottomSheetDefaults.DragHandle(color = Color.Gray) }
                ) {
                    ReaderSettingsSheet(viewModel)
                }
            }
        }
    }
}

@Composable
fun ChapterContent(novel: NovelResult, chapter: Chapter, index: Int, viewModel: MainViewModel, dao: NovelDao, onClick: () -> Unit) {
    var html by remember { mutableStateOf<String?>(null) }
    val size by viewModel.fontSize.collectAsState()
    val theme by viewModel.readerTheme.collectAsState()
    val style by viewModel.fontStyle.collectAsState()
    val weight by viewModel.fontWeight.collectAsState()
    val italic by viewModel.isItalic.collectAsState()
    val align by viewModel.textAlign.collectAsState()
    val isBionic by viewModel.isBionic.collectAsState()

    val colors = when(theme) {
        "grey" -> Pair("#333333", "#e0e0e0")
        "sepia" -> Pair("#f4ecd8", "#5b4636")
        "white" -> Pair("#ffffff", "#111111")
        else -> Pair("#000000", "#eeeeee")
    }

    LaunchedEffect(chapter.url) {
        html = null
        viewModel.getChapterContent(chapter.url, dao) { rawHtml ->
            html = if (isBionic) applyBionicReading(rawHtml) else rawHtml
        }
        dao.saveHistory(HistoryEntity(novel.url, novel.title, novel.coverUrl, chapter.url, chapter.title, System.currentTimeMillis(), index + 1))
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(android.graphics.Color.parseColor(colors.first)))) {
        if (html == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = MaterialTheme.colorScheme.primary)
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { WebView(it).apply { setBackgroundColor(0) } },
                update = { it.loadDataWithBaseURL(null, 
                    "<html><head><style>body{background:${colors.first};color:${colors.second};font-family:$style;font-size:${size}px;font-weight:$weight;font-style:${if(italic) "italic" else "normal"};text-align:$align;padding:20px;padding-top:60px;line-height:1.6;}</style></head><body>$html</body></html>", 
                    "text/html", "UTF-8", null) }
            )
            // Area-specific tap detection to allow scrolling
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.weight(1f))
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Spacer(modifier = Modifier.weight(1f))
                    Box(modifier = Modifier.weight(2f).fillMaxHeight().clickable(
                        interactionSource = null, 
                        indication = null, 
                        onClick = onClick
                    ))
                    Spacer(modifier = Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

fun applyBionicReading(html: String): String {
    val words = html.split(" ")
    return words.joinToString(" ") { word ->
        if (word.length > 3) {
            val mid = word.length / 2
            "<b>${word.substring(0, mid)}</b>${word.substring(mid)}"
        } else {
            "<b>${word.substring(0, 1)}</b>${word.substring(1)}"
        }
    }
}
