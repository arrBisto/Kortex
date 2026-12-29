package com.example.ui.workspaces

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.KortexRoute
import com.example.core.SubHubTile
import com.example.core.subHubTilesFor
import com.example.ui.WorkspaceTopBar
import com.example.ui.theme.ObsidianGlass
import com.example.ui.theme.ObsidianGlassSolid
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ReLabHubScreen(
    blurDisabled: Boolean,
    onBack: () -> Unit,
    onSelect: (SubHubTile) -> Unit
) {
    BackHandler(onBack = onBack)
    val tiles = subHubTilesFor(KortexRoute.RE_LAB)
    val icons: List<ImageVector> = listOf(
        Icons.Outlined.Radar,
        Icons.Outlined.AutoFixHigh,
        Icons.Outlined.Memory,
        Icons.Outlined.CompareArrows
    )

    Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
            title = "RE LAB",
            badge = "REVERSE",
            onBack = onBack
        )
        Text(
            text = "Unpack apps, games, websites, and GGUF neural models into verified IRIDIUM kernels.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(tiles) { idx, tile ->
                val shape = RoundedCornerShape(18.dp)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(206.dp)
                        .clip(shape)
                        .border(
                            1.5.dp,
                            Brush.linearGradient(listOf(tile.accent, tile.accent.copy(alpha = 0.45f))),
                            shape
                        )
                        .clickable { onSelect(tile) }
                        .testTag("relab_tile_$idx"),
                    color = if (blurDisabled) ObsidianGlassSolid else ObsidianGlass,
                    shape = shape
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icons.getOrElse(idx) { Icons.Outlined.AutoFixHigh },
                                contentDescription = tile.label,
                                tint = tile.accent,
                                modifier = Modifier.size(38.dp)
                            )
                            Surface(
                                color = tile.accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, tile.accent.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "[${tile.badge}]",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                                    color = tile.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = tile.label,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = tile.detail,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp, lineHeight = 14.sp),
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
