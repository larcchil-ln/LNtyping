package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ColorSwatches
import com.example.model.TypewriterFont
import com.example.share.EditorialPageTemplate
import com.example.share.PageDesignConfig
import com.example.share.PageSizePreset
import com.example.share.QuoteAlignment
import com.example.share.QuoteAspectRatio
import com.example.share.QuoteDesignConfig
import com.example.share.QuoteTemplate
import com.example.share.ShareBackgroundTheme
import com.example.share.ShareFrameTheme
import com.example.share.VerticalPosition
import kotlin.math.roundToInt

@Composable
fun QuoteTemplatesStrip(
    selected: QuoteTemplate,
    accentColor: Color,
    onSelect: (QuoteTemplate) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        QuoteTemplate.entries.forEach { t ->
            val isSelected = t == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.7.dp,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .width(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(t) },
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(t.bgHex))
                            .border(0.6.dp, Color(t.accentHex).copy(alpha = 0.45f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Aa",
                            color = Color(t.textHex),
                            fontFamily = t.font.toFontFamily(),
                            fontSize = 15.sp,
                        )
                    }
                    Text(
                        text = t.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun PageTemplatesStrip(
    selected: EditorialPageTemplate,
    accentColor: Color,
    onSelect: (EditorialPageTemplate) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        EditorialPageTemplate.entries.forEach { t ->
            val isSelected = t == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.7.dp,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .width(136.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(t) },
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(t.outerBgHex))
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 28.dp, height = 36.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(t.paperBgHex))
                                .border(0.6.dp, Color(t.accentHex).copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Aa",
                                color = Color(t.inkHex),
                                fontFamily = t.font.toFontFamily(),
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Text(
                        text = t.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = t.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun QuoteCustomizationPanel(
    config: QuoteDesignConfig,
    accentColor: Color,
    onChange: ((QuoteDesignConfig) -> QuoteDesignConfig) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        MiniLabel("Aspect Ratio")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuoteAspectRatio.entries.forEach { ratio ->
                FilterChip(
                    selected = config.aspectRatio == ratio,
                    onClick = { onChange { it.copy(aspectRatio = ratio) } },
                    label = { Text(ratio.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.2f),
                        selectedLabelColor = accentColor,
                    ),
                )
            }
        }
        if (config.aspectRatio == QuoteAspectRatio.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CompactSlider(
                    label = "W Ratio",
                    valueText = "${config.customWidthRatio.roundToInt()}",
                    value = config.customWidthRatio,
                    range = 1f..16f,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                ) { v -> onChange { it.copy(customWidthRatio = v) } }
                CompactSlider(
                    label = "H Ratio",
                    valueText = "${config.customHeightRatio.roundToInt()}",
                    value = config.customHeightRatio,
                    range = 1f..16f,
                    accentColor = accentColor,
                    modifier = Modifier.weight(1f),
                ) { v -> onChange { it.copy(customHeightRatio = v) } }
            }
        }

        OutlinedTextField(
            value = config.quoteText,
            onValueChange = { txt -> onChange { it.copy(quoteText = txt) } },
            label = { Text("Quote Text") },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = config.authorName,
                onValueChange = { a -> onChange { it.copy(authorName = a) } },
                label = { Text("Author") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = config.dateText,
                onValueChange = { d -> onChange { it.copy(dateText = d) } },
                label = { Text("Date") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }

        MiniLabel("Font Family")
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TypewriterFont.entries.forEach { f ->
                FilterChip(
                    selected = config.font == f,
                    onClick = { onChange { it.copy(font = f) } },
                    label = { Text(f.displayName.substringBefore(" "), fontFamily = f.toFontFamily()) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accentColor.copy(alpha = 0.2f),
                        selectedLabelColor = accentColor,
                    ),
                )
            }
        }

        AlignmentRow(
            selected = config.alignment,
            accentColor = accentColor,
            onSelect = { a -> onChange { it.copy(alignment = a) } },
        )

        CompactSlider("Font Size", "${config.fontSizeSp.roundToInt()} sp", config.fontSizeSp, 20f..64f, accentColor) { v ->
            onChange { it.copy(fontSizeSp = v) }
        }
        CompactSlider("Line Spacing", String.format("%.2fx", config.lineSpacingMultiplier), config.lineSpacingMultiplier, 1.15f..2.1f, accentColor) { v ->
            onChange { it.copy(lineSpacingMultiplier = v) }
        }
        CompactSlider("Margins", "${(config.marginPercent * 100).roundToInt()}%", config.marginPercent, 0.06f..0.20f, accentColor) { v ->
            onChange { it.copy(marginPercent = v) }
        }

        MiniLabel("Background Color")
        MiniColorRow(ColorSwatches.paperOptions + ColorSwatches.backgroundOptions.take(3), config.bgColorHex, accentColor) { hex ->
            onChange { it.copy(bgColorHex = hex) }
        }
        MiniLabel("Backdrop Theme")
        BackgroundThemeStrip(config.backgroundTheme, accentColor) { theme ->
            onChange { it.copy(backgroundTheme = theme) }
        }
        MiniLabel("Frame Theme")
        FrameThemeStrip(config.frameTheme, accentColor) { frame ->
            onChange { it.copy(frameTheme = frame) }
        }
        MiniLabel("Text Color")
        MiniColorRow(ColorSwatches.inkOptions, config.textColorHex, accentColor) { hex ->
            onChange { it.copy(textColorHex = hex) }
        }

        CompactToggle("Bold Weight", config.boldWeight, accentColor) { v -> onChange { it.copy(boldWeight = v) } }
        CompactToggle("Paper Texture", config.showPaperTexture, accentColor) { v -> onChange { it.copy(showPaperTexture = v) } }
        CompactToggle("Show Date", config.showDate, accentColor) { v -> onChange { it.copy(showDate = v) } }
        CompactToggle("LNtyping Branding", config.showBranding, accentColor) { v -> onChange { it.copy(showBranding = v) } }
    }
}

@Composable
fun PageCustomizationPanel(
    config: PageDesignConfig,
    section: Int, // 0=Paper, 1=Type, 2=Layout, 3=Meta
    accentColor: Color,
    onChange: ((PageDesignConfig) -> PageDesignConfig) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        when (section) {
            0 -> {
                MiniLabel("Backdrop Theme")
                BackgroundThemeStrip(config.backgroundTheme, accentColor) { theme ->
                    onChange { it.copy(backgroundTheme = theme) }
                }
                MiniLabel("Frame Theme")
                FrameThemeStrip(config.frameTheme, accentColor) { frame ->
                    onChange { it.copy(frameTheme = frame) }
                }
                MiniLabel("Paper Color")
                MiniColorRow(ColorSwatches.paperOptions, config.paperColorHex, accentColor) { hex ->
                    onChange { it.copy(paperColorHex = hex, outerBgHex = if (it.template.isCinematicSurround) it.outerBgHex else hex) }
                }
                CompactToggle("Paper Texture", config.showTexture, accentColor) { v -> onChange { it.copy(showTexture = v) } }
                CompactSlider("Paper Brightness", "${(config.paperBrightness * 100).roundToInt()}%", config.paperBrightness, 0.7f..1.15f, accentColor) { v ->
                    onChange { it.copy(paperBrightness = v) }
                }
                CompactSlider("Grain Intensity", "${(config.grainIntensity * 100).roundToInt()}%", config.grainIntensity, 0f..0.7f, accentColor) { v ->
                    onChange { it.copy(grainIntensity = v) }
                }
            }
            1 -> {
                MiniLabel("Font Family")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TypewriterFont.entries.forEach { f ->
                        FilterChip(
                            selected = config.font == f,
                            onClick = { onChange { it.copy(font = f) } },
                            label = { Text(f.displayName.substringBefore(" "), fontFamily = f.toFontFamily()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor,
                            ),
                        )
                    }
                }
                AlignmentRow(config.alignment, accentColor) { a -> onChange { it.copy(alignment = a) } }
                val effectiveTitleAlign = config.titleAlignment ?: if (config.template in setOf(
                        EditorialPageTemplate.ACADEMIC_PAPER,
                        EditorialPageTemplate.VINTAGE_LETTER,
                        EditorialPageTemplate.SOFT_AESTHETIC,
                        EditorialPageTemplate.MIDNIGHT_MANUSCRIPT,
                    )
                ) QuoteAlignment.CENTER else QuoteAlignment.LEFT
                AlignmentRow(
                    selected = effectiveTitleAlign,
                    accentColor = accentColor,
                    label = "Title",
                ) { a -> onChange { it.copy(titleAlignment = a) } }
                CompactSlider("Font Size", "${config.fontSizePx.roundToInt()} px", config.fontSizePx, 18f..46f, accentColor) { v ->
                    onChange { it.copy(fontSizePx = v) }
                }
                CompactSlider("Line Height", String.format("%.2fx", config.lineHeightMultiplier), config.lineHeightMultiplier, 1.2f..2.15f, accentColor) { v ->
                    onChange { it.copy(lineHeightMultiplier = v) }
                }
                CompactSlider("Letter Spacing", String.format("%.2f", config.letterSpacingEm), config.letterSpacingEm, -0.02f..0.12f, accentColor) { v ->
                    onChange { it.copy(letterSpacingEm = v) }
                }
                MiniLabel("Text Color")
                MiniColorRow(ColorSwatches.inkOptions, config.inkColorHex, accentColor) { hex ->
                    onChange { it.copy(inkColorHex = hex) }
                }
                CompactToggle("Bold Weight", config.boldWeight, accentColor) { v -> onChange { it.copy(boldWeight = v) } }
            }
            2 -> {
                MiniLabel("Page Size Preset")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PageSizePreset.entries.forEach { ps ->
                        FilterChip(
                            selected = config.pageSize == ps,
                            onClick = { onChange { it.copy(pageSize = ps) } },
                            label = { Text(ps.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor,
                            ),
                        )
                    }
                }
                if (config.pageSize == PageSizePreset.CUSTOM) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompactSlider("Width", "${config.customWidthPx}px", config.customWidthPx.toFloat(), 720f..2200f, accentColor, Modifier.weight(1f)) { v ->
                            onChange { it.copy(customWidthPx = v.roundToInt()) }
                        }
                        CompactSlider("Height", "${config.customHeightPx}px", config.customHeightPx.toFloat(), 720f..2800f, accentColor, Modifier.weight(1f)) { v ->
                            onChange { it.copy(customHeightPx = v.roundToInt()) }
                        }
                    }
                }
                MiniLabel("Vertical Text Position")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VerticalPosition.entries.forEach { pos ->
                        FilterChip(
                            selected = config.verticalPosition == pos,
                            onClick = { onChange { it.copy(verticalPosition = pos) } },
                            label = { Text(pos.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = accentColor,
                            ),
                        )
                    }
                }
                CompactSlider("Page Margins", "${(config.marginFraction * 100).roundToInt()}%", config.marginFraction, 0.06f..0.18f, accentColor) { v ->
                    onChange { it.copy(marginFraction = v) }
                }
                CompactSlider("Header Spacing", "${config.headerSpacingPx.roundToInt()} px", config.headerSpacingPx, 12f..96f, accentColor) { v ->
                    onChange { it.copy(headerSpacingPx = v) }
                }
                CompactSlider("Footer Spacing", "${config.footerSpacingPx.roundToInt()} px", config.footerSpacingPx, 12f..84f, accentColor) { v ->
                    onChange { it.copy(footerSpacingPx = v) }
                }
            }
            else -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = config.title,
                        onValueChange = { t -> onChange { it.copy(title = t) } },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = config.author,
                        onValueChange = { a -> onChange { it.copy(author = a) } },
                        label = { Text("Author") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = config.dateText,
                    onValueChange = { d -> onChange { it.copy(dateText = d) } },
                    label = { Text("Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                CompactToggle("Show Title", config.showTitle, accentColor) { v -> onChange { it.copy(showTitle = v) } }
                CompactToggle("Show Author", config.showAuthor, accentColor) { v -> onChange { it.copy(showAuthor = v) } }
                CompactToggle("Show Date", config.showDate, accentColor) { v -> onChange { it.copy(showDate = v) } }
                CompactToggle("Page Numbers", config.showPageNumber, accentColor) { v -> onChange { it.copy(showPageNumber = v) } }
                CompactToggle("LNtyping Branding", config.showBranding, accentColor) { v -> onChange { it.copy(showBranding = v) } }
                CompactToggle("Minimal Border Frame", config.showBorder, accentColor) { v -> onChange { it.copy(showBorder = v) } }
                CompactToggle("Accent Separator", config.showSeparator, accentColor) { v -> onChange { it.copy(showSeparator = v) } }
                CompactToggle("Header Line", config.showHeaderLine, accentColor) { v -> onChange { it.copy(showHeaderLine = v) } }
                CompactToggle("Footer Line", config.showFooterLine, accentColor) { v -> onChange { it.copy(showFooterLine = v) } }
            }
        }
    }
}

@Composable
private fun AlignmentRow(
    selected: QuoteAlignment,
    accentColor: Color,
    label: String = "Align",
    onSelect: (QuoteAlignment) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(6.dp))
        listOf(
            QuoteAlignment.LEFT to Icons.Default.FormatAlignLeft,
            QuoteAlignment.CENTER to Icons.Default.FormatAlignCenter,
            QuoteAlignment.RIGHT to Icons.Default.FormatAlignRight,
        ).forEach { (align, icon) ->
            val isSelected = align == selected
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(if (isSelected) 1.dp else 0.5.dp, if (isSelected) accentColor else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable { onSelect(align) },
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = align.label, tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun MiniColorRow(
    options: List<Pair<String, Long>>,
    selectedHex: Long,
    accentColor: Color,
    onSelect: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        options.forEach { (name, hex) ->
            val isSelected = hex == selectedHex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) accentColor else MaterialTheme.colorScheme.outline, CircleShape)
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center,
            ) {
                if (isSelected) {
                    Icon(Icons.Default.Check, contentDescription = name, tint = accentColor, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
            modifier = Modifier.height(34.dp),
        )
    }
}

@Composable
private fun CompactToggle(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1A1610), checkedTrackColor = accentColor),
        )
    }
}

@Composable
fun BackgroundThemeStrip(
    selected: ShareBackgroundTheme,
    accentColor: Color,
    onSelect: (ShareBackgroundTheme) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShareBackgroundTheme.entries.forEach { theme ->
            val isSelected = theme == selected
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 0.7.dp,
                    color = if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .width(92.dp)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(theme) }
                    .testTag("backdrop_theme_${theme.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(theme.topHex), Color(theme.bottomHex)),
                                ),
                            )
                            .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = theme.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun FrameThemeStrip(
    selected: ShareFrameTheme,
    accentColor: Color,
    onSelect: (ShareFrameTheme) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ShareFrameTheme.entries.forEach { frame ->
            val isSelected = frame == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(frame) },
                label = {
                    Text(
                        text = frame.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = 0.22f),
                    selectedLabelColor = accentColor,
                    selectedLeadingIconColor = accentColor,
                ),
                modifier = Modifier.testTag("frame_theme_${frame.id}"),
            )
        }
    }
}

@Composable
private fun MiniLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = 1.4.sp,
    )
}
