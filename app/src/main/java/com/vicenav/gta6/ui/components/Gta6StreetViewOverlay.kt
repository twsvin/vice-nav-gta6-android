package com.vicenav.gta6.ui.components

import android.os.Bundle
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.android.gms.maps.StreetViewPanoramaView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.StreetViewSource
import com.vicenav.gta6.data.StreetViewTarget
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6PlayerChevronGlyph
import com.vicenav.gta6.ui.icons.Gta6StreetViewGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Full Interactive 360° Google Street View Overlay wrapped in GTA 6 Tactical HUD Frame
 */
@Composable
fun Gta6StreetViewOverlay(
    target: StreetViewTarget,
    onNavigateHere: (LatLng, String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isLoading by remember { mutableStateOf(true) }
    var hasCoverage by remember { mutableStateOf(true) }
    var currentPanoPos by remember { mutableStateOf(target.position) }
    var panoStatusText by remember { mutableStateOf("正在載入 360° 街景...") }

    val streetView = remember {
        StreetViewPanoramaView(context).apply {
            onCreate(Bundle())
        }
    }

    DisposableEffect(lifecycleOwner, streetView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> streetView.onStart()
                Lifecycle.Event.ON_RESUME -> streetView.onResume()
                Lifecycle.Event.ON_PAUSE -> streetView.onPause()
                Lifecycle.Event.ON_STOP -> streetView.onStop()
                Lifecycle.Event.ON_DESTROY -> streetView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        streetView.onStart()
        streetView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            streetView.onPause()
            streetView.onStop()
            streetView.onDestroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0D12))
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                streetView.getStreetViewPanoramaAsync { panorama ->
                    panorama.isPanningGesturesEnabled = true
                    panorama.isZoomGesturesEnabled = true
                    panorama.isUserNavigationEnabled = true
                    panorama.isStreetNamesEnabled = true

                    panorama.setOnStreetViewPanoramaChangeListener { location ->
                        isLoading = false
                        if (location != null && location.links != null) {
                            hasCoverage = true
                            currentPanoPos = location.position
                            panoStatusText = String.format(
                                "LIVE 360° // %.5f, %.5f",
                                location.position.latitude,
                                location.position.longitude
                            )
                        } else if (location != null) {
                            hasCoverage = true
                            currentPanoPos = location.position
                            panoStatusText = String.format(
                                "LIVE 360° // %.5f, %.5f",
                                location.position.latitude,
                                location.position.longitude
                            )
                        } else {
                            hasCoverage = false
                            panoStatusText = "附近 200 米暫無 Google 街景覆蓋"
                        }
                    }

                    panorama.setPosition(target.position, 200, StreetViewSource.DEFAULT)
                }
                streetView
            }
        )

        // Loading / No Coverage State Card
        if (isLoading || !hasCoverage) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Gta6Colors.HudBgDeep)
                    .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = Gta6Colors.VicePink,
                            strokeWidth = 2.6.dp
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "正在連線 Google Street View 360°...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Gta6Colors.TextPrimary
                        )
                    } else {
                        Gta6StreetViewGlyph(tint = Gta6Colors.DiscoveryOrange, size = 28.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "呢個座標附近 200m 暫無 Google 街景",
                            style = MaterialTheme.typography.titleMedium,
                            color = Gta6Colors.TextPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "請揀附近大路或商場位置再開啟街景",
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextSecondary
                        )
                    }
                }
            }
        }

        // Top GTA 6 Tactical Street View Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.8f), RoundedCornerShape(13.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Gta6Colors.VicePink.copy(alpha = 0.18f))
                    .border(1.dp, Gta6Colors.VicePink, RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Gta6StreetViewGlyph(tint = Gta6Colors.VicePinkBright, size = 20.dp)
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "STREET VIEW 360° // ${target.title.uppercase()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Gta6Colors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = panoStatusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hasCoverage) Gta6Colors.HealthGreen else Gta6Colors.DiscoveryOrange,
                    maxLines = 1
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(Gta6Colors.HudBgElevated)
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 14.dp)
            }
        }

        // Bottom GTA 6 Action Bar inside Street View
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .align(Alignment.BottomCenter),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Gta6Colors.VicePink)
                    .clickable {
                        onNavigateHere(currentPanoPos, target.title)
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Gta6PlayerChevronGlyph(tint = Color(0xFF0A0C10), size = 15.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "導航去呢個街景位置",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = Color(0xFF0A0C10)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .height(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Gta6Colors.HudBgDeep)
                    .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(12.dp))
                    .clickable { onClose() }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "返回地圖",
                    style = MaterialTheme.typography.labelLarge,
                    color = Gta6Colors.TextPrimary
                )
            }
        }
    }
}
