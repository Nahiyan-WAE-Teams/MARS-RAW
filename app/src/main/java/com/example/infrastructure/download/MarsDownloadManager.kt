package com.example.infrastructure.download

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.toDomain
import com.example.domain.MissionCatalog
import com.example.domain.model.DownloadItem
import com.example.domain.model.DownloadStatus
import com.example.domain.model.MarsImage
import com.example.infrastructure.network.UrlSanitizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

class MarsDownloadManager(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val settingsDataStore: SettingsDataStore,
    private val okHttpClient: OkHttpClient
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    private val downloadsDir: File by lazy {
        File(context.filesDir, "downloads").apply { mkdirs() }
    }

    val downloadsFlow: Flow<List<DownloadItem>> = downloadDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    fun observeDownload(imageId: String): Flow<DownloadItem?> =
        downloadDao.observeById(imageId).map { it?.toDomain() }

    suspend fun enqueueDownload(image: MarsImage, resolvedFullUrl: String? = null): Result<Unit> {
        val targetUrl = UrlSanitizer.toSafeHttpsUrl(resolvedFullUrl ?: image.fullResUrl)
        if (!UrlSanitizer.isValidExternalUrl(targetUrl)) {
            return Result.failure(IllegalArgumentException("Invalid or missing HTTPS image URL"))
        }

        val existing = downloadDao.getById(image.id)
        if (existing != null) {
            val status = runCatching { DownloadStatus.valueOf(existing.status) }.getOrNull()
            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                return Result.success(Unit) // Duplicate download prevention
            }
            if (status == DownloadStatus.COMPLETED &&
                existing.localFilePath != null &&
                File(existing.localFilePath).exists()
            ) {
                return Result.success(Unit) // Already downloaded locally
            }
        }

        val missionName = MissionCatalog.byId(image.missionId).name
        val safeName = sanitizeFilename(image.originalFilename.ifBlank { "${image.id}.jpg" })
        val targetFile = File(downloadsDir, "${image.id}_$safeName")
        val now = System.currentTimeMillis()

        val entity = DownloadEntity(
            imageId = image.id,
            title = image.title,
            missionName = missionName,
            roverName = image.roverName,
            cameraName = image.cameraName,
            sol = image.sol,
            remoteUrl = targetUrl,
            thumbUrl = image.thumbUrl,
            originalFilename = safeName,
            localFilePath = targetFile.absolutePath,
            status = DownloadStatus.QUEUED.name,
            bytesDownloaded = 0L,
            totalBytes = 0L,
            supportsResume = false,
            errorMessage = null,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        downloadDao.upsert(entity)
        startWorker(entity)
        return Result.success(Unit)
    }

    fun pauseDownload(imageId: String) {
        activeJobs.remove(imageId)?.cancel()
        scope.launch {
            val current = downloadDao.getById(imageId) ?: return@launch
            downloadDao.upsert(
                current.copy(
                    status = DownloadStatus.PAUSED.name,
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun resumeOrRetryDownload(imageId: String) {
        scope.launch {
            val current = downloadDao.getById(imageId) ?: return@launch
            if (activeJobs.containsKey(imageId)) return@launch
            val updated = current.copy(
                status = DownloadStatus.QUEUED.name,
                errorMessage = null,
                updatedAt = System.currentTimeMillis()
            )
            downloadDao.upsert(updated)
            startWorker(updated)
        }
    }

    fun cancelDownload(imageId: String) {
        activeJobs.remove(imageId)?.cancel()
        scope.launch {
            val current = downloadDao.getById(imageId)
            current?.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            if (current != null) {
                downloadDao.upsert(
                    current.copy(
                        status = DownloadStatus.CANCELLED.name,
                        bytesDownloaded = 0L,
                        errorMessage = null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteDownloadRecord(imageId: String) {
        activeJobs.remove(imageId)?.cancel()
        scope.launch {
            val current = downloadDao.getById(imageId)
            current?.localFilePath?.let { path ->
                runCatching { File(path).delete() }
            }
            downloadDao.deleteById(imageId)
        }
    }

    suspend fun clearNonActiveHistory() {
        downloadDao.clearHistory()
    }

    suspend fun getDownloadsTotalBytes(): Long = withContext(Dispatchers.IO) {
        downloadsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun getShareUriForLocalFile(localPath: String): Uri? {
        val file = File(localPath)
        if (!file.exists()) return null
        return runCatching {
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }.getOrNull()
    }

    private fun startWorker(initialEntity: DownloadEntity) {
        if (activeJobs.containsKey(initialEntity.imageId)) return
        val job = scope.launch {
            try {
                val settings = settingsDataStore.settingsFlow.first()
                if (settings.wifiOnlyDownloads && !isOnWifi()) {
                    downloadDao.upsert(
                        initialEntity.copy(
                            status = DownloadStatus.PAUSED.name,
                            errorMessage = "Paused: Wi-Fi-only download preference is enabled.",
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    return@launch
                }

                val targetFile = File(initialEntity.localFilePath ?: File(downloadsDir, initialEntity.originalFilename).absolutePath)
                targetFile.parentFile?.mkdirs()

                val existingBytes = if (targetFile.exists() && initialEntity.supportsResume) {
                    targetFile.length()
                } else {
                    if (targetFile.exists()) targetFile.delete()
                    0L
                }

                val requestBuilder = Request.Builder().url(initialEntity.remoteUrl)
                if (existingBytes > 0L) {
                    requestBuilder.addHeader("Range", "bytes=$existingBytes-")
                }

                val response = okHttpClient.newCall(requestBuilder.build()).execute()
                response.use { resp ->
                    if (!resp.isSuccessful && resp.code != 206) {
                        downloadDao.upsert(
                            initialEntity.copy(
                                status = DownloadStatus.FAILED.name,
                                errorMessage = "Server returned HTTP ${resp.code}",
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        return@launch
                    }

                    val body = resp.body ?: run {
                        downloadDao.upsert(
                            initialEntity.copy(
                                status = DownloadStatus.FAILED.name,
                                errorMessage = "Empty response body from server",
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        return@launch
                    }

                    val isPartial = resp.code == 206
                    val acceptRanges = resp.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
                    val supportsResume = isPartial || acceptRanges
                    val contentLength = body.contentLength()
                    val baseOffset = if (isPartial) existingBytes else 0L
                    val totalSize = if (contentLength > 0L) baseOffset + contentLength else -1L

                    var downloaded = baseOffset
                    downloadDao.upsert(
                        initialEntity.copy(
                            status = DownloadStatus.DOWNLOADING.name,
                            bytesDownloaded = downloaded,
                            totalBytes = totalSize,
                            supportsResume = supportsResume,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                    )

                    val buffer = ByteArray(16 * 1024)
                    var lastProgressPersist = 0L
                    body.byteStream().use { input ->
                        FileOutputStream(targetFile, isPartial).use { output ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read

                                val now = System.currentTimeMillis()
                                if (now - lastProgressPersist > 250L) {
                                    lastProgressPersist = now
                                    downloadDao.upsert(
                                        initialEntity.copy(
                                            status = DownloadStatus.DOWNLOADING.name,
                                            bytesDownloaded = downloaded,
                                            totalBytes = totalSize,
                                            supportsResume = supportsResume,
                                            errorMessage = null,
                                            updatedAt = now
                                        )
                                    )
                                }
                            }
                            output.flush()
                        }
                    }

                    downloadDao.upsert(
                        initialEntity.copy(
                            status = DownloadStatus.COMPLETED.name,
                            bytesDownloaded = downloaded,
                            totalBytes = if (totalSize > 0L) totalSize else downloaded,
                            supportsResume = supportsResume,
                            localFilePath = targetFile.absolutePath,
                            errorMessage = null,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                downloadDao.upsert(
                    initialEntity.copy(
                        status = DownloadStatus.FAILED.name,
                        errorMessage = e.localizedMessage ?: "Download failed due to network error",
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } finally {
                activeJobs.remove(initialEntity.imageId)
            }
        }
        activeJobs[initialEntity.imageId] = job
    }

    private fun isOnWifi(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    private fun sanitizeFilename(raw: String): String =
        raw.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
}
