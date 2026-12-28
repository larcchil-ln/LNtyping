package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.util.ImageLayout
import com.example.util.RichAttachment
import kotlin.math.roundToInt

/** One button of the writing toolbar: an icon, or a short text label. */
data class EditorTool(
    val description: String,
    val icon: ImageVector? = null,
    val label: String = "",
    val active: Boolean = false,
    val enabled: Boolean = true,
    val tag: String = description,
    val onClick: () -> Unit,
)

@Composable
fun ToolButton(tool: EditorTool, color: Color, accent: Color, modifier: Modifier = Modifier) {
    val tint = when {
        !tool.enabled -> color.copy(alpha = 0.3f)
        tool.active -> accent
        else -> color.copy(alpha = 0.85f)
    }
    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (tool.active) accent.copy(alpha = 0.2f) else Color.Transparent)
            .clickable(enabled = tool.enabled, onClickLabel = tool.description, onClick = tool.onClick)
            .testTag(tool.tag),
        contentAlignment = Alignment.Center,
    ) {
        if (tool.icon != null) {
            Icon(tool.icon, tool.description, tint = tint, modifier = Modifier.size(20.dp))
        } else {
            Text(tool.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = tint)
        }
    }
}

/** Toolbar without sideways scrolling: fixed actions and tabs on top, the open group below. */
@Composable
fun ToolGroups(
    fixed: List<EditorTool>,
    groups: List<Pair<String, List<EditorTool>>>,
    color: Color,
    accent: Color,
) {
    var open by remember { mutableStateOf(0) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            fixed.forEach { ToolButton(it, color, accent, Modifier.weight(1f)) }
            groups.forEachIndexed { index, group ->
                ToolButton(
                    EditorTool(group.first, label = group.first, active = open == index, tag = "tool_group_$index") {
                        open = if (open == index) -1 else index
                    },
                    color,
                    accent,
                    Modifier.weight(1.2f),
                )
            }
        }
        groups.getOrNull(open)?.let { group ->
            Row(modifier = Modifier.fillMaxWidth()) {
                group.second.forEach { ToolButton(it, color, accent, Modifier.weight(1f)) }
            }
        }
    }
}

/** Contextual bar shown while text or an image is selected. */
@Composable
fun ContextBar(tools: List<EditorTool>, background: Color, color: Color, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = background,
        shadowElevation = 6.dp,
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
    ) {
        // Two rows once the tools no longer fit comfortably in one.
        androidx.compose.foundation.layout.Column(modifier = Modifier.padding(horizontal = 4.dp)) {
            tools.chunked(if (tools.size > 8) (tools.size + 1) / 2 else 8).forEach { line ->
                Row(Modifier.fillMaxWidth()) {
                    line.forEach { ToolButton(it, color, accent, Modifier.weight(1f)) }
                }
            }
        }
    }
}

private fun cropRatio(item: RichAttachment, natural: Float): Float = when (item.layout.crop) {
    1 -> 1f
    2 -> 4f / 3f
    3 -> 16f / 9f
    else -> natural
}

/** Width / height of each image as stored on disk. */
@Composable
fun rememberImageRatios(items: List<RichAttachment>): List<Float> {
    val paths = items.map { it.path }
    return remember(paths) {
        paths.map { path ->
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, options)
            if (options.outWidth > 0 && options.outHeight > 0) {
                options.outWidth.toFloat() / options.outHeight
            } else {
                1.5f
            }
        }
    }
}

/** Top (dp) and height (dp) of every image; unplaced images stack below the text. */
fun imageSlots(
    items: List<RichAttachment>,
    ratios: List<Float>,
    pageWidthDp: Float,
    textHeightDp: Float,
): List<Pair<Float, Float>> {
    var next = textHeightDp + 12f
    return items.mapIndexed { i, item ->
        val height = pageWidthDp * item.layout.width / cropRatio(item, ratios.getOrElse(i) { 1.5f })
        val top = item.layout.y?.toFloat() ?: next.also { next += height + 12f }
        top to height
    }
}

/** Images floating on the paper. Tap to select, then drag anywhere. */
@Composable
fun FloatingImages(
    items: List<RichAttachment>,
    slots: List<Pair<Float, Float>>,
    pageWidthDp: Float,
    selected: Int,
    accent: Color,
    onSelect: (Int) -> Unit,
    onMove: (RichAttachment, ImageLayout) -> Unit,
) {
    val density = LocalDensity.current.density
    items.forEachIndexed { index, item ->
        key(index, item.path) {
            val (top, height) = slots.getOrElse(index) { 0f to 100f }
            var dragX by remember(item.rawToken) { mutableStateOf(0f) }
            var dragY by remember(item.rawToken) { mutableStateOf(0f) }
            val latestItem by rememberUpdatedState(item)
            val latestTop by rememberUpdatedState(top)
            val latestMove by rememberUpdatedState(onMove)
            val width = pageWidthDp * item.layout.width
            val left = (pageWidthDp * item.layout.x).coerceAtMost((pageWidthDp - width).coerceAtLeast(0f))
            val isSelected = selected == index
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (left * density + dragX).roundToInt(),
                            (top * density + dragY).roundToInt(),
                        )
                    }
                    .width(width.dp)
                    .height(height.dp),
            ) {
                AttachmentVisual(
                    attachment = item,
                    modifier = Modifier
                        .width(width.dp)
                        .height(height.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
                Box(
                    modifier = Modifier
                        .width(width.dp)
                        .height(height.dp)
                        .border(
                            if (isSelected) 2.dp else 0.dp,
                            if (isSelected) accent else Color.Transparent,
                            RoundedCornerShape(8.dp),
                        )
                        .clickable { onSelect(if (isSelected) -1 else index) }
                        .then(
                            if (!isSelected) Modifier else Modifier.pointerInput(item.rawToken, pageWidthDp) {
                                detectDragGestures(
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragX += amount.x
                                        dragY += amount.y
                                    },
                                    onDragCancel = {
                                        dragX = 0f
                                        dragY = 0f
                                    },
                                    onDragEnd = {
                                        val layout = latestItem.layout
                                        val maxX = (1f - layout.width).coerceAtLeast(0f)
                                        latestMove(
                                            latestItem,
                                            layout.copy(
                                                x = (left / pageWidthDp + dragX / density / pageWidthDp).coerceIn(0f, maxX),
                                                y = (latestTop + dragY / density).roundToInt().coerceAtLeast(0),
                                            ),
                                        )
                                    },
                                )
                            },
                        ),
                )
            }
        }
    }
}
