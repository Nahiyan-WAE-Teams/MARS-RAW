package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.FavoriteDao
import com.example.data.local.ImageCacheDao
import com.example.data.local.RecentlyViewedDao
import com.example.data.local.RecentlyViewedEntity
import com.example.data.local.SearchHistoryDao
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.toCachedEntity
import com.example.data.local.toDomain
import com.example.data.local.toFavoriteEntity
import com.example.data.remote.adapter.MissionSourceAdapter
import com.example.domain.MissionCatalog
import com.example.domain.model.ImagePageResult
import com.example.domain.model.ImageSearchFilter
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.ProcessingStatus
import com.example.domain.model.SourceEndpointStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

class MarsArchiveRepository(
    private val context: Context,
    private val adapters: Map<MissionId, MissionSourceAdapter>,
    private val imageCacheDao: ImageCacheDao,
    private val recentlyViewedDao: RecentlyViewedDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val okHttpClient: OkHttpClient
) {
    private val inMemoryImages = LinkedHashMap<String, MarsImage>(128, 0.75f, true)
    @Volatile
    private var activeSequence: List<MarsImage> = emptyList()

    fun setActiveSequence(images: List<MarsImage>) {
        activeSequence = images
        if (images.isNotEmpty()) {
            synchronized(inMemoryImages) {
                images.forEach { inMemoryImages[it.id] = it }
            }
        }
    }

    suspend fun getImageSequenceFor(imageId: String): List<MarsImage> = withContext(Dispatchers.IO) {
        val current = activeSequence
        if (current.any { it.id == imageId }) {
            return@withContext current
        }
        val single = getImageById(imageId) ?: return@withContext emptyList()
        val sameMission = imageCacheDao.getRecentByMission(single.missionId.id, 48).map { it.toDomain() }
        if (sameMission.any { it.id == imageId }) sameMission else listOf(single) + sameMission
    }

    suspend fun fetchMissionImages(
        filter: ImageSearchFilter,
        page: Int,
        pageSize: Int = 24
    ): Result<ImagePageResult> = withContext(Dispatchers.IO) {
        val adapter = adapters[filter.missionId]
            ?: return@withContext Result.failure(IllegalStateException("No adapter configured for ${filter.missionId}"))

        runCatching {
            val result = adapter.fetchImages(filter, page, pageSize)
            cacheImages(result.images)
            result
        }.recoverCatching { error ->
            // Fallback to Room cached images only if page 0 and offline/unavailable, clearly tagged
            if (page == 0 && filter.cameraCode == null && filter.solMin == null && filter.keyword.isBlank()) {
                val cached = imageCacheDao.getRecentByMission(filter.missionId.id, pageSize)
                if (cached.isNotEmpty()) {
                    val domainList = cached.map { it.toDomain() }
                    domainList.forEach { synchronized(inMemoryImages) { inMemoryImages[it.id] = it } }
                    return@recoverCatching ImagePageResult(
                        images = domainList,
                        totalResults = domainList.size,
                        currentPage = 0,
                        hasMore = false,
                        sourceLabel = "Offline Cache (${MissionCatalog.byId(filter.missionId).roverName})"
                    )
                }
            }
            throw error
        }
    }

    suspend fun getImageById(imageId: String): MarsImage? = withContext(Dispatchers.IO) {
        synchronized(inMemoryImages) {
            inMemoryImages[imageId]
        }?.let { return@withContext it }

        imageCacheDao.getById(imageId)?.toDomain()?.also {
            synchronized(inMemoryImages) { inMemoryImages[it.id] = it }
        }
    }

    suspend fun resolveFullResolutionUrl(image: MarsImage): String = withContext(Dispatchers.IO) {
        val adapter = adapters[image.missionId] ?: return@withContext image.fullResUrl
        adapter.resolveFullResolutionUrl(image)
    }

    suspend fun recordRecentlyViewed(image: MarsImage) = withContext(Dispatchers.IO) {
        synchronized(inMemoryImages) { inMemoryImages[image.id] = image }
        imageCacheDao.upsertAll(listOf(image.toCachedEntity()))
        recentlyViewedDao.upsert(
            RecentlyViewedEntity(
                imageId = image.id,
                missionId = image.missionId.id,
                roverName = image.roverName,
                cameraCode = image.cameraCode,
                cameraName = image.cameraName,
                sol = image.sol,
                earthDate = image.earthDate,
                title = image.title,
                thumbUrl = image.thumbUrl,
                fullResUrl = image.fullResUrl,
                processingStatus = image.processingStatus.name
            )
        )
    }

    fun observeRecentlyViewed(limit: Int = 10): Flow<List<MarsImage>> =
        recentlyViewedDao.observeRecent(limit).map { rows ->
            rows.map { row ->
                MarsImage(
                    id = row.imageId,
                    missionId = MissionId.fromId(row.missionId),
                    roverName = row.roverName,
                    cameraCode = row.cameraCode,
                    cameraName = row.cameraName,
                    sol = row.sol,
                    earthDate = row.earthDate,
                    dateTakenUtc = null,
                    dateTakenMars = null,
                    title = row.title,
                    caption = null,
                    credit = "NASA/JPL-Caltech",
                    sourcePageUrl = null,
                    thumbUrl = row.thumbUrl,
                    mediumUrl = row.thumbUrl,
                    largeUrl = row.fullResUrl,
                    fullResUrl = row.fullResUrl,
                    originalFilename = "${row.imageId}.jpg",
                    dimensions = null,
                    fileFormat = row.fullResUrl.substringAfterLast('.', "JPG").uppercase(),
                    processingStatus = runCatching { ProcessingStatus.valueOf(row.processingStatus) }
                        .getOrDefault(ProcessingStatus.UNVERIFIED_PROCESSING)
                )
            }
        }

    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> =
        searchHistoryDao.observeRecent(10)

    suspend fun saveSearchHistory(filter: ImageSearchFilter) = withContext(Dispatchers.IO) {
        val missionName = MissionCatalog.byId(filter.missionId).roverName
        val parts = buildList {
            add(missionName)
            filter.cameraCode?.takeIf { it.isNotBlank() }?.let { add(it) }
            if (filter.solMin != null || filter.solMax != null) {
                add("Sol ${filter.solMin ?: 0}–${filter.solMax ?: "latest"}")
            }
            if (filter.keyword.isNotBlank()) add("\"${filter.keyword}\"")
        }
        searchHistoryDao.insert(
            SearchHistoryEntity(
                missionId = filter.missionId.id,
                querySummary = parts.joinToString(" • "),
                cameraCode = filter.cameraCode,
                solMin = filter.solMin,
                solMax = filter.solMax,
                keyword = filter.keyword
            )
        )
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        searchHistoryDao.clearAll()
    }

    suspend fun checkSourcesAvailability(): List<SourceEndpointStatus> = withContext(Dispatchers.IO) {
        coroutineScope {
            val mars2020 = async {
                probeEndpoint(
                    id = "mars2020",
                    name = "Perseverance Raw Feed",
                    host = "mars.nasa.gov/rss/api",
                    url = "https://mars.nasa.gov/rss/api/?feed=raw_images&category=mars2020&feedtype=json&ver=1.2&num=1&page=0",
                    note = "Direct Mars 2020 raw camera downlink JSON feed"
                )
            }
            val msl = async {
                probeEndpoint(
                    id = "msl",
                    name = "Curiosity Raw Feed",
                    host = "mars.nasa.gov/api/v1",
                    url = "https://mars.nasa.gov/api/v1/raw_image_items/?per_page=1&page=0&condition_1=msl:mission",
                    note = "Direct MSL raw camera items JSON feed"
                )
            }
            val nasaLibrary = async {
                probeEndpoint(
                    id = "nasa_images",
                    name = "NASA Image Library",
                    host = "images-api.nasa.gov",
                    url = "https://images-api.nasa.gov/search?q=Opportunity+rover&media_type=image&page_size=1",
                    note = "Curated archive for Spirit, Opportunity & Sojourner"
                )
            }
            listOf(mars2020.await(), msl.await(), nasaLibrary.await())
        }
    }

    private fun probeEndpoint(
        id: String,
        name: String,
        host: String,
        url: String,
        note: String
    ): SourceEndpointStatus {
        val start = System.currentTimeMillis()
        return try {
            val req = Request.Builder().url(url).get().build()
            okHttpClient.newCall(req).execute().use { resp ->
                val elapsed = System.currentTimeMillis() - start
                SourceEndpointStatus(
                    id = id,
                    name = name,
                    endpointHost = host,
                    isAvailable = resp.isSuccessful,
                    latencyMs = elapsed,
                    note = if (resp.isSuccessful) note else "HTTP ${resp.code} returned"
                )
            }
        } catch (e: Exception) {
            SourceEndpointStatus(
                id = id,
                name = name,
                endpointHost = host,
                isAvailable = false,
                latencyMs = null,
                note = "Offline or unreachable: ${e.javaClass.simpleName}"
            )
        }
    }

    suspend fun prepareShareImageUri(image: MarsImage, resolvedUrl: String): Uri? = withContext(Dispatchers.IO) {
        val shareDir = File(context.cacheDir, "share").apply { mkdirs() }
        val ext = image.fileFormat.lowercase().takeIf { it == "png" || it == "jpg" || it == "jpeg" } ?: "jpg"
        val outFile = File(shareDir, "${image.id.take(40)}.$ext")
        runCatching {
            val req = Request.Builder().url(resolvedUrl).build()
            okHttpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val bytes = resp.body?.bytes() ?: return@runCatching null
                // Validate decodable image before sharing
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                if (opts.outWidth <= 0) return@runCatching null
                FileOutputStream(outFile).use { it.write(bytes) }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
        }.getOrNull()
    }

    fun getDiskCacheSizeBytes(): Long {
        val dir = File(context.cacheDir, "image_cache")
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    suspend fun clearImageCaches() = withContext(Dispatchers.IO) {
        runCatching { File(context.cacheDir, "image_cache").deleteRecursively() }
        runCatching { File(context.cacheDir, "share").deleteRecursively() }
        imageCacheDao.clearAll()
    }

    private suspend fun cacheImages(images: List<MarsImage>) {
        if (images.isEmpty()) return
        synchronized(inMemoryImages) {
            images.forEach { inMemoryImages[it.id] = it }
        }
        imageCacheDao.upsertAll(images.map { it.toCachedEntity() })
    }
}

class FavoritesRepository(
    private val favoriteDao: FavoriteDao
) {
    val favoritesFlow: Flow<List<MarsImage>> = favoriteDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    fun observeIsFavorite(imageId: String): Flow<Boolean> = favoriteDao.observeIsFavorite(imageId)

    suspend fun toggleFavorite(image: MarsImage) {
        val existing = favoriteDao.getById(image.id)
        if (existing != null) {
            favoriteDao.deleteById(image.id)
        } else {
            favoriteDao.insert(image.toFavoriteEntity())
        }
    }

    suspend fun removeFavorite(imageId: String) {
        favoriteDao.deleteById(imageId)
    }
}
