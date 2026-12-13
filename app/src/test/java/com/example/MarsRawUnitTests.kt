package com.example

import com.example.data.remote.adapter.CuriositySourceAdapter
import com.example.data.remote.adapter.HistoricalNasaLibraryAdapter
import com.example.data.remote.adapter.PerseveranceSourceAdapter
import com.example.data.remote.api.Mars2020ApiService
import com.example.data.remote.api.MslApiService
import com.example.data.remote.api.NasaImagesLibraryApiService
import com.example.data.remote.dto.CuriosityResponseDto
import com.example.data.remote.dto.NasaAssetManifestResponseDto
import com.example.data.remote.dto.NasaLibrarySearchResponseDto
import com.example.data.remote.dto.PerseveranceResponseDto
import com.example.domain.MissionCatalog
import com.example.domain.model.ArchiveStatus
import com.example.domain.model.ImageSearchFilter
import com.example.domain.model.MissionId
import com.example.domain.model.ProcessingStatus
import com.example.infrastructure.network.NetworkModule
import com.example.infrastructure.network.UrlSanitizer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarsRawUnitTests {

    @Test
    fun `url sanitizer enforces https and rejects invalid schemes`() {
        assertEquals(
            "https://mars.nasa.gov/image.jpg",
            UrlSanitizer.toSafeHttpsUrl("http://mars.nasa.gov/image.jpg")
        )
        assertEquals(
            "https://mars.nasa.gov/image.png",
            UrlSanitizer.toSafeHttpsUrl("https://mars.nasa.gov/image.png")
        )
        assertEquals("", UrlSanitizer.toSafeHttpsUrl("javascript:alert(1)"))
        assertEquals("", UrlSanitizer.toSafeHttpsUrl("   "))
        assertFalse(UrlSanitizer.isValidExternalUrl("http://example.com/a.jpg"))
        assertTrue(UrlSanitizer.isValidExternalUrl("https://images-assets.nasa.gov/a.jpg"))
    }

    @Test
    fun `mission catalog distinguishes live raw feeds from historical pds missions`() {
        assertEquals(5, MissionCatalog.missions.size)
        assertEquals(ArchiveStatus.LIVE_RAW_FEED, MissionCatalog.byId(MissionId.PERSEVERANCE).archiveStatus)
        assertEquals(ArchiveStatus.LIVE_RAW_FEED, MissionCatalog.byId(MissionId.CURIOSITY).archiveStatus)
        assertEquals(ArchiveStatus.PDS_ONLY_LIMITED, MissionCatalog.byId(MissionId.OPPORTUNITY).archiveStatus)
        assertEquals(ArchiveStatus.PDS_ONLY_LIMITED, MissionCatalog.byId(MissionId.SPIRIT).archiveStatus)
        assertEquals(ArchiveStatus.PDS_ONLY_LIMITED, MissionCatalog.byId(MissionId.SOJOURNER).archiveStatus)
        assertFalse(MissionCatalog.byId(MissionId.SOJOURNER).supportsSolFilter)
        assertTrue(MissionCatalog.byId(MissionId.PERSEVERANCE).supportsCameraFilter)
    }

    @Test
    fun `perseverance adapter parses real mars2020 json payload and handles missing urls`() = runTest {
        val sampleJson = """
            {
              "total_results": 2,
              "photos": [
                {
                  "imageid": "NLF_0258_TEST_01",
                  "sol": 258,
                  "site": 8,
                  "drive": "12",
                  "instrument": "NAVCAM_LEFT",
                  "sample_type": "Full",
                  "date_taken_mars": "Sol-00258M18:02:21.470",
                  "date_taken_utc": "2021-11-11T01:10:13.211",
                  "title": "Mars Perseverance Sol 258: Left Navigation Camera",
                  "credit": "NASA/JPL-Caltech",
                  "camera": {
                    "instrument": "NAVCAM_LEFT",
                    "filter_name": "UNK"
                  },
                  "extended": {
                    "sclk": "689864742.333",
                    "mastAz": "21.5",
                    "mastEl": "24.5",
                    "dimension": "(1280,960)"
                  },
                  "image_files": {
                    "small": "https://mars.nasa.gov/small.jpg",
                    "medium": "https://mars.nasa.gov/med.jpg",
                    "large": "https://mars.nasa.gov/large.jpg",
                    "full_res": "https://mars.nasa.gov/full.png"
                  }
                },
                {
                  "imageid": "BROKEN_NO_URLS",
                  "sol": 257
                }
              ]
            }
        """.trimIndent()

        val dto = NetworkModule.moshi.adapter(PerseveranceResponseDto::class.java).fromJson(sampleJson)!!
        val fakeApi = object : Mars2020ApiService {
            override suspend fun getRawImages(
                feed: String,
                category: String,
                feedType: String,
                ver: String,
                num: Int,
                page: Int,
                order: String,
                search: String?,
                condition2: String?,
                condition3: String?,
                extended: String
            ): PerseveranceResponseDto = dto
        }

        val result = PerseveranceSourceAdapter(fakeApi).fetchImages(ImageSearchFilter(), 0, 24)
        assertEquals(1, result.images.size)
        val first = result.images.first()
        assertEquals("mars2020_NLF_0258_TEST_01", first.id)
        assertEquals(258, first.sol)
        assertEquals("PNG", first.fileFormat)
        assertEquals(ProcessingStatus.RAW_DOWNLINK_BROWSE, first.processingStatus)
        assertEquals("2021-11-11", first.earthDate)
    }

    @Test
    fun `curiosity adapter upgrades http url to https and preserves metadata`() = runTest {
        val sampleJson = """
            {
              "total": 1,
              "more": false,
              "items": [
                {
                  "id": 654321,
                  "imageid": "05084MR002786",
                  "sol": 4084,
                  "instrument": "MAST_LEFT",
                  "instrument_to_earth_name": "Mast Camera (Mastcam)",
                  "title": "Sol 4084: Mast Camera",
                  "date_taken": "2024-02-01T12:00:00Z",
                  "url": "http://mars.nasa.gov/msl-raw-images/test.jpg"
                }
              ]
            }
        """.trimIndent()

        val dto = NetworkModule.moshi.adapter(CuriosityResponseDto::class.java).fromJson(sampleJson)!!
        val fakeApi = object : MslApiService {
            override suspend fun getRawImages(
                order: String,
                perPage: Int,
                page: Int,
                condition1: String,
                condition2: String?,
                condition3: String?,
                search: String?
            ): CuriosityResponseDto = dto
        }

        val result = CuriositySourceAdapter(fakeApi).fetchImages(
            ImageSearchFilter(missionId = MissionId.CURIOSITY),
            0,
            24
        )
        assertEquals(1, result.images.size)
        val img = result.images.first()
        assertEquals("https://mars.nasa.gov/msl-raw-images/test.jpg", img.fullResUrl)
        assertEquals(4084, img.sol)
        assertEquals(ProcessingStatus.RAW_DOWNLINK_BROWSE, img.processingStatus)
    }

    @Test
    fun `historical nasa library adapter labels curated processing and resolves orig asset`() = runTest {
        val searchJson = """
            {
              "collection": {
                "metadata": { "total_hits": 1 },
                "items": [
                  {
                    "data": [
                      {
                        "nasa_id": "PIA05555",
                        "title": "Opportunity Panoramic View",
                        "date_created": "2004-03-22T00:00:00Z",
                        "photographer": "NASA/JPL"
                      }
                    ],
                    "links": [
                      { "href": "http://images-assets.nasa.gov/image/PIA05555/PIA05555~thumb.jpg", "rel": "preview" }
                    ]
                  }
                ]
              }
            }
        """.trimIndent()
        val assetJson = """
            {
              "collection": {
                "items": [
                  { "href": "https://images-assets.nasa.gov/image/PIA05555/PIA05555~orig.jpg" }
                ]
              }
            }
        """.trimIndent()

        val searchDto = NetworkModule.moshi.adapter(NasaLibrarySearchResponseDto::class.java).fromJson(searchJson)!!
        val assetDto = NetworkModule.moshi.adapter(NasaAssetManifestResponseDto::class.java).fromJson(assetJson)!!
        val fakeApi = object : NasaImagesLibraryApiService {
            override suspend fun searchImages(
                query: String,
                mediaType: String,
                center: String?,
                yearStart: String?,
                yearEnd: String?,
                page: Int,
                pageSize: Int
            ): NasaLibrarySearchResponseDto = searchDto

            override suspend fun getAssetManifest(nasaId: String): NasaAssetManifestResponseDto = assetDto
        }

        val adapter = HistoricalNasaLibraryAdapter(MissionId.OPPORTUNITY, fakeApi)
        val page = adapter.fetchImages(ImageSearchFilter(missionId = MissionId.OPPORTUNITY), 0, 24)
        assertEquals(1, page.images.size)
        val img = page.images.first()
        assertEquals(ProcessingStatus.CURATED_PROCESSED, img.processingStatus)
        assertEquals("https://images-assets.nasa.gov/image/PIA05555/PIA05555~orig.jpg", adapter.resolveFullResolutionUrl(img))
    }
}
