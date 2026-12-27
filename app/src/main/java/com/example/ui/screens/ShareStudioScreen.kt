package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NavigateBefore
import androidx.compose.material.icons.automirrored.filled.NavigateNext
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.util.lerp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DocumentEntity
import com.example.export.DocumentExporter
import com.example.model.EditorTextAlignment
import com.example.model.TypewriterSettings
import com.example.share.EditorialPageRenderer
import com.example.share.ExportFormat
import com.example.share.ExportResolution
import com.example.share.ImageExportEngine
import com.example.share.PageDesignConfig
import com.example.share.PaginatedEditorialDoc
import com.example.share.QuoteAlignment
import com.example.share.QuoteCardRenderer
import com.example.share.QuoteDesignConfig
import com.example.share.ShareMode
import com.example.ui.components.PageCustomizationPanel
import com.example.ui.components.PageTemplatesStrip
import com.example.ui.components.QuoteCustomizationPanel
import com.example.ui.components.QuoteTemplatesStrip
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@Composable
fun ShareStudioScreen(
    document: DocumentEntity?,
    initialSelectedText: String,
    settings: TypewriterSettings,
    onBack: () -> Unit,
    onSaveQuote: (text: String, author: String, sourceDocId: Long?, sourceTitle: String) -> Unit,
    onNotify: (String) -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val todayLabel = remember {
        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
    }

    val initialQuoteText = remember(initialSelectedText, document) {
        if (initialSelectedText.isNotBlank()) initialSelectedText
        else document?.content?.trim()?.take(240)?.ifBlank { "Your words belong in the light." }
            ?: "Your words belong in the light."
    }

    var shareMode by remember {
        mutableStateOf(if (initialSelectedText.isNotBlank()) ShareMode.QUOTE else ShareMode.PAGE)
    }

    var quoteConfig by remember {
        mutableStateOf(
            QuoteDesignConfig(
                quoteText = initialQuoteText,
                authorName = settings.defaultAuthorName,
                dateText = todayLabel,
            ),
        )
    }

    val initialBodyAlign = when (settings.textAlignment) {
        EditorTextAlignment.LEFT -> QuoteAlignment.LEFT
        EditorTextAlignment.CENTER -> QuoteAlignment.CENTER
        EditorTextAlignment.RIGHT -> QuoteAlignment.RIGHT
    }
    val initialTitleAlign = when (settings.titleAlignment) {
        EditorTextAlignment.LEFT -> QuoteAlignment.LEFT
        EditorTextAlignment.CENTER -> QuoteAlignment.CENTER
        EditorTextAlignment.RIGHT -> QuoteAlignment.RIGHT
    }

    var pageConfig by remember {
        mutableStateOf(
            PageDesignConfig(
                title = document?.title ?: "Untitled Draft",
                author = settings.defaultAuthorName,
                dateText = todayLabel,
                content = document?.content ?: "",
                alignment = initialBodyAlign,
                titleAlignment = initialTitleAlign,
            ),
        )
    }

    var exportFormat by remember { mutableStateOf(ExportFormat.PNG) }
    var exportResolution by remember { mutableStateOf(ExportResolution.R1440) }
    var jpgQuality by remember { mutableIntStateOf(92) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgressText by remember { mutableStateOf<String?>(null) }

    // Page Preview state with smooth swipeable multi-page caching
    var paginatedDoc by remember { mutableStateOf<PaginatedEditorialDoc?>(null) }
    var paginationRevision by remember { mutableIntStateOf(0) }
    var currentPageIndex by remember { mutableIntStateOf(0) }
    var selectedPageIndices by remember { mutableStateOf(setOf(0)) }
    var previewZoom by remember { mutableFloatStateOf(1f) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val pagePreviewCache = remember { mutableStateMapOf<Int, Bitmap>() }
    var pageSectionTab by remember { mutableIntStateOf(0) } // 0=Paper, 1=Type, 2=Layout, 3=Meta

    val pageCountForPager = (paginatedDoc?.totalPages ?: 1).coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCountForPager })

    // Keep currentPageIndex synced with user swipe gestures
    LaunchedEffect(pagerState.currentPage) {
        if (shareMode == ShareMode.PAGE) {
            currentPageIndex = pagerState.currentPage
        }
    }

    // Recompute pagination whenever Page content/layout/type/frame/backdrop changes
    LaunchedEffect(pageConfig) {
        val doc = withContext(Dispatchers.Default) {
            EditorialPageRenderer.paginate(context, pageConfig)
        }
        paginatedDoc = doc
        paginationRevision++
        val validRange = 0 until doc.totalPages
        if (currentPageIndex !in validRange) {
            currentPageIndex = 0
            pagerState.scrollToPage(0)
        }
        if (selectedPageIndices.isEmpty() || selectedPageIndices.any { it !in validRange }) {
            selectedPageIndices = (0 until doc.totalPages).toSet()
        }
    }

    // Render Quote card preview off main thread
    LaunchedEffect(shareMode, quoteConfig) {
        if (shareMode == ShareMode.QUOTE) {
            previewBitmap = withContext(Dispatchers.Default) {
                QuoteCardRenderer.render(context, quoteConfig, outputMaxDimension = 900)
            }
        }
    }

    // Pre-render visible & adjacent editorial pages off main thread for instant silky sliding
    LaunchedEffect(shareMode, paginationRevision, pagerState.currentPage) {
        if (shareMode != ShareMode.PAGE) return@LaunchedEffect
        val pDoc = paginatedDoc ?: return@LaunchedEffect
        val baseMax = maxOf(pDoc.pageWidth, pDoc.pageHeight).toFloat()
        val scale = (900f / baseMax).coerceIn(0.45f, 1.0f)
        val targets = listOf(pagerState.currentPage, pagerState.currentPage + 1, pagerState.currentPage - 1)
            .filter { it in 0 until pDoc.totalPages }
            .distinct()
        // Drop pages outside the window; redraw the rest over the old bitmap to avoid flicker.
        pagePreviewCache.keys.toList().filter { it !in targets }.forEach { pagePreviewCache.remove(it) }
        targets.forEach { idx ->
            val bmp = withContext(Dispatchers.Default) {
                EditorialPageRenderer.renderPage(context, pageConfig, pDoc, idx, scale)
            }
            pagePreviewCache[idx] = bmp
        }
    }

    // SAF Single Image Save launcher
    val saveSingleImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                exportProgressText = "Rendering ${exportResolution.label} ${exportFormat.label}..."
                val result = withContext(Dispatchers.Default) {
                    val bmp = when (shareMode) {
                        ShareMode.QUOTE -> QuoteCardRenderer.render(context, quoteConfig, exportResolution.maxDim)
                        ShareMode.PAGE -> {
                            val pDoc = EditorialPageRenderer.paginate(context, pageConfig)
                            val baseMax = maxOf(pDoc.pageWidth, pDoc.pageHeight).toFloat()
                            val scale = (exportResolution.maxDim / baseMax).coerceIn(0.6f, 3.0f)
                            EditorialPageRenderer.renderPage(context, pageConfig, pDoc, currentPageIndex, scale)
                        }
                    }
                    try {
                        ImageExportEngine.saveBitmapToUri(context, uri, bmp, exportFormat, jpgQuality)
                    } finally {
                        bmp.recycle()
                    }
                }
                isExporting = false
                exportProgressText = null
                onNotify(
                    if (result.isSuccess) "Saved ${exportFormat.label} (${exportResolution.label})"
                    else "Export failed: ${result.exceptionOrNull()?.message}",
                )
            }
        }
    }

    // SAF Multi-page ZIP Archive launcher
    val saveZipLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val indices = selectedPageIndices.toList().sorted()
                val result = ImageExportEngine.exportPagesAsZip(
                    context = context,
                    uri = uri,
                    config = pageConfig,
                    selectedPageIndices = indices,
                    format = exportFormat,
                    resolution = exportResolution,
                    jpgQuality = jpgQuality,
                    onProgress = { cur, tot -> exportProgressText = "Exporting page $cur of $tot..." },
                )
                isExporting = false
                exportProgressText = null
                onNotify(
                    result.fold(
                        onSuccess = { count -> "Exported $count pages to ZIP" },
                        onFailure = { "ZIP export failed: ${it.message}" },
                    ),
                )
            }
        }
    }

    val accent = settings.accentColor
    val onBg = if (settings.isDarkAppearance) Color(0xFFF1EBDD) else Color(0xFF231F1A)
    val muted = onBg.copy(alpha = 0.62f)
    val totalPages = paginatedDoc?.totalPages ?: 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(settings.backgroundColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("share_studio_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = onBg)
                }
                Column {
                    Text(
                        text = "Share Studio",
                        fontFamily = PlayfairDisplayFontFamily,
                        fontSize = 23.sp,
                        color = onBg,
                    )
                    Text(
                        text = "LNtyping Editorial Engine",
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (shareMode == ShareMode.QUOTE) {
                    IconButton(
                        onClick = {
                            onSaveQuote(
                                quoteConfig.quoteText,
                                quoteConfig.authorName,
                                document?.id,
                                document?.title ?: "",
                            )
                        },
                        modifier = Modifier.testTag("save_to_favorite_quotes"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Save to Favorite Quotes",
                            tint = accent,
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (shareMode == ShareMode.QUOTE) {
                            quoteConfig = QuoteDesignConfig(
                                quoteText = initialQuoteText,
                                authorName = settings.defaultAuthorName,
                                dateText = todayLabel,
                            )
                        } else {
                            pageConfig = PageDesignConfig(
                                title = document?.title ?: "Untitled Draft",
                                author = settings.defaultAuthorName,
                                dateText = todayLabel,
                                content = document?.content ?: "",
                                alignment = initialBodyAlign,
                                titleAlignment = initialTitleAlign,
                            )
                        }
                        previewZoom = 1f
                        onNotify("Design reset")
                    },
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset design", tint = muted)
                }
            }
        }

        // Mode Switcher: Quote vs Full Editorial Page
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShareModePill(
                label = "Share as a Quote",
                selected = shareMode == ShareMode.QUOTE,
                accentColor = accent,
                modifier = Modifier.weight(1f).testTag("share_mode_quote"),
                onClick = { shareMode = ShareMode.QUOTE; previewZoom = 1f },
            )
            ShareModePill(
                label = "Share as a Page",
                selected = shareMode == ShareMode.PAGE,
                accentColor = accent,
                modifier = Modifier.weight(1f).testTag("share_mode_page"),
                onClick = { shareMode = ShareMode.PAGE; previewZoom = 1f },
            )
        }

        if (isExporting) {
            LinearProgressIndicator(
                color = accent,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            )
            exportProgressText?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        // Live WYSIWYG Preview Stage (with cinematic multi-page slide animation in Page mode)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .padding(vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (shareMode == ShareMode.QUOTE) {
                val bmp = previewBitmap
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Share quote preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = previewZoom
                                    scaleY = previewZoom
                                }
                                .shadow(18.dp, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    } else {
                        CircularProgressIndicator(color = accent)
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = if (totalPages > 1) 30.dp else 16.dp),
                    pageSpacing = 14.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("share_pages_pager"),
                ) { pageIdx ->
                    val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction)
                    val absOffset = pageOffset.absoluteValue.coerceIn(0f, 1f)
                    val pageBmp = pagePreviewCache[pageIdx]
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val depthScale = lerp(0.89f, 1f, 1f - absOffset)
                                scaleX = depthScale * previewZoom
                                scaleY = depthScale * previewZoom
                                alpha = lerp(0.56f, 1f, 1f - absOffset)
                                rotationY = (-pageOffset * 8f).coerceIn(-12f, 12f)
                                cameraDistance = 14f * density
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (pageBmp != null) {
                            Image(
                                bitmap = pageBmp.asImageBitmap(),
                                contentDescription = "Editorial page ${pageIdx + 1} of $totalPages",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .shadow(18.dp, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                        } else {
                            CircularProgressIndicator(color = accent)
                        }
                    }
                }
            }

            // Preview Zoom & Animated Multi-Page Navigator Bar floating neatly at bottom of stage
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xD6161411),
                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp),
                ) {
                    if (shareMode == ShareMode.PAGE && totalPages > 1) {
                        IconButton(
                            onClick = {
                                if (pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateBefore, "Previous page", tint = Color.White)
                        }
                        for (i in 0 until totalPages.coerceAtMost(8)) {
                            val isCurrent = i == pagerState.currentPage
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) accent else Color.White.copy(alpha = 0.12f))
                                    .clickable {
                                        scope.launch { pagerState.animateScrollToPage(i) }
                                    }
                                    .padding(horizontal = 9.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${i + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) Color(0xFF1A1610) else Color.White,
                                )
                            }
                        }
                        if (totalPages > 8) {
                            Text(
                                text = "/ $totalPages",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                if (pagerState.currentPage < totalPages - 1) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                }
                            },
                            enabled = pagerState.currentPage < totalPages - 1,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.NavigateNext, "Next page", tint = Color.White)
                        }
                    }
                    IconButton(onClick = { previewZoom = (previewZoom - 0.25f).coerceAtLeast(0.75f) }) {
                        Icon(Icons.Default.ZoomOut, "Zoom out", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { previewZoom = (previewZoom + 0.25f).coerceAtMost(2.0f) }) {
                        Icon(Icons.Default.ZoomIn, "Zoom in", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Bottom Customization Drawer Sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 6.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (shareMode == ShareMode.QUOTE) {
                        QuoteTemplatesStrip(
                            selected = quoteConfig.template,
                            accentColor = accent,
                            onSelect = { quoteConfig = quoteConfig.applyTemplate(it) },
                        )
                        QuoteCustomizationPanel(
                            config = quoteConfig,
                            accentColor = accent,
                            onChange = { quoteConfig = it(quoteConfig) },
                        )
                    } else {
                        PageTemplatesStrip(
                            selected = pageConfig.template,
                            accentColor = accent,
                            onSelect = { pageConfig = pageConfig.applyTemplate(it) },
                        )

                        // Multi-page selection row when document spans multiple pages
                        if (totalPages > 1) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text("Export pages:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    for (i in 0 until totalPages) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Checkbox(
                                                checked = i in selectedPageIndices,
                                                onCheckedChange = { checked ->
                                                    selectedPageIndices = if (checked) {
                                                        selectedPageIndices + i
                                                    } else {
                                                        (selectedPageIndices - i).ifEmpty { setOf(i) }
                                                    }
                                                },
                                            )
                                            Text("P${i + 1}", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Dedicated Page Customization Sub-tabs
                        TabRow(
                            selectedTabIndex = pageSectionTab,
                            containerColor = Color.Transparent,
                            contentColor = accent,
                            indicator = { positions ->
                                SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(positions[pageSectionTab]),
                                    color = accent,
                                )
                            },
                        ) {
                            listOf("Paper", "Type", "Layout", "Meta").forEachIndexed { idx, label ->
                                Tab(
                                    selected = pageSectionTab == idx,
                                    onClick = { pageSectionTab = idx },
                                    text = { Text(label, style = MaterialTheme.typography.labelMedium) },
                                )
                            }
                        }

                        PageCustomizationPanel(
                            config = pageConfig,
                            section = pageSectionTab,
                            accentColor = accent,
                            onChange = { pageConfig = it(pageConfig) },
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Export Format & Resolution Selector
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExportFormat.entries.forEach { fmt ->
                            FilterChip(
                                selected = exportFormat == fmt,
                                onClick = { exportFormat = fmt },
                                label = { Text(fmt.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent,
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        ExportResolution.entries.forEach { res ->
                            FilterChip(
                                selected = exportResolution == res,
                                onClick = { exportResolution = res },
                                label = { Text(res.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.22f),
                                    selectedLabelColor = accent,
                                ),
                            )
                        }
                    }

                    if (exportFormat == ExportFormat.JPG) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("JPG Quality", style = MaterialTheme.typography.labelMedium)
                            Text("$jpgQuality%", style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
                        }
                        Slider(
                            value = jpgQuality.toFloat(),
                            onValueChange = { jpgQuality = it.roundToInt() },
                            valueRange = 55f..100f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                        )
                    }
                }

                // Bottom Primary Export & Native Share Actions
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 800.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            enabled = !isExporting,
                            onClick = {
                                val base = if (shareMode == ShareMode.QUOTE) {
                                    "LNtyping_Quote"
                                } else {
                                    "${pageConfig.title}_page_${currentPageIndex + 1}"
                                }
                                saveSingleImageLauncher.launch(
                                    DocumentExporter.sanitizeFilename(base, exportFormat.extension),
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("export_single_image_button"),
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save ${exportFormat.label}", maxLines = 1)
                        }

                        if (shareMode == ShareMode.PAGE && totalPages > 1) {
                            OutlinedButton(
                                enabled = !isExporting,
                                onClick = {
                                    saveZipLauncher.launch(
                                        DocumentExporter.sanitizeFilename("${pageConfig.title}_pages", "zip"),
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("export_zip_button"),
                            ) {
                                Icon(Icons.Default.FolderZip, contentDescription = "Export ZIP", modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ZIP", maxLines = 1)
                            }
                        }

                        Button(
                            enabled = !isExporting,
                            onClick = {
                                scope.launch {
                                    isExporting = true
                                    exportProgressText = "Preparing image to share..."
                                    val result = if (shareMode == ShareMode.QUOTE) {
                                        val bmp = withContext(Dispatchers.Default) {
                                            QuoteCardRenderer.render(context, quoteConfig, exportResolution.maxDim)
                                        }
                                        try {
                                            ImageExportEngine.shareSingleBitmap(
                                                context = context,
                                                bitmap = bmp,
                                                filenameBase = "LNtyping_Quote",
                                                format = exportFormat,
                                                jpgQuality = jpgQuality,
                                            )
                                        } finally {
                                            bmp.recycle()
                                        }
                                    } else {
                                        val indices = selectedPageIndices.toList().sorted()
                                        ImageExportEngine.shareMultiplePages(
                                            context = context,
                                            config = pageConfig,
                                            selectedPageIndices = indices,
                                            format = exportFormat,
                                            resolution = exportResolution,
                                            jpgQuality = jpgQuality,
                                            onProgress = { c, t -> exportProgressText = "Rendering page $c / $t..." },
                                        ).map { }
                                    }
                                    isExporting = false
                                    exportProgressText = null
                                    if (result.isFailure) {
                                        onNotify("Share failed: ${result.exceptionOrNull()?.message}")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = Color(0xFF1A1610),
                            ),
                            modifier = Modifier.weight(1f).testTag("native_share_image_button"),
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (shareMode == ShareMode.PAGE && selectedPageIndices.size > 1) {
                                    "Share (${selectedPageIndices.size})"
                                } else "Share",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareModePill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.dp else 0.7.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outline,
        ),
        modifier = modifier.height(44.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF19150E) else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
            )
        }
    }
}
