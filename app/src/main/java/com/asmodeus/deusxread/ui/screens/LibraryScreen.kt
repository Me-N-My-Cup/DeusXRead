package com.asmodeus.deusxread.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.components.NovelListItem

@Composable
fun LibraryScreen(dao: NovelDao, viewModel: MainViewModel, onNovelSelected: (NovelResult) -> Unit) {
    val libraryList by dao.getLibrarySortedByHistory().collectAsState(initial = emptyList())
    val historyList by dao.getHistoryList().collectAsState(initial = emptyList())
    val isShowDownloadedOnly by viewModel.isShowDownloadedOnly.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    // Pre-calculate history map for performance
    val historyMap = remember(historyList) { historyList.associateBy { it.url } }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Library", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { 
                    libraryList.forEach { viewModel.loadNovelDetails(it.url, dao, forceRefresh = true) }
                }) {
                    Icon(Icons.Default.Refresh, "Refresh All", tint = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { viewModel.toggleShowDownloadedOnly() }) {
                    Text("Offline", color = if (isShowDownloadedOnly) MaterialTheme.colorScheme.primary else Color.Gray, fontSize = 12.sp)
                    Checkbox(
                        checked = isShowDownloadedOnly, 
                        onCheckedChange = { viewModel.toggleShowDownloadedOnly() },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().height(50.dp),
            placeholder = { Text("Search in library...", color = Color.Gray, fontSize = 14.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray, modifier = Modifier.size(20.dp)) },
            shape = RoundedCornerShape(25.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface, 
                unfocusedContainerColor = MaterialTheme.colorScheme.surface, 
                focusedBorderColor = Color.Transparent, 
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            )
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        val downloadedNovelUrls by dao.getDownloadedNovelUrls().collectAsState(initial = emptyList())
        
        val filteredList = libraryList.filter { 
            it.title.contains(searchQuery, ignoreCase = true) &&
            (!isShowDownloadedOnly || downloadedNovelUrls.contains(it.url))
        }

        if (filteredList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(if (searchQuery.isEmpty()) "Library is empty" else "No matches found", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredList) { entity ->
                    val history = historyMap[entity.url]
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            NovelListItem(
                                novel = NovelResult(entity.title, entity.url, entity.coverUrl), 
                                chapterIndex = history?.chapterIndex, 
                                totalChapters = entity.totalChapters,
                                onClick = { onNovelSelected(NovelResult(entity.title, entity.url, entity.coverUrl)) }
                            )
                        }
                        IconButton(onClick = { viewModel.loadNovelDetails(entity.url, dao, forceRefresh = true) }) {
                            Icon(Icons.Default.Refresh, "Refresh", tint = Color.Gray.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}
