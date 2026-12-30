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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.HkTunnelOption
import com.vicenav.gta6.data.TunnelCorridor
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6TunnelGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Multi-Corridor Interactive Hong Kong Tunnel & Alternative Route Picker Modal.
 * Each of the 5 corridors (將軍澳出口 / 過海三隧 / 港島南 / 九龍↔新界 / 大欖隧道) is independent:
 * - Within each corridor: pick 1 option or 「自動」
 * - Across corridors: freely combine (e.g., 將藍 + 紅隧 + 薄扶林道)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Gta6TunnelPickerModal(
    selectedByCorridor: Map<TunnelCorridor, HkTunnelOption>,
    suggestedTunnels: List<HkTunnelOption>,
    onApplySelections: (Map<TunnelCorridor, HkTunnelOption>) -> Unit,
    onDismiss: () -> Unit
) {
    var draftSelections by remember(selectedByCorridor) { mutableStateOf(selectedByCorridor) }
    val suggestedCorridors = remember(suggestedTunnels) {
        suggestedTunnels.map { it.corridor }.toSet()
    }
    val orderedCorridors = remember(suggestedCorridors) {
        val all = TunnelCorridor.values().toList()
        all.filter { it in suggestedCorridors } + all.filter { it !in suggestedCorridors }
    }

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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                            text = "CORRIDOR ROUTING // 多段隧道及替代路",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                        Text(
                            text = "每組可各揀一項 · 跨組自由組合",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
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

            // Global Auto Fastest reset card
            val isAllAuto = draftSelections.isEmpty()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isAllAuto) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
                    .border(
                        1.2.dp,
                        if (isAllAuto) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        draftSelections = emptyMap()
                        onApplySelections(emptyMap())
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "全部自動最快 (AUTO FASTEST)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isAllAuto) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                        )
                        Text(
                            text = "清除所有指定路段，由 Google Routes 按即時路況揀最快路線",
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextSecondary
                        )
                    }
                    if (isAllAuto) {
                        Text(
                            text = "ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.VicePinkBright
                        )
                    }
                }
            }

            // Scrollable 5-Corridor Sections
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                orderedCorridors.forEachIndexed { idx, corridor ->
                    if (idx > 0) HorizontalDivider(color = Gta6Colors.HudDivider)
                    val options = HkTunnelOption.values().filter { it.corridor == corridor }
                    val currentChoice = draftSelections[corridor]
                    val isSuggested = corridor in suggestedCorridors

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = corridor.labelZh,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = if (isSuggested) Gta6Colors.SpecialGold else Gta6Colors.TextPrimary
                            )
                            if (isSuggested) {
                                Text(
                                    text = "建議路段",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0A0C10),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Gta6Colors.SpecialGold)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            if (currentChoice != null) {
                                Text(
                                    text = "· 已揀：${currentChoice.shortName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Gta6Colors.VicePinkBright
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            // Per-corridor Auto option (cancels ONLY this corridor!)
                            CorridorAutoChip(
                                selected = currentChoice == null,
                                onClick = {
                                    draftSelections = draftSelections - corridor
                                }
                            )
                            options.forEach { opt ->
                                TunnelChoiceChip(
                                    tunnel = opt,
                                    selected = currentChoice == opt,
                                    highlighted = isSuggested,
                                    onClick = {
                                        draftSelections = draftSelections + (corridor to opt)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Apply CTA showing current multi-corridor combination
            val selectedOrdered = TunnelCorridor.values().mapNotNull { draftSelections[it] }
            val ctaText = if (selectedOrdered.isEmpty()) {
                "套用自動最快路線"
            } else {
                "套用路線：${selectedOrdered.joinToString(" ＋ ") { it.shortName }}"
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Gta6Colors.VicePink)
                    .clickable {
                        onApplySelections(draftSelections)
                        onDismiss()
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ctaText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = Color(0xFF0A0C10),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CorridorAutoChip(
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.22f) else Gta6Colors.HudBgElevated)
            .border(
                1.dp,
                if (selected) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 8.dp)
    ) {
        Text(
            text = "自動",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
        )
        Text(
            text = "唔指定",
            style = MaterialTheme.typography.bodySmall,
            color = Gta6Colors.TextSecondary
        )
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
            .padding(horizontal = 11.dp, vertical = 8.dp)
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
