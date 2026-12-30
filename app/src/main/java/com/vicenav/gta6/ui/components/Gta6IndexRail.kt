package com.vicenav.gta6.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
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
import com.google.android.gms.maps.model.LatLng
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.Gta6IndexTab
import com.vicenav.gta6.ui.icons.Gta6BlipGlyphIcon
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6HourglassIcon
import com.vicenav.gta6.ui.icons.Gta6OrangeDiamond
import com.vicenav.gta6.ui.icons.Gta6TabIcon
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Authentic GTA 6 Pause Map Left Slide-Out 9-Tab Index Rail
 */
@Composable
fun Gta6IndexRail(
    visible: Boolean,
    selectedTab: Gta6IndexTab?,
    blips: List<Gta6Blip>,
    userLocation: LatLng,
    onSelectTab: (Gta6IndexTab?) -> Unit,
    onSelectBlip: (Gta6Blip) -> Unit,
    onRenameSavedBlip: (Gta6Blip) -> Unit,
    onRemoveSavedBlip: (Gta6Blip) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it }),
        modifier = modifier
    ) {
        val filteredBlips = (if (selectedTab == null) {
            blips
        } else {
            blips.filter { it.tab == selectedTab }
        }).sortedByDescending { if (it.id.startsWith("saved_")) 1 else 0 }

        Row(
            modifier = Modifier
                .width(316.dp)
                .fillMaxHeight()
                .padding(top = 86.dp, bottom = 20.dp, start = 10.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(14.dp))
        ) {
            // Left Vertical 9-Tab Icon Column
            Column(
                modifier = Modifier
                    .width(54.dp)
                    .fillMaxHeight()
                    .background(Color(0xFF0C0F14))
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // "ALL" tab button
                val allActive = selectedTab == null
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (allActive) Gta6Colors.VicePink else Color.Transparent)
                        .clickable { onSelectTab(null) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "ALL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = if (allActive) Color(0xFF0A0C10) else Gta6Colors.TextSecondary
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                    color = Gta6Colors.HudDivider
                )

                LazyColumn(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(Gta6IndexTab.values().toList()) { tab ->
                        val isActive = selectedTab == tab
                        val hasNew = blips.any { it.tab == tab && it.isNew }
                        val count = blips.count { it.tab == tab }

                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (isActive) Gta6Colors.VicePink.copy(alpha = 0.22f)
                                    else Color.Transparent
                                )
                                .border(
                                    width = if (isActive) 1.2.dp else 0.dp,
                                    color = if (isActive) Gta6Colors.VicePink else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { onSelectTab(tab) },
                            contentAlignment = Alignment.Center
                        ) {
                            Gta6TabIcon(
                                tab = tab,
                                tint = when {
                                    isActive -> Gta6Colors.VicePinkBright
                                    count > 0 -> Gta6Colors.TextPrimary
                                    else -> Gta6Colors.TextMuted
                                },
                                size = 28.dp
                            )
                            if (hasNew) {
                                Gta6OrangeDiamond(
                                    size = 7.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Right Category Header + Blip List
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedTab == null) "MAP INDEX // 10 TABS"
                            else "${selectedTab.code} // ${selectedTab.titleEn}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                        Text(
                            text = selectedTab?.titleZh ?: "全部地點標記 (${filteredBlips.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = Gta6Colors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Gta6Colors.HudBgElevated)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6CloseGlyph(tint = Gta6Colors.TextSecondary, size = 13.dp)
                    }
                }

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = Gta6Colors.HudDivider)
                Spacer(Modifier.height(8.dp))

                if (filteredBlips.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "此分類暫時未有標記\n可長按地圖設立粉紅 Waypoint",
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(filteredBlips, key = { it.id }) { blip ->
                            val distMeters = GoogleMapsApiClient.distanceMeters(userLocation, blip.position).toInt()
                            val canUnsave = blip.id.startsWith("saved_") || blip.id == "starter_safehouse"
                            IndexBlipRow(
                                blip = blip,
                                distanceText = GoogleMapsApiClient.formatDistanceGta6(distMeters),
                                showUnsaveButton = canUnsave,
                                onRename = { onRenameSavedBlip(blip) },
                                onUnsave = { onRemoveSavedBlip(blip) },
                                onClick = { onSelectBlip(blip) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexBlipRow(
    blip: Gta6Blip,
    distanceText: String,
    showUnsaveButton: Boolean = false,
    onRename: () -> Unit = {},
    onUnsave: () -> Unit = {},
    onClick: () -> Unit
) {
    val accent = when (blip.type) {
        Gta6BlipType.MAIN_STORY, Gta6BlipType.OPTIONAL_STORY, Gta6BlipType.CUSTOM_WAYPOINT -> Gta6Colors.VicePink
        Gta6BlipType.SIDE_ERRAND, Gta6BlipType.NIGHTLIFE_CLUB -> Gta6Colors.VicePurple
        Gta6BlipType.SAFEHOUSE -> Gta6Colors.SafeGreen
        Gta6BlipType.POLICE_VCPD -> Gta6Colors.PursuitBlue
        Gta6BlipType.HOSPITAL -> Gta6Colors.PursuitRed
        Gta6BlipType.SINOPEC_STATION, Gta6BlipType.GAS_STATION -> Color.White
        else -> Gta6Colors.TextPrimary
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Gta6Colors.HudBgElevated.copy(alpha = 0.72f))
            .border(0.8.dp, Gta6Colors.HudBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Gta6BlipGlyphIcon(type = blip.type, tint = accent, size = 32.dp)

        Spacer(Modifier.width(9.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = blip.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = Gta6Colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (blip.isNew) {
                    Spacer(Modifier.width(5.dp))
                    Gta6OrangeDiamond(size = 7.dp)
                }
                if (blip.isTimeSensitive) {
                    Spacer(Modifier.width(4.dp))
                    Gta6HourglassIcon(size = 12.dp)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = blip.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Gta6Colors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = distanceText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.VicePinkBright
                )
            }
        }

        if (showUnsaveButton) {
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Gta6Colors.SpecialGold.copy(alpha = 0.16f))
                    .border(0.8.dp, Gta6Colors.SpecialGold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .clickable { onRename() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✎",
                    fontSize = 12.sp,
                    color = Gta6Colors.SpecialGold
                )
            }
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Gta6Colors.PursuitRed.copy(alpha = 0.18f))
                    .border(0.8.dp, Gta6Colors.PursuitRed.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .clickable { onUnsave() },
                contentAlignment = Alignment.Center
            ) {
                Gta6CloseGlyph(tint = Gta6Colors.PursuitRed, size = 11.dp)
            }
        }
    }
}
