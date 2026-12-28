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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ColorSwatches
import com.example.model.EditorTextAlignment
import com.example.model.TypewriterFont
import com.example.model.TypewriterPreset
import com.example.model.TypewriterSettings
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: TypewriterSettings,
    onDismiss: () -> Unit,
    onApplyPreset: (TypewriterPreset) -> Unit,
    onUpdateSettings: ((TypewriterSettings) -> TypewriterSettings) -> Unit,
    onTestSound: () -> Unit,
    onOpenShareStudio: () -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onExportTxt: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportPdf: () -> Unit,
    onImportTxt: () -> Unit,
    onCopyDocument: () -> Unit,
    onPrintDocument: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Style", "Type", "Studio", "Export", "Data")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.55f).dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Typewriter Studio",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 24.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "LNtyping V3.1",
                        style = MaterialTheme.typography.labelSmall,
                        color = settings.accentColor,
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text("Done", color = settings.accentColor)
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = settings.accentColor,
                indicator = { tabPositions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = settings.accentColor,
                    )
                },
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedTab == index) settings.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        modifier = Modifier.testTag("settings_tab_${title.lowercase()}"),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                when (selectedTab) {
                    0 -> StyleSettingsSection(settings, onApplyPreset, onUpdateSettings)
                    1 -> TypographySettingsSection(settings, onUpdateSettings)
                    2 -> StudioExperienceSection(settings, onUpdateSettings, onTestSound, { onDismiss(); onOpenWidgetStudio() })
                    4 -> BackupSection()
                    3 -> ExportSettingsSection(
                        settings = settings,
                        onOpenShareStudio = { onDismiss(); onOpenShareStudio() },
                        onExportTxt = { onDismiss(); onExportTxt() },
                        onExportMarkdown = { onDismiss(); onExportMarkdown() },
                        onExportPdf = { onDismiss(); onExportPdf() },
                        onImportTxt = { onDismiss(); onImportTxt() },
                        onCopyDocument = { onDismiss(); onCopyDocument() },
                        onPrintDocument = { onDismiss(); onPrintDocument() },
                    )
                }
            }
        }
    }
}

@Composable
private fun StyleSettingsSection(
    settings: TypewriterSettings,
    onApplyPreset: (TypewriterPreset) -> Unit,
    onUpdateSettings: ((TypewriterSettings) -> TypewriterSettings) -> Unit,
) {
    SectionLabel("Five Unified Themes")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TypewriterPreset.entries.forEach { preset ->
            val selected = settings.presetId == preset.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) settings.accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (selected) 1.3.dp else 0.7.dp,
                    color = if (selected) settings.accentColor else MaterialTheme.colorScheme.outline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onApplyPreset(preset) }
                    .testTag("preset_${preset.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(preset.backgroundColorHex))
                                .border(0.8.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 22.dp, height = 28.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(preset.paperColorHex)),
                            )
                        }
                        Column {
                            Text(preset.displayName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = if (preset.isDarkAppearance) "Dark studio desk" else "Light gallery desk",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (selected) {
                        Icon(Icons.Default.Check, "Selected", tint = settings.accentColor)
                    }
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    SectionLabel("Paper Color")
    ColorSwatchRow(ColorSwatches.paperOptions, settings.paperColorHex, settings.accentColor) { hex ->
        onUpdateSettings { it.copy(paperColorHex = hex, inkColorHex = ColorSwatches.inkForPaper(hex)) }
    }

    SectionLabel("Desk Background")
    ColorSwatchRow(ColorSwatches.backgroundOptions, settings.backgroundColorHex, settings.accentColor) { hex ->
        val r = ((hex shr 16) and 0xFF) / 255f
        val g = ((hex shr 8) and 0xFF) / 255f
        val b = (hex and 0xFF) / 255f
        val isDark = (0.299f * r + 0.587f * g + 0.114f * b) < 0.5f
        onUpdateSettings { it.copy(backgroundColorHex = hex, isDarkAppearance = isDark) }
    }
}

@Composable
private fun TypographySettingsSection(
    settings: TypewriterSettings,
    onUpdateSettings: ((TypewriterSettings) -> TypewriterSettings) -> Unit,
) {
    SectionLabel("Default Author Name (Share Studio)")
    OutlinedTextField(
        value = settings.defaultAuthorName,
        onValueChange = { author -> onUpdateSettings { it.copy(defaultAuthorName = author) } },
        singleLine = true,
        placeholder = { Text("Your name or pen name") },
        modifier = Modifier.fillMaxWidth(),
    )

    SectionLabel("Font Family")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TypewriterFont.entries.forEach { font ->
            val selected = settings.fontFamily == font
            val family = remember(font) { font.toFontFamily() }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) settings.accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(if (selected) 1.3.dp else 0.6.dp, if (selected) settings.accentColor else MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onUpdateSettings { it.copy(fontFamily = font) } },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(font.displayName, fontFamily = family, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                        Text(font.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) Icon(Icons.Default.Check, "Selected", tint = settings.accentColor)
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    LabeledSlider("Font Size", "${settings.fontSizeSp.roundToInt()} sp", settings.fontSizeSp, 13f..26f, settings.accentColor) { v ->
        onUpdateSettings { it.copy(fontSizeSp = v) }
    }
    LabeledSlider("Line Spacing", String.format("%.2fx", settings.lineSpacingMultiplier), settings.lineSpacingMultiplier, 1.2f..2.2f, settings.accentColor) { v ->
        onUpdateSettings { it.copy(lineSpacingMultiplier = v) }
    }
    LabeledSlider("Paper Width", "${settings.paperWidthDp.roundToInt()} dp", settings.paperWidthDp, 340f..900f, settings.accentColor) { v ->
        onUpdateSettings { it.copy(paperWidthDp = v) }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    AlignmentSelectorRow(
        label = "Body Text Alignment",
        selected = settings.textAlignment,
        accentColor = settings.accentColor,
        tagPrefix = "settings_body_align",
    ) { align ->
        onUpdateSettings { it.copy(textAlignment = align) }
    }

    AlignmentSelectorRow(
        label = "Title Alignment",
        selected = settings.titleAlignment,
        accentColor = settings.accentColor,
        tagPrefix = "settings_title_align",
    ) { align ->
        onUpdateSettings { it.copy(titleAlignment = align) }
    }
}

@Composable
private fun AlignmentSelectorRow(
    label: String,
    selected: EditorTextAlignment,
    accentColor: Color,
    tagPrefix: String,
    onSelect: (EditorTextAlignment) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(label)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                EditorTextAlignment.LEFT to Icons.Default.FormatAlignLeft,
                EditorTextAlignment.CENTER to Icons.Default.FormatAlignCenter,
                EditorTextAlignment.RIGHT to Icons.Default.FormatAlignRight,
            ).forEach { (align, icon) ->
                val isSelected = selected == align
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        if (isSelected) 1.3.dp else 0.6.dp,
                        if (isSelected) accentColor else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelect(align) }
                        .testTag("${tagPrefix}_${align.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = "$label ${align.label}",
                            tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = align.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioExperienceSection(
    settings: TypewriterSettings,
    onUpdateSettings: ((TypewriterSettings) -> TypewriterSettings) -> Unit,
    onTestSound: () -> Unit,
    onOpenWidgetStudio: () -> Unit,
) {
    ToggleRow("Mechanical Carriage Rail", "Sliding horizontal carriage synced to real cursor", settings.carriageEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(carriageEnabled = it) }
    }

    ToggleRow("Dynamic Golden Spotlight", "Soft radial illumination tracking the active caret", settings.spotlightEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(spotlightEnabled = it) }
    }

    if (settings.spotlightEnabled) {
        LabeledSlider("Spotlight Intensity", "${(settings.spotlightIntensity * 100).roundToInt()}%", settings.spotlightIntensity, 0.1f..0.85f, settings.accentColor) { v ->
            onUpdateSettings { it.copy(spotlightIntensity = v) }
        }
        LabeledSlider("Spotlight Radius", "${settings.spotlightSizeDp.roundToInt()} dp", settings.spotlightSizeDp, 140f..440f, settings.accentColor) { v ->
            onUpdateSettings { it.copy(spotlightSizeDp = v) }
        }
        LabeledSlider("Spotlight Warmth", "${(settings.spotlightWarmth * 100).roundToInt()}%", settings.spotlightWarmth, 0f..1f, settings.accentColor) { v ->
            onUpdateSettings { it.copy(spotlightWarmth = v) }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    ToggleRow("Garis buku", "Tulisan duduk di garis seperti buku tulis", settings.bookLinesEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(bookLinesEnabled = it) }
    }
    ToggleRow("Auto-Center Active Line", "Keep typing line comfortably centered in viewport", settings.autoCenterLineEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(autoCenterLineEnabled = it) }
    }
    ToggleRow("Mechanical Keypress Sound", "Offline synthesized key clacks & return bell", settings.typingSoundEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(typingSoundEnabled = it) }
    }
    if (settings.typingSoundEnabled) {
        TextButton(onClick = onTestSound) {
            Icon(Icons.Default.VolumeUp, null, tint = settings.accentColor, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Preview carriage bell", color = settings.accentColor)
        }
    }
    ToggleRow("Haptic Key Feedback", "Gentle tactile pulse on virtual typewriter keys", settings.hapticFeedbackEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(hapticFeedbackEnabled = it) }
    }
    ToggleRow("Typewriter Animation", "Subtle carriage impact feel on each keystroke", settings.typewriterAnimationEnabled, settings.accentColor) {
        onUpdateSettings { s -> s.copy(typewriterAnimationEnabled = it) }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    ExportActionTile(
        title = "Android Home Screen Widgets",
        subtitle = "Catatan vintage yang bisa diedit di home screen",
        icon = Icons.Default.Widgets,
        accentColor = settings.accentColor,
        onClick = onOpenWidgetStudio,
    )
}

@Composable
private fun ExportSettingsSection(
    settings: TypewriterSettings,
    onOpenShareStudio: () -> Unit,
    onExportTxt: () -> Unit,
    onExportMarkdown: () -> Unit,
    onExportPdf: () -> Unit,
    onImportTxt: () -> Unit,
    onCopyDocument: () -> Unit,
    onPrintDocument: () -> Unit,
) {
    SectionLabel("Visual Image Studio")
    ExportActionTile(
        title = "Open Share Studio",
        subtitle = "Quote cards (10 templates) & full multi-page Editorial Engine (10 templates)",
        icon = Icons.Default.Share,
        accentColor = settings.accentColor,
        onClick = onOpenShareStudio,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    SectionLabel("Document Files")
    ExportActionTile(stringResource(R.string.export_txt), "Plain text preserving all line breaks", Icons.Default.Description, settings.accentColor, onExportTxt)
    ExportActionTile(stringResource(R.string.export_md), "Markdown document with title heading", Icons.Default.FileDownload, settings.accentColor, onExportMarkdown)
    ExportActionTile(stringResource(R.string.export_pdf), "Styled multi-page PDF matching your paper & font", Icons.Default.FileDownload, settings.accentColor, onExportPdf)
    ExportActionTile(stringResource(R.string.import_txt), "PDF, Word, Excel, PowerPoint, ODT, RTF, HTML, TXT", Icons.Default.FileUpload, settings.accentColor, onImportTxt)
    ExportActionTile(stringResource(R.string.copy_document), "Copy full draft text to your clipboard", Icons.Default.ContentCopy, settings.accentColor, onCopyDocument)
    ExportActionTile(stringResource(R.string.print_document), "Send formatted typewriter pages to any printer", Icons.Default.Print, settings.accentColor, onPrintDocument)
}

@Composable
private fun ExportActionTile(title: String, subtitle: String, icon: ImageVector, accentColor: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(10.dp), color = accentColor.copy(alpha = 0.14f), modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = accentColor, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.6.sp)
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, accentColor: Color, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().clickable { onCheckedChange(!checked) }.padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1A1610), checkedTrackColor = accentColor))
    }
}

@Composable
private fun LabeledSlider(label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>, accentColor: Color, onValueChange: (Float) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = accentColor)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onValueChange, valueRange = range, colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor))
    }
}

@Composable
private fun ColorSwatchRow(options: List<Pair<String, Long>>, selectedHex: Long, accentColor: Color, onSelect: (Long) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        options.forEach { (name, hex) ->
            val selected = hex == selectedHex
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(12.dp)).clickable { onSelect(hex) }.padding(4.dp),
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(hex)).border(if (selected) 2.5.dp else 1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(Icons.Default.Check, "Selected $name", tint = accentColor, modifier = Modifier.size(18.dp))
                }
                Text(name.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
