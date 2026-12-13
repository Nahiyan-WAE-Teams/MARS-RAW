package com.example.data.remote.adapter

import com.example.data.remote.api.Mars2020ApiService
import com.example.data.remote.api.MslApiService
import com.example.data.remote.api.NasaImagesLibraryApiService
import com.example.data.remote.dto.CuriosityItemDto
import com.example.data.remote.dto.NasaLibraryItemDto
import com.example.data.remote.dto.PerseverancePhotoDto
import com.example.domain.model.ImagePageResult
import com.example.domain.model.ImageSearchFilter
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.ProcessingStatus
import com.example.infrastructure.network.UrlSanitizer

interface MissionSourceAdapter {
    val missionId: MissionId
    suspend fun fetchImages(filter: ImageSearchFilter, page: Int, pageSize: Int): ImagePageResult
    suspend fun resolveFullResolutionUrl(image: MarsImage): String = image.fullResUrl
}

class PerseveranceSourceAdapter(
    private val api: Mars2020ApiService
) : MissionSourceAdapter {
    override val missionId: MissionId = MissionId.PERSEVERANCE

    override suspend fun fetchImages(
        filter: ImageSearchFilter,
        page: Int,
        pageSize: Int
    ): ImagePageResult {
        val solGte = filter.solMin?.let { "$it:sol:gte" }
        val solLte = filter.solMax?.let { "$it:sol:lte" }
        val cameraToken = filter.cameraCode?.takeIf { it.isNotBlank() }

        val response = api.getRawImages(
            num = pageSize,
            page = page,
            order = filter.sortOrder.apiValue,
            search = cameraToken,
            condition2 = solGte,
            condition3 = solLte
        )
        val rawList = response.photos ?: response.images ?: emptyList()
        val mapped = rawList.mapNotNull { it.toDomain() }
            .let { list ->
                if (!filter.formatFilter.isNullOrBlank()) {
                    list.filter { it.fileFormat.equals(filter.formatFilter, ignoreCase = true) }
                } else list
            }
            .let { list ->
                if (filter.keyword.isNotBlank()) {
                    val q = filter.keyword.trim()
                    list.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.cameraName.contains(q, ignoreCase = true) ||
                            it.id.contains(q, ignoreCase = true)
                    }
                } else list
            }

        val total = response.totalResults ?: response.totalRows ?: mapped.size
        val hasMore = (page + 1) * pageSize < total && rawList.isNotEmpty()
        return ImagePageResult(
            images = mapped,
            totalResults = total,
            currentPage = page,
            hasMore = hasMore,
            sourceLabel = "NASA/JPL Mars 2020 Raw Images Feed"
        )
    }

    private fun PerseverancePhotoDto.toDomain(): MarsImage? {
        val rawId = imageId ?: numericId?.toString() ?: return null
        val fullUrl = UrlSanitizer.toSafeHttpsUrl(imageFiles?.fullRes)
        val largeUrl = UrlSanitizer.toSafeHttpsUrl(imageFiles?.large).ifBlank { fullUrl }
        val mediumUrl = UrlSanitizer.toSafeHttpsUrl(imageFiles?.medium).ifBlank { largeUrl }
        val thumbUrl = UrlSanitizer.toSafeHttpsUrl(imageFiles?.small).ifBlank { mediumUrl }
        val bestFull = fullUrl.ifBlank { largeUrl.ifBlank { mediumUrl } }
        if (thumbUrl.isBlank() && bestFull.isBlank()) return null

        val camCode = camera?.instrument ?: camera?.name ?: instrument ?: "UNKNOWN"
        val filename = bestFull.substringAfterLast('/').ifBlank { "$rawId.jpg" }
        val ext = filename.substringAfterLast('.', "JPG").uppercase()
        val earthDateClean = (earthDate ?: dateTakenUtc?.take(10) ?: dateTakenFallback?.take(10))

        return MarsImage(
            id = "mars2020_$rawId",
            missionId = MissionId.PERSEVERANCE,
            roverName = "Perseverance",
            cameraCode = camCode,
            cameraName = formatCameraHumanName(camCode),
            sol = sol,
            earthDate = earthDateClean,
            dateTakenUtc = dateTakenUtc ?: dateTakenFallback,
            dateTakenMars = dateTakenMars,
            title = title?.takeIf { it.isNotBlank() } ?: "Perseverance Sol ${sol ?: "?"} • $camCode",
            caption = caption,
            credit = credit?.takeIf { it.isNotBlank() } ?: "NASA/JPL-Caltech",
            sourcePageUrl = UrlSanitizer.toSafeHttpsUrl(link).ifBlank {
                "https://mars.nasa.gov/mars2020/multimedia/raw-images/?id=$rawId"
            },
            thumbUrl = thumbUrl.ifBlank { bestFull },
            mediumUrl = mediumUrl.ifBlank { bestFull },
            largeUrl = largeUrl.ifBlank { bestFull },
            fullResUrl = bestFull,
            originalFilename = filename,
            dimensions = extended?.dimension,
            fileFormat = ext,
            processingStatus = ProcessingStatus.RAW_DOWNLINK_BROWSE,
            site = site,
            drive = drive,
            mastAzimuth = extended?.mastAz,
            mastElevation = extended?.mastEl,
            filterName = camera?.filterName,
            spacecraftClock = extended?.sclk,
            sampleType = sampleType
        )
    }

    private fun formatCameraHumanName(code: String): String = when (code) {
        "NAVCAM_LEFT" -> "Left Navigation Camera (Navcam)"
        "NAVCAM_RIGHT" -> "Right Navigation Camera (Navcam)"
        "MCZ_LEFT" -> "Mastcam-Z Left"
        "MCZ_RIGHT" -> "Mastcam-Z Right"
        "FRONT_HAZCAM_LEFT_A", "FRONT_HAZCAM_LEFT_B" -> "Front Left Hazcam"
        "FRONT_HAZCAM_RIGHT_A", "FRONT_HAZCAM_RIGHT_B" -> "Front Right Hazcam"
        "REAR_HAZCAM_LEFT" -> "Rear Left Hazcam"
        "REAR_HAZCAM_RIGHT" -> "Rear Right Hazcam"
        "SUPERCAM_RMI" -> "SuperCam Remote Micro-Imager"
        "SHERLOC_WATSON" -> "SHERLOC WATSON"
        "SKYCAM" -> "MEDA Skycam"
        "CACHECAM" -> "Sample Caching Camera"
        "EDL_RUCAM", "EDL_RDCAM", "EDL_DDCAM", "EDL_PUCAM1", "EDL_PUCAM2" -> "EDL Engineering Camera ($code)"
        else -> code.replace('_', ' ')
    }
}

class CuriositySourceAdapter(
    private val api: MslApiService
) : MissionSourceAdapter {
    override val missionId: MissionId = MissionId.CURIOSITY

    override suspend fun fetchImages(
        filter: ImageSearchFilter,
        page: Int,
        pageSize: Int
    ): ImagePageResult {
        val solGte = filter.solMin?.let { "$it:sol:gte" }
        val solLte = filter.solMax?.let { "$it:sol:lte" }
        val searchTokens = filter.cameraCode?.takeIf { it.isNotBlank() }

        val response = api.getRawImages(
            order = filter.sortOrder.apiValue,
            perPage = pageSize,
            page = page,
            condition1 = "msl:mission",
            condition2 = solGte,
            condition3 = solLte,
            search = searchTokens
        )
        val rawItems = response.items ?: emptyList()
        val mapped = rawItems.mapNotNull { it.toDomain() }
            .let { list ->
                if (!filter.formatFilter.isNullOrBlank()) {
                    list.filter { it.fileFormat.equals(filter.formatFilter, ignoreCase = true) }
                } else list
            }
            .let { list ->
                if (filter.keyword.isNotBlank()) {
                    val q = filter.keyword.trim()
                    list.filter {
                        it.title.contains(q, ignoreCase = true) ||
                            it.cameraName.contains(q, ignoreCase = true) ||
                            it.id.contains(q, ignoreCase = true)
                    }
                } else list
            }

        val total = response.total ?: mapped.size
        val hasMore = response.more ?: ((page + 1) * pageSize < total && rawItems.isNotEmpty())
        return ImagePageResult(
            images = mapped,
            totalResults = total,
            currentPage = page,
            hasMore = hasMore,
            sourceLabel = "NASA/JPL MSL Raw Image Items Feed"
        )
    }

    private fun CuriosityItemDto.toDomain(): MarsImage? {
        val rawId = imageId ?: id?.toString() ?: return null
        val fullUrl = UrlSanitizer.toSafeHttpsUrl(httpsUrl).ifBlank {
            UrlSanitizer.toSafeHttpsUrl(url)
        }
        if (fullUrl.isBlank()) return null

        // MSL browse thumbnails use _DXXX or -thm.jpg variants when available; keep safe direct URL
        val thumbCandidate = if (fullUrl.endsWith(".jpg", ignoreCase = true) ||
            fullUrl.endsWith(".JPG", ignoreCase = true)
        ) fullUrl else fullUrl

        val camCode = instrument ?: "UNKNOWN"
        val filename = fullUrl.substringAfterLast('/').ifBlank { "$rawId.jpg" }
        val ext = filename.substringAfterLast('.', "JPG").uppercase()
        val earthDateClean = dateTaken?.take(10)

        return MarsImage(
            id = "msl_$rawId",
            missionId = MissionId.CURIOSITY,
            roverName = "Curiosity",
            cameraCode = camCode,
            cameraName = instrumentFullName?.takeIf { it.isNotBlank() } ?: camCode.replace('_', ' '),
            sol = sol,
            earthDate = earthDateClean,
            dateTakenUtc = dateTaken,
            dateTakenMars = null,
            title = title?.takeIf { it.isNotBlank() } ?: "Curiosity Sol ${sol ?: "?"} • $camCode",
            caption = description,
            credit = credit?.takeIf { it.isNotBlank() } ?: "NASA/JPL-Caltech",
            sourcePageUrl = "https://mars.nasa.gov/msl/multimedia/raw-images/",
            thumbUrl = thumbCandidate,
            mediumUrl = fullUrl,
            largeUrl = fullUrl,
            fullResUrl = fullUrl,
            originalFilename = filename,
            dimensions = dimension,
            fileFormat = ext,
            processingStatus = ProcessingStatus.RAW_DOWNLINK_BROWSE,
            site = site,
            drive = drive?.toString(),
            mastAzimuth = mastAz,
            mastElevation = mastEl,
            filterName = null,
            spacecraftClock = sclk,
            sampleType = sampleType
        )
    }
}

class HistoricalNasaLibraryAdapter(
    override val missionId: MissionId,
    private val api: NasaImagesLibraryApiService
) : MissionSourceAdapter {

    private val defaultQuery: String
        get() = when (missionId) {
            MissionId.SPIRIT -> "Spirit rover Gusev Crater Mars"
            MissionId.OPPORTUNITY -> "Opportunity rover Meridiani Mars"
            MissionId.SOJOURNER -> "Sojourner rover Mars Pathfinder"
            MissionId.CURIOSITY -> "Curiosity rover Gale Crater Mars"
            MissionId.PERSEVERANCE -> "Perseverance rover Jezero Crater Mars"
        }

    private val yearBounds: Pair<String?, String?>
        get() = when (missionId) {
            MissionId.SPIRIT -> "2004" to "2011"
            MissionId.OPPORTUNITY -> "2004" to "2019"
            MissionId.SOJOURNER -> "1997" to "1999"
            else -> null to null
        }

    private val roverDisplayName: String
        get() = when (missionId) {
            MissionId.SPIRIT -> "Spirit"
            MissionId.OPPORTUNITY -> "Opportunity"
            MissionId.SOJOURNER -> "Sojourner"
            MissionId.CURIOSITY -> "Curiosity"
            MissionId.PERSEVERANCE -> "Perseverance"
        }

    override suspend fun fetchImages(
        filter: ImageSearchFilter,
        page: Int,
        pageSize: Int
    ): ImagePageResult {
        val query = if (filter.keyword.isNotBlank()) {
            "$roverDisplayName ${filter.keyword.trim()} Mars"
        } else {
            defaultQuery
        }
        val (yStart, yEnd) = yearBounds
        // NASA Image Library pages are 1-indexed
        val apiPage = page + 1
        val response = api.searchImages(
            query = query,
            mediaType = "image",
            center = "JPL",
            yearStart = yStart,
            yearEnd = yEnd,
            page = apiPage,
            pageSize = pageSize
        )
        val items = response.collection?.items ?: emptyList()
        val mapped = items.mapNotNull { it.toDomain() }
        val total = response.collection?.metadata?.totalHits ?: mapped.size
        val hasMore = (page + 1) * pageSize < total && items.isNotEmpty()
        return ImagePageResult(
            images = mapped,
            totalResults = total,
            currentPage = page,
            hasMore = hasMore,
            sourceLabel = "NASA Image & Video Library (Curated Archive)"
        )
    }

    override suspend fun resolveFullResolutionUrl(image: MarsImage): String {
        val nasaId = image.id.removePrefix("nasa_lib_")
        return runCatching {
            val manifest = api.getAssetManifest(nasaId)
            val hrefs = manifest.collection?.items.orEmpty().mapNotNull {
                UrlSanitizer.toSafeHttpsUrl(it.href).takeIf { u -> u.isNotBlank() }
            }
            hrefs.firstOrNull { it.contains("~orig.", ignoreCase = true) }
                ?: hrefs.firstOrNull { it.contains("~large.", ignoreCase = true) }
                ?: hrefs.firstOrNull { it.endsWith(".jpg", ignoreCase = true) || it.endsWith(".png", ignoreCase = true) }
                ?: image.fullResUrl
        }.getOrDefault(image.fullResUrl)
    }

    private fun NasaLibraryItemDto.toDomain(): MarsImage? {
        val meta = data?.firstOrNull() ?: return null
        val nasaId = meta.nasaId ?: return null
        val previewHref = links?.firstOrNull { it.rel == "preview" }?.href
            ?: links?.firstOrNull()?.href
        val safeThumb = UrlSanitizer.toSafeHttpsUrl(previewHref)
        if (safeThumb.isBlank()) return null

        val largeGuess = safeThumb.replace("~thumb.", "~medium.")
        val origGuess = safeThumb.replace("~thumb.", "~orig.")
        val dateClean = meta.dateCreated?.take(10)
        val filename = "${nasaId}.jpg"

        return MarsImage(
            id = "nasa_lib_$nasaId",
            missionId = missionId,
            roverName = roverDisplayName,
            cameraCode = "JPL_ARCHIVE",
            cameraName = "NASA/JPL Mission Archive",
            sol = null,
            earthDate = dateClean,
            dateTakenUtc = meta.dateCreated,
            dateTakenMars = null,
            title = meta.title?.takeIf { it.isNotBlank() } ?: "$roverDisplayName — $nasaId",
            caption = meta.description ?: meta.description508,
            credit = meta.photographer ?: meta.secondaryCreator ?: "NASA/JPL-Caltech",
            sourcePageUrl = "https://images.nasa.gov/details/$nasaId",
            thumbUrl = safeThumb,
            mediumUrl = largeGuess,
            largeUrl = largeGuess,
            fullResUrl = origGuess,
            originalFilename = filename,
            dimensions = null,
            fileFormat = "JPG",
            processingStatus = ProcessingStatus.CURATED_PROCESSED
        )
    }
}
