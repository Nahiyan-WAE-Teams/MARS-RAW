package com.example.domain.model

data class MarsImage(
    val id: String,
    val missionId: MissionId,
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
    val processingStatus: ProcessingStatus,
    val site: Int? = null,
    val drive: String? = null,
    val mastAzimuth: String? = null,
    val mastElevation: String? = null,
    val filterName: String? = null,
    val spacecraftClock: String? = null,
    val sampleType: String? = null
) {
    fun bestPreviewUrl(quality: ImageQualityPreference): String = when (quality) {
        ImageQualityPreference.DATA_SAVER -> thumbUrl.ifBlank { mediumUrl }
        ImageQualityPreference.BALANCED -> mediumUrl.ifBlank { largeUrl.ifBlank { thumbUrl } }
        ImageQualityPreference.HIGH -> largeUrl.ifBlank { fullResUrl.ifBlank { mediumUrl } }
    }
}

enum class SortOrder(val label: String, val apiValue: String) {
    SOL_DESC("Latest Sol First", "sol desc"),
    SOL_ASC("Earliest Sol First", "sol asc")
}

data class ImageSearchFilter(
    val missionId: MissionId = MissionId.PERSEVERANCE,
    val cameraCode: String? = null,
    val solMin: Int? = null,
    val solMax: Int? = null,
    val earthDate: String? = null,
    val keyword: String = "",
    val formatFilter: String? = null,
    val sortOrder: SortOrder = SortOrder.SOL_DESC
)

data class ImagePageResult(
    val images: List<MarsImage>,
    val totalResults: Int,
    val currentPage: Int,
    val hasMore: Boolean,
    val sourceLabel: String
)
