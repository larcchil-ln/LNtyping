package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatAlignLeft
import androidx.compose.material.icons.filled.FormatAlignRight
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.EditorTextAlignment
import com.example.model.TitleStyle
import com.example.model.TypewriterFont
import kotlin.math.roundToInt

private val titleColors = listOf(
    0L, 0xFF231F1A, 0xFFF5EFE0, 0xFF2C4A7C, 0xFF7A4A2E,
    0xFFA8332A, 0xFFC89B3C, 0xFF2E6B47, 0xFF6A3D80, 0xFF1F6E73,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitleStyleSheet(
    title: String,
    style: TitleStyle,
    alignment: EditorTextAlignment,
    accentColor: Color,
    onTitleChange: (String) -> Unit,
    onStyleChange: (TitleStyle) -> Unit,
    onAlignmentChange: (EditorTextAlignment) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Local copy so the text cursor does not jump while the title is saved.
    var text by remember { mutableStateOf(if (title == "Untitled Draft") "" else title) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onDelete) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
                Text("Judul", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onDismiss) { Text("Selesai", color = accentColor) }
            }
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it.replace("\n", " ")
                    onTitleChange(text)
                },
                placeholder = { Text("Untitled Draft") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("title_sheet_input"),
            )

            Text("UKURAN  ${style.sizePercent}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = style.sizePercent.toFloat(),
                onValueChange = { onStyleChange(style.copy(sizePercent = it.roundToInt())) },
                valueRange = 100f..260f,
            )
            Text("JARAK HURUF  ${style.spacingPercent}%", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = style.spacingPercent.toFloat(),
                onValueChange = { onStyleChange(style.copy(spacingPercent = it.roundToInt())) },
                valueRange = 0f..40f,
            )

            Text("PERATAAN & GAYA", style = MaterialTheme.typography.labelMedium)
            val color = MaterialTheme.colorScheme.onSurface
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf(
                    EditorTextAlignment.LEFT to Icons.Default.FormatAlignLeft,
                    EditorTextAlignment.CENTER to Icons.Default.FormatAlignCenter,
                    EditorTextAlignment.RIGHT to Icons.Default.FormatAlignRight,
                ).forEach { (align, icon) ->
                    ToolButton(
                        EditorTool("Judul rata ${align.label}", icon, active = alignment == align) {
                            onAlignmentChange(align)
                        },
                        color, accentColor, Modifier.weight(1f),
                    )
                }
                listOf(
                    EditorTool("Judul tebal", Icons.Default.FormatBold, active = style.bold) {
                        onStyleChange(style.copy(bold = !style.bold))
                    },
                    EditorTool("Judul miring", Icons.Default.FormatItalic, active = style.italic) {
                        onStyleChange(style.copy(italic = !style.italic))
                    },
                    EditorTool("Judul garis bawah", Icons.Default.FormatUnderlined, active = style.underline) {
                        onStyleChange(style.copy(underline = !style.underline))
                    },
                ).forEach { ToolButton(it, color, accentColor, Modifier.weight(1f)) }
            }

            Text("FONT", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = style.fontId.isEmpty(),
                    onClick = { onStyleChange(style.copy(fontId = "")) },
                    label = { Text("Sama seperti surat") },
                )
                TypewriterFont.entries.forEach { font ->
                    val family = remember(font) { font.toFontFamily() }
                    FilterChip(
                        selected = style.fontId == font.id,
                        onClick = { onStyleChange(style.copy(fontId = font.id)) },
                        label = { Text(font.displayName, fontFamily = family) },
                    )
                }
            }

            Text("WARNA", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                titleColors.forEach { hex ->
                    val selected = style.colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (hex == 0L) MaterialTheme.colorScheme.surfaceVariant else Color(hex))
                            .border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) accentColor else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            )
                            .clickable(onClickLabel = "Warna judul") { onStyleChange(style.copy(colorHex = hex)) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (hex == 0L) Text("A")
                    }
                }
            }
        }
    }
}
