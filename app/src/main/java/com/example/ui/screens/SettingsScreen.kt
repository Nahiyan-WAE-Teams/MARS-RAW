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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.model.ImageQualityPreference
import com.example.domain.model.ThemePreference
import com.example.ui.components.MarsBubbleChip
import com.example.ui.components.MarsBubbleSecondaryButton
import com.example.ui.components.formatByteSize
import com.example.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val diskCacheBytes by viewModel.diskCacheBytes.collectAsStateWithLifecycle()
    val downloadsBytes by viewModel.downloadsBytes.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    var showSourcesDialog by remember { mutableStateOf(false) }
    var showLicensesDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            kotlinx.coroutines.delay(2500L)
            viewModel.clearMessage()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Column {
                        Text("Settings", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "SYSTEM PREFERENCES & DISCLOSURES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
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
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SettingsSectionCard(title = "IMAGE LOADING QUALITY") {
                            Text(
                                text = settings.imageQuality.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ImageQualityPreference.entries.forEach { q ->
                                    MarsBubbleChip(
                                        selected = settings.imageQuality == q,
                                        label = q.label,
                                        onClick = { viewModel.setImageQuality(q) },
                                        modifier = Modifier.testTag("quality_chip_${q.name}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "DOWNLOADS & TELEMETRY REFRESH") {
                            SettingsSwitchRow(
                                title = "Wi-Fi Only Downloads",
                                subtitle = "Pause original-resolution downloads when connected via cellular data.",
                                checked = settings.wifiOnlyDownloads,
                                onCheckedChange = { viewModel.setWifiOnly(it) },
                                testTag = "wifi_only_switch"
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                            SettingsSwitchRow(
                                title = "Auto-Refresh Home Feeds",
                                subtitle = "Query latest Perseverance and Curiosity downlinks on app launch.",
                                checked = settings.autoRefreshHome,
                                onCheckedChange = { viewModel.setAutoRefresh(it) },
                                testTag = "auto_refresh_switch"
                            )
                        }
                    }

                    item {
                        SettingsSectionCard(title = "APPEARANCE") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ThemePreference.entries.forEach { theme ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setThemePreference(theme) }
                                            .padding(vertical = 8.dp)
                                            .testTag("theme_option_${theme.name}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(theme.label, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            text = if (settings.themePreference == theme) "ACTIVE" else "",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "STORAGE & CACHE MANAGEMENT") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Thumbnail & Preview Cache", style = MaterialTheme.typography.bodyMedium)
                                Text(formatByteSize(diskCacheBytes), style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Downloaded Original Files", style = MaterialTheme.typography.bodyMedium)
                                Text(formatByteSize(downloadsBytes), style = MaterialTheme.typography.labelMedium)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            MarsBubbleSecondaryButton(
                                onClick = { viewModel.clearCaches() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("clear_cache_button")
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = null)
                                Text("  Clear Image & Metadata Cache", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(title = "ABOUT & TRANSPARENCY") {
                            Text(
                                text = "MARS RAW v1.0",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.disclaimer_non_affiliation),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            SettingsInfoActionRow("Verified Data Sources & Reliability") { showSourcesDialog = true }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInfoActionRow("Privacy & Zero-Tracking Policy") { showPrivacyDialog = true }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            SettingsInfoActionRow("Open-Source Licenses") { showLicensesDialog = true }
                        }
                    }
                }
            }
        }

        statusMessage?.let { msg ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            ) {
                Text(msg)
            }
        }
    }

    if (showSourcesDialog) {
        AlertDialog(
            onDismissRequest = { showSourcesDialog = false },
            title = { Text("NASA Public Data Sources") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "• Perseverance (Mars 2020): mars.nasa.gov/rss/api/?feed=raw_images — Live browser-friendly raw camera downlink frames (EDR browse).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Curiosity (MSL): mars.nasa.gov/api/v1/raw_image_items/ — Live raw camera items JSON feed.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "• Opportunity, Spirit & Sojourner: images-api.nasa.gov — Curated NASA/JPL Image & Video Library archive (live per-sol raw JSON feeds are discontinued; raw scientific datasets reside in NASA PDS).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSourcesDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Security") },
            text = {
                Text(
                    "MARS RAW requires no user account, collects zero personal analytics or tracking identifiers, and communicates exclusively over HTTPS with official NASA public endpoints. Favorites, search history, and downloads stay strictly on your device.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    if (showLicensesDialog) {
        AlertDialog(
            onDismissRequest = { showLicensesDialog = false },
            title = { Text("Open-Source Libraries") },
            text = {
                Text(
                    "• Jetpack Compose, Material 3, Room, Navigation, DataStore (Apache 2.0)\n" +
                        "• Kotlin Coroutines & Standard Library (Apache 2.0)\n" +
                        "• Retrofit, OkHttp & Moshi (Apache 2.0)\n" +
                        "• Coil Image Loading (Apache 2.0)\n" +
                        "• Google Fonts: Space Grotesk, Inter, JetBrains Mono (SIL OFL)",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicensesDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun SettingsInfoActionRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Text("VIEW", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
    }
}
