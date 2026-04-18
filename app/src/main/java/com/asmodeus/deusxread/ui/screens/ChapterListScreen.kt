package com.asmodeus.deusxread.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.asmodeus.deusxread.data.NovelDao
import com.asmodeus.deusxread.data.entity.LibraryEntity
import com.asmodeus.deusxread.model.Chapter
import com.asmodeus.deusxread.model.NovelResult
import com.asmodeus.deusxread.ui.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun ChapterListScreen(novel: NovelResult, viewModel: MainViewModel, dao: NovelDao, onChapterSelected: (Chapter) -> Unit) {
    val chapters by viewModel.currentChapters.collectAsState()
    val author by viewModel.currentAuthor.collectAsState()
    val desc by viewModel.currentDescription.collectAsState()
    
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val downloadStatus by viewModel.downloadStatus.collectAsState()
    val isDownloading by viewModel.isDownloading.collectAsState()
    
    val libraryList by dao.getLibrary().collectAsState(initial = emptyList())
    val isInLibrary = libraryList.any { it.url == novel.url }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(novel.url) { viewModel.loadNovelDetails(novel.url, dao) }

    LazyColumn(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                val req = ImageRequest.Builder(LocalContext.current)
                    .data(novel.coverUrl)
                    .setHeader("Referer", "https://freewebnovel.com/")
                    .build()
                    
                AsyncImage(
                    model = req, 
                    contentDescription = null, 
                    modifier = Modifier.width(130.dp).height(190.dp).clip(RoundedCornerShape(12.dp)), 
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(20.dp))
                Column {
                    Text(novel.title, color = MaterialTheme.colorScheme.onBackground, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 3)
                    Text(author, color = Color.Gray, fontSize = 14.sp)
                    Text("Chapters: ${chapters.size}", color = Color.Gray)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { 
                            scope.launch { 
                                if (isInLibrary) viewModel.removeFromLibrary(dao, novel.url)
                                else dao.addToLibrary(LibraryEntity(title = novel.title, url = novel.url, coverUrl = novel.coverUrl, sourceName = "FWN", totalChapters = chapters.size)) 
                            } 
                        }, 
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isInLibrary) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primary,
                            contentColor = if (isInLibrary) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimary
                        )
                    ) { 
                        Text(if (isInLibrary) "Remove" else "Add to Library") 
                    }
                    
                    val downloadedNovelUrls by dao.getDownloadedNovelUrls().collectAsState(initial = emptyList())
                    val isDownloaded = downloadedNovelUrls.contains(novel.url)

                    if (isDownloaded && downloadProgress < 0f) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.deleteDownloadedNovel(novel.url, dao) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(Color.Red))
                        ) {
                            Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp), tint = Color.Red)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Delete Downloads", color = Color.Red)
                        }
                    } else if (chapters.isNotEmpty() && downloadProgress < 0f) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { viewModel.startDownload(novel, chapters, dao) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary))
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download All", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // --- Active Download Progress ---
            if (downloadProgress >= 0f) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Download, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Downloading...", modifier = Modifier.padding(start = 8.dp), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.weight(1f))
                            Text(downloadStatus, color = Color.Gray, fontSize = 12.sp)
                        }
                        
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.DarkGray
                        )
                        
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            if (isDownloading) {
                                TextButton(onClick = { viewModel.pauseDownload() }) {
                                    Icon(Icons.Default.Pause, null, modifier = Modifier.size(18.dp))
                                    Text("Pause", modifier = Modifier.padding(start = 4.dp))
                                }
                            } else {
                                TextButton(onClick = { viewModel.resumeDownload() }) {
                                    Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                                    Text("Resume", modifier = Modifier.padding(start = 4.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = { viewModel.cancelDownload(dao) }, colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(18.dp))
                                Text("Delete", modifier = Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }

            Text("Synopsis", color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            var expanded by remember { mutableStateOf(false) }
            Column(modifier = Modifier.clickable { expanded = !expanded }) {
                Text(
                    desc, 
                    color = Color.Gray, 
                    fontSize = 14.sp, 
                    lineHeight = 20.sp, 
                    modifier = Modifier.padding(top = 8.dp),
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (expanded) "See less" else "See more",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            val history by dao.getHistoryForNovelFlow(novel.url).collectAsState(initial = null)
            if (history != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { 
                        val chapter = chapters.find { it.url == history?.chapterUrl }
                        if (chapter != null) onChapterSelected(chapter)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Resume Reading: ${history?.chapterTitle}")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
        items(chapters) { chapter ->
            Text(
                chapter.title, 
                color = MaterialTheme.colorScheme.onBackground, 
                modifier = Modifier.fillMaxWidth().clickable { onChapterSelected(chapter) }.padding(16.dp)
            ) 
        }
    }
}
