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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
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
import com.vicenav.gta6.BuildConfig
import com.vicenav.gta6.data.AppUpdateInfo
import com.vicenav.gta6.data.DistanceUnit
import com.vicenav.gta6.data.HudMode
import com.vicenav.gta6.data.MapVisualStyle
import com.vicenav.gta6.data.TravelMode
import com.vicenav.gta6.data.UserSettings
import com.vicenav.gta6.data.VoiceLanguage
import com.vicenav.gta6.data.VoiceSpeed
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Full-Featured GTA 6 Tactical Settings Screen
 * All preferences persist automatically via SharedPreferences.
 */
@Composable
fun Gta6SettingsModal(
    settings: UserSettings,
    hudMode: HudMode,
    apiKeyConfigured: Boolean,
    availableUpdate: AppUpdateInfo?,
    isCheckingUpdate: Boolean,
    updateDownloadProgress: Int?,
    updateStatusText: String?,
    onCheckForUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onSelectHudMode: (HudMode) -> Unit,
    onTestVoice: () -> Unit,
    onRefreshNearby: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA05070B))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .heightIn(max = 680.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
        ) {
            // Sticky Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "VICE NAV VI // v${BuildConfig.VERSION_NAME} SETTINGS",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright
                    )
                    Text(
                        text = "導航、語音與地圖設定",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Gta6Colors.TextPrimary
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Gta6Colors.HudBgElevated)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 14.dp)
                }
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = Gta6Colors.HudDivider)

            // Scrollable Settings Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 0. In-App GitHub OTA Software Update Section
                SettingSectionTitle("00 // 軟件更新 (IN-APP UPDATE)")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Gta6Colors.HudBgElevated.copy(alpha = 0.80f))
                        .border(
                            1.dp,
                            if (availableUpdate != null) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (availableUpdate != null) {
                                    "有新版本 v${availableUpdate.latestVersion} 可供安裝！"
                                } else {
                                    "目前版本：v${BuildConfig.VERSION_NAME}"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = if (availableUpdate != null) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                            )
                            Text(
                                text = updateStatusText ?: "來源：GitHub (twsvin/vice-nav-gta6-android)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Gta6Colors.TextSecondary
                            )
                        }
                    }

                    if (!availableUpdate?.releaseNotes.isNullOrBlank()) {
                        Text(
                            text = availableUpdate!!.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextPrimary
                        )
                    }

                    if (updateDownloadProgress != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF1A202C))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((updateDownloadProgress / 100f).coerceIn(0.03f, 1f))
                                    .height(7.dp)
                                    .background(Gta6Colors.VicePink)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(if (availableUpdate != null) 0.85f else 1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF141822))
                                .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(10.dp))
                                .clickable(enabled = !isCheckingUpdate && updateDownloadProgress == null) {
                                    onCheckForUpdate()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isCheckingUpdate) "檢查中..." else "檢查更新",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Gta6Colors.TextPrimary
                            )
                        }

                        if (availableUpdate != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1.35f)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Gta6Colors.VicePink)
                                    .clickable(enabled = updateDownloadProgress == null) {
                                        onInstallUpdate()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (updateDownloadProgress != null) {
                                        "下載中 $updateDownloadProgress%"
                                    } else {
                                        "立即更新 v${availableUpdate.latestVersion}"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF0A0C10)
                                )
                            }
                        }
                    }
                }

                // 1. Voice Guidance Section
                SettingSectionTitle("01 // 語音導航 (VOICE GUIDANCE)")
                SettingToggleRow(
                    title = "開啟人聲語音提示",
                    subtitle = if (settings.voiceEnabled) "導航轉彎會自動人聲播報" else "已靜音（唔會出聲）",
                    checked = settings.voiceEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(voiceEnabled = it)) }
                )

                if (settings.voiceEnabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(VoiceLanguage.CANTONESE, VoiceLanguage.ENGLISH).forEach { lang ->
                            OptionChip(
                                label = lang.label,
                                selected = settings.voiceLanguage == lang,
                                onClick = { onUpdateSettings(settings.copy(voiceLanguage = lang)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OptionChip(
                            label = "試聽人聲",
                            selected = false,
                            activeColor = Gta6Colors.ArmorCyan,
                            onClick = onTestVoice,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        VoiceSpeed.values().forEach { spd ->
                            OptionChip(
                                label = spd.label,
                                selected = settings.voiceSpeed == spd,
                                onClick = { onUpdateSettings(settings.copy(voiceSpeed = spd)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                HorizontalDivider(color = Gta6Colors.HudDivider)

                // 2. GPS Navigation & Compass Section
                SettingSectionTitle("02 // 導航模式與路線偏好 (GPS & ROUTES)")
                SettingToggleRow(
                    title = "導航跟隨指南針方向 (Heading-Up)",
                    subtitle = "開啟後地圖會實時跟隨手機指南針／行駛方向旋轉",
                    checked = settings.headingUpNavigation,
                    onCheckedChange = { onUpdateSettings(settings.copy(headingUpNavigation = it)) }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TravelMode.values().forEach { mode ->
                        OptionChip(
                            label = "${mode.labelZh} (${mode.labelEn})",
                            selected = settings.travelMode == mode,
                            onClick = { onUpdateSettings(settings.copy(travelMode = mode)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                SettingToggleRow(
                    title = "避開收費路 / 隧道",
                    subtitle = "Routes API 優先揀免費道路",
                    checked = settings.avoidTolls,
                    onCheckedChange = { onUpdateSettings(settings.copy(avoidTolls = it)) }
                )
                SettingToggleRow(
                    title = "避開高速公路",
                    subtitle = "優先行普通幹道",
                    checked = settings.avoidHighways,
                    onCheckedChange = { onUpdateSettings(settings.copy(avoidHighways = it)) }
                )
                SettingToggleRow(
                    title = "避開渡輪",
                    subtitle = "唔經跨海渡輪路線",
                    checked = settings.avoidFerries,
                    onCheckedChange = { onUpdateSettings(settings.copy(avoidFerries = it)) }
                )

                HorizontalDivider(color = Gta6Colors.HudDivider)

                // 3. Map Style & Layers Section
                SettingSectionTitle("03 // 地圖風格與圖層 (MAP & HUD)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    MapVisualStyle.values().forEach { style ->
                        OptionChip(
                            label = style.label,
                            selected = settings.mapStyle == style,
                            onClick = { onUpdateSettings(settings.copy(mapStyle = style)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OptionChip(
                        label = "PAUSE MAP",
                        selected = hudMode == HudMode.PAUSE_MAP,
                        onClick = { onSelectHudMode(HudMode.PAUSE_MAP) },
                        modifier = Modifier.weight(1f)
                    )
                    OptionChip(
                        label = "3D DRIVE",
                        selected = hudMode == HudMode.DRIVE_HUD,
                        onClick = { onSelectHudMode(HudMode.DRIVE_HUD) },
                        modifier = Modifier.weight(1f)
                    )
                    OptionChip(
                        label = "ON FOOT",
                        selected = hudMode == HudMode.ON_FOOT_MINIMAL,
                        onClick = { onSelectHudMode(HudMode.ON_FOOT_MINIMAL) },
                        modifier = Modifier.weight(1f)
                    )
                }

                SettingToggleRow(
                    title = "路徑塞車著燈提示",
                    subtitle = "暢順維持粉紅，只喺塞車路段亮起閃燈警告",
                    checked = settings.showCongestionGlow,
                    onCheckedChange = { onUpdateSettings(settings.copy(showCongestionGlow = it)) }
                )
                SettingToggleRow(
                    title = "全圖即時交通路況線",
                    subtitle = "Google Maps 實時全圖車流色線（預設關閉保持清爽）",
                    checked = settings.showTrafficLayer,
                    onCheckedChange = { onUpdateSettings(settings.copy(showTrafficLayer = it)) }
                )
                SettingToggleRow(
                    title = "沿途真實交通燈標記與距離",
                    subtitle = "導航時顯示前方真實交通燈距離提示",
                    checked = settings.showTrafficLights,
                    onCheckedChange = { onUpdateSettings(settings.copy(showTrafficLights = it)) }
                )
                SettingToggleRow(
                    title = "香港實時交通 CCTV 鏡頭",
                    subtitle = "顯示運輸署鏡頭並可隨時查看即時路面快拍",
                    checked = settings.showCctvCameras,
                    onCheckedChange = { onUpdateSettings(settings.copy(showCctvCameras = it)) }
                )
                SettingToggleRow(
                    title = "GTA 6 地點標記 (POIs)",
                    subtitle = "關閉可專心睇路線與路況",
                    checked = settings.showPoiBlips,
                    onCheckedChange = { onUpdateSettings(settings.copy(showPoiBlips = it)) }
                )
                SettingToggleRow(
                    title = "顯示 3D 立體建築物",
                    subtitle = "3D 導航時更有 Vice City 空間感",
                    checked = settings.show3dBuildings,
                    onCheckedChange = { onUpdateSettings(settings.copy(show3dBuildings = it)) }
                )
                SettingToggleRow(
                    title = "拉遠自動縮成 Micro-Blips",
                    subtitle = "GTA 6 防雜亂設計，拉遠地圖縮小次要標記",
                    checked = settings.microBlipsEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(microBlipsEnabled = it)) }
                )
                SettingToggleRow(
                    title = "導航時保持螢幕長亮",
                    subtitle = "防止行車或步行導航期間自動鎖屏",
                    checked = settings.keepScreenOn,
                    onCheckedChange = { onUpdateSettings(settings.copy(keepScreenOn = it)) }
                )
                SettingToggleRow(
                    title = "Pursuit 紅藍警燈特效",
                    subtitle = "GTA 6 追逐模式邊框閃燈視覺效果",
                    checked = settings.pursuitFxEnabled,
                    onCheckedChange = { onUpdateSettings(settings.copy(pursuitFxEnabled = it)) }
                )

                HorizontalDivider(color = Gta6Colors.HudDivider)

                // 4. Units & Nearby Scan Radius
                SettingSectionTitle("04 // 單位與附近掃描半徑")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    DistanceUnit.values().forEach { unit ->
                        OptionChip(
                            label = unit.label,
                            selected = settings.distanceUnit == unit,
                            onClick = { onUpdateSettings(settings.copy(distanceUnit = unit)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(800 to "800M", 1800 to "1.8KM", 3500 to "3.5KM").forEach { (rad, lbl) ->
                        OptionChip(
                            label = "掃描 $lbl",
                            selected = settings.nearbyRadiusMeters == rad,
                            onClick = { onUpdateSettings(settings.copy(nearbyRadiusMeters = rad)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gta6Colors.VicePink.copy(alpha = 0.22f))
                        .border(1.dp, Gta6Colors.VicePink, RoundedCornerShape(10.dp))
                        .clickable {
                            onRefreshNearby()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "立即重新掃描附近 Google Places 地點",
                        style = MaterialTheme.typography.labelLarge,
                        color = Gta6Colors.VicePinkBright
                    )
                }

                // API Status Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF0C1017))
                        .border(
                            1.dp,
                            if (apiKeyConfigured) Gta6Colors.HealthGreen.copy(alpha = 0.5f)
                            else Gta6Colors.DiscoveryOrange.copy(alpha = 0.8f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp)
                ) {
                    Text(
                        text = if (apiKeyConfigured) "GOOGLE MAPS PLATFORM // API KEY ACTIVE"
                        else "GOOGLE MAPS API KEY 未設定",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (apiKeyConfigured) Gta6Colors.HealthGreen else Gta6Colors.DiscoveryOrange
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = "已連接 Places API (New) v1、Routes API v2、Maps SDK for Android（含 360° Street View）及 Geocoding API。",
                        style = MaterialTheme.typography.bodySmall,
                        color = Gta6Colors.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
        color = Gta6Colors.VicePinkBright
    )
}

@Composable
private fun SettingToggleRow(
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
            .padding(horizontal = 12.dp, vertical = 8.dp),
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

@Composable
private fun OptionChip(
    label: String,
    selected: Boolean,
    activeColor: Color = Gta6Colors.VicePink,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) activeColor.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
            .border(
                1.dp,
                if (selected) activeColor else Gta6Colors.HudBorder,
                RoundedCornerShape(9.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = if (selected) activeColor else Gta6Colors.TextPrimary,
            maxLines = 1
        )
    }
}
