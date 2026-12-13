package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.MarsRawDatabase
import com.example.data.repository.FavoritesRepository
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.ProcessingStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MarsRawRobolectricTests {

    private lateinit var db: MarsRawDatabase
    private lateinit var favoritesRepository: FavoritesRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MarsRawDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        favoritesRepository = FavoritesRepository(db.favoriteDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `favorites repository persists and toggles mars images`() = runTest {
        val sample = MarsImage(
            id = "mars2020_test_1",
            missionId = MissionId.PERSEVERANCE,
            roverName = "Perseverance",
            cameraCode = "MCZ_LEFT",
            cameraName = "Mastcam-Z Left",
            sol = 500,
            earthDate = "2022-07-17",
            dateTakenUtc = null,
            dateTakenMars = null,
            title = "Perseverance Sol 500",
            caption = null,
            credit = "NASA/JPL-Caltech",
            sourcePageUrl = "https://mars.nasa.gov/mars2020/multimedia/raw-images/",
            thumbUrl = "https://mars.nasa.gov/t.jpg",
            mediumUrl = "https://mars.nasa.gov/m.jpg",
            largeUrl = "https://mars.nasa.gov/l.jpg",
            fullResUrl = "https://mars.nasa.gov/f.png",
            originalFilename = "test.png",
            dimensions = "1648x1200",
            fileFormat = "PNG",
            processingStatus = ProcessingStatus.RAW_DOWNLINK_BROWSE
        )

        favoritesRepository.toggleFavorite(sample)
        assertTrue(favoritesRepository.observeIsFavorite(sample.id).first())
        assertEquals(1, favoritesRepository.favoritesFlow.first().size)

        favoritesRepository.toggleFavorite(sample)
        assertFalse(favoritesRepository.observeIsFavorite(sample.id).first())
        assertEquals(0, favoritesRepository.favoritesFlow.first().size)
    }
}
