package com.asmodeus.deusxread.model

data class NovelResult(
    val title: String,
    val url: String,
    val coverUrl: String,
    val timestamp: Long = 0,
    val chapterIndex: Int = 0
) {
    constructor(title: String, url: String, coverUrl: String) : this(title, url, coverUrl, 0, 0)
}
