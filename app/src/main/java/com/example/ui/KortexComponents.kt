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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Mic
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.DeviceTelemetry
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.KortexCyan
import com.example.ui.theme.KortexCyanBorder
import com.example.ui.theme.KortexCyanGlow
import com.example.ui.theme.KortexEmerald
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassSolid
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A0F1A), ObsidianVoid, Color(0xFF05070B))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 36.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(
                    color = Color(0x0900F0FF),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(
                    color = Color(0x0800F0FF),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f
                )
                y += step
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x2200F0FF), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.14f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.5f, size.height * 0.14f)
            )
        }
        content()
    }
}

@Composable
fun KortexTelemetryHeader(
    telemetry: DeviceTelemetry,
    tpsValue: String,
    simHashCount: Int,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "hdr_pulse").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.ic_kortex_logo),
                    contentDescription = stringResource(id = R.string.logo_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, KortexCyanBorder, RoundedCornerShape(10.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(KortexEmerald.copy(alpha = pulse))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.header_brand),
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${telemetry.abiName} • ${telemetry.cpuCores}c • ${if (telemetry.blurDisabled) "FAST OPAQUE" else "GLASS HUD"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
            Surface(
                color = KortexCyanGlow,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, KortexCyanBorder)
            ) {
                Text(
                    text = "$tpsValue t/s",
                    style = MaterialTheme.typography.labelMedium,
                    color = KortexCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MetricPill(
                label = "RAM",
                value = "${telemetry.usedRamMb / 1024f}".take(3) + "/${telemetry.totalRamMb / 1024}G",
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "TEMP",
                value = telemetry.socTempCelsius?.let { "${it.toInt()}°C" } ?: "NOM",
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "CACHE",
                value = "$simHashCount SH",
                modifier = Modifier.weight(1f)
            )
            MetricPill(
                label = "LLM",
                value = if (telemetry.llmActiveRamMb > 0) "${telemetry.llmActiveRamMb}M" else "IDLE",
                accent = if (telemetry.llmActiveRamMb > 0) KortexEmerald else KortexCyan,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = KortexCyan
) {
    Surface(
        modifier = modifier,
        color = ObsidianSurface.copy(alpha = 0.9f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun VoiceOrbHero(
    isListening: Boolean,
    statusLabel: String,
    transcript: String,
    onOrbClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "orb_anim")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(if (isListening) 2600 else 8000, easing = LinearEasing)),
        label = "orb_spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.9f,
        targetValue = if (isListening) 1.15f else 1.03f,
        animationSpec = infiniteRepeatable(tween(if (isListening) 450 else 1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb_pulse"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(116.dp)
                .clip(CircleShape)
                .clickable(onClick = onOrbClick)
                .testTag("voice_orb_button"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension * 0.36f * pulse
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            KortexCyan.copy(alpha = if (isListening) 0.55f else 0.28f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = size.minDimension * 0.5f
                    ),
                    radius = size.minDimension * 0.5f,
                    center = c
                )
                rotate(spin, pivot = c) {
                    drawCircle(
                        color = KortexCyan.copy(alpha = 0.55f),
                        radius = baseR + 10.dp.toPx(),
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    for (i in 0 until 12) {
                        val angle = Math.toRadians((i * 30).toDouble())
                        val r0 = baseR + 6.dp.toPx()
                        val r1 = baseR + if (i % 3 == 0) 15.dp.toPx() else 11.dp.toPx()
                        drawLine(
                            color = if (i % 3 == 0) KortexCyan else KortexCyan.copy(alpha = 0.4f),
                            start = Offset(c.x + (cos(angle) * r0).toFloat(), c.y + (sin(angle) * r0).toFloat()),
                            end = Offset(c.x + (cos(angle) * r1).toFloat(), c.y + (sin(angle) * r1).toFloat()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0E2B36), Color(0xFF070D17)),
                        center = c,
                        radius = baseR
                    ),
                    radius = baseR,
                    center = c
                )
                drawCircle(
                    color = if (isListening) KortexEmerald else KortexCyan,
                    radius = baseR,
                    center = c,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
            Icon(
                imageVector = Icons.Outlined.Mic,
                contentDescription = stringResource(id = R.string.voice_orb_desc),
                tint = if (isListening) KortexEmerald else KortexCyan,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (isListening) KortexEmerald else KortexCyan
        )
        Text(
            text = transcript,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    blurDisabled: Boolean = false,
    accentBorder: Color = HairlineBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = if (blurDisabled) ObsidianGlassSolid else ObsidianGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accentBorder)
    ) {
        content()
    }
}

@Composable
fun WorkspaceTopBar(
    title: String,
    badge: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("workspace_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(id = R.string.back_desc),
                tint = KortexCyan
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            color = KortexCyanGlow,
            shape = RoundedCornerShape(6.dp),
            border = BorderStroke(1.dp, KortexCyanBorder)
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelMedium,
                color = KortexCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(6.dp))
            trailing()
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}
