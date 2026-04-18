package com.asmodeus.deusxread.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import com.asmodeus.deusxread.ui.components.NovelListItem

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(viewModel: MainViewModel, dao: NovelDao, onNovelSelected: (NovelResult) -> Unit) {
    val searchResults by viewModel.searchResults.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    val historyList by dao.getHistoryList().collectAsState(initial = emptyList())
    val libraryList by dao.getLibrary().collectAsState(initial = emptyList())

    // Pre-calculate maps for performance
    val historyMap = remember(historyList) { historyList.associateBy { it.url } }
    val libraryMap = remember(libraryList) { libraryList.associateBy { it.url } }

    Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp)) {
        Text("Explore", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.padding(vertical = 24.dp))
        
        val sources = viewModel.sources
        val currentSource by viewModel.selectedSource.collectAsState()
        
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = currentSource == null,
                    onClick = { viewModel.selectedSource.value = null },
                    label = { Text("All Sources") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
            items(sources) { source ->
                FilterChip(
                    selected = currentSource?.getSourceName() == source.getSourceName(),
                    onClick = { viewModel.selectedSource.value = source },
                    label = { Text(source.getSourceName()) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    )
                )
            }
        }

        OutlinedTextField(
            value = searchQuery, onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            placeholder = { Text("Search novels...", color = Color.Gray) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray) },
            trailingIcon = { 
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.searchNovels(searchQuery) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Search", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            shape = RoundedCornerShape(28.dp),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface, 
                unfocusedContainerColor = MaterialTheme.colorScheme.surface, 
                focusedBorderColor = Color.Transparent, 
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.searchNovels(searchQuery) })
        )

        Spacer(modifier = Modifier.height(24.dp))
        
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Results", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            if (searchResults.isNotEmpty() || searchQuery.isNotEmpty()) {
                Text("Clear", fontSize = 12.sp, color = Color.Gray, modifier = Modifier.clickable { 
                    searchQuery = ""
                    viewModel.clearSearchResults() 
                })
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (searchResults.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("Search something above", color = Color.Gray)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(searchResults) { novel ->
                    val history = historyMap[novel.url]
                    val libraryEntry = libraryMap[novel.url]
                    NovelListItem(
                        novel = novel, 
                        chapterIndex = history?.chapterIndex, 
                        totalChapters = libraryEntry?.totalChapters,
                        onClick = { onNovelSelected(novel) }
                    )
                }
            }
        }
    }
}
