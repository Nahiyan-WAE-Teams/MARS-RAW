package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.MissionCatalog
import com.example.domain.model.CameraSpec
import com.example.domain.model.MissionId
import com.example.domain.model.MissionProfile
import com.example.ui.components.ArchiveStatusPill
import com.example.ui.components.MarsBubbleButton
import com.example.ui.components.MarsBubbleSecondaryButton
import com.example.ui.theme.NominalGreen
import com.example.ui.theme.TelemetryAmber
import java.util.Locale

@Composable
fun ExploreMissionsScreen(
    onOpenGallery: (MissionId, String?) -> Unit,
    onOpenCameraExplorer: (MissionId) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("explore_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = "PLANETARY FLEET",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Mission Dossiers",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(MissionCatalog.missions, key = { it.missionId.id }) { mission ->
                    MissionDossierCard(
                        mission = mission,
                        onOpenGallery = { onOpenGallery(mission.missionId, null) },
                        onOpenCameras = { onOpenCameraExplorer(mission.missionId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionDossierCard(
    mission: MissionProfile,
    onOpenGallery: () -> Unit,
    onOpenCameras: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mission_card_${mission.missionId.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (mission.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArchiveStatusPill(archiveStatus = mission.archiveStatus)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (mission.isActive) NominalGreen else MaterialTheme.colorScheme.onSurfaceVariant)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (mission.isActive) "ACTIVE" else "HISTORICAL",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (mission.isActive) NominalGreen else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = mission.roverName.uppercase(Locale.US),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = mission.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                        MaterialTheme.shapes.small
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryColumn("LANDING SITE", mission.landingSite.substringBefore(" ("), Modifier.weight(1.2f))
                TelemetryColumn("SPAN", mission.operationalYears.substringBefore(" ("), Modifier.weight(1f))
                TelemetryColumn("OPTICS", "${mission.cameras.size} CAM", Modifier.weight(0.65f))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = mission.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = mission.archiveNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MarsBubbleButton(
                    onClick = onOpenGallery,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_gallery_${mission.missionId.id}")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Browse Feed", style = MaterialTheme.typography.labelLarge)
                }
                MarsBubbleSecondaryButton(
                    onClick = onOpenCameras,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_cameras_${mission.missionId.id}")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Optics (${mission.cameras.size})", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TelemetryColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraExplorerScreen(
    missionId: MissionId,
    onBack: () -> Unit,
    onSelectCamera: (MissionId, String?) -> Unit
) {
    val mission = MissionCatalog.byId(missionId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("camera_explorer_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("${mission.roverName} Optics", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (mission.supportsCameraFilter) {
                            "LIVE INSTRUMENT FILTERS"
                        } else {
                            "HISTORICAL INSTRUMENT CATALOG (PDS)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("camera_explorer_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp),
                contentPadding = PaddingValues(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!mission.supportsCameraFilter) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = TelemetryAmber.copy(alpha = 0.1f),
                            border = BorderStroke(0.5.dp, TelemetryAmber.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "NASA's public Image & Video Library does not expose per-instrument raw camera filtering for ${mission.roverName}. Selecting any instrument opens the curated ${mission.roverName} archive.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                item {
                    MarsBubbleSecondaryButton(
                        onClick = { onSelectCamera(missionId, null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("camera_all_button")
                    ) {
                        Text("All ${mission.roverName} Imagery", style = MaterialTheme.typography.labelLarge)
                    }
                }

                items(mission.cameras, key = { it.code }) { camera ->
                    CameraInstrumentRow(
                        camera = camera,
                        supportsFilter = mission.supportsCameraFilter,
                        onClick = {
                            onSelectCamera(
                                missionId,
                                if (mission.supportsCameraFilter) camera.apiQueryToken else null
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraInstrumentRow(
    camera: CameraSpec,
    supportsFilter: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("camera_card_${camera.code}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        shape = MaterialTheme.shapes.extraSmall
                    ) {
                        Text(
                            text = camera.code,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (supportsFilter) "LIVE FILTER" else "PDS ARCHIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (supportsFilter) NominalGreen else TelemetryAmber
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = camera.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = camera.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
