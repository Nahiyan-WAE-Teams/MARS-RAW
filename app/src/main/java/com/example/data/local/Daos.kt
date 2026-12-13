package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ImageCacheDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(images: List<CachedImageEntity>)

    @Query("SELECT * FROM cached_images WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): CachedImageEntity?

    @Query("SELECT * FROM cached_images WHERE missionId = :missionId ORDER BY sol DESC, cachedAt DESC LIMIT :limit")
    suspend fun getRecentByMission(missionId: String, limit: Int = 30): List<CachedImageEntity>

    @Query("DELETE FROM cached_images WHERE cachedAt < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long)

    @Query("DELETE FROM cached_images")
    suspend fun clearAll()
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY savedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE imageId = :imageId)")
    fun observeIsFavorite(imageId: String): Flow<Boolean>

    @Query("SELECT * FROM favorites WHERE imageId = :imageId LIMIT 1")
    suspend fun getById(imageId: String): FavoriteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE imageId = :imageId")
    suspend fun deleteById(imageId: String)
}

@Dao
interface RecentlyViewedDao {
    @Query("SELECT * FROM recently_viewed ORDER BY viewedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 12): Flow<List<RecentlyViewedEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentlyViewedEntity)

    @Query("DELETE FROM recently_viewed")
    suspend fun clearAll()
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE imageId = :imageId LIMIT 1")
    fun observeById(imageId: String): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE imageId = :imageId LIMIT 1")
    suspend fun getById(imageId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("DELETE FROM downloads WHERE imageId = :imageId")
    suspend fun deleteById(imageId: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearHistory()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 10): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}
