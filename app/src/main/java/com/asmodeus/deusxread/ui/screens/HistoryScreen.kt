package com.asmodeus.deusxread.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.components.NovelListItem

@Composable
fun HistoryScreen(viewModel: MainViewModel, dao: NovelDao, onNovelSelected: (NovelResult) -> Unit) {
    val historyList by dao.getHistoryList().collectAsState(initial = emptyList())
    val libraryList by dao.getLibrary().collectAsState(initial = emptyList())
    
    // Pre-calculate maps
    val libraryMap = remember(libraryList) { libraryList.associateBy { it.url } }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("History", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            if (historyList.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearHistory(dao) }) {
                    Text("Clear", color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (historyList.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No reading history", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(historyList) { novel ->
                    val libraryEntry = libraryMap[novel.url]
                    NovelListItem(
                        novel = novel, 
                        chapterIndex = novel.chapterIndex, 
                        totalChapters = libraryEntry?.totalChapters,
                        onClick = { onNovelSelected(novel) }
                    )
                }
            }
        }
    }
}
