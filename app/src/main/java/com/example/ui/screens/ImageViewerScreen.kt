package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Hd
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.domain.MissionCatalog
import com.example.domain.model.DownloadStatus
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.MarsImage
import com.example.infrastructure.network.UrlSanitizer
import com.example.ui.components.MarsBubbleSecondaryButton
import com.example.ui.components.ProcessingBadge
import com.example.ui.components.ScientificEmptyOrErrorState
import com.example.ui.theme.NominalGreen
import com.example.ui.viewmodel.ImageViewerViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageViewerScreen(
    viewModel: ImageViewerViewModel,
    imageQuality: ImageQualityPreference,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isFavorite by viewModel.isFavorite.collectAsStateWithLifecycle()
    val downloadItem by viewModel.downloadItem.collectAsStateWithLifecycle()
    val allDownloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var showHud by remember { mutableStateOf(true) }
    var showReticle by remember { mutableStateOf(false) }
    var showMetadataSheet by remember { mutableStateOf(false) }
    var currentScale by remember { mutableFloatStateOf(1f) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            kotlinx.coroutines.delay(3000L)
            viewModel.clearBanner()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("image_viewer_screen")
    ) {
        val images = state.images
        if (state.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (images.isEmpty()) {
            ScientificEmptyOrErrorState(
                title = "Image Not Available",
                message = state.statusBanner ?: "Unable to locate image metadata.",
                actionLabel = "Go Back",
                onAction = onBack,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            val pagerState = rememberPagerState(
                initialPage = state.currentIndex.coerceIn(0, images.lastIndex),
                pageCount = { images.size }
            )

            LaunchedEffect(pagerState.currentPage) {
                currentScale = 1f
                isCurrentPageZoomed = false
                viewModel.onPageSelected(pagerState.currentPage)
            }

            val activeImage = images.getOrNull(pagerState.currentPage) ?: state.image ?: images.first()
            val activeDownload = allDownloads[activeImage.id] ?: downloadItem
            val activeLocalFile = activeDownload?.takeIf {
                it.status == DownloadStatus.COMPLETED && it.localFilePath != null && File(it.localFilePath).exists()
            }?.localFilePath?.let { File(it) }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentPageZoomed,
                beyondViewportPageCount = 1,
                key = { idx -> images[idx].id },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("viewer_pager")
            ) { pageIndex ->
                val pageImage = images[pageIndex]
                val pageDownload = allDownloads[pageImage.id]
                val pageLocalFile = pageDownload?.takeIf {
                    it.status == DownloadStatus.COMPLETED && it.localFilePath != null && File(it.localFilePath).exists()
                }?.localFilePath?.let { File(it) }

                val isPageFullRes = state.fullResEnabledIds.contains(pageImage.id)
                val resolvedPageFullUrl = state.resolvedFullUrls[pageImage.id] ?: pageImage.fullResUrl
                val pageImageModel: Any = when {
                    pageLocalFile != null -> pageLocalFile
                    isPageFullRes || imageQuality == ImageQualityPreference.HIGH -> resolvedPageFullUrl
                    else -> pageImage.bestPreviewUrl(imageQuality)
                }

                var pageScale by remember(pageImage.id) { mutableFloatStateOf(1f) }
                var pageOffset by remember(pageImage.id) { mutableStateOf(Offset.Zero) }

                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage != pageIndex && pageScale != 1f) {
                        pageScale = 1f
                        pageOffset = Offset.Zero
                    } else if (pagerState.currentPage == pageIndex) {
                        currentScale = pageScale
                        isCurrentPageZoomed = pageScale > 1.02f
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(pageImage.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var pastTouchSlop = false
                                val touchSlop = viewConfiguration.touchSlop
                                var zoomTotal = 1f
                                var panTotal = Offset.Zero

                                do {
                                    val event = awaitPointerEvent()
                                    val canceled = event.changes.any { it.isConsumed }
                                    if (!canceled) {
                                        val pointerCount = event.changes.count { it.pressed }
                                        val zoomChange = event.calculateZoom()
                                        val panChange = event.calculatePan()

                                        if (!pastTouchSlop) {
                                            zoomTotal *= zoomChange
                                            panTotal += panChange
                                            val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                            val zoomMotion = abs(1f - zoomTotal) * centroidSize
                                            val panMotion = panTotal.getDistance()
                                            if (zoomMotion > touchSlop || panMotion > touchSlop) {
                                                pastTouchSlop = true
                                            }
                                        }

                                        if (pastTouchSlop && (pointerCount >= 2 || pageScale > 1.02f)) {
                                            val newScale = (pageScale * zoomChange).coerceIn(1f, 6f)
                                            pageScale = newScale
                                            if (pagerState.currentPage == pageIndex) {
                                                currentScale = newScale
                                                isCurrentPageZoomed = newScale > 1.02f
                                            }
                                            if (newScale > 1.02f) {
                                                val maxOffsetX = (size.width * (newScale - 1f)) / 2f
                                                val maxOffsetY = (size.height * (newScale - 1f)) / 2f
                                                pageOffset = Offset(
                                                    x = (pageOffset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                                                    y = (pageOffset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
                                                )
                                            } else {
                                                pageOffset = Offset.Zero
                                            }
                                            event.changes.forEach {
                                                if (it.positionChanged()) {
                                                    it.consume()
                                                }
                                            }
                                        }
                                    }
                                } while (!canceled && event.changes.any { it.pressed })
                            }
                        }
                        .pointerInput(pageImage.id) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (pageScale > 1.2f) {
                                        pageScale = 1f
                                        pageOffset = Offset.Zero
                                    } else {
                                        pageScale = 2.8f
                                    }
                                    if (pagerState.currentPage == pageIndex) {
                                        currentScale = pageScale
                                        isCurrentPageZoomed = pageScale > 1.02f
                                    }
                                },
                                onTap = { showHud = !showHud }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SubcomposeAsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(pageImageModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = pageImage.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = pageScale,
                                scaleY = pageScale,
                                translationX = pageOffset.x,
                                translationY = pageOffset.y
                            ),
                        loading = {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        },
                        error = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BrokenImage,
                                    contentDescription = "Failed to load image",
                                    tint = Color(0xFF94A0B0),
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Unable to decode image from NASA server.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF94A0B0)
                                )
                            }
                        }
                    )
                }
            }

            // Optional Optical Calibration Reticle
            if (showReticle) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.35f)
                ) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val tick = 18.dp.toPx()
                    drawLine(Color.White, Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = 1.dp.toPx())
                    drawLine(Color.White, Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(size.width * 0.33f, 0f), Offset(size.width * 0.33f, size.height), strokeWidth = 0.5.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(size.width * 0.67f, 0f), Offset(size.width * 0.67f, size.height), strokeWidth = 0.5.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, size.height * 0.33f), Offset(size.width, size.height * 0.33f), strokeWidth = 0.5.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.25f), Offset(0f, size.height * 0.67f), Offset(size.width, size.height * 0.67f), strokeWidth = 0.5.dp.toPx())
                }
            }

            // Floating Glass Top HUD
            AnimatedVisibility(
                visible = showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFF0E1218).copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("viewer_back_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        color = Color(0xFF0E1218).copy(alpha = 0.78f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = activeImage.cameraName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(activeImage.roverName.uppercase(Locale.US))
                                    activeImage.sol?.let { append(" • SOL $it") }
                                    if (activeLocalFile != null) append(" • OFFLINE")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF94A0B0),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        color = Color(0xFF0E1218).copy(alpha = 0.78f),
                        shape = RoundedCornerShape(24.dp),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f))
                    ) {
                        Row {
                            IconButton(onClick = { showReticle = !showReticle }) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusWeak,
                                    contentDescription = "Toggle optical reticle",
                                    tint = if (showReticle) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                            IconButton(
                                onClick = { viewModel.toggleFullResolution() },
                                modifier = Modifier.testTag("viewer_fullres_button")
                            ) {
                                if (state.isResolvingFullRes) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Hd,
                                        contentDescription = "Load original resolution",
                                        tint = if (state.isFullResMode || activeLocalFile != null) NominalGreen else Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Glass Bottom Instrument Dock + Swipe Sequence Strip
            AnimatedVisibility(
                visible = showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (images.size > 1) {
                            val hasPrev = pagerState.currentPage > 0
                            val hasNext = pagerState.currentPage < images.lastIndex
                            Surface(
                                color = Color(0xFF0E1218).copy(alpha = 0.78f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (hasPrev) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                                }
                                            }
                                        },
                                        enabled = hasPrev,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("viewer_prev_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                            contentDescription = "Previous image",
                                            tint = if (hasPrev) Color.White else Color.White.copy(alpha = 0.3f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = "${pagerState.currentPage + 1} / ${images.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFD5DCE4),
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                    IconButton(
                                        onClick = {
                                            if (hasNext) {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                                }
                                            }
                                        },
                                        enabled = hasNext,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("viewer_next_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = "Next image",
                                            tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.3f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        ProcessingBadge(status = activeImage.processingStatus)
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Text(
                                text = "${activeImage.fileFormat} • ${String.format(Locale.US, "%.1fx", currentScale)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD5DCE4),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Surface(
                        color = Color(0xFF0E1218).copy(alpha = 0.86f),
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ViewerActionItem(
                                icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                label = if (isFavorite) "Saved" else "Save",
                                tint = if (isFavorite) MaterialTheme.colorScheme.primary else Color.White,
                                onClick = { viewModel.toggleFavorite() },
                                testTag = "viewer_favorite_button"
                            )

                            val isDownloaded = activeDownload?.status == DownloadStatus.COMPLETED && activeLocalFile != null
                            val isDownloading = activeDownload?.status == DownloadStatus.DOWNLOADING ||
                                activeDownload?.status == DownloadStatus.QUEUED
                            ViewerActionItem(
                                icon = if (isDownloaded) Icons.Rounded.CheckCircle else Icons.Rounded.Download,
                                label = when {
                                    isDownloaded -> "Offline"
                                    isDownloading -> "${((activeDownload?.progressFraction ?: 0f) * 100).toInt()}%"
                                    else -> "Original"
                                },
                                tint = if (isDownloaded) NominalGreen else Color.White,
                                onClick = { viewModel.downloadOriginal() },
                                testTag = "viewer_download_button"
                            )

                            ViewerActionItem(
                                icon = Icons.Rounded.Share,
                                label = if (state.isPreparingShare) "Wait..." else "Share",
                                tint = Color.White,
                                onClick = { viewModel.shareImage(context) },
                                testTag = "viewer_share_button"
                            )

                            ViewerActionItem(
                                icon = Icons.Outlined.Info,
                                label = "Telemetry",
                                tint = Color.White,
                                onClick = { showMetadataSheet = true },
                                testTag = "viewer_telemetry_button"
                            )
                        }
                    }
                }
            }

            state.statusBanner?.let { banner ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 128.dp, start = 16.dp, end = 16.dp)
                ) {
                    Text(banner)
                }
            }

            if (showMetadataSheet) {
                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ModalBottomSheet(
                    onDismissRequest = { showMetadataSheet = false },
                    sheetState = sheetState,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    MetadataDetailSheet(
                        image = activeImage,
                        resolvedFullUrl = state.resolvedFullUrls[activeImage.id] ?: activeImage.fullResUrl,
                        onOpenSourceUrl = { url ->
                            if (UrlSanitizer.isValidExternalUrl(url)) {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun MetadataDetailSheet(
    image: MarsImage,
    resolvedFullUrl: String,
    onOpenSourceUrl: (String) -> Unit
) {
    val mission = MissionCatalog.byId(image.missionId)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(image.title, style = MaterialTheme.typography.titleLarge)
        ProcessingBadge(status = image.processingStatus)
        Text(
            text = image.processingStatus.detailDescription,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Highlighted 2x2 Flight Telemetry Grid
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    FlightLogCell("ROVER", image.roverName, Modifier.weight(1f))
                    FlightLogCell("MARTIAN SOL", image.sol?.let { "Sol $it" } ?: "—", Modifier.weight(1f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    FlightLogCell("INSTRUMENT", image.cameraCode, Modifier.weight(1f))
                    FlightLogCell("EARTH DATE", image.earthDate ?: "—", Modifier.weight(1f))
                }
            }
        }

        MetadataRow("Mission", mission.name)
        MetadataRow("Camera Full Name", image.cameraName)
        image.dateTakenUtc?.let { MetadataRow("UTC Timestamp", it) }
        image.dateTakenMars?.let { MetadataRow("Mars Local Time", it) }
        image.dimensions?.let { MetadataRow("Dimensions", it) }
        MetadataRow("Original Format", image.fileFormat)
        MetadataRow("Filename", image.originalFilename)
        image.site?.let { MetadataRow("Site / Drive", "Site $it • Drive ${image.drive ?: "-"}") }
        if (image.mastAzimuth != null || image.mastElevation != null) {
            MetadataRow("Mast Pointing", "Az ${image.mastAzimuth ?: "-"}° • El ${image.mastElevation ?: "-"}°")
        }
        image.spacecraftClock?.let { MetadataRow("Spacecraft Clock", it) }
        image.filterName?.takeIf { it != "UNK" }?.let { MetadataRow("Optical Filter", it) }
        MetadataRow("Attribution", image.credit)

        image.caption?.takeIf { it.isNotBlank() }?.let { cap ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("MISSION NOTES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(cap, style = MaterialTheme.typography.bodyMedium)
        }

        val targetLink = image.sourcePageUrl?.takeIf { it.isNotBlank() } ?: resolvedFullUrl
        if (UrlSanitizer.isValidExternalUrl(targetLink)) {
            Spacer(modifier = Modifier.height(4.dp))
            MarsBubbleSecondaryButton(
                onClick = { onOpenSourceUrl(targetLink) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Official Source URL", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun FlightLogCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MetadataRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}
