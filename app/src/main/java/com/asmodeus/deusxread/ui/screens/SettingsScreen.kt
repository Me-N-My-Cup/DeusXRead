package com.asmodeus.deusxread.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.components.ReaderSettingsSheet
import com.asmodeus.deusxread.ui.components.SettingItem
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, dao: NovelDao) {
    val isDownloadsOnly by viewModel.isDownloadsOnly.collectAsState()
    val isIncognito by viewModel.isIncognito.collectAsState()
    var showReaderSettings by remember { mutableStateOf(false) }
    var showGeneralSettings by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val libraryList by dao.getLibrary().collectAsState(initial = emptyList())
    val downloadedUrls by dao.getDownloadedNovelUrls().collectAsState(initial = emptyList())

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color.Transparent
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).statusBarsPadding().padding(horizontal = 20.dp)) {
            Text("Settings", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(vertical = 24.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    SettingItem(Icons.Default.Settings, "General", "Theme, colors, and appearance", Color(0xFF4CC9F0)) {
                        showGeneralSettings = true
                    }
                }

                item {
                    SettingItem(Icons.Default.MenuBook, "Reader settings", "Font size, style, and themes", Color(0xFFF07167)) {
                        showReaderSettings = true
                    }
                }

                item { HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp)) }

                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DownloadForOffline, null, tint = Color(0xFF7189FF))
                        Column(modifier = Modifier.padding(start = 20.dp).weight(1f)) {
                            Text("Downloads only", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Only show downloaded chapters", color = Color.Gray, fontSize = 13.sp)
                        }
                        Switch(checked = isDownloadsOnly, onCheckedChange = { viewModel.toggleDownloadsOnly() })
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.VisibilityOff, null, tint = Color(0xFFA682FF))
                        Column(modifier = Modifier.padding(start = 20.dp).weight(1f)) {
                            Text("Incognito mode", color = MaterialTheme.colorScheme.onBackground, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Don't save reading history", color = Color.Gray, fontSize = 13.sp)
                        }
                        Switch(checked = isIncognito, onCheckedChange = { viewModel.toggleIncognito() })
                    }
                }

                item { HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp)) }

                // 4. Export
                item {
                    SettingItem(Icons.Default.FileUpload, "Export EPUB", "Save downloaded novel as EPUB", Color(0xFF4895EF)) {
                        showExportSheet = true
                    }
                }

                // 5. Import (Placeholder for now)
                item {
                    SettingItem(Icons.Default.FileDownload, "Import", "Import library data", Color(0xFF4CC9F0)) {
                        scope.launch { snackbarHostState.showSnackbar("Import feature coming soon!") }
                    }
                }

                item { HorizontalDivider(color = Color.DarkGray, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp)) }

                item {
                    SettingItem(Icons.Default.Code, "GitHub", "View source code", MaterialTheme.colorScheme.onBackground) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/"))
                        context.startActivity(intent)
                    }
                }
                
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                        Text("Version 1.2.0-PRO", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showReaderSettings) {
        ModalBottomSheet(
            onDismissRequest = { showReaderSettings = false },
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BottomSheetDefaults.DragHandle(color = Color.Gray) }
        ) {
            ReaderSettingsSheet(viewModel)
        }
    }

    if (showGeneralSettings) {
        GeneralSettingsSheet(viewModel) { showGeneralSettings = false }
    }

    if (showExportSheet) {
        ModalBottomSheet(onDismissRequest = { showExportSheet = false }) {
            Column(modifier = Modifier.padding(24.dp).navigationBarsPadding()) {
                Text("Select Novel to Export", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                Text("Only novels in library can be exported.", fontSize = 12.sp, color = Color.Gray)
                Spacer(modifier = Modifier.height(16.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 400.dp)) {
                    items(libraryList) { novel ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.exportToEpub(novel.url, dao) { file ->
                                    showExportSheet = false
                                    scope.launch {
                                        if (file != null) snackbarHostState.showSnackbar("Exported to ${file.absolutePath}")
                                        else snackbarHostState.showSnackbar("Export failed: Download all chapters first.")
                                    }
                                }
                            }.padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(novel.title, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface)
                            if (downloadedUrls.contains(novel.url)) Icon(Icons.Default.CheckCircle, null, tint = Color.Green)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GeneralSettingsSheet(viewModel: MainViewModel, onDismiss: () -> Unit) {
    val appTheme by viewModel.appTheme.collectAsState()
    val accentColor by viewModel.accentColor.collectAsState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = Color.Gray) }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(24.dp).navigationBarsPadding()) {
            Text("General Appearance", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(24.dp))

            Text("App Theme", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("system", "amoled", "grey", "white").forEach { theme ->
                    FilterChip(
                        selected = appTheme == theme,
                        onClick = { viewModel.updateAppTheme(theme) },
                        label = { Text(theme.replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text("Accent Color", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ColorOption(Color(0xFFF07167), accentColor == "orange") { viewModel.updateAccentColor("orange") }
                ColorOption(Color(0xFF7189FF), accentColor == "blue") { viewModel.updateAccentColor("blue") }
                ColorOption(Color(0xFF80FFDB), accentColor == "green") { viewModel.updateAccentColor("green") }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ColorOption(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(color)
            .border(if (selected) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
            .clickable { onClick() }
    )
}
