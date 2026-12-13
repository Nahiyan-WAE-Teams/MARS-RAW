package com.example.ui.navigation

import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.MarsRawApplication
import com.example.domain.model.MarsImage
import com.example.domain.model.MissionId
import com.example.domain.model.UserSettings
import com.example.ui.screens.CameraExplorerScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExploreMissionsScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImageViewerScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.viewmodel.DownloadsViewModel
import com.example.ui.viewmodel.FavoritesViewModel
import com.example.ui.viewmodel.GalleryViewModel
import com.example.ui.viewmodel.HomeViewModel
import com.example.ui.viewmodel.ImageViewerViewModel
import com.example.ui.viewmodel.MarsViewModelFactory
import com.example.ui.viewmodel.SearchViewModel
import com.example.ui.viewmodel.SettingsViewModel

object MarsRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val SEARCH = "search"
    const val DOWNLOADS = "downloads"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val GALLERY = "gallery/{missionId}?camera={camera}"
    const val CAMERA_EXPLORER = "cameras/{missionId}"
    const val IMAGE_VIEWER = "viewer/{imageId}"

    fun gallery(missionId: MissionId, cameraCode: String? = null): String {
        val camPart = cameraCode?.takeIf { it.isNotBlank() }?.let { Uri.encode(it) } ?: ""
        return "gallery/${missionId.id}?camera=$camPart"
    }

    fun cameraExplorer(missionId: MissionId): String = "cameras/${missionId.id}"
    fun imageViewer(imageId: String): String = "viewer/${Uri.encode(imageId)}"
}

private data class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topLevelTabs = listOf(
    TopLevelTab(MarsRoutes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    TopLevelTab(MarsRoutes.EXPLORE, "Missions", Icons.Rounded.Explore, Icons.Outlined.Explore),
    TopLevelTab(MarsRoutes.SEARCH, "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    TopLevelTab(MarsRoutes.DOWNLOADS, "Archive", Icons.Rounded.Download, Icons.Outlined.Download),
    TopLevelTab(MarsRoutes.FAVORITES, "Saved", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder)
)

@Composable
fun MarsRawAppShell(app: MarsRawApplication) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val currentRoute = currentDestination?.route

    val settings by app.settingsDataStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = UserSettings()
    )

    val showTopLevelNav = currentRoute in setOf(
        MarsRoutes.HOME,
        MarsRoutes.EXPLORE,
        MarsRoutes.SEARCH,
        MarsRoutes.DOWNLOADS,
        MarsRoutes.FAVORITES
    )

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openImage: (String, List<MarsImage>) -> Unit = { id, sequence ->
        app.archiveRepository.setActiveSequence(sequence)
        navController.navigate(MarsRoutes.imageViewer(id))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showTopLevelNav && !useNavRail) {
                    FloatingBubbleBottomBar(
                        tabs = topLevelTabs,
                        currentDestination = currentDestination,
                        onSelectTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useNavRail) {
                    FloatingBubbleNavRail(
                        tabs = topLevelTabs,
                        currentDestination = currentDestination,
                        onSelectTab = navigateToTab
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = MarsRoutes.SPLASH,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(MarsRoutes.SPLASH) {
                        SplashScreen(
                            archiveRepository = app.archiveRepository,
                            onFinished = {
                                navController.navigate(MarsRoutes.HOME) {
                                    popUpTo(MarsRoutes.SPLASH) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable(MarsRoutes.HOME) {
                        val vm: HomeViewModel = viewModel(factory = MarsViewModelFactory(app))
                        HomeScreen(
                            viewModel = vm,
                            onOpenImage = openImage,
                            onOpenGallery = { mId, cam -> navController.navigate(MarsRoutes.gallery(mId, cam)) },
                            onOpenExplore = { navigateToTab(MarsRoutes.EXPLORE) },
                            onOpenSettings = { navController.navigate(MarsRoutes.SETTINGS) }
                        )
                    }

                    composable(MarsRoutes.EXPLORE) {
                        ExploreMissionsScreen(
                            onOpenGallery = { mId, cam -> navController.navigate(MarsRoutes.gallery(mId, cam)) },
                            onOpenCameraExplorer = { mId -> navController.navigate(MarsRoutes.cameraExplorer(mId)) }
                        )
                    }

                    composable(MarsRoutes.SEARCH) {
                        val vm: SearchViewModel = viewModel(factory = MarsViewModelFactory(app))
                        SearchScreen(
                            viewModel = vm,
                            imageQuality = settings.imageQuality,
                            onOpenImage = openImage
                        )
                    }

                    composable(MarsRoutes.DOWNLOADS) {
                        val vm: DownloadsViewModel = viewModel(factory = MarsViewModelFactory(app))
                        DownloadsScreen(
                            viewModel = vm,
                            onOpenImage = { id -> openImage(id, emptyList()) }
                        )
                    }

                    composable(MarsRoutes.FAVORITES) {
                        val vm: FavoritesViewModel = viewModel(factory = MarsViewModelFactory(app))
                        FavoritesScreen(
                            viewModel = vm,
                            imageQuality = settings.imageQuality,
                            onOpenImage = openImage
                        )
                    }

                    composable(
                        route = MarsRoutes.GALLERY,
                        arguments = listOf(
                            navArgument("missionId") { type = NavType.StringType },
                            navArgument("camera") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = ""
                            }
                        )
                    ) { entry ->
                        val missionId = MissionId.fromId(entry.arguments?.getString("missionId") ?: "mars2020")
                        val cam = entry.arguments?.getString("camera")?.takeIf { it.isNotBlank() }
                        val vm: GalleryViewModel = viewModel(
                            factory = MarsViewModelFactory(app, missionId = missionId, cameraCode = cam)
                        )
                        GalleryScreen(
                            viewModel = vm,
                            imageQuality = settings.imageQuality,
                            onBack = { navController.popBackStack() },
                            onOpenImage = openImage,
                            onOpenCameraExplorer = { mId -> navController.navigate(MarsRoutes.cameraExplorer(mId)) }
                        )
                    }

                    composable(
                        route = MarsRoutes.CAMERA_EXPLORER,
                        arguments = listOf(navArgument("missionId") { type = NavType.StringType })
                    ) { entry ->
                        val missionId = MissionId.fromId(entry.arguments?.getString("missionId") ?: "mars2020")
                        CameraExplorerScreen(
                            missionId = missionId,
                            onBack = { navController.popBackStack() },
                            onSelectCamera = { mId, cam ->
                                navController.navigate(MarsRoutes.gallery(mId, cam))
                            }
                        )
                    }

                    composable(
                        route = MarsRoutes.IMAGE_VIEWER,
                        arguments = listOf(navArgument("imageId") { type = NavType.StringType })
                    ) { entry ->
                        val imageId = entry.arguments?.getString("imageId").orEmpty()
                        val vm: ImageViewerViewModel = viewModel(
                            factory = MarsViewModelFactory(app, imageId = imageId)
                        )
                        ImageViewerScreen(
                            viewModel = vm,
                            imageQuality = settings.imageQuality,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(MarsRoutes.SETTINGS) {
                        val vm: SettingsViewModel = viewModel(factory = MarsViewModelFactory(app))
                        SettingsScreen(
                            viewModel = vm,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FloatingBubbleBottomBar(
    tabs: List<TopLevelTab>,
    currentDestination: NavDestination?,
    onSelectTab: (String) -> Unit
) {
    val dockShape = RoundedCornerShape(30.dp)
    val dockFill = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
        )
    )
    val dockRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.22f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
            Color.Black.copy(alpha = 0.35f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = dockShape,
                    ambientColor = Color.Black.copy(alpha = 0.7f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(dockShape)
                .background(brush = dockFill, shape = dockShape)
                .border(width = 0.9.dp, brush = dockRim, shape = dockShape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                BubbleNavItem(
                    tab = tab,
                    selected = selected,
                    onClick = { onSelectTab(tab.route) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("nav_tab_${tab.route}")
                )
            }
        }
    }
}

@Composable
private fun FloatingBubbleNavRail(
    tabs: List<TopLevelTab>,
    currentDestination: NavDestination?,
    onSelectTab: (String) -> Unit
) {
    val railShape = RoundedCornerShape(28.dp)
    val railFill = Brush.verticalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            MaterialTheme.colorScheme.surface.copy(alpha = 0.98f)
        )
    )
    val railRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.20f),
            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    )

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp)
            .width(86.dp)
            .shadow(12.dp, railShape)
            .clip(railShape)
            .background(brush = railFill, shape = railShape)
            .border(0.9.dp, railRim, railShape)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        tabs.forEach { tab ->
            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
            BubbleNavItem(
                tab = tab,
                selected = selected,
                onClick = { onSelectTab(tab.route) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rail_tab_${tab.route}")
            )
        }
    }
}

@Composable
private fun BubbleNavItem(
    tab: TopLevelTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_bubble_scale"
    )
    val primary = MaterialTheme.colorScheme.primary
    val iconTint by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "nav_icon_tint"
    )
    val labelTint by animateColorAsState(
        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "nav_label_tint"
    )

    val itemShape = RoundedCornerShape(22.dp)
    val activeFill = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFF28161).copy(alpha = 0.95f),
            primary,
            Color(0xFFB84323)
        )
    )
    val activeRim = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.42f),
            primary.copy(alpha = 0.4f)
        )
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (selected) {
                    Modifier
                        .shadow(
                            elevation = 8.dp,
                            shape = itemShape,
                            ambientColor = primary.copy(alpha = 0.55f),
                            spotColor = primary.copy(alpha = 0.7f)
                        )
                        .clip(itemShape)
                        .background(brush = activeFill, shape = itemShape)
                        .border(width = 0.8.dp, brush = activeRim, shape = itemShape)
                } else {
                    Modifier.clip(itemShape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = if (selected) Color.White else primary),
                onClick = onClick
            )
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = labelTint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
