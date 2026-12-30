package com.vicenav.gta6.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.LatLng
import com.vicenav.gta6.data.DistanceUnit
import com.vicenav.gta6.data.GoogleMapsApiClient
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.HkTunnelOption
import com.vicenav.gta6.data.PlaceDetailInfo
import com.vicenav.gta6.data.TravelMode
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.ui.icons.Gta6BlipGlyphIcon
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6GlobeGlyph
import com.vicenav.gta6.ui.icons.Gta6HourglassIcon
import com.vicenav.gta6.ui.icons.Gta6OrangeDiamond
import com.vicenav.gta6.ui.icons.Gta6PhoneGlyph
import com.vicenav.gta6.ui.icons.Gta6PlayerChevronGlyph
import com.vicenav.gta6.ui.icons.Gta6ShareGlyph
import com.vicenav.gta6.ui.icons.Gta6StreetViewGlyph
import com.vicenav.gta6.ui.icons.Gta6TunnelGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Rich Google-Maps-Grade GTA 6 Place Detail Bottom Sheet
 * Features:
 * - Expandable compact / full detail view
 * - Swipeable Google Place Photos + Live Street View 360° preview card
 * - Travel Mode picker (Drive / Walk / Moto) + Start GPS Route
 * - Quick Action Row: 360° Street View, Call, Website, Share, Save Safehouse
 * - Rating, review count, price level, editorial summary, weekly opening hours, and real Google Reviews!
 */
@Composable
fun Gta6LocationInspector(
    blip: Gta6Blip?,
    detail: PlaceDetailInfo?,
    isLoadingDetail: Boolean,
    isSavedSafehouse: Boolean,
    userLocation: LatLng,
    distanceUnit: DistanceUnit,
    selectedTravelMode: TravelMode,
    selectedByCorridor: Map<TunnelCorridor, HkTunnelOption>,
    suggestedTunnels: List<HkTunnelOption>,
    isRouting: Boolean,
    loadPhoto: suspend (String) -> Bitmap?,
    loadStreetViewThumb: suspend (LatLng) -> Bitmap?,
    onSelectTravelMode: (TravelMode) -> Unit,
    onSelectCorridorOption: (TunnelCorridor, HkTunnelOption?) -> Unit,
    onOpenTunnelPicker: () -> Unit,
    onPreviewRoute: (Gta6Blip, TravelMode) -> Unit,
    onStartGpsRoute: (Gta6Blip, TravelMode) -> Unit,
    onOpenStreetView: (LatLng, String) -> Unit,
    onToggleSaveSafehouse: (Gta6Blip) -> Unit,
    onRenameSavedSafehouse: (Gta6Blip) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = blip != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        val current = blip ?: return@AnimatedVisibility
        val context = LocalContext.current
        var expanded by remember(current.id) { mutableStateOf(false) }
        var showHours by remember(current.id) { mutableStateOf(false) }
        var streetThumb by remember(current.id) { mutableStateOf<Bitmap?>(null) }

        LaunchedEffect(current.id, current.position) {
            streetThumb = loadStreetViewThumb(current.position)
        }

        val distMeters = GoogleMapsApiClient.distanceMeters(userLocation, current.position).toInt()
        val estMins = when (selectedTravelMode) {
            TravelMode.WALK -> (distMeters / 75.0).toInt().coerceAtLeast(1)
            TravelMode.TWO_WHEELER -> (distMeters / 580.0).toInt().coerceAtLeast(1)
            TravelMode.DRIVE -> (distMeters / 500.0).toInt().coerceAtLeast(1)
        }
        val effectiveRating = detail?.rating ?: current.rating
        val effectiveOpen = detail?.isOpenNow ?: current.isOpenNow
        val effectiveAddress = detail?.formattedAddress ?: current.subtitle

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (expanded) 580.dp else 360.dp)
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
        ) {
            // Top Expand / Collapse Grab Handle
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(top = 8.dp, bottom = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Gta6Colors.HudBorder)
                    )
                    Text(
                        text = if (expanded) "收起詳情 ▼" else "展開完整詳情 ▲",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (current.type == Gta6BlipType.MAIN_STORY) Gta6Colors.VicePink
                                else Color(0xFF131822)
                            )
                            .border(1.8.dp, Gta6Colors.VicePink, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (current.type == Gta6BlipType.MAIN_STORY || current.type == Gta6BlipType.OPTIONAL_STORY) {
                            Text(
                                text = (current.letterBadge ?: "V").take(1),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = if (current.type == Gta6BlipType.MAIN_STORY) Color(0xFF0A0C10) else Gta6Colors.VicePink
                            )
                        } else {
                            Gta6BlipGlyphIcon(type = current.type, tint = Gta6Colors.TextPrimary, size = 22.dp)
                        }
                    }

                    Spacer(Modifier.width(11.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val catText = detail?.primaryCategory?.let { "${current.tab.code} · $it" }
                                ?: "${current.tab.code} // ${current.tab.titleEn}"
                            Text(
                                text = catText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.VicePinkBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (current.isNew) {
                                Spacer(Modifier.width(5.dp))
                                Gta6OrangeDiamond(size = 7.dp)
                            }
                            if (current.isTimeSensitive) {
                                Spacer(Modifier.width(5.dp))
                                Gta6HourglassIcon(size = 11.dp)
                            }
                        }
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Gta6Colors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        // Rating + Price + Open Status Strip
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            if (effectiveRating != null) {
                                val countStr = detail?.userRatingCount?.let { " ($it)" } ?: ""
                                Text(
                                    text = "★ ${String.format("%.1f", effectiveRating)}$countStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gta6Colors.SpecialGold
                                )
                            }
                            if (detail?.priceLevelLabel != null) {
                                Text(
                                    text = detail.priceLevelLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gta6Colors.TextSecondary
                                )
                            }
                            if (effectiveOpen != null) {
                                Text(
                                    text = if (effectiveOpen) "● 營業中" else "● 已打烊",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (effectiveOpen) Gta6Colors.HealthGreen else Gta6Colors.PursuitRed
                                )
                            }
                            Text(
                                text = "${GoogleMapsApiClient.formatDistanceGta6(distMeters, distanceUnit)} · ~$estMins MIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.ArmorCyan
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Gta6Colors.HudBgElevated)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6CloseGlyph(tint = Gta6Colors.TextSecondary, size = 13.dp)
                    }
                }

                // Travel Mode Selector Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TravelMode.values().forEach { mode ->
                        val active = selectedTravelMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                                .border(
                                    1.dp,
                                    if (active) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                                    RoundedCornerShape(9.dp)
                                )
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

                // Primary Actions Row: Full Route Preview + Start GPS Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.92f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Gta6Colors.HudBgElevated)
                            .border(1.1.dp, Gta6Colors.VicePink, RoundedCornerShape(10.dp))
                            .clickable(enabled = !isRouting) { onPreviewRoute(current, selectedTravelMode) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "整條路線預覽",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = Gta6Colors.VicePinkBright
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.08f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Gta6Colors.VicePink)
                            .clickable(enabled = !isRouting) { onStartGpsRoute(current, selectedTravelMode) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isRouting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color(0xFF0A0C10),
                                strokeWidth = 2.2.dp
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Gta6PlayerChevronGlyph(tint = Color(0xFF0A0C10), size = 14.dp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "開始導航",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = Color(0xFF0A0C10)
                                )
                            }
                        }
                    }
                }

                // Multi-Corridor Inline Selector (each corridor independent; pick 1 per corridor!)
                val activeCorridors = TunnelCorridor.values().filter { corridor ->
                    suggestedTunnels.any { it.corridor == corridor } || selectedByCorridor.containsKey(corridor)
                }
                if (selectedTravelMode != TravelMode.WALK && (activeCorridors.isNotEmpty() || selectedByCorridor.isNotEmpty())) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Gta6TunnelGlyph(tint = Gta6Colors.SpecialGold, size = 13.dp)
                                Text(
                                    text = "偵測到替代路段 · 可跨組同時指定：",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gta6Colors.SpecialGold
                                )
                            }
                            Text(
                                text = "全部設定",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Gta6Colors.VicePinkBright,
                                modifier = Modifier.clickable { onOpenTunnelPicker() }
                            )
                        }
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
                                        color = Gta6Colors.TextSecondary,
                                        modifier = Modifier.padding(end = 2.dp)
                                    )
                                }
                                item {
                                    val isAuto = curChoice == null
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isAuto) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
                                            .border(
                                                1.dp,
                                                if (isAuto) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                                                RoundedCornerShape(8.dp)
                                            )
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
                    }
                }

                // Google-Maps-Style Action Bar (Street View / Call / Web / Share / Save)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickPlaceActionBtn(
                        label = "街景 360°",
                        accent = Gta6Colors.VicePinkBright,
                        enabled = true,
                        onClick = { onOpenStreetView(current.position, current.title) },
                        icon = { Gta6StreetViewGlyph(tint = Gta6Colors.VicePinkBright, size = 15.dp) },
                        modifier = Modifier.weight(1.15f)
                    )
                    QuickPlaceActionBtn(
                        label = "致電",
                        accent = Gta6Colors.HealthGreen,
                        enabled = !detail?.phoneNumber.isNullOrBlank(),
                        onClick = {
                            detail?.phoneNumber?.let { phone ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                                }
                            }
                        },
                        icon = {
                            Gta6PhoneGlyph(
                                tint = if (!detail?.phoneNumber.isNullOrBlank()) Gta6Colors.HealthGreen else Gta6Colors.TextMuted,
                                size = 14.dp
                            )
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                    QuickPlaceActionBtn(
                        label = "網站",
                        accent = Gta6Colors.ArmorCyan,
                        enabled = !detail?.websiteUri.isNullOrBlank(),
                        onClick = {
                            detail?.websiteUri?.let { url ->
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }
                        },
                        icon = {
                            Gta6GlobeGlyph(
                                tint = if (!detail?.websiteUri.isNullOrBlank()) Gta6Colors.ArmorCyan else Gta6Colors.TextMuted,
                                size = 14.dp
                            )
                        },
                        modifier = Modifier.weight(0.9f)
                    )
                    QuickPlaceActionBtn(
                        label = "分享",
                        accent = Gta6Colors.TextPrimary,
                        enabled = true,
                        onClick = {
                            val mapsLink = detail?.googleMapsUri
                                ?: "https://maps.google.com/?q=${current.position.latitude},${current.position.longitude}"
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "${current.title}\n$effectiveAddress\n$mapsLink")
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "分享地點"))
                            }
                        },
                        icon = { Gta6ShareGlyph(tint = Gta6Colors.TextPrimary, size = 14.dp) },
                        modifier = Modifier.weight(0.9f)
                    )
                    if (isSavedSafehouse) {
                        QuickPlaceActionBtn(
                            label = "改名",
                            accent = Gta6Colors.SpecialGold,
                            enabled = true,
                            onClick = { onRenameSavedSafehouse(current) },
                            icon = {
                                Text(
                                    text = "✎",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Gta6Colors.SpecialGold
                                )
                            },
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                    QuickPlaceActionBtn(
                        label = if (isSavedSafehouse) "取消收藏" else "收藏",
                        accent = if (isSavedSafehouse) Gta6Colors.PursuitRed else Gta6Colors.VicePinkBright,
                        enabled = true,
                        onClick = { onToggleSaveSafehouse(current) },
                        icon = {
                            Gta6BlipGlyphIcon(
                                type = Gta6BlipType.CUSTOM_WAYPOINT,
                                tint = if (isSavedSafehouse) Gta6Colors.PursuitRed else Gta6Colors.VicePinkBright,
                                size = 14.dp
                            )
                        },
                        modifier = Modifier.weight(0.95f)
                    )
                }

                // Horizontal Photo Gallery + Street View 360° Preview Card
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Always include Interactive 360° Street View Card first
                    item(key = "streetview_card_${current.id}") {
                        Box(
                            modifier = Modifier
                                .width(154.dp)
                                .height(98.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Color(0xFF141A24))
                                .border(1.dp, Gta6Colors.VicePink.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                                .clickable { onOpenStreetView(current.position, current.title) }
                        ) {
                            val thumb = streetThumb
                            if (thumb != null) {
                                Image(
                                    bitmap = thumb.asImageBitmap(),
                                    contentDescription = "Street View Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xCC0A0D13))
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Gta6StreetViewGlyph(tint = Gta6Colors.VicePinkBright, size = 15.dp)
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "開啟 360° 街景",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Google Place Real Photos
                    val photoNames = detail?.photoResourceNames.orEmpty()
                    items(photoNames, key = { it }) { photoName ->
                        PlacePhotoCard(
                            photoResourceName = photoName,
                            loadPhoto = loadPhoto
                        )
                    }
                }

                // Loading Indicator for full details
                if (isLoadingDetail) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = Gta6Colors.VicePink,
                            strokeWidth = 2.dp
                        )
                        Text(
                            text = "正在載入營業時間、相片、電話及 Google 評價...",
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextSecondary
                        )
                    }
                }

                // Editorial Summary
                detail?.editorialSummary?.let { summary ->
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Gta6Colors.TextPrimary
                    )
                }

                // Address + Contact Info Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(11.dp))
                        .background(Gta6Colors.HudBgElevated.copy(alpha = 0.72f))
                        .padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    InfoRow(label = "地址", value = effectiveAddress)
                    detail?.phoneNumber?.let { phone ->
                        InfoRow(label = "電話", value = phone)
                    }
                    detail?.websiteUri?.let { web ->
                        InfoRow(label = "網站", value = web.removePrefix("https://").removePrefix("http://"))
                    }
                    val hoursList = detail?.weekdayHours.orEmpty()
                    if (hoursList.isNotEmpty()) {
                        HorizontalDivider(color = Gta6Colors.HudDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showHours = !showHours },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "營業時間 (${hoursList.size} 天)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.VicePinkBright
                            )
                            Text(
                                text = if (showHours) "收起 ▲" else "展開 ▼",
                                style = MaterialTheme.typography.labelSmall,
                                color = Gta6Colors.TextSecondary
                            )
                        }
                        if (showHours || expanded) {
                            hoursList.forEach { dayLine ->
                                Text(
                                    text = dayLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Gta6Colors.TextSecondary
                                )
                            }
                        }
                    }
                }

                // Google User Reviews Section
                val reviews = detail?.reviews.orEmpty()
                if (reviews.isNotEmpty()) {
                    Text(
                        text = "GOOGLE 用戶評價 (${reviews.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.VicePinkBright
                    )
                    reviews.forEach { rev ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0E121A))
                                .border(0.8.dp, Gta6Colors.HudBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = rev.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Gta6Colors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${"★".repeat(rev.rating.coerceIn(1, 5))}  ${rev.relativeTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gta6Colors.SpecialGold
                                )
                            }
                            Text(
                                text = rev.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = Gta6Colors.TextSecondary,
                                maxLines = if (expanded) 8 else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun PlacePhotoCard(
    photoResourceName: String,
    loadPhoto: suspend (String) -> Bitmap?
) {
    var bmp by remember(photoResourceName) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(photoResourceName) {
        bmp = loadPhoto(photoResourceName)
    }
    Box(
        modifier = Modifier
            .width(154.dp)
            .height(98.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF151923))
            .border(0.8.dp, Gta6Colors.HudBorder, RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        val image = bmp
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = "Place Photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Gta6Colors.VicePink.copy(alpha = 0.6f),
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
private fun QuickPlaceActionBtn(
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) Gta6Colors.HudBgElevated else Color(0xFF12161E))
            .border(
                0.8.dp,
                if (enabled) accent.copy(alpha = 0.45f) else Gta6Colors.HudBorder.copy(alpha = 0.35f),
                RoundedCornerShape(9.dp)
            )
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
            color = if (enabled) Gta6Colors.TextPrimary else Gta6Colors.TextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label：",
            style = MaterialTheme.typography.labelSmall,
            color = Gta6Colors.TextMuted,
            modifier = Modifier.width(42.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Gta6Colors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
    }
}
