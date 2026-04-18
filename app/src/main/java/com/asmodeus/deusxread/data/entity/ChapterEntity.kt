package com.asmodeus.deusxread.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "downloads")
data class ChapterEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val novelUrl: String,
    val novelTitle: String,
    val coverUrl: String,
    val chapterUrl: String,
    val title: String,
    val content: String
)
