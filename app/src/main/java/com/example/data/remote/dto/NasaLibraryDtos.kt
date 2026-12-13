package com.example.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class NasaLibrarySearchResponseDto(
    @Json(name = "collection") val collection: NasaLibraryCollectionDto? = null
)

@JsonClass(generateAdapter = true)
data class NasaLibraryCollectionDto(
    @Json(name = "items") val items: List<NasaLibraryItemDto>? = null,
    @Json(name = "metadata") val metadata: NasaLibraryMetadataDto? = null
)

@JsonClass(generateAdapter = true)
data class NasaLibraryMetadataDto(
    @Json(name = "total_hits") val totalHits: Int? = null
)

@JsonClass(generateAdapter = true)
data class NasaLibraryItemDto(
    @Json(name = "href") val href: String? = null,
    @Json(name = "data") val data: List<NasaLibraryDataDto>? = null,
    @Json(name = "links") val links: List<NasaLibraryLinkDto>? = null
)

@JsonClass(generateAdapter = true)
data class NasaLibraryDataDto(
    @Json(name = "nasa_id") val nasaId: String? = null,
    @Json(name = "title") val title: String? = null,
    @Json(name = "description") val description: String? = null,
    @Json(name = "description_508") val description508: String? = null,
    @Json(name = "date_created") val dateCreated: String? = null,
    @Json(name = "center") val center: String? = null,
    @Json(name = "photographer") val photographer: String? = null,
    @Json(name = "secondary_creator") val secondaryCreator: String? = null,
    @Json(name = "media_type") val mediaType: String? = null,
    @Json(name = "keywords") val keywords: List<String>? = null
)

@JsonClass(generateAdapter = true)
data class NasaLibraryLinkDto(
    @Json(name = "href") val href: String? = null,
    @Json(name = "rel") val rel: String? = null,
    @Json(name = "render") val render: String? = null
)

@JsonClass(generateAdapter = true)
data class NasaAssetManifestResponseDto(
    @Json(name = "collection") val collection: NasaAssetCollectionDto? = null
)

@JsonClass(generateAdapter = true)
data class NasaAssetCollectionDto(
    @Json(name = "items") val items: List<NasaAssetHrefDto>? = null
)

@JsonClass(generateAdapter = true)
data class NasaAssetHrefDto(
    @Json(name = "href") val href: String? = null
)
