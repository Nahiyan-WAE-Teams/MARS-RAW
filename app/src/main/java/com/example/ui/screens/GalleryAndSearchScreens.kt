package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.MissionCatalog
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.ui.components.MarsBubbleButton
import com.example.ui.components.MarsBubbleChip
import com.example.ui.components.MarsGridPhotoCard
import com.example.ui.components.MarsListPhotoRow
import com.example.ui.components.NetworkErrorState
import com.example.ui.components.ScientificEmptyOrErrorState
import com.example.ui.components.shimmerSurface
import com.example.ui.theme.TelemetryAmber
import com.example.ui.viewmodel.GalleryViewModel
import com.example.ui.viewmodel.SearchViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
    viewModel: GalleryViewModel,
    imageQuality: ImageQualityPreference,
    onBack: () -> Unit,
    onOpenImage: (String, List<MarsImage>) -> Unit,
    onOpenCameraExplorer: (MissionId) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val mission = MissionCatalog.byId(state.missionId)
    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()

    val shouldLoadMoreGrid by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 4
        }
    }
    val shouldLoadMoreList by remember {
        derivedStateOf {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = listState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 4
        }
    }

    LaunchedEffect(shouldLoadMoreGrid) {
        if (state.isGridMode && shouldLoadMoreGrid) viewModel.loadNextPage()
    }
    LaunchedEffect(shouldLoadMoreList) {
        if (!state.isGridMode && shouldLoadMoreList) viewModel.loadNextPage()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("gallery_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(mission.roverName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (state.totalResults > 0) {
                            "${state.totalResults} FRAMES • ${state.sortOrder.label.uppercase()}"
                        } else {
                            state.sourceLabel.ifBlank { mission.archiveStatus.label }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("gallery_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                if (mission.supportsSolFilter) {
                    IconButton(
                        onClick = { viewModel.toggleSortOrder() },
                        modifier = Modifier.testTag("gallery_sort_button")
                    ) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Toggle Sol sort order")
                    }
                }
                IconButton(
                    onClick = { viewModel.toggleLayoutMode() },
                    modifier = Modifier.testTag("gallery_layout_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isGridMode) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = if (state.isGridMode) "Switch to list view" else "Switch to grid view"
                    )
                }
                IconButton(
                    onClick = { onOpenCameraExplorer(state.missionId) },
                    modifier = Modifier.testTag("gallery_cameras_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = "Camera explorer")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (mission.supportsCameraFilter) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    MarsBubbleChip(
                        selected = state.selectedCameraCode == null,
                        label = "All Optics",
                        onClick = { viewModel.selectCamera(null) },
                        modifier = Modifier.testTag("camera_chip_all")
                    )
                }
                items(mission.cameras, key = { it.code }) { cam ->
                    val selected = state.selectedCameraCode == cam.apiQueryToken
                    MarsBubbleChip(
                        selected = selected,
                        label = cam.shortName,
                        onClick = { viewModel.selectCamera(if (selected) null else cam.apiQueryToken) },
                        modifier = Modifier.testTag("camera_chip_${cam.code}")
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            when {
                state.isLoading && state.images.isEmpty() -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(12) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.92f)
                                    .clip(MaterialTheme.shapes.small)
                                    .shimmerSurface()
                            )
                        }
                    }
                }
                state.errorMessage != null && state.images.isEmpty() -> {
                    NetworkErrorState(
                        message = state.errorMessage!!,
                        onRetry = { viewModel.loadFirstPage() }
                    )
                }
                state.images.isEmpty() -> {
                    ScientificEmptyOrErrorState(
                        title = "No Photographs Found",
                        message = "No frames matched the selected camera or archive filters.",
                        actionLabel = "Clear Filters",
                        onAction = { viewModel.selectCamera(null) }
                    )
                }
                state.isGridMode -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(state.images, key = { it.id }) { img ->
                            MarsGridPhotoCard(
                                image = img,
                                quality = imageQuality,
                                onClick = { onOpenImage(img.id, state.images) }
                            )
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 860.dp),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.images, key = { it.id }) { img ->
                            MarsListPhotoRow(
                                image = img,
                                quality = imageQuality,
                                onClick = { onOpenImage(img.id, state.images) }
                            )
                        }
                        if (state.isLoadingMore) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    imageQuality: ImageQualityPreference,
    onOpenImage: (String, List<MarsImage>) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.searchHistory.collectAsStateWithLifecycle()
    val mission = MissionCatalog.byId(state.filter.missionId)
    val keyboard = LocalSoftwareKeyboardController.current
    var filtersExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("search_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TELEMETRY QUERY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Search Archive",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = { filtersExpanded = !filtersExpanded }) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Toggle filters",
                        tint = if (filtersExpanded) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Mission Pills
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MissionCatalog.missions, key = { it.missionId.id }) { profile ->
                            MarsBubbleChip(
                                selected = state.filter.missionId == profile.missionId,
                                label = profile.roverName,
                                onClick = { viewModel.selectMission(profile.missionId) },
                                modifier = Modifier.testTag("search_mission_${profile.missionId.id}")
                            )
                        }
                    }
                }

                // Keyword Bar
                item {
                    OutlinedTextField(
                        value = state.filter.keyword,
                        onValueChange = { viewModel.updateKeyword(it) },
                        placeholder = {
                            Text(
                                if (mission.supportsSolFilter) "Filter title, camera code, or ID..."
                                else "Search NASA JPL archive (e.g. crater, ridge, mosaic)..."
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (state.filter.keyword.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateKeyword("") }) {
                                    Icon(Icons.Rounded.Clear, contentDescription = "Clear keyword")
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.small,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboard?.hide()
                            viewModel.executeSearch()
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_keyword_input")
                    )
                }

                // Collapsible Telemetry Filters
                item {
                    androidx.compose.animation.AnimatedVisibility(visible = filtersExpanded) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (mission.supportsSolFilter) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.solMinText,
                                        onValueChange = { viewModel.updateSolMin(it) },
                                        label = { Text("Min Sol") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("search_sol_min_input")
                                    )
                                    OutlinedTextField(
                                        value = state.solMaxText,
                                        onValueChange = { viewModel.updateSolMax(it) },
                                        label = { Text("Max Sol") },
                                        singleLine = true,
                                        shape = MaterialTheme.shapes.small,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("search_sol_max_input")
                                    )
                                }

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        MarsBubbleChip(
                                            selected = state.filter.cameraCode == null,
                                            label = "Any Camera",
                                            onClick = { viewModel.selectCamera(null) }
                                        )
                                    }
                                    items(mission.cameras, key = { it.code }) { cam ->
                                        val selected = state.filter.cameraCode == cam.apiQueryToken
                                        MarsBubbleChip(
                                            selected = selected,
                                            label = cam.shortName,
                                            onClick = { viewModel.selectCamera(if (selected) null else cam.apiQueryToken) }
                                        )
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(null to "Any Format", "JPG" to "JPG", "PNG" to "PNG").forEach { (fmt, label) ->
                                        MarsBubbleChip(
                                            selected = state.filter.formatFilter == fmt,
                                            label = label,
                                            onClick = { viewModel.selectFormat(fmt) }
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = TelemetryAmber.copy(alpha = 0.08f),
                                    border = BorderStroke(0.5.dp, TelemetryAmber.copy(alpha = 0.35f))
                                ) {
                                    Text(
                                        text = "${mission.roverName} queries NASA's curated Image & Video Library. Sol range and instrument filters are not exposed by that endpoint.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    MarsBubbleButton(
                        onClick = {
                            keyboard?.hide()
                            filtersExpanded = false
                            viewModel.executeSearch()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_execute_button")
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Run Query • ${mission.roverName}", style = MaterialTheme.typography.labelLarge)
                    }
                }

                // Recent Queries
                if (!state.hasSearched && history.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "RECENT QUERIES",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            TextButton(onClick = { viewModel.clearHistory() }) {
                                Text("Clear")
                            }
                        }
                    }
                    items(history, key = { it.id }) { entry ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.small)
                                .clickable { viewModel.applyHistoryEntry(entry) },
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = entry.querySummary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Search Results
                if (state.isLoading) {
                    items(4) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(98.dp)
                                .clip(MaterialTheme.shapes.medium)
                                .shimmerSurface()
                        )
                    }
                } else if (state.errorMessage != null) {
                    item {
                        NetworkErrorState(
                            message = state.errorMessage!!,
                            onRetry = { viewModel.executeSearch() }
                        )
                    }
                } else if (state.hasSearched && state.results.isEmpty()) {
                    item {
                        ScientificEmptyOrErrorState(
                            title = "No Matching Frames",
                            message = "Try widening your Sol range, changing camera filter, or using a broader keyword."
                        )
                    }
                } else if (state.results.isNotEmpty()) {
                    item {
                        Text(
                            text = "${state.results.size} OF ${state.totalResults} MATCHES • ${state.sourceLabel.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(state.results, key = { it.id }) { img ->
                        MarsListPhotoRow(
                            image = img,
                            quality = imageQuality,
                            onClick = { onOpenImage(img.id, state.results) }
                        )
                    }
                    if (state.hasMore) {
                        item {
                            MarsBubbleButton(
                                onClick = { viewModel.loadMore() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Load More Results", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
