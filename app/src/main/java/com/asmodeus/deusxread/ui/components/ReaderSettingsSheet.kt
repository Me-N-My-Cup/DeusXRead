package com.asmodeus.deusxread.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignJustify
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.deusxread.ui.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(viewModel: MainViewModel) {
    val fontSize by viewModel.fontSize.collectAsState()
    val theme by viewModel.readerTheme.collectAsState()
    val style by viewModel.fontStyle.collectAsState()
    val weight by viewModel.fontWeight.collectAsState()
    val italic by viewModel.isItalic.collectAsState()
    val isBionic by viewModel.isBionic.collectAsState()
    val align by viewModel.textAlign.collectAsState()

    Column(modifier = Modifier.fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        Text("Reader Settings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(24.dp))
        
        Text("Font Size: ${fontSize.toInt()}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Slider(value = fontSize, onValueChange = { viewModel.updateFontSize(it) }, valueRange = 12f..40f)

        Spacer(modifier = Modifier.height(16.dp))
        Text("Theme", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            ReaderThemeOption("Black", "black", theme == "black") { viewModel.updateTheme("black") }
            ReaderThemeOption("Grey", "grey", theme == "grey") { viewModel.updateTheme("grey") }
            ReaderThemeOption("Sepia", "sepia", theme == "sepia") { viewModel.updateTheme("sepia") }
            ReaderThemeOption("White", "white", theme == "white") { viewModel.updateTheme("white") }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Style", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilterChip(selected = weight == "bold", onClick = { viewModel.updateFontWeight(if(weight=="bold") "normal" else "bold") }, label = { Text("Bold") })
            FilterChip(selected = italic, onClick = { viewModel.toggleItalic() }, label = { Text("Italic") })
            FilterChip(selected = isBionic, onClick = { viewModel.toggleBionic() }, label = { Text("Bionic") })
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Font Family", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            FilterChip(selected = style == "sans-serif", onClick = { viewModel.updateFontStyle("sans-serif") }, label = { Text("Sans") })
            FilterChip(selected = style == "serif", onClick = { viewModel.updateFontStyle("serif") }, label = { Text("Serif") })
            FilterChip(selected = style == "monospace", onClick = { viewModel.updateFontStyle("monospace") }, label = { Text("Mono") })
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text("Alignment", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            IconButton(onClick = { viewModel.updateTextAlign("left") }) { 
                Icon(Icons.AutoMirrored.Filled.FormatAlignLeft, null, tint = if(align=="left") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) 
            }
            IconButton(onClick = { viewModel.updateTextAlign("center") }) { 
                Icon(Icons.Default.FormatAlignCenter, null, tint = if(align=="center") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) 
            }
            IconButton(onClick = { viewModel.updateTextAlign("right") }) { 
                Icon(Icons.AutoMirrored.Filled.FormatAlignRight, null, tint = if(align=="right") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) 
            }
            IconButton(onClick = { viewModel.updateTextAlign("justify") }) { 
                Icon(Icons.Default.FormatAlignJustify, null, tint = if(align=="justify") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) 
            }
        }
    }
}

@Composable
fun ReaderThemeOption(label: String, value: String, isSelected: Boolean, onClick: () -> Unit) {
    val bgColor = when(value) {
        "grey" -> Color(0xFF333333)
        "sepia" -> Color(0xFFf4ecd8)
        "white" -> Color.White
        else -> Color.Black
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(2.dp, if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
            .clickable { onClick() }
        )
        Text(label, color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}
