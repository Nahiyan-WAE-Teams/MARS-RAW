package com.example.data.remote.api

import com.example.data.remote.dto.CuriosityResponseDto
import com.example.data.remote.dto.NasaAssetManifestResponseDto
import com.example.data.remote.dto.NasaLibrarySearchResponseDto
import com.example.data.remote.dto.PerseveranceResponseDto
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface Mars2020ApiService {
    @GET("rss/api/")
    suspend fun getRawImages(
        @Query("feed") feed: String = "raw_images",
        @Query("category") category: String = "mars2020",
        @Query("feedtype") feedType: String = "json",
        @Query("ver") ver: String = "1.2",
        @Query("num") num: Int = 24,
        @Query("page") page: Int = 0,
        @Query("order") order: String = "sol desc",
        @Query("search") search: String? = null,
        @Query("condition_2") condition2: String? = null,
        @Query("condition_3") condition3: String? = null,
        @Query("extended") extended: String = "sample_type::full"
    ): PerseveranceResponseDto
}

interface MslApiService {
    @GET("api/v1/raw_image_items/")
    suspend fun getRawImages(
        @Query("order") order: String = "sol desc",
        @Query("per_page") perPage: Int = 24,
        @Query("page") page: Int = 0,
        @Query("condition_1") condition1: String = "msl:mission",
        @Query("condition_2") condition2: String? = null,
        @Query("condition_3") condition3: String? = null,
        @Query("search") search: String? = null
    ): CuriosityResponseDto
}

interface NasaImagesLibraryApiService {
    @GET("search")
    suspend fun searchImages(
        @Query("q") query: String,
        @Query("media_type") mediaType: String = "image",
        @Query("center") center: String? = null,
        @Query("year_start") yearStart: String? = null,
        @Query("year_end") yearEnd: String? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 24
    ): NasaLibrarySearchResponseDto

    @GET("asset/{nasa_id}")
    suspend fun getAssetManifest(
        @Path("nasa_id") nasaId: String
    ): NasaAssetManifestResponseDto
}
