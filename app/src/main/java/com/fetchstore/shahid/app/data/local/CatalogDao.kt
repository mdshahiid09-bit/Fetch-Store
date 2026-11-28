package com.fetchstore.shahid.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CatalogDao {

    @Query("SELECT * FROM cached_apps ORDER BY featured DESC, name ASC")
    fun observeApps(): Flow<List<CachedAppEntity>>

    @Query("SELECT * FROM cached_apps WHERE id = :id LIMIT 1")
    suspend fun getAppById(id: String): CachedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertApps(apps: List<CachedAppEntity>)

    @Query("DELETE FROM cached_apps")
    suspend fun clearApps()

    @Query("DELETE FROM cached_apps WHERE sourceCatalogUrl = :source")
    suspend fun deleteAppsBySource(source: String)

    @Query("SELECT * FROM cached_releases")
    fun observeReleases(): Flow<List<CachedReleaseEntity>>

    @Query("SELECT * FROM cached_releases WHERE repoKey = :repoKey LIMIT 1")
    suspend fun getRelease(repoKey: String): CachedReleaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRelease(release: CachedReleaseEntity)

    @Query("DELETE FROM cached_releases")
    suspend fun clearReleases()

    @Query("SELECT * FROM download_history ORDER BY downloadedAt DESC")
    fun observeDownloadHistory(): Flow<List<DownloadHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDownloadHistory(entry: DownloadHistoryEntity)

    @Query("DELETE FROM download_history WHERE appId = :appId")
    suspend fun deleteDownloadHistory(appId: String)

    @Query("DELETE FROM download_history")
    suspend fun clearAllDownloadHistory()

    @Query("SELECT appId FROM bookmarks")
    fun observeBookmarkIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE appId = :appId")
    suspend fun removeBookmark(appId: String)
}
