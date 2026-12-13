package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CuriosityResponseDto(
    @Json(name = "total") val total: Int? = null,
    @Json(name = "more") val more: Boolean? = null,
    @Json(name = "per_page") val perPage: Int? = null,
    @Json(name = "page") val page: Int? = null,
    @Json(name = "items") val items: List<CuriosityItemDto>? = null
)

@JsonClass(generateAdapter = true)
data class CuriosityItemDto(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "imageid") val imageId: String? = null,
    @Json(name = "sol") val sol: Int? = null,
    @Json(name = "instrument") val instrument: String? = null,
    @Json(name = "instrument_to_earth_name") val instrumentFullName: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "date_taken") val dateTaken: String? = null,
    @Json(name = "date_received") val dateReceived: String? = null,
    @Json(name = "https_url") val httpsUrl: String? = null,
    @Json(name = "url") val url: String? = null,
    @Json(name = "sample_type") val sampleType: String? = null,
    @Json(name = "credit") val credit: String? = null,
    @Json(name = "site") val site: Int? = null,
    @Json(name = "drive") val drive: Int? = null,
    @Json(name = "sclk") val sclk: String? = null,
    @Json(name = "dimension") val dimension: String? = null,
    @Json(name = "mast_az") val mastAz: String? = null,
    @Json(name = "mast_el") val mastEl: String? = null
)
