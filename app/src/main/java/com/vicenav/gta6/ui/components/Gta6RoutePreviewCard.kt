package com.vicenav.gta6.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vicenav.gta6.data.DistanceUnit
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.HkTunnelOption
import com.vicenav.gta6.data.NavigationRoute
import com.vicenav.gta6.data.TrafficSpeedLevel
import com.vicenav.gta6.data.TravelMode
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6PlayerChevronGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Full Route Overview / Preview Card shown before starting 3D turn-by-turn navigation.
 * Frames the entire neon-pink path (plus glowing traffic jams & traffic lights) on the map!
 */
@Composable
fun Gta6RoutePreviewCard(
    route: NavigationRoute,
    distanceUnit: DistanceUnit,
    selectedByCorridor: Map<TunnelCorridor, HkTunnelOption>,
    suggestedTunnels: List<HkTunnelOption>,
    trafficLightsCount: Int,
    onSelectTravelMode: (TravelMode) -> Unit,
    onSelectCorridorOption: (TunnelCorridor, HkTunnelOption?) -> Unit,
    onOpenTunnelPicker: () -> Unit,
    onStartNavigation: () -> Unit,
    onClosePreview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val jamCount = route.trafficSegments.count { it.level == TrafficSpeedLevel.TRAFFIC_JAM }
    val slowCount = route.trafficSegments.count { it.level == TrafficSpeedLevel.SLOW }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Gta6Colors.HudBgDeep)
            .border(1.3.dp, Gta6Colors.VicePink.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ROUTE OVERVIEW // 整條路線預覽",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.VicePinkBright
                )
                Text(
                    text = route.destinationName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Gta6Colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Gta6Colors.HudBgElevated)
                    .clickable { onClosePreview() },
                contentAlignment = Alignment.Center
            ) {
                Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 13.dp)
            }
        }

        // Big ETA + Distance + Road Summary + Congestion Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = GoogleMapsApiClient.formatDurationGta6(route.totalDurationSeconds),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 26.sp, fontWeight = FontWeight.Black),
                    color = Gta6Colors.HealthGreen
                )
                Text(
                    text = GoogleMapsApiClient.formatDistanceGta6(route.totalDistanceMeters, distanceUnit),
                    style = MaterialTheme.typography.titleMedium,
                    color = Gta6Colors.TextPrimary,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            val trafficLabel = when {
                jamCount > 0 -> "● $jamCount 段塞車著燈"
                slowCount > 0 -> "● $slowCount 段車多"
                else -> "● 沿途暢順"
            }
            val trafficColor = when {
                jamCount > 0 -> Gta6Colors.PursuitRed
                slowCount > 0 -> Gta6Colors.DiscoveryOrange
                else -> Gta6Colors.HealthGreen
            }
            Text(
                text = trafficLabel,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = trafficColor
            )
        }

        Text(
            text = buildString {
                append("經 ${route.summaryRoad}")
                if (trafficLightsCount > 0) append("  ·  沿途 $trafficLightsCount 個交通燈")
            },
            style = MaterialTheme.typography.bodySmall,
            color = Gta6Colors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Travel mode switcher
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            TravelMode.values().forEach { mode ->
                val active = route.travelMode == mode
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                        .border(1.dp, if (active) Gta6Colors.VicePink else Gta6Colors.HudBorder, RoundedCornerShape(8.dp))
                        .clickable { onSelectTravelMode(mode) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.labelZh,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (active) Gta6Colors.VicePinkBright else Gta6Colors.TextSecondary
                    )
                }
            }
        }

        // Multi-Corridor Grouped Quick Tunnel Selector when driving / riding
        val activeCorridors = TunnelCorridor.values().filter { corridor ->
            suggestedTunnels.any { it.corridor == corridor } || selectedByCorridor.containsKey(corridor)
        }
        if (route.travelMode != TravelMode.WALK && (activeCorridors.isNotEmpty() || selectedByCorridor.isNotEmpty())) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                activeCorridors.forEach { corridor ->
                    val options = HkTunnelOption.values().filter { it.corridor == corridor }
                    val curChoice = selectedByCorridor[corridor]
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            Text(
                                text = "${corridor.shortLabelZh}:",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = Gta6Colors.SpecialGold,
                                modifier = Modifier.padding(end = 2.dp)
                            )
                        }
                        item {
                            val isAuto = curChoice == null
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isAuto) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
                                    .border(1.dp, if (isAuto) Gta6Colors.VicePink else Gta6Colors.HudBorder, RoundedCornerShape(8.dp))
                                    .clickable { onSelectCorridorOption(corridor, null) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = "自動",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isAuto) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                                )
                            }
                        }
                        items(options, key = { it.name }) { opt ->
                            val isSel = curChoice == opt
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
                                    .border(
                                        1.dp,
                                        if (isSel) Gta6Colors.VicePink else Gta6Colors.SpecialGold.copy(alpha = 0.55f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onSelectCorridorOption(corridor, opt) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = opt.shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSel) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                                )
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Gta6Colors.HudBgElevated)
                        .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(8.dp))
                        .clickable { onOpenTunnelPicker() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "全部 5 組隧道 / 替代路設定...",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.TextSecondary
                    )
                }
            }
        }

        // Start 3D GPS Navigation CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Gta6Colors.VicePink)
                .clickable { onStartNavigation() },
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Gta6PlayerChevronGlyph(tint = Color(0xFF0A0C10), size = 15.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "開始 3D 實時導航",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF0A0C10)
                )
            }
        }
    }
}
