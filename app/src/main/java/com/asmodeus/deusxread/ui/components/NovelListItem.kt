package com.asmodeus.deusxread.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
import com.asmodeus.deusxread.model.NovelResult

@Composable
fun NovelListItem(novel: NovelResult, chapterIndex: Int? = null, totalChapters: Int? = null, onClick: () -> Unit) {
    val progress = if (chapterIndex != null && totalChapters != null && totalChapters > 0) {
        chapterIndex.toFloat() / totalChapters
    } else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val req = ImageRequest.Builder(LocalContext.current)
            .data(novel.coverUrl)
            .setHeader("Referer", "https://freewebnovel.com/")
            .crossfade(true)
            .build()
            
        AsyncImage(
            model = req, 
            contentDescription = null, 
            modifier = Modifier
                .size(60.dp, 90.dp)
                .clip(RoundedCornerShape(8.dp)), 
            contentScale = ContentScale.Crop
        )
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                novel.title, 
                color = MaterialTheme.colorScheme.onBackground, 
                fontSize = 16.sp, 
                fontWeight = FontWeight.Bold, 
                maxLines = 2, 
                overflow = TextOverflow.Ellipsis
            )
            
            if (progress != null) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)
                )
                Text(
                    "Chapter $chapterIndex / $totalChapters",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}
