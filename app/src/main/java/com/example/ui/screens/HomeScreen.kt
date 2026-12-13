package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.domain.MissionCatalog
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.MissionProfile
import com.example.domain.model.SourceEndpointStatus
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.MarsBubbleButton
import com.example.ui.components.MarsGridPhotoCard
import com.example.ui.components.NetworkErrorState
import com.example.ui.components.ProcessingBadge
import com.example.ui.components.shimmerSurface
import com.example.ui.theme.FaultCrimson
import com.example.ui.theme.NominalGreen
import com.example.ui.theme.ObsidianVoid
import com.example.ui.viewmodel.HomeViewModel
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenImage: (String, List<MarsImage>) -> Unit,
    onOpenGallery: (MissionId, String?) -> Unit,
    onOpenExplore: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recentlyViewed by viewModel.recentlyViewed.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("home_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 900.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            // 1. Full-bleed Photographic Hero Stage
            item {
                FullBleedHeroStage(
                    featuredPhotos = uiState.featuredPhotos,
                    isLoading = uiState.isLoading,
                    quality = settings.imageQuality,
                    sourceStatuses = uiState.sourceStatuses,
                    onOpenImage = { id -> onOpenImage(id, uiState.featuredPhotos) },
                    onExplorePerseverance = { onOpenGallery(MissionId.PERSEVERANCE, null) },
                    onRefresh = { viewModel.loadHome(forceRefresh = true) },
                    onOpenSettings = onOpenSettings
                )
            }

            // 2. Active Mission Quick Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorialSectionHeader(
                        eyebrow = "SURFACE FLEET",
                        title = "Missions",
                        actionLabel = "View Dossiers",
                        onAction = onOpenExplore
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(MissionCatalog.missions, key = { it.missionId.id }) { mission ->
                            MissionRibbonCard(
                                mission = mission,
                                onClick = { onOpenGallery(mission.missionId, null) }
                            )
                        }
                    }
                }
            }

            // 3. Error state or Live Surface Feeds
            if (uiState.errorMessage != null && uiState.featuredPhotos.isEmpty()) {
                item {
                    NetworkErrorState(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadHome(forceRefresh = true) }
                    )
                }
            } else {
                // Perseverance Lead + Bento Strip
                if (uiState.isLoading && uiState.recentPerseverance.isEmpty()) {
                    item { ShimmerFeedSection(title = "Jezero Crater") }
                } else if (uiState.recentPerseverance.isNotEmpty()) {
                    item {
                        EditorialMissionShowcase(
                            eyebrow = "MARS 2020 • JEZERO CRATER",
                            title = "Perseverance Raw",
                            photos = uiState.recentPerseverance,
                            quality = settings.imageQuality,
                            onOpenImage = { id -> onOpenImage(id, uiState.recentPerseverance) },
                            onSeeAll = { onOpenGallery(MissionId.PERSEVERANCE, null) }
                        )
                    }
                }

                // Curiosity Feed
                if (uiState.recentCuriosity.isNotEmpty()) {
                    item {
                        EditorialMissionShowcase(
                            eyebrow = "MSL • GALE CRATER",
                            title = "Curiosity Downlinks",
                            photos = uiState.recentCuriosity,
                            quality = settings.imageQuality,
                            onOpenImage = { id -> onOpenImage(id, uiState.recentCuriosity) },
                            onSeeAll = { onOpenGallery(MissionId.CURIOSITY, null) }
                        )
                    }
                }
            }

            // 4. Recently Inspected Filmstrip
            if (recentlyViewed.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        EditorialSectionHeader(
                            eyebrow = "LOCAL HISTORY",
                            title = "Recently Inspected"
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(recentlyViewed, key = { it.id }) { item ->
                                MarsGridPhotoCard(
                                    image = item,
                                    quality = settings.imageQuality,
                                    onClick = { onOpenImage(item.id, recentlyViewed) },
                                    modifier = Modifier.width(136.dp),
                                    aspectRatio = 1f
                                )
                            }
                        }
                    }
                }
            }

            // 5. Minimal Source Telemetry & Disclaimer Footer
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (uiState.sourceStatuses.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            uiState.sourceStatuses.forEach { st ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (st.isAvailable) NominalGreen else FaultCrimson)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = st.name.substringBefore(" Raw").substringBefore(" Image"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.disclaimer_non_affiliation),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FullBleedHeroStage(
    featuredPhotos: List<MarsImage>,
    isLoading: Boolean,
    quality: ImageQualityPreference,
    sourceStatuses: List<SourceEndpointStatus>,
    onOpenImage: (String) -> Unit,
    onExplorePerseverance: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val slides = featuredPhotos.take(5)
    val pagerState = rememberPagerState(pageCount = { maxOf(slides.size, 1) })
    val nominalCount = sourceStatuses.count { it.isAvailable }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(430.dp)
            .background(ObsidianVoid)
    ) {
        if (slides.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { pageIndex ->
                val photo = slides[pageIndex]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onOpenImage(photo.id) }
                        .testTag("featured_photo_${photo.id}")
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(photo.largeUrl.ifBlank { photo.bestPreviewUrl(quality) })
                            .crossfade(true)
                            .build(),
                        contentDescription = photo.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = {
                            Box(Modifier.fillMaxSize().shimmerSurface())
                        }
                    )

                    // Editorial Vignette Gradients (Top & Bottom)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianVoid.copy(alpha = 0.75f),
                                        Color.Transparent,
                                        ObsidianVoid.copy(alpha = 0.35f),
                                        ObsidianVoid.copy(alpha = 0.96f)
                                    )
                                )
                            )
                    )

                    // Bottom Editorial Caption & CTA
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 22.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ProcessingBadge(status = photo.processingStatus)
                            Text(
                                text = buildString {
                                    append(photo.roverName.uppercase(Locale.US))
                                    photo.sol?.let { append(" • SOL $it") }
                                    photo.earthDate?.let { append(" • $it") }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5DCE4)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = photo.cameraName,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color(0xFFF0F3F7),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MarsBubbleButton(
                                onClick = { onOpenImage(photo.id) },
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                                modifier = Modifier.testTag("hero_inspect_frame_button")
                            ) {
                                Text("Inspect Frame", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            if (slides.size > 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(slides.size) { idx ->
                                        val active = pagerState.currentPage == idx
                                        Box(
                                            modifier = Modifier
                                                .width(if (active) 18.dp else 6.dp)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (active) MaterialTheme.colorScheme.primary
                                                    else Color.White.copy(alpha = 0.35f)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Atmospheric Mars horizon fallback while loading or offline
            Image(
                painter = painterResource(id = R.drawable.img_mars_horizon_banner),
                contentDescription = "Mars horizon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                ObsidianVoid.copy(alpha = 0.72f),
                                ObsidianVoid.copy(alpha = 0.35f),
                                ObsidianVoid.copy(alpha = 0.96f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 18.dp, vertical = 22.dp)
            ) {
                Text(
                    text = if (isLoading) "SYNCHRONIZING TELEMETRY..." else "JEZERO & GALE CRATERS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Planetary Surface Archive",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color(0xFFF0F3F7)
                )
                Spacer(modifier = Modifier.height(12.dp))
                MarsBubbleButton(
                    onClick = onExplorePerseverance,
                    modifier = Modifier.testTag("hero_browse_raw_button")
                ) {
                    Text("Browse Perseverance", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Translucent Floating Top Header Overlay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.48f),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (nominalCount > 0 || isLoading) NominalGreen else FaultCrimson)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MARS RAW",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF0F3F7)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("home_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh archive feeds",
                            tint = Color(0xFFF0F3F7),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.48f),
                    shape = CircleShape,
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = Color(0xFFF0F3F7),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionRibbonCard(
    mission: MissionProfile,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(166.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("mission_shortcut_${mission.missionId.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (mission.isActive) NominalGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                )
                Text(
                    text = if (mission.isActive) "LIVE" else "ARCHIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (mission.isActive) NominalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = mission.roverName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mission.landingSite.substringBefore(" ("),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditorialMissionShowcase(
    eyebrow: String,
    title: String,
    photos: List<MarsImage>,
    quality: ImageQualityPreference,
    onOpenImage: (String) -> Unit,
    onSeeAll: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorialSectionHeader(
            eyebrow = eyebrow,
            title = title,
            actionLabel = "Full Feed",
            onAction = onSeeAll
        )

        // Lead asymmetric wide frame
        val lead = photos.first()
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .aspectRatio(16f / 9.5f)
                .clip(MaterialTheme.shapes.medium)
                .clickable { onOpenImage(lead.id) }
                .testTag("lead_photo_${lead.id}")
        ) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(lead.largeUrl.ifBlank { lead.bestPreviewUrl(quality) })
                    .crossfade(true)
                    .build(),
                contentDescription = lead.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { Box(Modifier.fillMaxSize().shimmerSurface()) }
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            ) {
                Text(
                    text = buildString {
                        lead.sol?.let { append("SOL $it  •  ") }
                        append(lead.cameraCode)
                        lead.earthDate?.let { append("  •  $it") }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = lead.cameraName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFF0F3F7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Secondary horizontal strip
        if (photos.size > 1) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(photos.drop(1).take(8), key = { it.id }) { photo ->
                    MarsGridPhotoCard(
                        image = photo,
                        quality = quality,
                        onClick = { onOpenImage(photo.id) },
                        modifier = Modifier.width(152.dp),
                        aspectRatio = 0.9f
                    )
                }
            }
        }
    }
}

@Composable
private fun ShimmerFeedSection(title: String) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        EditorialSectionHeader(eyebrow = "SYNCHRONIZING", title = title)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .aspectRatio(16f / 9.5f)
                .clip(MaterialTheme.shapes.medium)
                .shimmerSurface()
        )
    }
}
