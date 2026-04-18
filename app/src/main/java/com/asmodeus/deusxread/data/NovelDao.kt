package com.asmodeus.deusxread.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.asmodeus.deusxread.data.entity.ChapterEntity
import com.asmodeus.deusxread.data.entity.HistoryEntity
import com.asmodeus.deusxread.data.entity.LibraryEntity
import com.asmodeus.deusxread.model.NovelResult
import kotlinx.coroutines.flow.Flow

@Dao
interface NovelDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addToLibrary(novel: LibraryEntity)

    @Query("DELETE FROM library WHERE url = :url")
    suspend fun removeFromLibrary(url: String)

    @Query("SELECT * FROM library")
    fun getLibrary(): Flow<List<LibraryEntity>>

    @Query("SELECT * FROM library")
    suspend fun getLibraryOnce(): List<LibraryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveDownloadedChapter(chapter: ChapterEntity)

    @Query("SELECT content FROM downloads WHERE chapterUrl = :url LIMIT 1")
    suspend fun getDownloadedContent(url: String): String?

    @Query("DELETE FROM downloads WHERE novelUrl = :url")
    suspend fun deleteDownloadedChapters(url: String)

    @Query("SELECT * FROM downloads WHERE novelUrl = :url ORDER BY chapterUrl ASC")
    suspend fun getDownloadedChaptersForNovel(url: String): List<ChapterEntity>

    @Query("SELECT DISTINCT novelUrl FROM downloads")
    fun getDownloadedNovelUrls(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveHistory(history: HistoryEntity)

    @Query("DELETE FROM history")
    suspend fun clearHistory()

    @Query("""
        SELECT library.* FROM library 
        LEFT JOIN history ON library.url = history.novelUrl 
        ORDER BY history.timestamp DESC
    """)
    fun getLibrarySortedByHistory(): Flow<List<LibraryEntity>>

    @Query("SELECT * FROM history WHERE novelUrl = :url LIMIT 1")
    fun getHistoryForNovelFlow(url: String): Flow<HistoryEntity?>

    @Query("SELECT * FROM history WHERE novelUrl = :url LIMIT 1")
    suspend fun getHistoryForNovel(url: String): HistoryEntity?

    @Query("SELECT novelTitle AS title, novelUrl AS url, coverUrl, timestamp, chapterIndex FROM history ORDER BY timestamp DESC")
    fun getHistoryList(): Flow<List<NovelResult>>
}
