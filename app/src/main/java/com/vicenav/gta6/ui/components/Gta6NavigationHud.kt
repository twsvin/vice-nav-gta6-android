package com.vicenav.gta6.ui.components

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.vicenav.gta6.data.LaneSlot
import com.vicenav.gta6.data.NavigationRoute
import com.vicenav.gta6.data.RoadHazard
import com.vicenav.gta6.data.TrafficSpeedLevel
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6ManeuverIcon
import com.vicenav.gta6.ui.icons.Gta6TrafficLightGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Authentic GTA 6 Driving / Walking GPS Navigation HUD:
 * 1) Top Turn-by-Turn Maneuver Banner + GTA 6 Lane Guidance Bar + Real Ahead Traffic Light Distance Strip
 * 2) Bottom Wide Matte-Grey Rounded Telemetry Card + Quick Tunnel / CCTV / Compass / Voice / Settings controls
 */
@Composable
fun Gta6TurnBannerWithLanes(
    route: NavigationRoute,
    currentStepIndex: Int,
    distanceToNextTurnMeters: Int,
    nextTrafficLightDistanceMeters: Int?,
    remainingTrafficLightsCount: Int,
    activeProximityHazard: RoadHazard?,
    proximityHazardDistanceMeters: Int?,
    distanceUnit: DistanceUnit,
    pursuitFxEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val step = route.steps.getOrElse(currentStepIndex) { route.steps.last() }
    val nextStep = route.steps.getOrNull(currentStepIndex + 1)

    val isJamHazard = activeProximityHazard?.type == com.vicenav.gta6.data.HazardType.TRAFFIC_JAM
    val isPoliceOrEmergencyHazard = activeProximityHazard != null && !isJamHazard

    val borderColor = when {
        pursuitFxEnabled || isPoliceOrEmergencyHazard -> rememberPursuitBorderColor(
            enabled = true,
            normalColor = Gta6Colors.VicePink.copy(alpha = 0.85f)
        )
        isJamHazard -> Color(0xFFFFB800) // Steady warm amber/yellow for traffic jam!
        else -> Gta6Colors.VicePink.copy(alpha = 0.85f)
    }

    val hasJam = route.trafficSegments.any { it.level == TrafficSpeedLevel.TRAFFIC_JAM }
    val hasSlow = route.trafficSegments.any { it.level == TrafficSpeedLevel.SLOW }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.4.dp, borderColor, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Gta6Colors.VicePink.copy(alpha = 0.16f))
                        .border(1.dp, Gta6Colors.VicePink.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Gta6ManeuverIcon(
                        maneuver = step.maneuver,
                        tint = Gta6Colors.VicePinkBright,
                        size = 34.dp
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = GoogleMapsApiClient.formatDistanceGta6(distanceToNextTurnMeters, distanceUnit),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                            color = Gta6Colors.TextPrimary
                        )
                        Text(
                            text = "${route.travelMode.labelEn} · iFRUIT GPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }
                    Text(
                        text = step.roadName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Gta6Colors.VicePinkBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = step.instructionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Gta6Colors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (step.lanes.isNotEmpty()) {
                HorizontalDivider(color = Gta6Colors.HudDivider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0C0F15))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "LANES",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.TextMuted
                        )
                        step.lanes.forEach { lane ->
                            LaneIndicatorCell(lane)
                        }
                    }

                    if (nextStep != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "THEN ",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.TextMuted
                            )
                            Gta6ManeuverIcon(
                                maneuver = nextStep.maneuver,
                                tint = Gta6Colors.TextSecondary,
                                size = 15.dp
                            )
                        }
                    }
                }
            }
        }

        // High-Priority Proximity Hazard Alert Banner
        // Traffic Jam -> Steady Amber/Yellow; Police / Roadworks / Accident -> Red/Blue Flashing
        if (activeProximityHazard != null && proximityHazardDistanceMeters != null) {
            val bannerBg = if (isJamHazard) Color(0xEE1F1908) else Color(0xEE180D16)
            val subtitleText = if (isJamHazard) "TRAFFIC JAM // 前方擠塞 · 長亮黃燈警示" else "PROXIMITY ALERT // 請留意路面情況"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(bannerBg)
                    .border(1.6.dp, borderColor, RoundedCornerShape(11.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(borderColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "!",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = if (isJamHazard) Color(0xFF0A0C10) else Color.White
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column {
                        Text(
                            text = "前方 ${GoogleMapsApiClient.formatDistanceGta6(proximityHazardDistanceMeters, distanceUnit)} · ${activeProximityHazard.label}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = Color.White
                        )
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.labelSmall,
                            color = borderColor
                        )
                    }
                }
            }
        }

        // Live Real Traffic Light Distance & Congestion Alert Pills (Only shown when relevant!)
        if (nextTrafficLightDistanceMeters != null || hasJam || hasSlow) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (nextTrafficLightDistanceMeters != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(Gta6Colors.HudBgDeep)
                            .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Gta6TrafficLightGlyph(size = 15.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "前方 ${GoogleMapsApiClient.formatDistanceGta6(nextTrafficLightDistanceMeters, distanceUnit)} 交通燈",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Gta6Colors.TextPrimary
                        )
                        if (remainingTrafficLightsCount > 1) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "· 餘 $remainingTrafficLightsCount 個",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.TextSecondary
                            )
                        }
                    }
                }

                if (hasJam || hasSlow) {
                    val alertColor = if (hasJam) Gta6Colors.PursuitRed else Gta6Colors.DiscoveryOrange
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(alertColor.copy(alpha = 0.20f))
                            .border(1.dp, alertColor.copy(alpha = 0.85f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (hasJam) "● 前方塞車著燈" else "● 前方車多緩慢",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = alertColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LaneIndicatorCell(lane: LaneSlot) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                if (lane.isRecommended) Gta6Colors.VicePink.copy(alpha = 0.22f)
                else Color(0xFF151923)
            )
            .border(
                width = 1.dp,
                color = if (lane.isRecommended) Gta6Colors.VicePink else Gta6Colors.HudBorder.copy(alpha = 0.5f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 7.dp, vertical = 4.dp)
    ) {
        Gta6ManeuverIcon(
            maneuver = lane.arrow,
            tint = if (lane.isRecommended) Gta6Colors.VicePinkBright else Gta6Colors.TextMuted,
            size = 16.dp
        )
        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(14.dp)
                .height(2.dp)
                .background(if (lane.isRecommended) Gta6Colors.VicePink else Color.Transparent)
        )
    }
}

@Composable
fun Gta6BottomDriveHud(
    route: NavigationRoute,
    speedKmh: Int,
    distanceUnit: DistanceUnit,
    remainingDistanceMeters: Int,
    remainingDurationSeconds: Int,
    bearingDegrees: Float,
    headingUpEnabled: Boolean,
    voiceEnabled: Boolean,
    isFullRouteOverview: Boolean,
    selectedByCorridor: Map<TunnelCorridor, HkTunnelOption>,
    hasNearbyCctv: Boolean,
    isSimulating: Boolean,
    pursuitFxEnabled: Boolean,
    onToggleFullRouteOverview: () -> Unit,
    onOpenReportHazard: () -> Unit,
    onToggleHeadingUp: () -> Unit,
    onToggleVoice: () -> Unit,
    onOpenTunnelPicker: () -> Unit,
    onOpenCctv: () -> Unit,
    onToggleSimulate: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPauseMap: () -> Unit,
    onEndRoute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = rememberPursuitBorderColor(
        enabled = pursuitFxEnabled,
        normalColor = Gta6Colors.HudBorder
    )
    val progress = if (route.totalDistanceMeters > 0) {
        (1f - remainingDistanceMeters.toFloat() / route.totalDistanceMeters.toFloat()).coerceIn(0.05f, 1f)
    } else 1f

    val displaySpeed = GoogleMapsApiClient.convertSpeed(speedKmh, distanceUnit)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Scrollable Quick Tactical Controls (Overview, Report Hazard, Tunnel, CCTV, Compass, Voice, Sim, Settings, Map)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HudControlPill(
                label = if (isFullRouteOverview) "返回導航" else "全覽路線",
                active = isFullRouteOverview,
                activeColor = Gta6Colors.VicePinkBright,
                onClick = onToggleFullRouteOverview
            )
            HudControlPill(
                label = "回報路況",
                active = true,
                activeColor = Gta6Colors.PursuitRed,
                onClick = onOpenReportHazard
            )
            val pickedList = TunnelCorridor.values().mapNotNull { selectedByCorridor[it] }
            val tunnelLabel = when (pickedList.size) {
                0 -> "揀選隧道"
                1 -> "經:${pickedList[0].shortName}"
                2 -> "經:${pickedList[0].shortName}+${pickedList[1].shortName}"
                else -> "指定:${pickedList.size}段"
            }
            HudControlPill(
                label = tunnelLabel,
                active = pickedList.isNotEmpty(),
                activeColor = Gta6Colors.SpecialGold,
                onClick = onOpenTunnelPicker
            )
            HudControlPill(
                label = if (hasNearbyCctv) "前方 CCTV" else "路面 CCTV",
                active = hasNearbyCctv,
                activeColor = Gta6Colors.ArmorCyan,
                onClick = onOpenCctv
            )
            HudControlPill(
                label = if (headingUpEnabled) "指南針:跟隨" else "方向:正北",
                active = headingUpEnabled,
                activeColor = Gta6Colors.VicePinkBright,
                onClick = onToggleHeadingUp
            )
            HudControlPill(
                label = if (voiceEnabled) "人聲:開" else "人聲:靜音",
                active = voiceEnabled,
                activeColor = Gta6Colors.HealthGreen,
                onClick = onToggleVoice
            )
            HudControlPill(
                label = if (isSimulating) "STOP SIM" else "SIM 模擬",
                active = isSimulating,
                activeColor = Gta6Colors.VicePink,
                onClick = onToggleSimulate
            )
            HudControlPill(
                label = "設定",
                active = false,
                activeColor = Gta6Colors.TextPrimary,
                onClick = onOpenSettings
            )
            HudControlPill(
                label = "MAP",
                active = false,
                activeColor = Gta6Colors.TextPrimary,
                onClick = onOpenPauseMap
            )
        }

        // Wide Rounded-Rectangle GTA 6 Frosted Matte-Grey HUD Cluster
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.4.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = displaySpeed.toString().padStart(2, '0'),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = Gta6Colors.TextPrimary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = distanceUnit.speedUnit,
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = GoogleMapsApiClient.formatDurationGta6(remainingDurationSeconds),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Gta6Colors.HealthGreen
                    )
                    Text(
                        text = "${GoogleMapsApiClient.formatDistanceGta6(remainingDistanceMeters, distanceUnit)} · ${cardinalFromBearing(bearingDegrees)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.TextSecondary
                    )
                }

                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Gta6Colors.PursuitRed.copy(alpha = 0.22f))
                        .border(1.dp, Gta6Colors.PursuitRed.copy(alpha = 0.8f), RoundedCornerShape(9.dp))
                        .clickable { onEndRoute() }
                        .padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Gta6CloseGlyph(tint = Gta6Colors.PursuitRed, size = 12.dp)
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "EXIT",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.PursuitRed
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Text(
                text = buildString {
                    append("DEST // ${route.destinationName.uppercase()}")
                    if (route.viaTunnels.isNotEmpty()) {
                        append("  ·  經 ${route.viaTunnels.joinToString("→") { it.shortName }}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = Gta6Colors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(7.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Gta6TelemetryBar(
                    fillFraction = 1f,
                    color = Gta6Colors.HealthGreen,
                    modifier = Modifier.weight(1.2f)
                )
                Gta6TelemetryBar(
                    fillFraction = progress,
                    color = Gta6Colors.ArmorCyan,
                    modifier = Modifier.weight(1.4f)
                )
                Gta6TelemetryBar(
                    fillFraction = (speedKmh / 120f).coerceIn(0.12f, 1f),
                    color = Gta6Colors.VicePink,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}

@Composable
private fun Gta6TelemetryBar(
    fillFraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(5.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color(0xFF232936))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fillFraction.coerceIn(0f, 1f))
                .height(5.dp)
                .background(color)
        )
    }
}

@Composable
private fun HudControlPill(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) activeColor.copy(alpha = 0.24f) else Gta6Colors.HudBgGlass)
            .border(
                1.dp,
                if (active) activeColor else Gta6Colors.HudBorder,
                RoundedCornerShape(8.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (active) activeColor else Gta6Colors.TextPrimary
        )
    }
}

@Composable
fun rememberPursuitBorderColor(enabled: Boolean, normalColor: Color): Color {
    if (!enabled) return normalColor
    val transition = rememberInfiniteTransition(label = "gta6_pursuit")
    val color by transition.animateColor(
        initialValue = Gta6Colors.PursuitRed,
        targetValue = Gta6Colors.PursuitBlue,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pursuit_flash"
    )
    return color
}

fun cardinalFromBearing(bearing: Float): String {
    val dirs = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val idx = (((bearing % 360f + 360f) % 360f + 22.5f) / 45f).toInt() % 8
    return "${dirs[idx]} ${bearing.toInt()}°"
}
