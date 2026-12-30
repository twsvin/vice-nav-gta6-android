package com.vicenav.gta6.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.vicenav.gta6.data.DistanceUnit
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.HkTrafficCamera
import com.vicenav.gta6.ui.icons.Gta6CctvGlyph
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * GTA 6 Tactical Live Hong Kong Transport Dept CCTV Viewer
 * Streams real-time official DATA.GOV.HK road snapshots for cameras ahead along your route!
 */
@Composable
fun Gta6CctvOverlay(
    cameras: List<HkTrafficCamera>,
    selectedCamera: HkTrafficCamera?,
    userLocation: LatLng,
    distanceUnit: DistanceUnit,
    loadSnapshot: suspend (HkTrafficCamera) -> Bitmap?,
    onSelectCamera: (HkTrafficCamera) -> Unit,
    onDismiss: () -> Unit
) {
    val active = selectedCamera ?: cameras.firstOrNull()
    var refreshTick by remember { mutableIntStateOf(0) }
    var snapshotBitmap by remember(active?.key) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(active?.key, refreshTick) { mutableStateOf(true) }

    LaunchedEffect(active?.key, refreshTick) {
        if (active != null) {
            isLoading = true
            snapshotBitmap = loadSnapshot(active)
            isLoading = false
        } else {
            isLoading = false
        }
    }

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
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.3.dp, Gta6Colors.ArmorCyan.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Gta6Colors.ArmorCyan.copy(alpha = 0.18f))
                            .border(1.dp, Gta6Colors.ArmorCyan, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6CctvGlyph(tint = Gta6Colors.ArmorCyan, size = 18.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Gta6Colors.PursuitRed)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "HK TD LIVE CCTV // ${active?.key ?: "NO FEED"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.ArmorCyan
                            )
                        }
                        Text(
                            text = active?.description ?: "附近暫無運輸署路面鏡頭",
                            style = MaterialTheme.typography.titleMedium,
                            color = Gta6Colors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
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

            // Live Snapshot Feed Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0A0D14))
                    .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = snapshotBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = active?.description ?: "Live Traffic CCTV",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (!isLoading) {
                    Text(
                        text = if (active == null) "附近 4.5KM 未搵到運輸署 CCTV 鏡頭"
                        else "暫時無法載入鏡頭 ${active.key} 影像，請按更新重試",
                        style = MaterialTheme.typography.bodySmall,
                        color = Gta6Colors.TextSecondary
                    )
                }

                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(28.dp),
                        color = Gta6Colors.ArmorCyan,
                        strokeWidth = 2.6.dp
                    )
                }

                if (active != null) {
                    val dist = GoogleMapsApiClient.distanceMeters(userLocation, active.position).toInt()
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xCC0A0D14))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${active.region} · 距離 ${GoogleMapsApiClient.formatDistanceGta6(dist, distanceUnit)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Gta6Colors.ArmorCyan)
                            .clickable { refreshTick++ }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "即時更新",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Color(0xFF0A0C10)
                        )
                    }
                }
            }

            // Nearest Cameras Switcher Strip
            if (cameras.size > 1) {
                Text(
                    text = "沿途 / 附近鏡頭 (${cameras.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(cameras, key = { it.key }) { cam ->
                        val isSel = cam.key == active?.key
                        val dist = GoogleMapsApiClient.distanceMeters(userLocation, cam.position).toInt()
                        Column(
                            modifier = Modifier
                                .width(140.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel) Gta6Colors.ArmorCyan.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                                .border(
                                    1.dp,
                                    if (isSel) Gta6Colors.ArmorCyan else Gta6Colors.HudBorder,
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable { onSelectCamera(cam) }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "${cam.key} · ${GoogleMapsApiClient.formatDistanceGta6(dist, distanceUnit)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSel) Gta6Colors.ArmorCyan else Gta6Colors.VicePinkBright,
                                maxLines = 1
                            )
                            Text(
                                text = cam.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Gta6Colors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
