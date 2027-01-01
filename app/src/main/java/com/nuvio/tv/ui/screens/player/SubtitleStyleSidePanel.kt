@file:OptIn(ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.player

import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.ui.util.keepLtr

import androidx.compose.foundation.background
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.data.local.SubtitleStyleSettings
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R

private val StyleCardWidth = 220.dp
private val StyleCardHeight = 102.dp
private val StyleCardGap = NuvioTheme.spacing.md
private val StyleGridWidth = (StyleCardWidth * 3) + (StyleCardGap * 2)

@Composable
internal fun SubtitleStyleSidePanel(
    subtitleStyle: SubtitleStyleSettings,
    onEvent: (PlayerEvent) -> Unit,
    modifier: Modifier = Modifier,
    isStyleDisabledByLibass: Boolean = false,
    isEditingHdrStyle: Boolean = false
) {
    val firstItemFocusRequester = remember { FocusRequester() }
    val dispatchStyleEvent: (PlayerEvent) -> Unit = { event ->
        if (!isStyleDisabledByLibass) {
            onEvent(event)
        }
    }
    val contentModifier = if (isStyleDisabledByLibass) Modifier.alpha(0.35f) else Modifier

    LaunchedEffect(Unit) {
        if (!isStyleDisabledByLibass) {
            kotlinx.coroutines.delay(100)
            try {
                firstItemFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    Column(
        modifier = modifier
            .width(760.dp)
            .height(412.dp)
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(Color(0xFF101010))
            .then(if (isStyleDisabledByLibass) Modifier.focusProperties { canFocus = false } else Modifier)
            .padding(start = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.lg, top = 16.dp, bottom = 10.dp)
    ) {
        // Netflix-style live preview & quick Size/Style pills (matching reference TV UI)
        val previewBgColor = Color(subtitleStyle.backgroundColor)
        val previewTextColor = Color(subtitleStyle.textColor)
        val previewFontSp = when {
            subtitleStyle.size <= 88 -> 16f
            subtitleStyle.size >= 115 -> 24f
            else -> 20f
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(previewBgColor)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "Your subtitles will look like this",
                    color = previewTextColor,
                    fontSize = androidx.compose.ui.unit.TextUnit(previewFontSp, androidx.compose.ui.unit.TextUnitType.Sp),
                    fontWeight = if (subtitleStyle.bold) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleMedium.copy(
                        shadow = if (subtitleStyle.outlineEnabled) {
                            androidx.compose.ui.graphics.Shadow(
                                color = Color(subtitleStyle.outlineColor).copy(alpha = 0.9f),
                                offset = androidx.compose.ui.geometry.Offset(1f, 2f),
                                blurRadius = 4f
                            )
                        } else null
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .width(StyleGridWidth)
                .align(Alignment.CenterHorizontally)
                .padding(bottom = 10.dp)
                .then(contentModifier),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Size quick pills: Small (85%), Medium (100%), Large (125%)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val sizeLabel = when {
                    subtitleStyle.size <= 88 -> "Small"
                    subtitleStyle.size >= 115 -> "Large"
                    else -> "Medium"
                }
                Text(
                    text = "Size: $sizeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(85 to 12f, 100 to 15f, 125 to 18f).forEach { (pct, fontSp) ->
                        val isSelected = when (pct) {
                            85 -> subtitleStyle.size <= 88
                            125 -> subtitleStyle.size >= 115
                            else -> subtitleStyle.size in 89..114
                        }
                        Card(
                            onClick = { dispatchStyleEvent(PlayerEvent.OnSetSubtitleSize(pct)) },
                            colors = CardDefaults.colors(
                                containerColor = if (isSelected) Color.White else Color.White.copy(alpha = 0.14f),
                                focusedContainerColor = Color.White,
                                contentColor = if (isSelected) Color.Black else Color.White,
                                focusedContentColor = Color.Black
                            ),
                            shape = CardDefaults.shape(RoundedCornerShape(50))
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(30.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Aa",
                                    fontSize = androidx.compose.ui.unit.TextUnit(fontSp, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Style quick pills: Drop Shadow, Black Box, Yellow/Black, White Box
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val isDropShadow = Color(subtitleStyle.backgroundColor).alpha == 0f
                val isYellowOnBlack = Color(subtitleStyle.textColor).copy(alpha = 1f) == Color.Yellow
                val isWhiteBox = Color(subtitleStyle.backgroundColor).copy(alpha = 1f) == Color.White
                val styleName = when {
                    isWhiteBox -> "White Box"
                    isYellowOnBlack -> "Yellow"
                    !isDropShadow -> "Black Box"
                    else -> "Drop Shadow"
                }
                Text(
                    text = "Style: $styleName",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    data class QuickSubStyle(
                        val selected: Boolean,
                        val pillBg: Color,
                        val pillFg: Color,
                        val textColor: Int,
                        val bgColor: Int,
                        val outline: Boolean
                    )
                    val quickStyles = listOf(
                        QuickSubStyle(
                            selected = isDropShadow,
                            pillBg = Color.White.copy(alpha = 0.22f),
                            pillFg = Color.White,
                            textColor = Color.White.toArgb(),
                            bgColor = Color.Transparent.toArgb(),
                            outline = true
                        ),
                        QuickSubStyle(
                            selected = !isDropShadow && !isYellowOnBlack && !isWhiteBox,
                            pillBg = Color.Black,
                            pillFg = Color.White,
                            textColor = Color.White.toArgb(),
                            bgColor = Color.Black.copy(alpha = 0.85f).toArgb(),
                            outline = false
                        ),
                        QuickSubStyle(
                            selected = isYellowOnBlack,
                            pillBg = Color.Black,
                            pillFg = Color.Yellow,
                            textColor = Color.Yellow.toArgb(),
                            bgColor = Color.Black.copy(alpha = 0.85f).toArgb(),
                            outline = false
                        ),
                        QuickSubStyle(
                            selected = isWhiteBox,
                            pillBg = Color.White,
                            pillFg = Color.Black,
                            textColor = Color.Black.toArgb(),
                            bgColor = Color.White.copy(alpha = 0.92f).toArgb(),
                            outline = false
                        )
                    )
                    quickStyles.forEach { preset ->
                        Card(
                            onClick = {
                                dispatchStyleEvent(PlayerEvent.OnSetSubtitleTextColor(preset.textColor))
                                dispatchStyleEvent(PlayerEvent.OnSetSubtitleBackgroundColor(preset.bgColor))
                                dispatchStyleEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(preset.outline))
                            },
                            colors = CardDefaults.colors(
                                containerColor = preset.pillBg,
                                focusedContainerColor = preset.pillBg,
                                contentColor = preset.pillFg,
                                focusedContentColor = preset.pillFg
                            ),
                            border = CardDefaults.border(
                                focusedBorder = androidx.tv.material3.Border(
                                    androidx.compose.foundation.BorderStroke(2.dp, Color.White),
                                    shape = RoundedCornerShape(50)
                                )
                            ),
                            shape = CardDefaults.shape(RoundedCornerShape(50))
                        ) {
                            Row(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(30.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (preset.selected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                }
                                Text(
                                    text = "Aa",
                                    fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier.width(StyleGridWidth),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.subtitle_style_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(contentModifier),
            horizontalArrangement = Arrangement.spacedBy(StyleCardGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                SubtitleStyleSection(
                    title = stringResource(R.string.subtitle_style_font_size),
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(StyleCardHeight)
                ) {
                    SubtitleStyleSettingRow {
                        SubtitleStyleStepperButton(
                            icon = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.cd_decrease),
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleSize(subtitleStyle.size - 10)) },
                            modifier = Modifier.focusRequester(firstItemFocusRequester)
                        )
                        SubtitleStyleValueDisplay(text = "${subtitleStyle.size}%")
                        SubtitleStyleStepperButton(
                            icon = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_increase),
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleSize(subtitleStyle.size + 10)) }
                        )
                    }
                }
                SubtitleStyleSection(
                    title = stringResource(R.string.subtitle_style_bold),
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(StyleCardHeight)
                ) {
                    SubtitleStyleSettingRow(label = stringResource(R.string.subtitle_style_weight)) {
                        SubtitleStyleToggleButton(
                            isEnabled = subtitleStyle.bold,
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleBold(!subtitleStyle.bold)) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                SubtitleStyleSection(
                    title = if (isEditingHdrStyle) {
                        stringResource(R.string.subtitle_style_text_color_hdr)
                    } else {
                        stringResource(R.string.subtitle_style_text_color)
                    },
                    centerContent = false,
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(140.dp)
                ) {
                    val currentAlphaPercent = (Color(subtitleStyle.textColor).alpha * 100f).roundToInt().coerceIn(0, 100)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                            SubtitleTextColorPresets.forEach { color ->
                                SubtitleStyleColorChip(
                                    color = color,
                                    isSelected = Color(subtitleStyle.textColor).copy(alpha = 1f).toArgb() == color.copy(alpha = 1f).toArgb(),
                                    onClick = {
                                        val currentAlpha = Color(subtitleStyle.textColor).alpha
                                        onEvent(PlayerEvent.OnSetSubtitleTextColor(color.copy(alpha = currentAlpha).toArgb()))
                                    }
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubtitleStyleStepperButton(
                                icon = Icons.Default.Remove,
                                contentDescription = stringResource(R.string.cd_decrease),
                                onClick = {
                                    val newAlpha = (currentAlphaPercent - 10).coerceAtLeast(0) / 100f
                                    onEvent(PlayerEvent.OnSetSubtitleTextColor(Color(subtitleStyle.textColor).copy(alpha = newAlpha).toArgb()))
                                }
                            )
                            SubtitleStyleValueDisplay(text = "$currentAlphaPercent%")
                            SubtitleStyleStepperButton(
                                icon = Icons.Default.Add,
                                contentDescription = stringResource(R.string.cd_increase),
                                onClick = {
                                    val newAlpha = (currentAlphaPercent + 10).coerceAtMost(100) / 100f
                                    onEvent(PlayerEvent.OnSetSubtitleTextColor(Color(subtitleStyle.textColor).copy(alpha = newAlpha).toArgb()))
                                }
                            )
                        }
                    }
                }
                if (isEditingHdrStyle) {
                    SubtitleStyleSection(
                        title = stringResource(R.string.subtitle_style_brightness_hdr),
                        modifier = Modifier
                            .width(StyleCardWidth)
                            .height(StyleCardHeight)
                    ) {
                        SubtitleStyleSettingRow {
                            SubtitleStyleStepperButton(
                                icon = Icons.Default.Remove,
                                onClick = {
                                    onEvent(PlayerEvent.OnSetSubtitleHdrBrightness(subtitleStyle.hdrBrightness - 10))
                                }
                            )
                            SubtitleStyleValueDisplay(text = "${subtitleStyle.hdrBrightness}%")
                            SubtitleStyleStepperButton(
                                icon = Icons.Default.Add,
                                onClick = {
                                    onEvent(PlayerEvent.OnSetSubtitleHdrBrightness(subtitleStyle.hdrBrightness + 10))
                                }
                            )
                        }
                    }
                }
                SubtitleStyleSection(
                    title = stringResource(R.string.subtitle_style_outline),
                    centerContent = false,
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(StyleCardHeight)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubtitleStyleToggleButton(
                                isEnabled = subtitleStyle.outlineEnabled,
                                onClick = { onEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(!subtitleStyle.outlineEnabled)) }
                            )
                            Text(
                                text = stringResource(R.string.subtitle_style_color),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                            SubtitleOutlineColorPresets.forEach { color ->
                                SubtitleStyleColorChip(
                                    color = color.copy(alpha = if (subtitleStyle.outlineEnabled) 1f else 0.35f),
                                    isSelected = subtitleStyle.outlineColor == color.toArgb(),
                                    onClick = {
                                        if (!subtitleStyle.outlineEnabled) {
                                            onEvent(PlayerEvent.OnSetSubtitleOutlineEnabled(true))
                                        }
                                        onEvent(PlayerEvent.OnSetSubtitleOutlineColor(color.toArgb()))
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                SubtitleStyleSection(
                    title = stringResource(R.string.subtitle_style_bottom_offset),
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(StyleCardHeight)
                ) {
                    SubtitleStyleSettingRow {
                        SubtitleStyleStepperButton(
                            icon = Icons.Default.Remove,
                            contentDescription = stringResource(R.string.cd_decrease),
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleVerticalOffset(subtitleStyle.verticalOffset - 5)) }
                        )
                        SubtitleStyleValueDisplay(text = subtitleStyle.verticalOffset.toString())
                        SubtitleStyleStepperButton(
                            icon = Icons.Default.Add,
                            contentDescription = stringResource(R.string.cd_increase),
                            onClick = { onEvent(PlayerEvent.OnSetSubtitleVerticalOffset(subtitleStyle.verticalOffset + 5)) }
                        )
                    }
                }
                SubtitleStyleSection(
                    title = stringResource(R.string.subtitle_style_defaults),
                    modifier = Modifier
                        .width(StyleCardWidth)
                        .height(StyleCardHeight)
                ) {
                    Card(
                        onClick = { onEvent(PlayerEvent.OnResetSubtitleDefaults) },
                        colors = CardDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.1f),
                            focusedContainerColor = Color.White.copy(alpha = 0.2f)
                        ),
                        shape = CardDefaults.shape(RoundedCornerShape(NuvioTheme.radii.md))
                    ) {
                        Text(
                            text = stringResource(R.string.subtitle_style_reset),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = NuvioTheme.spacing.lg, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtitleStyleSection(
    title: String,
    centerContent: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(NuvioTheme.spacing.md)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(if (centerContent) Alignment.CenterStart else Alignment.TopStart)
                .padding(top = 14.dp),
            contentAlignment = if (centerContent) Alignment.CenterStart else Alignment.TopStart
        ) {
            content()
        }
    }
}

@Composable
private fun SubtitleStyleSettingRow(
    label: String? = null,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (!label.isNullOrBlank()) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

@Composable
private fun SubtitleStyleStepperButton(
    icon: ImageVector,
    contentDescription: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(NuvioTheme.spacing.xxl),
        colors = IconButtonDefaults.colors(
            containerColor = Color.White.copy(alpha = 0.16f),
            focusedContainerColor = Color.White.copy(alpha = 0.28f),
            contentColor = Color.White,
            focusedContentColor = Color.White
        ),
        shape = IconButtonDefaults.shape(shape = RoundedCornerShape(10.dp))
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(NuvioTheme.spacing.lg))
    }
}

@Composable
private fun SubtitleStyleValueDisplay(text: String) {
    Box(
        modifier = Modifier
            .widthIn(min = 52.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.keepLtr(),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SubtitleStyleColorChip(
    color: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val isLight = (color.red + color.green + color.blue) / 3f > 0.5f
    var isFocused by remember { mutableStateOf(false) }
    val swatchLabel = stringResource(R.string.cd_color_swatch, panelSwatchColorLabel(color))

    val borderModifier = when {
        isFocused -> Modifier.border(NuvioTheme.focusRing.border(NuvioTheme.spacing.xxs), CircleShape)
        isSelected -> Modifier.border(NuvioTheme.spacing.xxs, Color.White, CircleShape)
        else -> Modifier
    }

    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(30.dp)
            .then(borderModifier)
            .clearAndSetSemantics {
                contentDescription = swatchLabel
                role = Role.RadioButton
                this.selected = isSelected
            }
            .onFocusChanged { isFocused = it.isFocused },
        colors = IconButtonDefaults.colors(
            containerColor = color,
            focusedContainerColor = color,
            contentColor = if (isLight) Color.Black else Color.White,
            focusedContentColor = if (isLight) Color.Black else Color.White
        ),
        shape = IconButtonDefaults.shape(shape = CircleShape)
    ) {
        if (isSelected) {
            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
        }
    }
}

@Composable
private fun SubtitleStyleToggleButton(
    isEnabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.semantics {
            role = Role.Switch
            toggleableState = if (isEnabled) ToggleableState.On else ToggleableState.Off
        },
        colors = CardDefaults.colors(
            containerColor = if (isEnabled) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
            focusedContainerColor = Color.White.copy(alpha = 0.28f)
        ),
        shape = CardDefaults.shape(RoundedCornerShape(10.dp))
    ) {
        Text(
            text = if (isEnabled) stringResource(R.string.subtitle_style_on) else stringResource(R.string.subtitle_style_off),
            style = MaterialTheme.typography.bodySmall,
            color = if (isEnabled) Color.White else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.padding(horizontal = NuvioTheme.spacing.md, vertical = 6.dp)
        )
    }
}

/** Accessible name for a colour swatch: its own RGB value, as that is the only colour
 *  description available on this panel (there are no per-colour name resources). */
private fun panelSwatchColorLabel(color: Color): String {
    val rgb = color.toArgb() and 0xFFFFFF
    return "#" + rgb.toString(16).padStart(6, '0').uppercase()
}
