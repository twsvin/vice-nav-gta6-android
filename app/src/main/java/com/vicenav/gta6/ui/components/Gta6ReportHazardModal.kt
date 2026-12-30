package com.vicenav.gta6.ui.components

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vicenav.gta6.data.HazardType
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Google Maps / Waze Style GTA 6 Road Hazard Reporter Modal
 * Allows reporting Police, Traffic Jam, Roadworks, or Accident at current location
 * OR 250m ahead on the route (which also immediately triggers the proximity alert & red/blue side strobe!).
 */
@Composable
fun Gta6ReportHazardModal(
    hasActiveRoute: Boolean,
    onReport: (HazardType, Boolean) -> Unit,
    onClearAllUserHazards: () -> Unit,
    onDismiss: () -> Unit
) {
    var placeAhead by remember { mutableStateOf(hasActiveRoute) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x9905070B))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.3.dp, Gta6Colors.PursuitRed.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ROAD ALERT // 回報路面狀況",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.PursuitRed
                    )
                    Text(
                        text = "前面有塞車、警察或工程？",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Gta6Colors.TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Gta6Colors.HudBgElevated)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 13.dp)
                }
            }

            // Placement selector: Here vs 250m Ahead
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                PlacementChip(
                    label = "標記喺目前位置",
                    selected = !placeAhead,
                    onClick = { placeAhead = false },
                    modifier = Modifier.weight(1f)
                )
                PlacementChip(
                    label = "標記喺前方 220M（即觸發紅藍警示）",
                    selected = placeAhead,
                    onClick = { placeAhead = true },
                    modifier = Modifier.weight(1.35f)
                )
            }

            // 2x2 Big GTA 6 Hazard Buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HazardActionCard(
                    title = "警察 / 路障",
                    subtitle = "VCPD 警示",
                    badge = "P",
                    accent = Gta6Colors.PursuitBlue,
                    onClick = {
                        onReport(HazardType.POLICE, placeAhead)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                HazardActionCard(
                    title = "前面塞車",
                    subtitle = "嚴重擠塞",
                    badge = "!",
                    accent = Gta6Colors.PursuitRed,
                    onClick = {
                        onReport(HazardType.TRAFFIC_JAM, placeAhead)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                HazardActionCard(
                    title = "道路工程",
                    subtitle = "前方修路",
                    badge = "▲",
                    accent = Gta6Colors.DiscoveryOrange,
                    onClick = {
                        onReport(HazardType.ROADWORKS, placeAhead)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
                HazardActionCard(
                    title = "交通意外",
                    subtitle = "小心慢駛",
                    badge = "✕",
                    accent = Color(0xFFF43F5E),
                    onClick = {
                        onReport(HazardType.ACCIDENT, placeAhead)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = Gta6Colors.HudDivider)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Gta6Colors.HudBgElevated)
                    .clickable {
                        onClearAllUserHazards()
                        onDismiss()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "清除我回報過嘅路面警示",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun PlacementChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
            .border(1.dp, if (selected) Gta6Colors.VicePink else Gta6Colors.HudBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextSecondary,
            maxLines = 1
        )
    }
}

@Composable
private fun HazardActionCard(
    title: String,
    subtitle: String,
    badge: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = 0.16f))
            .border(1.2.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = badge,
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
        }
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Gta6Colors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Gta6Colors.TextSecondary
            )
        }
    }
}
