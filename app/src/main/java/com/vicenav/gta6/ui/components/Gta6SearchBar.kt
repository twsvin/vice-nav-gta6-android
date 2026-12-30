package com.vicenav.gta6.ui.components

import android.content.Context
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.vicenav.gta6.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.vicenav.gta6.data.Gta6Blip
import com.vicenav.gta6.data.Gta6BlipType
import com.vicenav.gta6.data.RecentSearchEntry
import com.vicenav.gta6.data.SearchPrediction
import com.vicenav.gta6.ui.icons.Gta6BlipGlyphIcon
import com.vicenav.gta6.ui.icons.Gta6CloseGlyph
import com.vicenav.gta6.ui.icons.Gta6IndexListGlyph
import com.vicenav.gta6.ui.icons.Gta6SearchGlyph
import com.vicenav.gta6.ui.icons.Gta6SettingsGearGlyph
import com.vicenav.gta6.ui.theme.Gta6Colors

/**
 * Top GTA 6 Tactical District Header + Frosted Glass iFruit / Google Places Search Bar
 */
@Composable
fun Gta6SearchHeader(
    districtName: String,
    hasGpsLock: Boolean,
    isIndexOpen: Boolean,
    searchQuery: String,
    savedMatches: List<Gta6Blip> = emptyList(),
    predictions: List<SearchPrediction>,
    recentSearches: List<RecentSearchEntry> = emptyList(),
    onToggleIndex: () -> Unit,
    onOpenSettings: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onSelectSavedBlip: (Gta6Blip) -> Unit = {},
    onSelectPrediction: (SearchPrediction) -> Unit,
    onSelectRecentSearch: (RecentSearchEntry) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onSubmitSearch: (String) -> Unit = {},
    hasUpdateAvailable: Boolean = false,
    onSearchFocusChanged: (Boolean) -> Unit = {},
    onSearchInputBoundsChanged: (Rect) -> Unit = {},
    onPredictionsBoundsChanged: (Rect?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var isFocused by remember { mutableStateOf(false) }

    val dismissKeyboard: () -> Unit = {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(view.windowToken, 0)
    }

    val showSearchResults = isFocused && searchQuery.isNotBlank() && (savedMatches.isNotEmpty() || predictions.isNotEmpty())
    val showRecentSearches = isFocused && searchQuery.isBlank() && recentSearches.isNotEmpty()
    val showDropdown = showSearchResults || showRecentSearches
    LaunchedEffect(showDropdown) {
        if (!showDropdown) {
            onPredictionsBoundsChanged(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        // Row 1: Index Toggle + Search Input + Layers/Settings Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 9-Tab Index Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (isIndexOpen) Gta6Colors.VicePink else Gta6Colors.HudBgGlass)
                    .border(
                        1.dp,
                        if (isIndexOpen) Gta6Colors.VicePinkBright else Gta6Colors.HudBorder,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        dismissKeyboard()
                        onToggleIndex()
                    },
                contentAlignment = Alignment.Center
            ) {
                Gta6IndexListGlyph(
                    tint = if (isIndexOpen) Color(0xFF0A0C10) else Gta6Colors.TextPrimary,
                    size = 18.dp
                )
            }

            // Frosted Glass Search Pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .onGloballyPositioned { coords ->
                        onSearchInputBoundsChanged(coords.boundsInRoot())
                    }
                    .clip(RoundedCornerShape(11.dp))
                    .background(Gta6Colors.HudBgGlass)
                    .border(
                        1.dp,
                        if (isFocused || searchQuery.isNotEmpty()) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                        RoundedCornerShape(11.dp)
                    )
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.gta6_blip_search),
                    contentDescription = "Search",
                    modifier = Modifier.size(20.dp),
                    contentScale = ContentScale.Fit
                )
                Spacer(Modifier.width(9.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "搜尋地點 / 設為 GPS 目的地...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Gta6Colors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Gta6Colors.TextPrimary),
                        cursorBrush = SolidColor(Gta6Colors.VicePink),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                dismissKeyboard()
                                val topSaved = savedMatches.firstOrNull()
                                val topPred = predictions.firstOrNull()
                                when {
                                    topSaved != null -> onSelectSavedBlip(topSaved)
                                    topPred != null -> onSelectPrediction(topPred)
                                    searchQuery.isNotBlank() -> onSubmitSearch(searchQuery)
                                }
                            },
                            onDone = { dismissKeyboard() }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isFocused = focusState.isFocused
                                onSearchFocusChanged(focusState.isFocused)
                            }
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Gta6Colors.HudBgElevated)
                            .clickable {
                                dismissKeyboard()
                                onClearSearch()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Gta6CloseGlyph(tint = Gta6Colors.TextPrimary, size = 11.dp)
                    }
                }
            }

            // Settings Button (Gear Icon + Neon-Pink Dot when GitHub Update Available!)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(Gta6Colors.HudBgGlass)
                    .border(
                        1.dp,
                        if (hasUpdateAvailable) Gta6Colors.VicePink else Gta6Colors.HudBorder,
                        RoundedCornerShape(11.dp)
                    )
                    .clickable {
                        dismissKeyboard()
                        onOpenSettings()
                    },
                contentAlignment = Alignment.Center
            ) {
                Gta6SettingsGearGlyph(tint = Gta6Colors.TextPrimary, size = 19.dp)
                if (hasUpdateAvailable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Gta6Colors.VicePink)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Row 2: Wide-Tracked GTA 6 District Strip (clean, no main-screen version label)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(7.dp))
                .background(Gta6Colors.HudBgDeep.copy(alpha = 0.80f))
                .border(0.8.dp, Gta6Colors.HudBorder.copy(alpha = 0.7f), RoundedCornerShape(7.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (hasGpsLock) Gta6Colors.HealthGreen else Gta6Colors.DiscoveryOrange)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = districtName,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Gta6Colors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Row 3: Saved Places (top priority) + Google Places Autocomplete OR Recent Searches History
        if (showSearchResults) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onPredictionsBoundsChanged(coords.boundsInRoot())
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(Gta6Colors.HudBgDeep)
                    .border(1.dp, Gta6Colors.VicePink.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Section 1: Local Saved Places (always shown on top when matched!)
                if (savedMatches.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Gta6Colors.VicePink.copy(alpha = 0.14f))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "★ 我的收藏",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = Gta6Colors.VicePinkBright
                        )
                        Text(
                            text = "${savedMatches.size} 項",
                            style = MaterialTheme.typography.labelSmall,
                            color = Gta6Colors.TextSecondary
                        )
                    }
                    HorizontalDivider(color = Gta6Colors.HudDivider)

                    savedMatches.forEachIndexed { idx, blip ->
                        if (idx > 0) HorizontalDivider(color = Gta6Colors.HudDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dismissKeyboard()
                                    onSelectSavedBlip(blip)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Gta6BlipGlyphIcon(
                                type = blip.type,
                                tint = Gta6Colors.VicePink,
                                size = 24.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = blip.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Black),
                                        color = Gta6Colors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Text(
                                        text = "★ 收藏",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Gta6Colors.SpecialGold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Gta6Colors.SpecialGold.copy(alpha = 0.16f))
                                            .border(0.6.dp, Gta6Colors.SpecialGold.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                if (blip.subtitle.isNotBlank()) {
                                    Text(
                                        text = blip.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Gta6Colors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Section 2: Google Places Autocomplete Predictions (below saved matches; identical styling!)
                if (predictions.isNotEmpty()) {
                    if (savedMatches.isNotEmpty()) {
                        HorizontalDivider(color = Gta6Colors.HudDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Gta6Colors.HudBgElevated.copy(alpha = 0.7f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "GOOGLE PLACES 建議",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Gta6Colors.TextSecondary
                            )
                        }
                        HorizontalDivider(color = Gta6Colors.HudDivider)
                    }
                    predictions.take(5).forEachIndexed { idx, pred ->
                        if (idx > 0) HorizontalDivider(color = Gta6Colors.HudDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dismissKeyboard()
                                    onSelectPrediction(pred)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Gta6BlipGlyphIcon(
                                type = Gta6BlipType.CUSTOM_WAYPOINT,
                                tint = Gta6Colors.VicePink,
                                size = 16.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pred.primaryText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Gta6Colors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (pred.secondaryText.isNotBlank()) {
                                    Text(
                                        text = pred.secondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Gta6Colors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (showRecentSearches) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        onPredictionsBoundsChanged(coords.boundsInRoot())
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(Gta6Colors.HudBgDeep)
                    .border(1.dp, Gta6Colors.VicePink.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
            ) {
                // Header strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Gta6Colors.VicePink.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "RECENT // 最近搜尋",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = Gta6Colors.VicePinkBright
                    )
                    Text(
                        text = "${recentSearches.size} 項",
                        style = MaterialTheme.typography.labelSmall,
                        color = Gta6Colors.TextSecondary
                    )
                }
                HorizontalDivider(color = Gta6Colors.HudDivider)

                // Scrollable recent entries (max 8)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 288.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    recentSearches.take(8).forEachIndexed { idx, entry ->
                        if (idx > 0) HorizontalDivider(color = Gta6Colors.HudDivider)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    dismissKeyboard()
                                    onSelectRecentSearch(entry)
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Gta6SearchGlyph(
                                tint = Gta6Colors.VicePink,
                                size = 15.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.primaryText,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Gta6Colors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.secondaryText.isNotBlank()) {
                                    Text(
                                        text = entry.secondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Gta6Colors.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Clear History action
                HorizontalDivider(color = Gta6Colors.HudDivider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Gta6Colors.HudBgElevated.copy(alpha = 0.7f))
                        .clickable { onClearRecentSearches() }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "清除搜尋記錄",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Gta6Colors.VicePinkBright
                    )
                }
            }
        }
    }
}
