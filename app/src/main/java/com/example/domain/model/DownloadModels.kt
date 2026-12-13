package com.example.domain.model

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class DownloadItem(
    val imageId: String,
    val title: String,
    val missionName: String,
    val roverName: String,
    val cameraName: String,
    val sol: Int?,
    val remoteUrl: String,
    val thumbUrl: String,
    val originalFilename: String,
    val localFilePath: String?,
    val status: DownloadStatus,
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val supportsResume: Boolean,
    val errorMessage: String?,
    val createdAt: Long,
    val updatedAt: Long
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (bytesDownloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}
