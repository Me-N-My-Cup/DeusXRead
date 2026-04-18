package com.asmodeus.deusxread

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.asmodeus.deusxread.data.AppDatabase
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.model.Chapter
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.screens.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val requestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        val db = AppDatabase.getDatabase(applicationContext)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val appTheme by viewModel.appTheme.collectAsState()
            val accentColorName by viewModel.accentColor.collectAsState()
            
            val isDark = when(appTheme) {
                "white" -> false
                "grey", "amoled" -> true
                else -> isSystemInDarkTheme()
            }
            
            val bgColor = when(appTheme) {
                "amoled" -> Color.Black
                "grey" -> Color(0xFF1C1D22)
                "white" -> Color.White
                else -> if (isDark) Color(0xFF0F1014) else Color.White
            }
            
            val surfaceColor = when(appTheme) {
                "amoled" -> Color(0xFF0F1014)
                "white" -> Color(0xFFF5F5F5)
                else -> Color(0xFF1C1D22)
            }

            val accentColor = when(accentColorName) {
                "blue" -> Color(0xFF7189FF)
                "green" -> Color(0xFF80FFDB)
                else -> Color(0xFFF07167) 
            }

            MaterialTheme(
                colorScheme = if (isDark) darkColorScheme(
                    background = bgColor, 
                    surface = surfaceColor, 
                    primary = accentColor,
                    onBackground = Color.White,
                    onSurface = Color.White,
                    onPrimary = Color.Black,
                    primaryContainer = accentColor.copy(alpha = 0.2f),
                    onPrimaryContainer = accentColor,
                    surfaceVariant = surfaceColor.copy(alpha = 0.7f),
                    onSurfaceVariant = Color.Gray
                ) else lightColorScheme(
                    background = bgColor, 
                    surface = surfaceColor, 
                    primary = accentColor,
                    onBackground = Color.Black,
                    onSurface = Color.Black,
                    onPrimary = Color.White,
                    primaryContainer = accentColor.copy(alpha = 0.1f),
                    onPrimaryContainer = accentColor,
                    surfaceVariant = surfaceColor.copy(alpha = 0.7f),
                    onSurfaceVariant = Color.DarkGray
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = bgColor) {
                    AppNavigator(db.novelDao(), viewModel)
                }
            }
        }
    }
}

@Composable
fun AppNavigator(dao: NovelDao, viewModel: MainViewModel) {
    var selectedNovel by remember { mutableStateOf<NovelResult?>(null) }
    var selectedChapter by remember { mutableStateOf<Chapter?>(null) }
    val pagerState = rememberPagerState(pageCount = { 4 })

    BackHandler(enabled = selectedNovel != null || selectedChapter != null) {
        if (selectedChapter != null) selectedChapter = null else selectedNovel = null
    }

    if (selectedChapter != null && selectedNovel != null) {
        ReaderScreen(
            novel = selectedNovel!!, 
            chapter = selectedChapter!!, 
            viewModel = viewModel, 
            dao = dao,
            onBackToChapters = { selectedChapter = null },
            onChapterChange = { selectedChapter = it }
        )
    } else if (selectedNovel != null) {
        ChapterListScreen(novel = selectedNovel!!, viewModel = viewModel, dao = dao) { selectedChapter = it }
    } else {
        MainScreen(dao = dao, onNovelSelected = { selectedNovel = it }, viewModel = viewModel, pagerState = pagerState)
    }
}

@Composable
fun MainScreen(dao: NovelDao, onNovelSelected: (NovelResult) -> Unit, viewModel: MainViewModel, pagerState: androidx.compose.foundation.pager.PagerState) {
    val scope = rememberCoroutineScope()

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface, 
                windowInsets = WindowInsets(0),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Home, null) }, 
                    label = { }, 
                    selected = pagerState.currentPage == 0, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    alwaysShowLabel = false
                )
                NavigationBarItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.LibraryBooks, null) }, 
                    label = { }, 
                    selected = pagerState.currentPage == 1, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    alwaysShowLabel = false
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.History, null) }, 
                    label = { }, 
                    selected = pagerState.currentPage == 2, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(2) } },
                    alwaysShowLabel = false
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Filled.Settings, null) }, 
                    label = { }, 
                    selected = pagerState.currentPage == 3, 
                    onClick = { scope.launch { pagerState.animateScrollToPage(3) } },
                    alwaysShowLabel = false
                )
            }
        }
    ) { padding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            beyondViewportPageCount = 1
        ) { page ->
            when (page) {
                0 -> BrowseScreen(viewModel, dao, onNovelSelected)
                1 -> LibraryScreen(dao, viewModel, onNovelSelected)
                2 -> HistoryScreen(viewModel, dao, onNovelSelected)
                3 -> SettingsScreen(viewModel, dao)
            }
        }
    }
}
