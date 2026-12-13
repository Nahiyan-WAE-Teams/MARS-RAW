package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PerseveranceResponseDto(
    @Json(name = "total_results") val totalResults: Int? = null,
    @Json(name = "photos") val photos: List<PerseverancePhotoDto>? = null,
    @Json(name = "images") val images: List<PerseverancePhotoDto>? = null,
    @Json(name = "total_rows") val totalRows: Int? = null
)

@JsonClass(generateAdapter = true)
data class PerseverancePhotoDto(
    @Json(name = "imageid") val imageId: String? = null,
    @Json(name = "id") val numericId: Long? = null,
    @Json(name = "sol") val sol: Int? = null,
    @Json(name = "site") val site: Int? = null,
    @Json(name = "drive") val drive: String? = null,
    @Json(name = "instrument") val instrument: String? = null,
    @Json(name = "sample_type") val sampleType: String? = null,
    @Json(name = "date_taken_mars") val dateTakenMars: String? = null,
    @Json(name = "date_taken_utc") val dateTakenUtc: String? = null,
    @Json(name = "date_taken") val dateTakenFallback: String? = null,
    @Json(name = "earth_date") val earthDate: String? = null,
    @Json(name = "date_received") val dateReceived: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "caption") val caption: String? = null,
    @Json(name = "credit") val credit: String? = null,
    @Json(name = "link") val link: String? = null,
    @Json(name = "camera") val camera: PerseveranceCameraDto? = null,
    @Json(name = "extended") val extended: PerseveranceExtendedDto? = null,
    @Json(name = "image_files") val imageFiles: PerseveranceImageFilesDto? = null
)

@JsonClass(generateAdapter = true)
data class PerseveranceCameraDto(
    @Json(name = "name") val name: String? = null,
    @Json(name = "instrument") val instrument: String? = null,
    @Json(name = "camera_model_type") val cameraModelType: String? = null,
    @Json(name = "filter_name") val filterName: String? = null
)

@JsonClass(generateAdapter = true)
data class PerseveranceExtendedDto(
    @Json(name = "sclk") val sclk: String? = null,
    @Json(name = "mastAz") val mastAz: String? = null,
    @Json(name = "mastEl") val mastEl: String? = null,
    @Json(name = "dimension") val dimension: String? = null,
    @Json(name = "scaleFactor") val scaleFactor: String? = null
)

@JsonClass(generateAdapter = true)
data class PerseveranceImageFilesDto(
    @Json(name = "small") val small: String? = null,
    @Json(name = "medium") val medium: String? = null,
    @Json(name = "large") val large: String? = null,
    @Json(name = "full_res") val fullRes: String? = null
)
