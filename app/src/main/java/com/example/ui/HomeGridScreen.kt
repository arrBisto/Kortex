package com.example.ui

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KortexRoute
import com.example.core.KortexUiState
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassSolid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun HomeGridScreen(
    state: KortexUiState,
    onTileClick: (KortexRoute) -> Unit,
    onOrbClick: () -> Unit,
    onQuickVoiceCommand: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeModel = state.models.firstOrNull { it.loaded }
    val tpsDisplay = activeModel?.let { "%.1f".format(it.tpsEstimate) }
        ?: if (state.compileArtifact?.cacheHit == true) "INF" else "4.2x"

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            KortexTelemetryHeader(
                telemetry = state.telemetry,
                tpsValue = tpsDisplay,
                simHashCount = state.simHashEntries
            )
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                VoiceOrbHero(
                    isListening = state.voiceActive,
                    statusLabel = state.voiceStatusLabel,
                    transcript = state.voiceTranscript,
                    onOrbClick = onOrbClick
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    QuickVoiceChip("Compile", "chip_voice_compile") { onQuickVoiceCommand("compile iridium") }
                    QuickVoiceChip("RAM", "chip_voice_ram") { onQuickVoiceCommand("check ram") }
                    QuickVoiceChip("Snapshot", "chip_voice_snap") { onQuickVoiceCommand("save snapshot") }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WORKSPACES // 15 MODULES",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Text(
                    text = state.compileArtifact?.let { "${it.arm64Words.size * 4}B .irb" } ?: "READY",
                    style = MaterialTheme.typography.labelMedium,
                    color = KortexCyan
                )
            }
        }
        items(KortexRoute.entries) { route ->
            HomeModuleTile(
                route = route,
                blurDisabled = state.telemetry.blurDisabled,
                onClick = { onTileClick(route) }
            )
        }
    }
}

@Composable
private fun QuickVoiceChip(
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = KortexCyanGlow,
        border = BorderStroke(1.dp, KortexCyanBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = KortexCyan,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun HomeModuleTile(
    route: KortexRoute,
    blurDisabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("tile_${route.name.lowercase()}"),
        color = if (blurDisabled) ObsidianGlassSolid else ObsidianGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (route.hasSubHub) KortexCyanBorder else HairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KortexCyanGlow),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = route.icon,
                        contentDescription = route.title,
                        tint = KortexCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = route.badge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = KortexCyan
                )
            }
            Column {
                Text(
                    text = route.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.5.sp),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = route.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
