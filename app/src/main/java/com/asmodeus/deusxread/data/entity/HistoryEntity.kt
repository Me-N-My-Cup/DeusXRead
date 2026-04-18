package com.asmodeus.deusxread.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey val novelUrl: String,
    val novelTitle: String,
    val coverUrl: String,
    val chapterUrl: String,
    val chapterTitle: String,
    val timestamp: Long,
    val chapterIndex: Int = 0
)
