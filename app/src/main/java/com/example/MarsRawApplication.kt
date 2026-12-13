package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.example.data.local.MarsRawDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.remote.adapter.CuriositySourceAdapter
import com.example.data.remote.adapter.HistoricalNasaLibraryAdapter
import com.example.data.remote.adapter.MissionSourceAdapter
import com.example.data.remote.adapter.PerseveranceSourceAdapter
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.MarsArchiveRepository
import com.example.domain.model.MissionId
import com.example.infrastructure.download.MarsDownloadManager
import com.example.infrastructure.network.NetworkModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MarsRawApplication : Application(), ImageLoaderFactory {

    val database: MarsRawDatabase by lazy { MarsRawDatabase.getInstance(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }

    private val adapters: Map<MissionId, MissionSourceAdapter> by lazy {
        mapOf(
            MissionId.PERSEVERANCE to PerseveranceSourceAdapter(NetworkModule.mars2020ApiService),
            MissionId.CURIOSITY to CuriositySourceAdapter(NetworkModule.mslApiService),
            MissionId.OPPORTUNITY to HistoricalNasaLibraryAdapter(
                MissionId.OPPORTUNITY,
                NetworkModule.nasaImagesLibraryApiService
            ),
            MissionId.SPIRIT to HistoricalNasaLibraryAdapter(
                MissionId.SPIRIT,
                NetworkModule.nasaImagesLibraryApiService
            ),
            MissionId.SOJOURNER to HistoricalNasaLibraryAdapter(
                MissionId.SOJOURNER,
                NetworkModule.nasaImagesLibraryApiService
            )
        )
    }

    val archiveRepository: MarsArchiveRepository by lazy {
        MarsArchiveRepository(
            context = this,
            adapters = adapters,
            imageCacheDao = database.imageCacheDao(),
            recentlyViewedDao = database.recentlyViewedDao(),
            searchHistoryDao = database.searchHistoryDao(),
            okHttpClient = NetworkModule.okHttpClient
        )
    }

    val favoritesRepository: FavoritesRepository by lazy {
        FavoritesRepository(database.favoriteDao())
    }

    val downloadManager: MarsDownloadManager by lazy {
        MarsDownloadManager(
            context = this,
            downloadDao = database.downloadDao(),
            settingsDataStore = settingsDataStore,
            okHttpClient = NetworkModule.downloadClient
        )
    }

    override fun newImageLoader(): ImageLoader {
        val maxDiskMb = runCatching {
            runBlocking { settingsDataStore.settingsFlow.first().maxDiskCacheMb }
        }.getOrDefault(250)
        return NetworkModule.createImageLoader(this, maxDiskMb)
    }
}
