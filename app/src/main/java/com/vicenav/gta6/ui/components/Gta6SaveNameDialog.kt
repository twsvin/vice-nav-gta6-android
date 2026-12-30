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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.ui.icons.Gta6BlipGlyphIcon
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors
import kotlinx.coroutines.delay

private data class SaveIconChoice(
    val type: Gta6BlipType,
    val label: String,
    val tint: Color
)

/**
 * Native Compose Dialog Window for Saving / Renaming Favorite Locations.
 * Defaults to GTA 6 WAYPOINT (09 // WAYPOINTS) and lets you pick your own GTA 6 icon
 * (Waypoint, Home/Safehouse, Mission Star, Vehicles, Diner, Sinopec, Collectible)!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Gta6SaveNameDialog(
    blip: Gta6Blip,
    isAlreadySaved: Boolean,
    onConfirm: (String, Gta6BlipType) -> Unit,
    onDismiss: () -> Unit
) {
    val iconChoices = remember {
        listOf(
            SaveIconChoice(Gta6BlipType.CUSTOM_WAYPOINT, "Waypoint", Gta6Colors.VicePinkBright),
            SaveIconChoice(Gta6BlipType.SAFEHOUSE, "屋企/安全屋", Gta6Colors.SafeGreen),
            SaveIconChoice(Gta6BlipType.MAIN_STORY, "常用目標", Gta6Colors.VicePink),
            SaveIconChoice(Gta6BlipType.MOD_SHOP, "停車場/車房", Gta6Colors.ArmorCyan),
            SaveIconChoice(Gta6BlipType.SINOPEC_STATION, "中石化油站", Color.White),
            SaveIconChoice(Gta6BlipType.FOOD_DINER, "美食/餐廳", Gta6Colors.SpecialGold),
            SaveIconChoice(Gta6BlipType.COLLECTIBLE, "打卡收藏", Gta6Colors.VicePurple)
        )
    }

    var nameValue by remember(blip.id) {
        mutableStateOf(
            TextFieldValue(
                text = blip.title,
                selection = TextRange(0, blip.title.length)
            )
        )
    }

    // Default to WAYPOINT for new saves (unless already saved with a chosen type!)
    var selectedType by remember(blip.id) {
        mutableStateOf(
            if (isAlreadySaved) blip.type else Gta6BlipType.CUSTOM_WAYPOINT
        )
    }

    val focusRequester = remember { FocusRequester() }
    val presets = listOf(
        "常用地點" to Gta6BlipType.CUSTOM_WAYPOINT,
        "公司" to Gta6BlipType.CUSTOM_WAYPOINT,
        "屋企" to Gta6BlipType.SAFEHOUSE,
        "屋企停車場" to Gta6BlipType.MOD_SHOP,
        "常去油站" to Gta6BlipType.SINOPEC_STATION,
        "Gym" to Gta6BlipType.CUSTOM_WAYPOINT
    )

    LaunchedEffect(blip.id) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
    }

    val activeAccent = iconChoices.firstOrNull { it.type == selectedType }?.tint ?: Gta6Colors.VicePinkBright

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Gta6Colors.HudBgDeep)
                .border(1.3.dp, activeAccent.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            .background(activeAccent.copy(alpha = 0.2f))
                            .border(1.dp, activeAccent, RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6BlipGlyphIcon(type = selectedType, tint = activeAccent, size = 18.dp)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAlreadySaved) "RENAME // 更改收藏名稱與圖標" else "SAVE WAYPOINT // 收藏自訂地點",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeAccent
                        )
                        Text(
                            text = blip.subtitle.ifBlank { blip.title },
                            style = MaterialTheme.typography.bodySmall,
                            color = Gta6Colors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Gta6Colors.HudBgElevated)
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 13.dp)
                }
            }

            // Real Material3 OutlinedTextField
            OutlinedTextField(
                value = nameValue,
                onValueChange = { nameValue = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "輸入自訂名稱（例如：公司、屋企、常去停車場...）",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Gta6Colors.TextMuted
                    )
                },
                trailingIcon = {
                    if (nameValue.text.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Gta6Colors.HudBgElevated)
                                .clickable { nameValue = TextFieldValue("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Gta6CloseGlyph(tint = Gta6Colors.TextSecondary, size = 11.dp)
                        }
                    }
                },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = Gta6Colors.TextPrimary,
                    fontWeight = FontWeight.Bold
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val trimmed = nameValue.text.trim()
                        if (trimmed.isNotEmpty()) onConfirm(trimmed, selectedType)
                    }
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = activeAccent,
                    unfocusedBorderColor = Gta6Colors.HudBorder,
                    focusedContainerColor = Color(0xFF0C1018),
                    unfocusedContainerColor = Color(0xFF0C1018),
                    cursorColor = activeAccent,
                    focusedTextColor = Gta6Colors.TextPrimary,
                    unfocusedTextColor = Gta6Colors.TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            // GTA 6 Icon & Category Selector (Defaults to WAYPOINT!)
            Text(
                text = "選擇分類與圖標（預設：Waypoint 自訂路線）",
                style = MaterialTheme.typography.labelSmall,
                color = Gta6Colors.TextSecondary
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                items(iconChoices, key = { it.type.name }) { choice ->
                    val isSel = selectedType == choice.type
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (isSel) choice.tint.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
                            .border(
                                1.1.dp,
                                if (isSel) choice.tint else Gta6Colors.HudBorder,
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { selectedType = choice.type }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Gta6BlipGlyphIcon(type = choice.type, tint = choice.tint, size = 14.dp)
                        Text(
                            text = choice.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isSel) choice.tint else Gta6Colors.TextPrimary
                        )
                    }
                }
            }

            // Quick Preset Chips
            Text(
                text = "快速名稱",
                style = MaterialTheme.typography.labelSmall,
                color = Gta6Colors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                presets.forEach { (presetName, suggestedType) ->
                    val selected = nameValue.text == presetName
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) Gta6Colors.VicePink.copy(alpha = 0.24f) else Gta6Colors.HudBgElevated)
                            .border(
                                1.dp,
                                if (selected) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable {
                                nameValue = TextFieldValue(presetName, TextRange(presetName.length))
                                selectedType = suggestedType
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = presetName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) Gta6Colors.VicePinkBright else Gta6Colors.TextPrimary
                        )
                    }
                }
            }

            // Confirm / Cancel Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gta6Colors.HudBgElevated)
                        .border(1.dp, Gta6Colors.HudBorder, RoundedCornerShape(10.dp))
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "取消",
                        style = MaterialTheme.typography.labelLarge,
                        color = Gta6Colors.TextSecondary
                    )
                }

                val trimmed = nameValue.text.trim()
                val canSave = trimmed.isNotEmpty()
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (canSave) activeAccent else Gta6Colors.HudBgElevated)
                        .clickable(enabled = canSave) { onConfirm(trimmed, selectedType) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isAlreadySaved) "儲存修改" else "確認收藏",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (canSave) Color(0xFF0A0C10) else Gta6Colors.TextMuted
                    )
                }
            }
        }
    }
}
