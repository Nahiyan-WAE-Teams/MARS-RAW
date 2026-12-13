package com.example.infrastructure.network

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.remote.api.Mars2020ApiService
import com.example.data.remote.api.MslApiService
import com.example.data.remote.api.NasaImagesLibraryApiService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object UrlSanitizer {
    fun toSafeHttpsUrl(rawUrl: String?): String {
        if (rawUrl.isNullOrBlank()) return ""
        val trimmed = rawUrl.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://")
            else -> ""
        }
    }

    fun isValidExternalUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.startsWith("https://", ignoreCase = true) && !url.contains(" ")
    }
}

object NetworkModule {

    private const val MARS_NASA_BASE_URL = "https://mars.nasa.gov/"
    private const val NASA_IMAGES_BASE_URL = "https://images-api.nasa.gov/"

    val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "MarsRawAndroid/1.0")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .build()
    }

    val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", "MarsRawAndroid/1.0")
                    .build()
                chain.proceed(request)
            }
            .build()
    }

    val mars2020ApiService: Mars2020ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(MARS_NASA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(Mars2020ApiService::class.java)
    }

    val mslApiService: MslApiService by lazy {
        Retrofit.Builder()
            .baseUrl(MARS_NASA_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(MslApiService::class.java)
    }

    val nasaImagesLibraryApiService: NasaImagesLibraryApiService by lazy {
        Retrofit.Builder()
            .baseUrl(NASA_IMAGES_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(NasaImagesLibraryApiService::class.java)
    }

    fun createImageLoader(context: Context, maxDiskCacheMb: Int = 250): ImageLoader {
        return ImageLoader.Builder(context)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(context)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("image_cache"))
                    .maxSizeBytes(maxDiskCacheMb.toLong().coerceIn(50L, 1024L) * 1024L * 1024L)
                    .build()
            }
            .crossfade(true)
            .build()
    }
}
