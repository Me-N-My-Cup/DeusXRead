package com.asmodeus.deusxread.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "library")
data class LibraryEntity(
    @PrimaryKey val url: String,
    val title: String,
    val coverUrl: String,
    val sourceName: String,
    val totalChapters: Int = 0
)
