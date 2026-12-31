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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.MapDayNightMode
import com.vicenav.gta6.data.MapVisualStyle
import com.vicenav.gta6.data.UserSettings
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Quick Floating GTA 6 Map Layers Switcher
 * Lets the user instantly toggle Live Traffic, Path Congestion Glow, Traffic Lights,
 * HK Real-Time CCTV, 3D Buildings, Venue POIs, and Map Base Styles right on the map!
 */
@Composable
fun Gta6LayersPanel(
    settings: UserSettings,
    onUpdateSettings: (UserSettings) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x8805070B))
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
                .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MAP LAYERS // 圖層開關",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright
                    )
                    Text(
                        text = "底圖與路況圖層控制",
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

            // Day / Night / Auto Map Mode Selector (persisted, instant switch without resetting camera or route!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "地圖模式（日間 / 夜間）",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = Gta6Colors.TextPrimary
                    )
                    Text(
                        text = when (settings.mapDayNightMode) {
                            MapDayNightMode.AUTO -> if (Gta6Colors.isLightMode) "跟隨系統：目前日間" else "跟隨系統：目前夜間"
                            MapDayNightMode.DAY -> "鎖定日間淺色"
                            MapDayNightMode.NIGHT -> "鎖定夜間深色"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MapDayNightMode.values().forEach { mode ->
                        val selected = settings.mapDayNightMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                                .border(
                                    1.dp,
                                    if (selected) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { onUpdateSettings(settings.copy(mapDayNightMode = mode)) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.labelZh,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                            )
                        }
                    }
                }
            }

            // Base Map Style Selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MapVisualStyle.values().forEach { style ->
                    val selected = settings.mapStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                            .border(
                                1.dp,
                                if (selected) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { onUpdateSettings(settings.copy(mapStyle = style)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                        )
                    }
                }
            }

            HorizontalDivider(color = Gta6Colors.HudDivider)

            LayerSwitchRow(
                title = "路徑塞車著燈提示",
                subtitle = "暢順維持粉紅，只喺塞車路段亮起閃燈警告",
                checked = settings.showCongestionGlow,
                onCheckedChange = { onUpdateSettings(settings.copy(showCongestionGlow = it)) }
            )
            LayerSwitchRow(
                title = "全圖即時交通線 (Google Traffic)",
                subtitle = "顯示全港所有道路實時車流色線（關閉較清爽）",
                checked = settings.showTrafficLayer,
                onCheckedChange = { onUpdateSettings(settings.copy(showTrafficLayer = it)) }
            )
            LayerSwitchRow(
                title = "沿途真實交通燈位置",
                subtitle = "導航時標記前方燈位及顯示距離提示",
                checked = settings.showTrafficLights,
                onCheckedChange = { onUpdateSettings(settings.copy(showTrafficLights = it)) }
            )
            LayerSwitchRow(
                title = "香港實時交通 CCTV 鏡頭",
                subtitle = "顯示運輸署路面鏡頭並可隨時睇即時畫面",
                checked = settings.showCctvCameras,
                onCheckedChange = { onUpdateSettings(settings.copy(showCctvCameras = it)) }
            )
            LayerSwitchRow(
                title = "3D 立體建築物",
                subtitle = "3D 導航時顯示建築立體輪廓",
                checked = settings.show3dBuildings,
                onCheckedChange = { onUpdateSettings(settings.copy(show3dBuildings = it)) }
            )
            LayerSwitchRow(
                title = "GTA 6 地點標記 (POIs)",
                subtitle = "關閉可專心睇路線同路況，畫面最乾淨",
                checked = settings.showPoiBlips,
                onCheckedChange = { onUpdateSettings(settings.copy(showPoiBlips = it)) }
            )
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun LayerSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Gta6Colors.HudBgElevated.copy(alpha = 0.65f))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = Gta6Colors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Gta6Colors.TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = if (Gta6Colors.isLightMode) Color.White else Color(0xFF0A0C10),
                checkedTrackColor = Gta6Colors.VicePink,
                uncheckedThumbColor = Gta6Colors.TextSecondary,
                uncheckedTrackColor = Gta6Colors.SwitchUncheckedTrack
            )
        )
    }
}
