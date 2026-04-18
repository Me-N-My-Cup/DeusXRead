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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.asmodeus.deusxread.model.NovelResult

@Composable
fun NovelCard(novel: NovelResult, progress: Float? = null, onClick: () -> Unit) {
    // Fixed width and height for uniformity
    Column(modifier = Modifier
        .width(110.dp)
        .height(210.dp) // Adjusted to fit image + text + progress
        .clickable { onClick() }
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
                .height(150.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp)), 
            contentScale = ContentScale.Crop
        )
        Text(
            novel.title, 
            color = Color.White, 
            fontSize = 12.sp, 
            fontWeight = FontWeight.Medium, 
            maxLines = 2, 
            overflow = TextOverflow.Ellipsis, 
            modifier = Modifier.padding(top = 8.dp), 
            lineHeight = 16.sp,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.weight(1f))
        
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .padding(top = 4.dp),
                color = Color(0xFFBB86FC),
                trackColor = Color.Transparent
            )
        }
    }
}
