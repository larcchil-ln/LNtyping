package com.example.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentEntity
import com.example.data.QuoteEntity
import com.example.data.WidgetFontStyle
import com.example.data.WidgetPreferences
import com.example.data.WidgetTheme
import com.example.model.TypewriterSettings
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.widget.DailyQuoteWidgetProvider
import com.example.widget.FavoriteQuoteWidgetProvider
import com.example.widget.MyWritingWidgetProvider
import com.example.widget.QuickWriteWidgetProvider
import com.example.widget.WritingClockWidgetProvider

@Composable
fun WidgetStudioScreen(
    settings: TypewriterSettings,
    widgetPrefs: WidgetPreferences,
    documents: List<DocumentEntity>,
    quotes: List<QuoteEntity>,
    onBack: () -> Unit,
    onSaveWidgetPrefs: (WidgetPreferences) -> Unit,
    onRefreshWidgets: () -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val accent = settings.accentColor
    val onDesk = if (settings.isDarkAppearance) Color(0xFFF1EBDD) else Color(0xFF231F1A)
    val muted = onDesk.copy(alpha = 0.6f)
    var localPrefs by remember(widgetPrefs) { mutableStateOf(widgetPrefs) }

    fun pinWidget(providerClass: Class<*>, label: String) {
        onSaveWidgetPrefs(localPrefs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = AppWidgetManager.getInstance(context)
            if (manager.isRequestPinAppWidgetSupported) {
                manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
                onNotify("Pin request sent for $label")
            } else {
                onNotify("Long-press your home screen to add $label")
            }
        } else {
            onNotify("Long-press your home screen to add $label")
        }
    }

    val previewBg = Color(localPrefs.resolvedBgHex)
    val previewInk = Color(localPrefs.resolvedTextHex)
    val previewAccent = Color(localPrefs.resolvedAccentHex)
    val previewMuted = Color(localPrefs.resolvedMutedHex)
    val previewFont = when (localPrefs.fontStyle) {
        WidgetFontStyle.TYPEWRITER -> FontFamily.Monospace
        WidgetFontStyle.SERIF -> FontFamily.Serif
        WidgetFontStyle.SANS -> FontFamily.SansSerif
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(settings.backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = onDesk)
                }
                Column {
                    Text("Android Widgets", fontFamily = PlayfairDisplayFontFamily, fontSize = 24.sp, color = onDesk)
                    Text("5 native home screen widgets · offline sync", style = MaterialTheme.typography.labelSmall, color = muted)
                }
            }
            IconButton(onClick = { onSaveWidgetPrefs(localPrefs); onRefreshWidgets(); onNotify("All home screen widgets synced") }) {
                Icon(Icons.Default.Refresh, "Sync widgets", tint = accent)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Theme, Font & Branding Customization
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("WIDGET APPEARANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.4.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetTheme.entries.forEach { t ->
                            FilterChip(
                                selected = localPrefs.theme == t,
                                onClick = {
                                    localPrefs = localPrefs.copy(theme = t, customBgHex = null, customTextHex = null)
                                    onSaveWidgetPrefs(localPrefs)
                                },
                                label = { Text(t.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent,
                                ),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WidgetFontStyle.entries.forEach { f ->
                            FilterChip(
                                selected = localPrefs.fontStyle == f,
                                onClick = {
                                    localPrefs = localPrefs.copy(fontStyle = f)
                                    onSaveWidgetPrefs(localPrefs)
                                },
                                label = { Text(f.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent,
                                ),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Show LNtyping Branding", style = MaterialTheme.typography.labelLarge)
                        Switch(
                            checked = localPrefs.showBranding,
                            onCheckedChange = {
                                localPrefs = localPrefs.copy(showBranding = it)
                                onSaveWidgetPrefs(localPrefs)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF1A1610), checkedTrackColor = accent),
                        )
                    }

                    if (documents.isNotEmpty()) {
                        Text("Linked Document (My Writing & Clock)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            documents.take(8).forEach { doc ->
                                FilterChip(
                                    selected = localPrefs.selectedDocumentId == doc.id,
                                    onClick = {
                                        localPrefs = localPrefs.copy(selectedDocumentId = doc.id)
                                        onSaveWidgetPrefs(localPrefs)
                                    },
                                    label = { Text(doc.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                )
                            }
                        }
                    }

                    if (quotes.isNotEmpty()) {
                        Text("Pinned Favorite Quote", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            quotes.take(6).forEach { q ->
                                FilterChip(
                                    selected = localPrefs.selectedQuoteId == q.id,
                                    onClick = {
                                        localPrefs = localPrefs.copy(selectedQuoteId = q.id)
                                        onSaveWidgetPrefs(localPrefs)
                                    },
                                    label = { Text(q.text.take(22), maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            val selectedDoc = documents.firstOrNull { it.id == localPrefs.selectedDocumentId } ?: documents.firstOrNull()
            val selectedQuote = quotes.firstOrNull { it.id == localPrefs.selectedQuoteId } ?: quotes.firstOrNull()

            // Live Previews + Pin actions for all 5 native Android widgets
            WidgetPreviewCard(
                badge = "WIDGET 01 · 2×2 / 4×2",
                title = "Daily Quote",
                bg = previewBg,
                ink = previewInk,
                accent = previewAccent,
                muted = previewMuted,
                fontFamily = previewFont,
                showBranding = localPrefs.showBranding,
                previewMain = "“Every great page begins with a single quiet keystroke.”",
                previewFooter = "— LNtyping Studio",
                onPin = { pinWidget(DailyQuoteWidgetProvider::class.java, "Daily Quote") },
            )

            WidgetPreviewCard(
                badge = "WIDGET 02 · 4×2 / 4×4",
                title = "My Writing",
                bg = previewBg,
                ink = previewInk,
                accent = previewAccent,
                muted = previewMuted,
                fontFamily = previewFont,
                showBranding = localPrefs.showBranding,
                previewMain = selectedDoc?.content?.let { com.example.util.RichTextHelper.toPlain(it) }?.trim()?.take(130)?.ifBlank { null } ?: "Tap to open your sheet and continue writing.",
                previewFooter = "${selectedDoc?.title ?: "Untitled Draft"} · ${selectedDoc?.wordCount ?: 0} words",
                onPin = { pinWidget(MyWritingWidgetProvider::class.java, "My Writing") },
            )

            WidgetPreviewCard(
                badge = "WIDGET 03 · 2×2",
                title = "Quick Write",
                bg = previewBg,
                ink = previewInk,
                accent = previewAccent,
                muted = previewMuted,
                fontFamily = previewFont,
                showBranding = localPrefs.showBranding,
                previewMain = "+  Quick Write",
                previewFooter = "Opens a new blank sheet immediately",
                onPin = { pinWidget(QuickWriteWidgetProvider::class.java, "Quick Write") },
            )

            WidgetPreviewCard(
                badge = "WIDGET 04 · 3×2 / 4×4",
                title = "Favorite Quote",
                bg = previewBg,
                ink = previewInk,
                accent = previewAccent,
                muted = previewMuted,
                fontFamily = previewFont,
                showBranding = localPrefs.showBranding,
                previewMain = selectedQuote?.let { "“${it.text}”" }
                    ?: "Save any passage from the editor or Share Studio to pin it here.",
                previewFooter = selectedQuote?.author?.ifBlank { "Saved Quote" } ?: "LNtyping",
                onPin = { pinWidget(FavoriteQuoteWidgetProvider::class.java, "Favorite Quote") },
            )

            WidgetPreviewCard(
                badge = "WIDGET 05 · 4×2",
                title = "Writing Clock",
                bg = previewBg,
                ink = previewInk,
                accent = previewAccent,
                muted = previewMuted,
                fontFamily = previewFont,
                showBranding = localPrefs.showBranding,
                previewMain = "09:41  ·  " + (selectedDoc?.content?.let { com.example.util.RichTextHelper.toPlain(it) }?.trim()?.take(60)?.ifBlank { null } ?: "Take a quiet minute and write."),
                previewFooter = "Live Android clock & excerpt",
                onPin = { pinWidget(WritingClockWidgetProvider::class.java, "Writing Clock") },
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun WidgetPreviewCard(
    badge: String,
    title: String,
    bg: Color,
    ink: Color,
    accent: Color,
    muted: Color,
    fontFamily: FontFamily,
    showBranding: Boolean,
    previewMain: String,
    previewFooter: String,
    onPin: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(badge, style = MaterialTheme.typography.labelSmall, color = accent, letterSpacing = 1.sp)
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
            }
            OutlinedButton(
                onClick = onPin,
                shape = RoundedCornerShape(10.dp),
            ) {
                Icon(Icons.Default.AddToHomeScreen, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add", maxLines = 1)
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = bg,
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.25f)),
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = previewMain,
                    fontFamily = fontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = ink,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = previewFooter,
                        fontFamily = fontFamily,
                        fontSize = 11.sp,
                        color = muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (showBranding) {
                        Text("LN", fontFamily = PlayfairDisplayFontFamily, fontWeight = FontWeight.Bold, color = accent, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
