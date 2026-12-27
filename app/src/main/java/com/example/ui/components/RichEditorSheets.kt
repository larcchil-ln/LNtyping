package com.example.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.util.RichAttachment
import com.example.util.RichLink
import com.example.util.RichTextHelper
import java.io.File

@Composable
fun InsertLinkDialog(
    accentColor: Color,
    onDismiss: () -> Unit,
    onInsert: (label: String, safeUrl: String) -> Unit,
) {
    var label by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Insert Link", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Display text (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("insert_link_label_input"),
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMsg = null
                    },
                    label = { Text("URL (https://...)") },
                    singleLine = true,
                    isError = errorMsg != null,
                    supportingText = errorMsg?.let { msg -> { Text(msg) } },
                    modifier = Modifier.fillMaxWidth().testTag("insert_link_url_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val safe = RichTextHelper.sanitizeUrl(url)
                    if (safe == null) {
                        errorMsg = "Enter a valid http:// or https:// URL"
                    } else {
                        onInsert(label, safe)
                    }
                },
                modifier = Modifier.testTag("confirm_insert_link_button"),
            ) {
                Text("Insert", color = accentColor, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconSymbolPickerSheet(
    accentColor: Color,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var tabIndex by remember { mutableIntStateOf(0) }
    val ornaments = remember {
        listOf(
            "✦", "✧", "❖", "❦", "❧", "§", "¶", "※",
            "☾", "☼", "❀", "✿", "♡", "♥", "★", "☆",
            "«", "»", "—", "…", "†", "‡", "◇", "◆",
        )
    }
    val moodIcons = remember {
        listOf(
            "🌙", "☕", "🕯️", "📜", "✒️", "🌹", "🍂", "🌧️",
            "✨", "🕊️", "🎶", "💌", "🌊", "🌌", "⭐", "📖",
            "🤍", "🖤", "🦋", "🌿", "🔥", "🎭", "🕰️", "🥀",
        )
    }
    val dividers = remember {
        listOf(
            "•  •  •",
            "── ✦ ──",
            "~  ~  ~",
            "❦   ❦   ❦",
            "·  ·  ·",
            "══════════",
            "──────────",
            "✧  ·  ✧",
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Icons & Ornaments",
                fontFamily = PlayfairDisplayFontFamily,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurface,
            )

            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = Color.Transparent,
                contentColor = accentColor,
                indicator = { positions ->
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[tabIndex]),
                        color = accentColor,
                    )
                },
            ) {
                listOf("Ornaments", "Mood Icons", "Dividers").forEachIndexed { idx, label ->
                    Tab(
                        selected = tabIndex == idx,
                        onClick = { tabIndex = idx },
                        text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            if (tabIndex < 2) {
                val itemsList = if (tabIndex == 0) ornaments else moodIcons
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 54.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(itemsList) { sym ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelect(sym)
                                    onDismiss()
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = sym, fontSize = 22.sp)
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    dividers.forEach { div ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onSelect("\n$div\n")
                                    onDismiss()
                                },
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = div,
                                    color = accentColor,
                                    fontSize = 16.sp,
                                    letterSpacing = 1.6.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays embedded images and animated GIFs right on the writing sheet.
 * Uses native Android ImageDecoder + AnimatedImageDrawable for GIFs on API 28+ (zero extra deps).
 */
@Composable
fun MediaAttachmentsStrip(
    attachments: List<RichAttachment>,
    accentColor: Color,
    inkColor: Color,
    onRemove: (RichAttachment) -> Unit,
) {
    if (attachments.isEmpty()) return
    var fullscreenItem by remember { mutableStateOf<RichAttachment?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        attachments.forEach { item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = inkColor.copy(alpha = 0.04f),
                border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { fullscreenItem = item },
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AttachmentVisual(
                        attachment = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp, max = 240.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )

                    if (item.isGif) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xCC12100E),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "GIF",
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onRemove(item) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xAA12100E)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove attachment",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    fullscreenItem?.let { item ->
        Dialog(onDismissRequest = { fullscreenItem = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E0D0B),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AttachmentVisual(
                        attachment = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 460.dp)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    IconButton(
                        onClick = { fullscreenItem = null },
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
internal fun AttachmentVisual(
    attachment: RichAttachment,
    modifier: Modifier = Modifier,
) {
    val file = remember(attachment.path) { File(attachment.path) }
    val useAnimatedDecoder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
        attachment.isGif &&
        file.exists()

    if (useAnimatedDecoder) {
        val context = LocalContext.current
        var activeDrawable by remember(attachment.path) { mutableStateOf<Drawable?>(null) }
        DisposableEffect(attachment.path) {
            val decoded = runCatching {
                val source = ImageDecoder.createSource(file)
                ImageDecoder.decodeDrawable(source)
            }.getOrNull()
            activeDrawable = decoded
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && decoded is AnimatedImageDrawable) {
                decoded.start()
            }
            onDispose {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && decoded is AnimatedImageDrawable) {
                    decoded.stop()
                }
            }
        }
        AndroidView(
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    adjustViewBounds = true
                    contentDescription = attachment.label
                }
            },
            update = { iv ->
                activeDrawable?.let { iv.setImageDrawable(it) }
                if (context != null && activeDrawable == null && file.exists()) {
                    iv.setImageURI(android.net.Uri.fromFile(file))
                }
            },
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = if (file.exists()) file else attachment.path,
            contentDescription = attachment.label,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
fun EmbeddedLinksRow(
    links: List<RichLink>,
    accentColor: Color,
    inkColor: Color,
) {
    if (links.isEmpty()) return
    val uriHandler = LocalUriHandler.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        links.forEach { link ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accentColor.copy(alpha = 0.12f),
                border = BorderStroke(0.6.dp, accentColor.copy(alpha = 0.45f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        runCatching { uriHandler.openUri(link.url) }
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Default.Link, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                    Text(
                        text = link.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = inkColor.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open ${link.label}", tint = accentColor, modifier = Modifier.size(12.dp))
                }
            }
        }
    }
}
