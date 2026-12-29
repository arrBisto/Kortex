package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.KortexRoute
import com.example.core.KortexUiState
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassSolid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val HexagonClipShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = size.minDimension / 2f
    for (i in 0 until 6) {
        val angle = (PI / 3.0) * i - (PI / 2.0)
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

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
        ?: if (state.compileArtifact?.cacheHit == true) "INF" else "29.4"

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 104.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 26.dp),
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
            KortexHexCoreHero(
                isListening = state.voiceActive,
                onCoreClick = onOrbClick,
                onQuickVoiceCommand = onQuickVoiceCommand
            )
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
                    text = "KORTEX MODULES // 15",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Text(
                    text = state.compileArtifact?.let { "${it.arm64Words.size * 4}B .IRB" } ?: "READY",
                    style = MaterialTheme.typography.labelMedium,
                    color = KortexCyan
                )
            }
        }
        items(KortexRoute.entries) { route ->
            NeonFrostedTile(
                route = route,
                blurDisabled = state.telemetry.blurDisabled,
                onClick = { onTileClick(route) }
            )
        }
    }
}

@Composable
private fun KortexHexCoreHero(
    isListening: Boolean,
    onCoreClick: () -> Unit,
    onQuickVoiceCommand: (String) -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "hex_core")
    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = if (isListening) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            tween(if (isListening) 500 else 1900, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "hex_pulse"
    )
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing)),
        label = "hex_orbit"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(134.dp)
                .clickable(onClick = onCoreClick)
                .testTag("voice_orb_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outerR = size.minDimension * 0.44f * pulse

                // Soft cyan radial glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            (if (isListening) KortexEmerald else KortexCyan).copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = size.minDimension * 0.50f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = Offset(cx, cy)
                )

                // Outer rotating hex wireframe
                val outerPath = Path().apply {
                    for (i in 0 until 6) {
                        val a = (PI / 3.0) * i - (PI / 2.0)
                        val x = cx + (outerR * cos(a)).toFloat()
                        val y = cy + (outerR * sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                rotate(spin * 0.15f, pivot = Offset(cx, cy)) {
                    drawPath(
                        path = outerPath,
                        color = (if (isListening) KortexEmerald else KortexCyan).copy(alpha = 0.38f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Bold primary neon hexagon border
                val mainR = size.minDimension * 0.39f
                val mainPath = Path().apply {
                    for (i in 0 until 6) {
                        val a = (PI / 3.0) * i - (PI / 2.0)
                        val x = cx + (mainR * cos(a)).toFloat()
                        val y = cy + (mainR * sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(
                    path = mainPath,
                    brush = Brush.linearGradient(
                        colors = if (isListening) {
                            listOf(KortexEmerald, KortexCyan, KortexEmerald)
                        } else {
                            listOf(KortexCyan, Color(0xFF9D4EDD), KortexCyan)
                        }
                    ),
                    style = Stroke(width = 2.6.dp.toPx())
                )
            }

            Image(
                painter = painterResource(id = R.drawable.ic_kortex_logo),
                contentDescription = stringResource(id = R.string.logo_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(94.dp)
                    .clip(HexagonClipShape)
                    .border(
                        width = 1.5.dp,
                        color = if (isListening) KortexEmerald else KortexCyan,
                        shape = HexagonClipShape
                    )
            )
        }

        Text(
            text = "KORTEX",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 5.sp
            ),
            color = TextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = if (isListening) KortexEmerald.copy(alpha = 0.16f) else KortexCyanGlow,
            border = BorderStroke(
                1.2.dp,
                if (isListening) KortexEmerald else KortexCyanBorder
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onCoreClick)
                .testTag("whisper_kokoro_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = stringResource(id = R.string.voice_orb_desc),
                    tint = if (isListening) KortexEmerald else KortexCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isListening) "Listening • Whisper STT" else "Whisper <-> Kokoro",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
                    color = if (isListening) KortexEmerald else KortexCyan
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MiniActionChip("Compile") { onQuickVoiceCommand("compile iridium") }
            MiniActionChip("RAM") { onQuickVoiceCommand("check ram") }
            MiniActionChip("Snapshot") { onQuickVoiceCommand("save snapshot") }
        }
    }
}

@Composable
private fun MiniActionChip(label: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x14FFFFFF),
        border = BorderStroke(1.dp, Color(0x2800F0FF)),
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun NeonFrostedTile(
    route: KortexRoute,
    blurDisabled: Boolean,
    onClick: () -> Unit
) {
    val cardShape = RoundedCornerShape(16.dp)
    val borderBrush = Brush.linearGradient(
        colors = listOf(route.accentColor, route.secondaryAccent, route.accentColor.copy(alpha = 0.65f))
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.12f)
            .clip(cardShape)
            .border(1.5.dp, borderBrush, cardShape)
            .clickable(onClick = onClick)
            .testTag("tile_${route.name.lowercase()}"),
        color = if (blurDisabled) ObsidianGlassSolid else ObsidianGlass,
        shape = cardShape
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle neon center bloom
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(route.accentColor.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.46f),
                        radius = size.minDimension * 0.72f
                    ),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.5f, size.height * 0.46f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top-right [STATUS] pill badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(route.accentColor.copy(alpha = 0.18f))
                            .border(0.8.dp, route.accentColor.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "[${route.statusBadge}]",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 7.sp,
                                lineHeight = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.3.sp
                            ),
                            color = route.accentColor,
                            maxLines = 1
                        )
                    }
                }

                // Large bold centered colorful icon (48.dp)
                Icon(
                    imageVector = route.icon,
                    contentDescription = route.title,
                    tint = route.accentColor,
                    modifier = Modifier.size(48.dp)
                )

                // Clean uppercase title at the bottom
                Text(
                    text = route.title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
