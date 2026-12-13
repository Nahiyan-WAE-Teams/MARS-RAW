package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedImageEntity::class,
        FavoriteEntity::class,
        RecentlyViewedEntity::class,
        DownloadEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MarsRawDatabase : RoomDatabase() {
    abstract fun imageCacheDao(): ImageCacheDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun recentlyViewedDao(): RecentlyViewedDao
    abstract fun downloadDao(): DownloadDao
    abstract fun searchHistoryDao(): SearchHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: MarsRawDatabase? = null

        fun getInstance(context: Context): MarsRawDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MarsRawDatabase::class.java,
                    "mars_raw.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
