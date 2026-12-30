package com.vicenav.gta6.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.HkTunnelOption
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6TunnelGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Interactive Hong Kong Tunnel Selector Modal
 * Lets drivers choose which tunnel to route through (紅隧 / 西隧 / 東隧 / 獅隧 / 大老山 / 尖山 / 將藍 etc.)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Gta6TunnelPickerModal(
    selectedTunnel: HkTunnelOption?,
    suggestedTunnels: List<HkTunnelOption>,
    onSelectTunnel: (HkTunnelOption?) -> Unit,
    onDismiss: () -> Unit
) {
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
                .border(1.2.dp, Gta6Colors.VicePink.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Gta6Colors.VicePink.copy(alpha = 0.2f))
                            .border(1.dp, Gta6Colors.VicePink, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6TunnelGlyph(tint = Gta6Colors.VicePinkBright, size = 18.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "TUNNEL ROUTING // 揀選指定隧道",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                        Text(
                            text = "選擇過海或跨區隧道",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Gta6Colors.TextPrimary
                        )
                    }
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

            // Auto Fastest option
            val isAuto = selectedTunnel == null
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isAuto) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                    .border(
                        1.2.dp,
                        if (isAuto) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        onSelectTunnel(null)
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "自動最快路線 (AUTO FASTEST)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isAuto) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                        )
                        Text(
                            text = "由 Google Routes API 按即時路況自動揀最快隧道",
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextSecondary
                        )
                    }
                    if (isAuto) {
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                    }
                }
            }

            // Highlighted Smart Suggestions (if crossing Harbour / Lion Rock etc.)
            if (suggestedTunnels.isNotEmpty()) {
                Text(
                    text = "偵測到今次路線建議隧道",
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.SpecialGold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestedTunnels.forEach { tunnel ->
                        TunnelChoiceChip(
                            tunnel = tunnel,
                            selected = selectedTunnel == tunnel,
                            highlighted = true,
                            onClick = {
                                onSelectTunnel(tunnel)
                                onDismiss()
                            }
                        )
                    }
                }
                HorizontalDivider(color = Gta6Colors.HudDivider)
            }

            // All Hong Kong Tunnels by Corridor
            TunnelCorridor.values().forEach { corridor ->
                val list = HkTunnelOption.values().filter { it.corridor == corridor }
                Text(
                    text = corridor.labelZh,
                    style = MaterialTheme.typography.labelSmall,
                    color = Gta6Colors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    list.forEach { tunnel ->
                        TunnelChoiceChip(
                            tunnel = tunnel,
                            selected = selectedTunnel == tunnel,
                            highlighted = false,
                            onClick = {
                                onSelectTunnel(tunnel)
                                onDismiss()
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun TunnelChoiceChip(
    tunnel: HkTunnelOption,
    selected: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val borderCol = when {
        selected -> Gta6Colors.VicePink
        highlighted -> Gta6Colors.SpecialGold.copy(alpha = 0.7f)
        else -> Gta6Colors.HudBorder
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
            .border(1.dp, borderCol, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = tunnel.shortName,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
        )
        Text(
            text = tunnel.fullName,
            style = MaterialTheme.typography.bodySmall,
            color = Gta6Colors.TextSecondary
        )
    }
}
