package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.MarsArchiveRepository
import com.example.ui.theme.NominalGreen
import com.example.ui.theme.ObsidianVoid
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun SplashScreen(
    archiveRepository: MarsArchiveRepository,
    onFinished: () -> Unit
) {
    var statusText by remember { mutableStateOf("CONNECTING TO NASA PUBLIC ARCHIVES...") }
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(450),
        label = "splash_alpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        val statuses = withTimeoutOrNull(1800L) {
            archiveRepository.checkSourcesAvailability()
        }
        val reachableCount = statuses?.count { it.isAvailable } ?: 0
        statusText = if (reachableCount > 0) {
            "$reachableCount / ${statuses?.size ?: 3} ARCHIVE FEEDS NOMINAL"
        } else {
            "OFFLINE ARCHIVE CACHE READY"
        }
        delay(350L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .testTag("splash_screen")
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_mars_horizon_banner),
            contentDescription = "Martian orbital horizon",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.62f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.78f),
                            ObsidianVoid.copy(alpha = 0.25f),
                            ObsidianVoid.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        // Minimal scientific reticle overlay
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.18f)
        ) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.42f
            val r = size.minDimension * 0.28f
            drawCircle(
                color = Color(0xFFE6EAF0),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            drawLine(
                color = Color(0xFFE6EAF0),
                start = Offset(cx - r - 24f, cy),
                end = Offset(cx + r + 24f, cy),
                strokeWidth = 0.75.dp.toPx()
            )
            drawLine(
                color = Color(0xFFE6EAF0),
                start = Offset(cx, cy - r - 24f),
                end = Offset(cx, cy + r + 24f),
                strokeWidth = 0.75.dp.toPx()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp)
                .alpha(alpha),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = NominalGreen,
                    modifier = Modifier.size(6.dp)
                ) {}
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "SOL TELEMETRY • PLANETARY ARCHIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A0B0)
                )
            }

            Column {
                Text(
                    text = "MARS RAW",
                    style = MaterialTheme.typography.displayLarge,
                    color = Color(0xFFF0F3F7)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Authentic Mars Rover Surface Photography",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFB4BDC9)
                )
                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color(0xFF1E252E)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.disclaimer_non_affiliation),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF5D6778)
                )
            }
        }
    }
}
