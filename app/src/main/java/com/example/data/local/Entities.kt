package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.ProcessingStatus

@Entity(
    tableName = "cached_images",
    indices = [
        Index(value = ["missionId", "sol"]),
        Index(value = ["cachedAt"])
    ]
)
data class CachedImageEntity(
    @PrimaryKey val id: String,
    val missionId: String,
    val roverName: String,
    val cameraCode: String,
    val cameraName: String,
    val sol: Int?,
    val earthDate: String?,
    val dateTakenUtc: String?,
    val dateTakenMars: String?,
    val title: String,
    val caption: String?,
    val credit: String,
    val sourcePageUrl: String?,
    val thumbUrl: String,
    val mediumUrl: String,
    val largeUrl: String,
    val fullResUrl: String,
    val originalFilename: String,
    val dimensions: String?,
    val fileFormat: String,
    val processingStatus: String,
    val site: Int?,
    val drive: String?,
    val mastAzimuth: String?,
    val mastElevation: String?,
    val filterName: String?,
    val spacecraftClock: String?,
    val sampleType: String?,
    val cachedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "favorites",
    indices = [Index(value = ["savedAt"])]
)
data class FavoriteEntity(
    @PrimaryKey val imageId: String,
    val missionId: String,
    val roverName: String,
    val cameraCode: String,
    val cameraName: String,
    val sol: Int?,
    val earthDate: String?,
    val dateTakenUtc: String?,
    val dateTakenMars: String?,
    val title: String,
    val caption: String?,
    val credit: String,
    val sourcePageUrl: String?,
    val thumbUrl: String,
    val mediumUrl: String,
    val largeUrl: String,
    val fullResUrl: String,
    val originalFilename: String,
    val dimensions: String?,
    val fileFormat: String,
    val processingStatus: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recently_viewed",
    indices = [Index(value = ["viewedAt"])]
)
data class RecentlyViewedEntity(
    @PrimaryKey val imageId: String,
    val missionId: String,
    val roverName: String,
    val cameraCode: String,
    val cameraName: String,
    val sol: Int?,
    val earthDate: String?,
    val title: String,
    val thumbUrl: String,
    val fullResUrl: String,
    val processingStatus: String,
    val viewedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "downloads",
    indices = [Index(value = ["status", "updatedAt"])]
)
data class DownloadEntity(
    @PrimaryKey val imageId: String,
    val title: String,
    val missionName: String,
    val roverName: String,
    val cameraName: String,
    val sol: Int?,
    val remoteUrl: String,
    val thumbUrl: String,
    val originalFilename: String,
    val localFilePath: String?,
    val status: String,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val supportsResume: Boolean,
    val errorMessage: String?,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "search_history",
    indices = [Index(value = ["searchedAt"])]
)
data class SearchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val missionId: String,
    val querySummary: String,
    val cameraCode: String?,
    val solMin: Int?,
    val solMax: Int?,
    val keyword: String,
    val searchedAt: Long = System.currentTimeMillis()
)

fun MarsImage.toCachedEntity(): CachedImageEntity = CachedImageEntity(
    id = id,
    missionId = missionId.id,
    roverName = roverName,
    cameraCode = cameraCode,
    cameraName = cameraName,
    sol = sol,
    earthDate = earthDate,
    dateTakenUtc = dateTakenUtc,
    dateTakenMars = dateTakenMars,
    title = title,
    caption = caption,
    credit = credit,
    sourcePageUrl = sourcePageUrl,
    thumbUrl = thumbUrl,
    mediumUrl = mediumUrl,
    largeUrl = largeUrl,
    fullResUrl = fullResUrl,
    originalFilename = originalFilename,
    dimensions = dimensions,
    fileFormat = fileFormat,
    processingStatus = processingStatus.name,
    site = site,
    drive = drive,
    mastAzimuth = mastAzimuth,
    mastElevation = mastElevation,
    filterName = filterName,
    spacecraftClock = spacecraftClock,
    sampleType = sampleType
)

fun CachedImageEntity.toDomain(): MarsImage = MarsImage(
    id = id,
    missionId = MissionId.fromId(missionId),
    roverName = roverName,
    cameraCode = cameraCode,
    cameraName = cameraName,
    sol = sol,
    earthDate = earthDate,
    dateTakenUtc = dateTakenUtc,
    dateTakenMars = dateTakenMars,
    title = title,
    caption = caption,
    credit = credit,
    sourcePageUrl = sourcePageUrl,
    thumbUrl = thumbUrl,
    mediumUrl = mediumUrl,
    largeUrl = largeUrl,
    fullResUrl = fullResUrl,
    originalFilename = originalFilename,
    dimensions = dimensions,
    fileFormat = fileFormat,
    processingStatus = runCatching { ProcessingStatus.valueOf(processingStatus) }
        .getOrDefault(ProcessingStatus.UNVERIFIED_PROCESSING),
    site = site,
    drive = drive,
    mastAzimuth = mastAzimuth,
    mastElevation = mastElevation,
    filterName = filterName,
    spacecraftClock = spacecraftClock,
    sampleType = sampleType
)

fun MarsImage.toFavoriteEntity(): FavoriteEntity = FavoriteEntity(
    imageId = id,
    missionId = missionId.id,
    roverName = roverName,
    cameraCode = cameraCode,
    cameraName = cameraName,
    sol = sol,
    earthDate = earthDate,
    dateTakenUtc = dateTakenUtc,
    dateTakenMars = dateTakenMars,
    title = title,
    caption = caption,
    credit = credit,
    sourcePageUrl = sourcePageUrl,
    thumbUrl = thumbUrl,
    mediumUrl = mediumUrl,
    largeUrl = largeUrl,
    fullResUrl = fullResUrl,
    originalFilename = originalFilename,
    dimensions = dimensions,
    fileFormat = fileFormat,
    processingStatus = processingStatus.name
)

fun FavoriteEntity.toDomain(): MarsImage = MarsImage(
    id = imageId,
    missionId = MissionId.fromId(missionId),
    roverName = roverName,
    cameraCode = cameraCode,
    cameraName = cameraName,
    sol = sol,
    earthDate = earthDate,
    dateTakenUtc = dateTakenUtc,
    dateTakenMars = dateTakenMars,
    title = title,
    caption = caption,
    credit = credit,
    sourcePageUrl = sourcePageUrl,
    thumbUrl = thumbUrl,
    mediumUrl = mediumUrl,
    largeUrl = largeUrl,
    fullResUrl = fullResUrl,
    originalFilename = originalFilename,
    dimensions = dimensions,
    fileFormat = fileFormat,
    processingStatus = runCatching { ProcessingStatus.valueOf(processingStatus) }
        .getOrDefault(ProcessingStatus.UNVERIFIED_PROCESSING)
)

fun DownloadEntity.toDomain(): DownloadItem = DownloadItem(
    imageId = imageId,
    title = title,
    missionName = missionName,
    roverName = roverName,
    cameraName = cameraName,
    sol = sol,
    remoteUrl = remoteUrl,
    thumbUrl = thumbUrl,
    originalFilename = originalFilename,
    localFilePath = localFilePath,
    status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
    bytesDownloaded = bytesDownloaded,
    totalBytes = totalBytes,
    supportsResume = supportsResume,
    errorMessage = errorMessage,
    createdAt = createdAt,
    updatedAt = updatedAt
)
