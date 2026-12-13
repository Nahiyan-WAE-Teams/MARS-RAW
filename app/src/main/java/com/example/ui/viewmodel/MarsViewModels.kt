package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.MarsRawApplication
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.SettingsDataStore
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.MarsArchiveRepository
import com.example.domain.MissionCatalog
import com.example.domain.model.DownloadItem
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.ImageSearchFilter
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.SortOrder
import com.example.domain.model.SourceEndpointStatus
import com.example.domain.model.ThemePreference
import com.example.domain.model.UserSettings
import com.example.infrastructure.download.MarsDownloadManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface UiResult<out T> {
    data object Loading : UiResult<Nothing>
    data class Success<T>(val data: T) : UiResult<T>
    data class Error(val message: String) : UiResult<Nothing>
}

data class HomeUiState(
    val isLoading: Boolean = true,
    val featuredPhotos: List<MarsImage> = emptyList(),
    val recentPerseverance: List<MarsImage> = emptyList(),
    val recentCuriosity: List<MarsImage> = emptyList(),
    val sourceStatuses: List<SourceEndpointStatus> = emptyList(),
    val errorMessage: String? = null
)

class HomeViewModel(
    private val archiveRepository: MarsArchiveRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val recentlyViewed: StateFlow<List<MarsImage>> = archiveRepository.observeRecentlyViewed(10)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    init {
        loadHome(forceRefresh = false)
    }

    fun loadHome(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            if (!forceRefresh && _uiState.value.featuredPhotos.isNotEmpty()) return@launch
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }

            val statusJob = archiveRepository.checkSourcesAvailability()
            val persResult = archiveRepository.fetchMissionImages(
                ImageSearchFilter(missionId = MissionId.PERSEVERANCE, sortOrder = SortOrder.SOL_DESC),
                page = 0,
                pageSize = 12
            )
            val curResult = archiveRepository.fetchMissionImages(
                ImageSearchFilter(missionId = MissionId.CURIOSITY, sortOrder = SortOrder.SOL_DESC),
                page = 0,
                pageSize = 12
            )

            val persPhotos = persResult.getOrNull()?.images.orEmpty()
            val curPhotos = curResult.getOrNull()?.images.orEmpty()
            val combined = buildList {
                if (persPhotos.isNotEmpty()) addAll(persPhotos.take(4))
                if (curPhotos.isNotEmpty()) addAll(curPhotos.take(4))
            }

            val err = if (persResult.isFailure && curResult.isFailure) {
                persResult.exceptionOrNull()?.localizedMessage
                    ?: curResult.exceptionOrNull()?.localizedMessage
                    ?: "Unable to reach NASA public archives. Check connectivity and retry."
            } else null

            _uiState.update {
                it.copy(
                    isLoading = false,
                    featuredPhotos = combined,
                    recentPerseverance = persPhotos,
                    recentCuriosity = curPhotos,
                    sourceStatuses = statusJob,
                    errorMessage = err
                )
            }
        }
    }
}

data class GalleryUiState(
    val missionId: MissionId = MissionId.PERSEVERANCE,
    val selectedCameraCode: String? = null,
    val sortOrder: SortOrder = SortOrder.SOL_DESC,
    val isGridMode: Boolean = true,
    val images: List<MarsImage> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val currentPage: Int = 0,
    val totalResults: Int = 0,
    val sourceLabel: String = "",
    val errorMessage: String? = null
)

class GalleryViewModel(
    private val archiveRepository: MarsArchiveRepository,
    initialMissionId: MissionId,
    initialCameraCode: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        GalleryUiState(
            missionId = initialMissionId,
            selectedCameraCode = initialCameraCode
        )
    )
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    init {
        loadFirstPage()
    }

    fun selectCamera(cameraCode: String?) {
        _uiState.update { it.copy(selectedCameraCode = cameraCode) }
        loadFirstPage()
    }

    fun toggleSortOrder() {
        val next = if (_uiState.value.sortOrder == SortOrder.SOL_DESC) SortOrder.SOL_ASC else SortOrder.SOL_DESC
        _uiState.update { it.copy(sortOrder = next) }
        loadFirstPage()
    }

    fun toggleLayoutMode() {
        _uiState.update { it.copy(isGridMode = !it.isGridMode) }
    }

    fun loadFirstPage() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, currentPage = 0) }
            val filter = ImageSearchFilter(
                missionId = state.missionId,
                cameraCode = state.selectedCameraCode,
                sortOrder = state.sortOrder
            )
            archiveRepository.fetchMissionImages(filter, page = 0, pageSize = 24)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            images = page.images,
                            totalResults = page.totalResults,
                            hasMore = page.hasMore,
                            currentPage = 0,
                            sourceLabel = page.sourceLabel,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Failed to load mission imagery"
                        )
                    }
                }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        val nextPage = state.currentPage + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val filter = ImageSearchFilter(
                missionId = state.missionId,
                cameraCode = state.selectedCameraCode,
                sortOrder = state.sortOrder
            )
            archiveRepository.fetchMissionImages(filter, page = nextPage, pageSize = 24)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            isLoadingMore = false,
                            images = (it.images + page.images).distinctBy { img -> img.id },
                            totalResults = page.totalResults,
                            hasMore = page.hasMore,
                            currentPage = nextPage,
                            sourceLabel = page.sourceLabel
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoadingMore = false) }
                }
        }
    }
}

data class SearchUiState(
    val filter: ImageSearchFilter = ImageSearchFilter(),
    val solMinText: String = "",
    val solMaxText: String = "",
    val results: List<MarsImage> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val totalResults: Int = 0,
    val hasMore: Boolean = false,
    val currentPage: Int = 0,
    val sourceLabel: String = "",
    val errorMessage: String? = null
)

class SearchViewModel(
    private val archiveRepository: MarsArchiveRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = archiveRepository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectMission(missionId: MissionId) {
        val profile = MissionCatalog.byId(missionId)
        _uiState.update {
            it.copy(
                filter = it.filter.copy(
                    missionId = missionId,
                    cameraCode = if (profile.supportsCameraFilter) null else null,
                    solMin = if (profile.supportsSolFilter) it.filter.solMin else null,
                    solMax = if (profile.supportsSolFilter) it.filter.solMax else null
                ),
                solMinText = if (profile.supportsSolFilter) it.solMinText else "",
                solMaxText = if (profile.supportsSolFilter) it.solMaxText else ""
            )
        }
    }

    fun selectCamera(cameraCode: String?) {
        _uiState.update { it.copy(filter = it.filter.copy(cameraCode = cameraCode)) }
    }

    fun updateKeyword(keyword: String) {
        _uiState.update { it.copy(filter = it.filter.copy(keyword = keyword)) }
    }

    fun updateSolMin(text: String) {
        val clean = text.filter { it.isDigit() }
        _uiState.update {
            it.copy(
                solMinText = clean,
                filter = it.filter.copy(solMin = clean.toIntOrNull())
            )
        }
    }

    fun updateSolMax(text: String) {
        val clean = text.filter { it.isDigit() }
        _uiState.update {
            it.copy(
                solMaxText = clean,
                filter = it.filter.copy(solMax = clean.toIntOrNull())
            )
        }
    }

    fun selectFormat(format: String?) {
        _uiState.update { it.copy(filter = it.filter.copy(formatFilter = format)) }
    }

    fun executeSearch() {
        val filter = _uiState.value.filter
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, hasSearched = true, errorMessage = null, currentPage = 0) }
            archiveRepository.saveSearchHistory(filter)
            archiveRepository.fetchMissionImages(filter, page = 0, pageSize = 24)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            results = page.images,
                            totalResults = page.totalResults,
                            hasMore = page.hasMore,
                            currentPage = 0,
                            sourceLabel = page.sourceLabel,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "Search request failed"
                        )
                    }
                }
        }
    }

    fun applyHistoryEntry(entry: SearchHistoryEntity) {
        val missionId = MissionId.fromId(entry.missionId)
        _uiState.update {
            it.copy(
                solMinText = entry.solMin?.toString().orEmpty(),
                solMaxText = entry.solMax?.toString().orEmpty(),
                filter = ImageSearchFilter(
                    missionId = missionId,
                    cameraCode = entry.cameraCode,
                    solMin = entry.solMin,
                    solMax = entry.solMax,
                    keyword = entry.keyword
                )
            )
        }
        executeSearch()
    }

    fun clearHistory() {
        viewModelScope.launch { archiveRepository.clearSearchHistory() }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || !state.hasMore) return
        val next = state.currentPage + 1
        viewModelScope.launch {
            archiveRepository.fetchMissionImages(state.filter, page = next, pageSize = 24)
                .onSuccess { page ->
                    _uiState.update {
                        it.copy(
                            results = (it.results + page.images).distinctBy { img -> img.id },
                            hasMore = page.hasMore,
                            currentPage = next
                        )
                    }
                }
        }
    }
}

data class ImageViewerUiState(
    val images: List<MarsImage> = emptyList(),
    val currentIndex: Int = 0,
    val image: MarsImage? = null,
    val resolvedFullUrls: Map<String, String> = emptyMap(),
    val fullResEnabledIds: Set<String> = emptySet(),
    val isResolvingFullRes: Boolean = false,
    val isLoading: Boolean = true,
    val isPreparingShare: Boolean = false,
    val statusBanner: String? = null
) {
    val resolvedFullUrl: String
        get() = image?.let { resolvedFullUrls[it.id] ?: it.fullResUrl }.orEmpty()

    val isFullResMode: Boolean
        get() = image != null && fullResEnabledIds.contains(image.id)
}

@OptIn(ExperimentalCoroutinesApi::class)
class ImageViewerViewModel(
    private val imageId: String,
    private val archiveRepository: MarsArchiveRepository,
    private val favoritesRepository: FavoritesRepository,
    private val downloadManager: MarsDownloadManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(ImageViewerUiState())
    val uiState: StateFlow<ImageViewerUiState> = _uiState.asStateFlow()

    private val currentImageIdFlow = MutableStateFlow(imageId)

    val isFavorite: StateFlow<Boolean> = currentImageIdFlow
        .flatMapLatest { id -> favoritesRepository.observeIsFavorite(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val downloadItem: StateFlow<DownloadItem?> = currentImageIdFlow
        .flatMapLatest { id -> downloadManager.observeDownload(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allDownloads: StateFlow<Map<String, DownloadItem>> = downloadManager.downloadsFlow
        .map { list -> list.associateBy { it.imageId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    init {
        loadSequence()
    }

    private fun loadSequence() {
        viewModelScope.launch {
            val sequence = archiveRepository.getImageSequenceFor(imageId)
            if (sequence.isNotEmpty()) {
                val startIdx = sequence.indexOfFirst { it.id == imageId }.coerceAtLeast(0)
                val initial = sequence[startIdx]
                currentImageIdFlow.value = initial.id
                archiveRepository.recordRecentlyViewed(initial)
                _uiState.update {
                    it.copy(
                        images = sequence,
                        currentIndex = startIdx,
                        image = initial,
                        isLoading = false
                    )
                }
            } else {
                val favs = favoritesRepository.favoritesFlow.first()
                val fav = favs.firstOrNull { it.id == imageId }
                if (fav != null) {
                    val startIdx = favs.indexOfFirst { it.id == imageId }.coerceAtLeast(0)
                    currentImageIdFlow.value = fav.id
                    archiveRepository.recordRecentlyViewed(fav)
                    _uiState.update {
                        it.copy(
                            images = favs,
                            currentIndex = startIdx,
                            image = fav,
                            isLoading = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, statusBanner = "Image metadata unavailable offline.")
                    }
                }
            }
        }
    }

    fun onPageSelected(index: Int) {
        val list = _uiState.value.images
        if (index !in list.indices || index == _uiState.value.currentIndex) return
        val selected = list[index]
        currentImageIdFlow.value = selected.id
        _uiState.update {
            it.copy(
                currentIndex = index,
                image = selected
            )
        }
        viewModelScope.launch {
            archiveRepository.recordRecentlyViewed(selected)
        }
    }

    fun toggleFullResolution() {
        val current = _uiState.value
        val img = current.image ?: return
        if (current.isFullResMode) {
            _uiState.update { it.copy(fullResEnabledIds = it.fullResEnabledIds - img.id) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isResolvingFullRes = true) }
            val resolved = archiveRepository.resolveFullResolutionUrl(img)
            _uiState.update {
                it.copy(
                    resolvedFullUrls = it.resolvedFullUrls + (img.id to resolved),
                    fullResEnabledIds = it.fullResEnabledIds + img.id,
                    isResolvingFullRes = false
                )
            }
        }
    }

    fun toggleFavorite() {
        val img = _uiState.value.image ?: return
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(img)
        }
    }

    fun downloadOriginal() {
        val img = _uiState.value.image ?: return
        viewModelScope.launch {
            val resolved = archiveRepository.resolveFullResolutionUrl(img)
            downloadManager.enqueueDownload(img, resolved)
                .onSuccess {
                    _uiState.update { it.copy(statusBanner = "Download queued: ${img.originalFilename}") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(statusBanner = err.localizedMessage ?: "Cannot start download") }
                }
        }
    }

    fun shareImage(context: Context) {
        val img = _uiState.value.image ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingShare = true) }
            val localPath = downloadItem.value?.localFilePath
            val localUri = localPath?.let { downloadManager.getShareUriForLocalFile(it) }
            val shareUri = localUri ?: run {
                val resolved = archiveRepository.resolveFullResolutionUrl(img)
                archiveRepository.prepareShareImageUri(img, resolved)
            }
            _uiState.update { it.copy(isPreparingShare = false) }

            if (shareUri != null) {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/*"
                    putExtra(Intent.EXTRA_STREAM, shareUri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "${img.title} • ${img.credit}\nSource: ${img.sourcePageUrl ?: img.fullResUrl}"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Mars Photograph"))
            } else {
                _uiState.update { it.copy(statusBanner = "Unable to prepare image file for sharing.") }
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }
}

class DownloadsViewModel(
    private val downloadManager: MarsDownloadManager
) : ViewModel() {

    val downloads: StateFlow<List<DownloadItem>> = downloadManager.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _storageBytes = MutableStateFlow(0L)
    val storageBytes: StateFlow<Long> = _storageBytes.asStateFlow()

    init {
        refreshStorageUsage()
        viewModelScope.launch {
            downloads.collect {
                _storageBytes.value = downloadManager.getDownloadsTotalBytes()
            }
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            _storageBytes.value = downloadManager.getDownloadsTotalBytes()
        }
    }

    fun pause(imageId: String) = downloadManager.pauseDownload(imageId)
    fun resumeOrRetry(imageId: String) = downloadManager.resumeOrRetryDownload(imageId)
    fun cancel(imageId: String) = downloadManager.cancelDownload(imageId)
    fun delete(imageId: String) = downloadManager.deleteDownloadRecord(imageId)
    fun clearHistory() {
        viewModelScope.launch { downloadManager.clearNonActiveHistory() }
    }

    fun localFileExists(path: String?): Boolean = path != null && File(path).exists()
}

class FavoritesViewModel(
    private val favoritesRepository: FavoritesRepository
) : ViewModel() {

    val favorites: StateFlow<List<MarsImage>> = favoritesRepository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun removeFavorite(imageId: String) {
        viewModelScope.launch { favoritesRepository.removeFavorite(imageId) }
    }
}

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val archiveRepository: MarsArchiveRepository,
    private val downloadManager: MarsDownloadManager
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private val _diskCacheBytes = MutableStateFlow(0L)
    val diskCacheBytes: StateFlow<Long> = _diskCacheBytes.asStateFlow()

    private val _downloadsBytes = MutableStateFlow(0L)
    val downloadsBytes: StateFlow<Long> = _downloadsBytes.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshStorage()
    }

    fun refreshStorage() {
        viewModelScope.launch {
            _diskCacheBytes.value = archiveRepository.getDiskCacheSizeBytes()
            _downloadsBytes.value = downloadManager.getDownloadsTotalBytes()
        }
    }

    fun setImageQuality(q: ImageQualityPreference) {
        viewModelScope.launch { settingsDataStore.setImageQuality(q) }
    }

    fun setWifiOnly(wifiOnly: Boolean) {
        viewModelScope.launch { settingsDataStore.setWifiOnlyDownloads(wifiOnly) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { settingsDataStore.setThemePreference(theme) }
    }

    fun setAutoRefresh(autoRefresh: Boolean) {
        viewModelScope.launch { settingsDataStore.setAutoRefreshHome(autoRefresh) }
    }

    fun clearCaches() {
        viewModelScope.launch {
            archiveRepository.clearImageCaches()
            refreshStorage()
            _statusMessage.value = "Image disk cache and temporary metadata cleared."
        }
    }

    fun clearMessage() {
        _statusMessage.value = null
    }
}

class MarsViewModelFactory(
    private val app: MarsRawApplication,
    private val missionId: MissionId = MissionId.PERSEVERANCE,
    private val cameraCode: String? = null,
    private val imageId: String = ""
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(HomeViewModel::class.java) ->
            HomeViewModel(app.archiveRepository, app.settingsDataStore) as T
        modelClass.isAssignableFrom(GalleryViewModel::class.java) ->
            GalleryViewModel(app.archiveRepository, missionId, cameraCode) as T
        modelClass.isAssignableFrom(SearchViewModel::class.java) ->
            SearchViewModel(app.archiveRepository) as T
        modelClass.isAssignableFrom(ImageViewerViewModel::class.java) ->
            ImageViewerViewModel(imageId, app.archiveRepository, app.favoritesRepository, app.downloadManager) as T
        modelClass.isAssignableFrom(DownloadsViewModel::class.java) ->
            DownloadsViewModel(app.downloadManager) as T
        modelClass.isAssignableFrom(FavoritesViewModel::class.java) ->
            FavoritesViewModel(app.favoritesRepository) as T
        modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
            SettingsViewModel(app.settingsDataStore, app.archiveRepository, app.downloadManager) as T
        else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
